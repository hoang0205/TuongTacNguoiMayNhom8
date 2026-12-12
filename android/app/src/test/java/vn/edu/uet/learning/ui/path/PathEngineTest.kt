package vn.edu.uet.learning.ui.path

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import vn.edu.uet.learning.ui.Observation
import vn.edu.uet.learning.ui.scoreAssessmentChoice
import java.io.File

class PathEngineTest {

    private fun loadPackage(): PathPackage {
        val candidates = listOf(
            File("src/main/assets/path/demo.json"),
            File("app/src/main/assets/path/demo.json"),
            File("android/app/src/main/assets/path/demo.json")
        )
        val file = candidates.first { it.exists() }
        return file.bufferedReader().use { PathContentLoader.parse(it) }
    }

    @Test
    fun lateDownloadKeepsTheOpenReviewAndRetainsItsAnswerInTheSyncedPlan() {
        val pkg = loadPackage()
        val localReview = pkg.units.first().listenSets.first().id
        val remoteReview = pkg.units.first().listenSets.last().id
        val before = PathState(activeReviewIds = listOf(localReview), reviewQueue = listOf(ReviewItem(localReview, 10L, 1)))
        val session = PathEngine.buildSessions(pkg, before).first()
        val open = OpenPathSession("learner", session, before)
        val remote = before.copy(
            focus = FocusStrand.M2,
            activeReviewIds = listOf(remoteReview),
            reviewQueue = listOf(ReviewItem(localReview, 10L, 1), ReviewItem(remoteReview, 12L, 1))
        )
        val answer = ItemResult(localReview, Strand.M1, Observation.YES, transfer = false, day = 10L)
        val answered = PathEngine.recordResult(open.state, answer, isReviewStep = true)
            .copy(step = SessionStep.FOCUS, stepProgress = 1)

        val saved = PathEngine.mergeSessionUpdate(before, answered, remote, completed = false)

        assertEquals(localReview, (buildSessionTasks(pkg, open.state, open.session).first() as SessionTask.ReviewListen).item.id)
        assertEquals(remoteReview, (buildSessionTasks(pkg, saved, session).first() as SessionTask.ReviewListen).item.id)
        assertEquals(remote.stepProgress, saved.stepProgress)
        assertEquals(FocusStrand.M2, saved.focus)
        assertEquals(listOf(answer), saved.results)
        assertEquals(13L, saved.reviewQueue.first { it.itemId == localReview }.dueDay)
        assertTrue(saved.reviewQueue.any { it.itemId == remoteReview })
    }

    @Test
    fun finishingTheOpenSessionPreservesProgressFromALateDownload() {
        val pkg = loadPackage()
        val started = PathState(activeReviewIds = emptyList())
        val remotelyAdvanced = PathState(
            focus = FocusStrand.M2,
            sessionIndex = 3,
            step = SessionStep.STORY,
            stepProgress = 5,
            inserted = listOf(2),
            done = listOf(1, 2)
        )

        val finished = PathEngine.completeSession(pkg, started, today = 10L)
        val saved = PathEngine.mergeSessionUpdate(started, finished, remotelyAdvanced, completed = true)

        assertEquals(listOf(0, 1, 2), saved.done)
        assertEquals(listOf(2), saved.inserted)
        assertEquals(3, saved.sessionIndex)
        assertEquals(5, saved.stepProgress)
        assertEquals(FocusStrand.M2, saved.focus)
    }

    @Test
    fun petUsesTheCurrentExerciseAndKeepsTransferSamplesHidden() {
        val pkg = loadPackage()
        val sessions = PathEngine.buildSessions(pkg, PathState())
        val tasks = FocusStrand.entries.flatMap { focus ->
            sessions.flatMap { session -> buildSessionTasks(pkg, PathState(focus = focus), session) }
        }
        tasks.forEach { task ->
            val help = task.petHelp(pkg)
            assertTrue(help.instruction.isNotBlank())
            assertTrue(help.hint.isNotBlank())
            if (task is SessionTask.ReadCheck && task.transfer) assertNull(help.sample)
            if (task is SessionTask.Count) {
                assertEquals(task.item.sentence, help.sample)
                assertEquals(pkg.pet.getValue("countHint"), help.hint)
            }
        }
    }

    @Test
    fun insertsThirdPassOnceWhenPassTwoFailsAndDoesNotInsertSecondTime() {
        val pkg = loadPackage()
        // Start at sessionIndex 1 (Buổi 2: unit "an", pass 2)
        var state = PathState(focus = FocusStrand.M1, sessionIndex = 1, done = listOf(0))

        // Record failure on transfer word 2 ("an.n2")
        state = PathEngine.recordResult(
            state,
            ItemResult(itemId = "an.n2", strand = Strand.M1, observation = Observation.HELP, transfer = true, day = 100L)
        )
        state = PathEngine.recordResult(
            state,
            ItemResult(itemId = "an.n2.sent", strand = Strand.M1, observation = Observation.YES, transfer = true, day = 100L)
        )

        // Complete Buổi 2 -> should insert pass 3 for base session 2
        state = PathEngine.completeSession(pkg, state, today = 100L)
        assertEquals(listOf(2), state.inserted)

        val sessions = PathEngine.buildSessions(pkg, state)
        assertEquals(9, sessions.size)
        val insertedSession = sessions[2]
        assertTrue(insertedSession.isInserted)
        assertEquals("Ôn lại", insertedSession.displayLabel)
        assertEquals("an", insertedSession.unitId)
        assertEquals(3, insertedSession.unitPass)
        // Uses the story of the next session (Buổi 3: chiec-o)
        assertEquals("chiec-o", insertedSession.storyId)

        // Now fail the inserted pass-3 session (index 2) as well -> should NOT insert a second time
        state = PathEngine.recordResult(
            state,
            ItemResult(itemId = "an.r1", strand = Strand.M1, observation = Observation.NO, transfer = true, day = 101L)
        )
        state = PathEngine.completeSession(pkg, state, today = 101L)
        assertEquals(listOf(2), state.inserted)
        assertEquals(9, PathEngine.buildSessions(pkg, state).size)
        assertTrue("an" in PathEngine.unitsNeedingReview(pkg, state))
    }

    @Test
    fun recordsNewSessionCompletionsByDayWithoutCountingReplays() {
        val pkg = loadPackage()
        val legacy = PathState(focus = FocusStrand.M5, sessionIndex = 1, done = listOf(0))
        val first = PathEngine.completeSession(pkg, legacy, today = 100L)
        val second = PathEngine.completeSession(pkg, first, today = 100L)
        val replay = PathEngine.completeSession(pkg, second.copy(sessionIndex = 1), today = 101L)

        assertEquals(listOf(0, 1, 2), replay.done)
        assertEquals(mapOf(100L to 2), replay.completionsByDay)
    }

    @Test
    fun streakCountsConsecutiveDaysAndStaysActiveThroughToday() {
        val recorded = mapOf(97L to 1, 99L to 3, 100L to 2, 101L to 1)
        assertEquals(0, PathEngine.currentStreak(emptyMap(), today = 101L))
        assertEquals(3, PathEngine.currentStreak(recorded, today = 101L))
        assertEquals(3, PathEngine.currentStreak(recorded, today = 102L))
        assertEquals(0, PathEngine.currentStreak(recorded, today = 103L))
    }

    @Test
    fun celebratesThreeAndSevenDaysWhenTheMilestoneIsReached() {
        val today = 100L
        for (length in listOf(2, 3, 4, 7, 8)) {
            val before = PathState(completionsByDay = (today - length + 1 until today).associateWith { 1 })
            val finished = before.copy(completionsByDay = before.completionsByDay.orEmpty() + (today to 1))
            val expected = length.takeIf { it == 3 || it == 7 }
            assertEquals(expected, PathEngine.reachedStreakMilestone(before, finished, today))
            assertNull(PathEngine.reachedStreakMilestone(before, before, today))
            val sameDay = finished.copy(completionsByDay = finished.completionsByDay.orEmpty() + (today to 2))
            assertNull(PathEngine.reachedStreakMilestone(finished, sameDay, today))
        }
    }

    @Test
    fun reviewQueueFollowsOneThreeSevenDaysAndResetsOnError() {
        var state = PathState(focus = FocusStrand.M1)

        // Wrong answer on ListenChoose adds to reviewQueue with dueDay = today + 1, round = 1
        state = PathEngine.recordResult(
            state,
            ItemResult("an.l1", Strand.M1, Observation.NO, transfer = false, day = 10L),
            isReviewStep = false,
            eligibleForReviewQueue = true
        )
        assertEquals(1, state.reviewQueue.size)
        assertEquals(11L, state.reviewQueue.first().dueDay)
        assertEquals(1, state.reviewQueue.first().round)

        // Day 11: review correct -> round 2, dueDay = 11 + 3 = 14
        state = PathEngine.recordResult(
            state,
            ItemResult("an.l1", Strand.M1, Observation.YES, transfer = false, day = 11L),
            isReviewStep = true
        )
        assertEquals(2, state.reviewQueue.first().round)
        assertEquals(14L, state.reviewQueue.first().dueDay)

        // Day 14: review wrong -> resets to round 1, dueDay = 14 + 1 = 15
        state = PathEngine.recordResult(
            state,
            ItemResult("an.l1", Strand.M1, Observation.HELP, transfer = false, day = 14L),
            isReviewStep = true
        )
        assertEquals(1, state.reviewQueue.first().round)
        assertEquals(15L, state.reviewQueue.first().dueDay)

        // Day 15: correct -> round 2 (due 18); Day 18: correct -> round 3 (due 25); Day 25: correct -> removed
        state = PathEngine.recordResult(state, ItemResult("an.l1", Strand.M1, Observation.YES, false, 15L), isReviewStep = true)
        assertEquals(2, state.reviewQueue.first().round)
        assertEquals(18L, state.reviewQueue.first().dueDay)

        state = PathEngine.recordResult(state, ItemResult("an.l1", Strand.M1, Observation.YES, false, 18L), isReviewStep = true)
        assertEquals(3, state.reviewQueue.first().round)
        assertEquals(25L, state.reviewQueue.first().dueDay)

        state = PathEngine.recordResult(state, ItemResult("an.l1", Strand.M1, Observation.YES, false, 25L), isReviewStep = true)
        assertTrue(state.reviewQueue.isEmpty())
    }

    @Test
    fun levelsUpM1WhenAtLeastThreeOfFourUnitsPass() {
        val pkg = loadPackage()
        var state = PathState(
            focus = FocusStrand.M1,
            sessionIndex = 7,
            done = (0..6).toList()
        )

        // Pass 3 units: an, at, om (op not passed)
        for (u in listOf("an", "at", "om")) {
            state = PathEngine.recordResult(state, ItemResult("$u.n2", Strand.M1, Observation.YES, true, 50L))
            state = PathEngine.recordResult(state, ItemResult("$u.n2.sent", Strand.M1, Observation.YES, true, 50L))
        }
        // Fail op pass 2 so it inserts session 8 review, then pass op on spare word r1
        state = PathEngine.recordResult(state, ItemResult("op.n2", Strand.M1, Observation.YES, true, 50L))
        state = PathEngine.recordResult(state, ItemResult("op.n2.sent", Strand.M1, Observation.YES, true, 50L))

        state = PathEngine.completeSession(pkg, state, today = 50L)
        assertEquals(2, state.strandLevel[Strand.M1])
    }

    @Test
    fun buildsExpectedTasksForM1M2M3M4AndM5Sessions() {
        val pkg = loadPackage()

        // M1 Pass 1 (Buổi 1: LISTEN)
        val m1State = PathState(focus = FocusStrand.M1)
        val sessions = PathEngine.buildSessions(pkg, m1State)
        val tasksPass1 = buildSessionTasks(pkg, m1State, sessions[0])
        assertTrue(tasksPass1.first() is SessionTask.Count)
        assertTrue(tasksPass1.any { it is SessionTask.BoxItem })
        assertTrue(tasksPass1.any { it is SessionTask.ReadCheck && it.transfer })
        assertTrue(tasksPass1.any { it is SessionTask.KeyWordCards })
        assertTrue(tasksPass1.any { it is SessionTask.PictureMatch })
        assertTrue(tasksPass1.any { it is SessionTask.StoryQuestionTask })
        assertTrue(tasksPass1.any { it is SessionTask.Dialogic })
        assertTrue(tasksPass1.last() is SessionTask.FinishTask)

        // M1 Pass 2 (Buổi 2: READ story, but since focus is M1, effectiveMode is LISTEN with readQuestions per Section 6.1)
        val tasksPass2 = buildSessionTasks(pkg, m1State, sessions[1])
        assertTrue(tasksPass2.any { it is SessionTask.ListenPick })
        assertTrue(tasksPass2.any { it is SessionTask.ChangeChain })
        assertTrue(tasksPass2.any { it is SessionTask.GridBuild })
        val m1ReadStoryQuestions = tasksPass2.filterIsInstance<SessionTask.StoryQuestionTask>()
        assertEquals(3, m1ReadStoryQuestions.size)
        assertEquals(StoryMode.LISTEN, m1ReadStoryQuestions.first().effectiveMode)
        assertEquals("khan-len.p1", m1ReadStoryQuestions.first().question.id)

        // M2 Pass 2 (Buổi 2: READ story -> effectiveMode is READ)
        val m2State = PathState(focus = FocusStrand.M2)
        val tasksM2 = buildSessionTasks(pkg, m2State, sessions[1])
        assertTrue(tasksM2.any { it is SessionTask.FluencyEcho })
        val m2StoryQuestions = tasksM2.filterIsInstance<SessionTask.StoryQuestionTask>()
        assertEquals(StoryMode.READ, m2StoryQuestions.first().effectiveMode)

        val languageTasks = buildSessionTasks(pkg, PathState(focus = FocusStrand.M3M4), sessions[0])
        assertTrue(languageTasks.any { it is SessionTask.KeyWordCards && it.step == SessionStep.FOCUS })
        assertTrue(languageTasks.any { it is SessionTask.FocusStoryListenOnly })
        assertTrue(languageTasks.any { it is SessionTask.Dialogic && it.step == SessionStep.FOCUS })

        val readingTasks = buildSessionTasks(pkg, PathState(focus = FocusStrand.M5), sessions[1])
        val readingQuestions = readingTasks.filterIsInstance<SessionTask.StoryQuestionTask>()
        assertEquals(3, readingQuestions.size)
        assertTrue(readingQuestions.all { it.effectiveMode == StoryMode.READ })
    }

    @Test
    fun correctlyAnsweringWhereLanMetNamIsReadyToRecordBeforeTheNextQuestion() {
        val pkg = loadPackage()
        val state = PathState(focus = FocusStrand.M5)
        val session = PathEngine.buildSessions(pkg, state).first {
            it.mode == StoryMode.READ && it.storyId == "chiec-o"
        }
        val tasks = buildSessionTasks(pkg, state, session).filterIsInstance<SessionTask.StoryQuestionTask>()
        val index = tasks.indexOfFirst { it.question.id == "chiec-o.p2" }
        val task = tasks[index]

        assertEquals(StoryMode.READ, task.effectiveMode)
        assertEquals("Trước cổng trường", task.question.options[task.question.answer])
        assertEquals(Observation.YES, scoreStoryAnswer(correct = true, previousMistakes = 0))
        assertEquals("chiec-o.p3", tasks[index + 1].question.id)
    }

    @Test
    fun storyQuestionKeepsTheRetryAndAssistedScores() {
        assertNull(scoreStoryAnswer(correct = false, previousMistakes = 0))
        assertEquals(Observation.HELP, scoreStoryAnswer(correct = true, previousMistakes = 1))
        assertEquals(Observation.NO, scoreStoryAnswer(correct = false, previousMistakes = 1))
    }

    @Test
    fun keepsReviewOrderAfterAnItemIsRescheduled() {
        val pkg = loadPackage()
        val story = pkg.stories.first()
        val originalIds = story.listenQuestions.take(2).map { it.id }
        val state = PathState(
            activeReviewIds = originalIds,
            reviewQueue = originalIds.map { ReviewItem(it, dueDay = 100L, round = 1) }
        )
        val session = PathEngine.buildSessions(pkg, state).first()
        val task = buildSessionTasks(pkg, state, session).filterIsInstance<SessionTask.ReviewQuestion>().first()
        assertEquals(originalIds.first(), task.sourceItemId)
        assertEquals(story.listenQuestions.first().id, task.question.id)
        assertEquals(StoryMode.LISTEN, task.mode)

        val reviewed = PathEngine.recordResult(
            state, ItemResult(task.sourceItemId, Strand.M4, Observation.YES, false, 100L),
            isReviewStep = true
        )
        val resumed = buildSessionTasks(pkg, reviewed, session)
            .filterIsInstance<SessionTask.ReviewQuestion>()
        assertEquals(originalIds, resumed.map { it.sourceItemId })
        assertEquals(103L, reviewed.reviewQueue.first().dueDay)
    }

    @Test
    fun requiresAtLeastOneCompletedTaskBeforeSkippingTheLastTask() {
        val state = PathState(skippedTaskIndices = listOf(0, 1))
        assertTrue(state.canSkipSessionTask(1, 3))
        assertFalse(state.canSkipSessionTask(2, 3))
        assertTrue(state.copy(skippedTaskIndices = listOf(0)).canSkipSessionTask(2, 3))
        assertFalse(PathState().canSkipSessionTask(0, 1))
    }

    @Test
    fun praisesOnlyAnswersFromTheSessionJustCompleted() {
        val pkg = loadPackage()
        val session = PathEngine.buildSessions(pkg, PathState())[1]
        val older = ItemResult("old", Strand.M1, Observation.YES, transfer = true, day = 20L, sessionIndex = 0)
        val current = ItemResult("current", Strand.M5, Observation.YES, transfer = false, day = 20L, sessionIndex = 1)
        assertNull(PathEngine.selectPraiseKey(PathState(results = listOf(older)), session))
        assertEquals("K03", PathEngine.selectPraiseKey(PathState(results = listOf(older, current)), session))
    }

    @Test
    fun supportDoesNotTurnAnIncorrectPlacementAnswerIntoAnAssistedSuccess() {
        assertEquals(Observation.NO, scoreAssessmentChoice(selected = 1, answer = 0, supported = true))
        assertEquals(Observation.HELP, scoreAssessmentChoice(selected = 0, answer = 0, supported = true))
        assertEquals(Observation.YES, scoreAssessmentChoice(selected = 0, answer = 0, supported = false))
    }

    @Test
    fun tappingTheSixthCircleCountsOnlyOneSyllable() {
        val selected = toggleSyllableCircle(emptyList(), 5)
        assertEquals(listOf(5), selected)
        assertEquals(listOf(5, 2), toggleSyllableCircle(selected, 2))
        assertTrue(toggleSyllableCircle(selected, 5).isEmpty())
    }

    @Test
    fun theAtChainTargetsCatAfterCaWithOnlyTheRhymeChanged() {
        val unit = loadPackage().unit("at")
        assertEquals(listOf("ca", "cá", "cát"), unit.chain.steps.take(3))
        assertEquals(DecomposedSyllable("c", "a", "sắc"), decomposeVietnameseSyllable(unit.chain.steps[1]))
        assertEquals(DecomposedSyllable("c", "at", "sắc"), decomposeVietnameseSyllable(unit.chain.steps[2]))
    }

    @Test
    fun wordGridsAcceptTheValidMissingWords() {
        val pkg = loadPackage()
        for ((rhyme, onset, tone, expected) in listOf(
            listOf("an", "c", "hỏi", "cản"), listOf("an", "t", "hỏi", "tản"),
            listOf("om", "h", "ngã", "hõm"), listOf("op", "h", "sắc", "hóp")
        )) {
            val grid = pkg.unit(rhyme).grid
            assertTrue(onset in grid.onsets && tone in grid.tones)
            assertEquals(expected, combineVietnameseWord(onset, rhyme, tone, grid.real))
        }
    }

    @Test
    fun playbackOnlyAdvancesAfterTheAudioReportsCompletion() = runBlocking {
        assertTrue(awaitPathSpeech("cát") { _, complete -> complete(true); true })
        assertFalse(awaitPathSpeech("cát") { _, complete -> complete(false); true })
        assertFalse(awaitPathSpeech("cát") { _, _ -> false })
    }

    @Test
    fun resetsDiscardOldUploadsAndKeepNewerResetPending() {
        val old = ItemResult("old", Strand.M1, Observation.YES, false, 10L, sessionIndex = 0, step = SessionStep.FOCUS)
        val metadata = PathStore.SavedPath(serverVersion = 5, results = listOf(requireNotNull(old.upload())))
        val pending = metadata.pendingReset("reset-1", "time")
        assertTrue(pending.results.isEmpty())
        assertTrue(pending.dirty)
        val newer = pending.pendingReset("reset-2", "later")
        assertEquals("reset-2", newer.completeReset("reset-1").resetId)
        val newResult = requireNotNull(old.copy(itemId = "new").upload())
        val resetDone = newer.copy(results = listOf(newResult)).completeReset("reset-2")
        assertNull(resetDone.resetId)
        assertNull(resetDone.serverVersion)
        assertEquals(listOf(newResult), resetDone.results)
    }

    @Test
    fun keepsLaterCompletionsWhenAnEarlierReviewIsInserted() {
        val pkg = loadPackage()
        val state = PathState(sessionIndex = 1, done = listOf(0, 2))
        val afterInsertion = PathEngine.completeSession(pkg, state, today = 100L)
        assertEquals(setOf(0, 1, 3), afterInsertion.done.toSet())
        assertEquals(2, afterInsertion.sessionIndex)

        val afterReview = PathEngine.completeSession(pkg, afterInsertion, today = 100L)
        assertEquals(4, afterReview.sessionIndex)
    }
}
