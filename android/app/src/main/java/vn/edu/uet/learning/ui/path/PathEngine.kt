package vn.edu.uet.learning.ui.path

import vn.edu.uet.learning.ui.Observation
import java.time.LocalDate
import vn.edu.uet.learning.data.PathErrorType

internal data class GeneratedSession(
    val index: Int,
    val displayLabel: String,
    val baseNumber: Int,
    val unitId: String,
    val unitPass: Int,
    val fluencyId: String,
    val fluencyPass: Int,
    val storyId: String,
    val mode: StoryMode,
    val isInserted: Boolean
)

internal object PathEngine {

    val streakMilestones = listOf(3, 7)

    fun currentEpochDay(): Long = LocalDate.now().toEpochDay()

    fun currentStreak(completions: Map<Long, Int>, today: Long): Int {
        var day = if (completions.getOrDefault(today, 0) > 0) today else today - 1
        var streak = 0
        while (completions.getOrDefault(day, 0) > 0) {
            streak++
            day--
        }
        return streak
    }

    fun reachedStreakMilestone(before: PathState, after: PathState, today: Long): Int? {
        val recorded = after.completionsByDay.orEmpty()
        if ((before.completionsByDay?.get(today) ?: 0) > 0 || recorded.getOrDefault(today, 0) == 0) return null
        return currentStreak(recorded, today).takeIf { it in streakMilestones }
    }

    fun buildSessions(pkg: PathPackage, state: PathState): List<GeneratedSession> {
        val result = mutableListOf<GeneratedSession>()
        val base = pkg.sessions
        for (i in base.indices) {
            val spec = base[i]
            val idx = result.size
            result += GeneratedSession(
                index = idx,
                displayLabel = "Buổi ${spec.number}",
                baseNumber = spec.number,
                unitId = spec.unit,
                unitPass = spec.pass,
                fluencyId = spec.fluency,
                fluencyPass = spec.fluencyPass,
                storyId = spec.story,
                mode = if (spec.mode == "READ") StoryMode.READ else StoryMode.LISTEN,
                isInserted = false
            )
            if (spec.number in state.inserted) {
                val nextSpec = base.getOrNull(i + 1) ?: spec
                val revIdx = result.size
                result += GeneratedSession(
                    index = revIdx,
                    displayLabel = "Ôn lại",
                    baseNumber = spec.number,
                    unitId = spec.unit,
                    unitPass = 3,
                    fluencyId = spec.fluency,
                    fluencyPass = 3,
                    storyId = nextSpec.story,
                    mode = if (nextSpec.mode == "READ") StoryMode.READ else StoryMode.LISTEN,
                    isInserted = true
                )
            }
        }
        return result
    }

    fun dueReviews(state: PathState, today: Long = currentEpochDay()): List<ReviewItem> =
        state.reviewQueue.filter { it.dueDay <= today }.take(3)

    fun initialStepForSession(state: PathState, today: Long = currentEpochDay()): SessionStep {
        if (state.shortenSession) return SessionStep.FOCUS
        return if (dueReviews(state, today).isNotEmpty()) SessionStep.REVIEW else SessionStep.FOCUS
    }

    fun mergeState(
        local: PathState, remote: PathState, preferLocal: Boolean, keepRemoteCursor: Boolean = false
    ): PathState {
        val preferred = if (preferLocal) local else remote
        val inserted = (local.inserted + remote.inserted).distinct().sorted()
        // Positions differ when a device has inserted a review. Match the original session and review flag.
        fun positions(reviews: List<Int>, count: Int): List<Pair<Int, Boolean>> =
            (1..count).flatMap { number ->
                if (number in reviews) listOf(number to false, number to true) else listOf(number to false)
            }
        val maxIndex = maxOf(local.sessionIndex, remote.sessionIndex, local.done.maxOrNull() ?: 0, remote.done.maxOrNull() ?: 0)
        val count = maxOf(maxIndex + 1, inserted.maxOrNull() ?: 0)
        val merged = positions(inserted, count)
        val mergedPositions = merged.withIndex().associate { (index, session) -> session to index }
        val localPositions = positions(local.inserted, count)
        val remotePositions = positions(remote.inserted, count)
        fun remap(index: Int, original: List<Pair<Int, Boolean>>): Int =
            original.getOrNull(index)?.let(mergedPositions::get) ?: index

        val leftIndex = remap(local.sessionIndex, localPositions)
        val rightIndex = remap(remote.sessionIndex, remotePositions)
        val cursor = when {
            keepRemoteCursor -> remote
            leftIndex > rightIndex -> local
            rightIndex > leftIndex -> remote
            local.step != remote.step -> if (local.step > remote.step) local else remote
            local.stepProgress > remote.stepProgress -> local
            remote.stepProgress > local.stepProgress -> remote
            else -> preferred
        }
        val older = if (preferLocal) remote else local
        val results = (older.results + preferred.results).associateBy { it.clientId }.values.sortedBy { it.day }
        val localDays = local.completionsByDay.orEmpty()
        val remoteDays = remote.completionsByDay.orEmpty()
        return preferred.copy(
            sessionIndex = if (keepRemoteCursor) rightIndex else maxOf(leftIndex, rightIndex),
            step = cursor.step,
            stepProgress = cursor.stepProgress,
            activeReviewIds = cursor.activeReviewIds,
            skippedTaskIndices = cursor.skippedTaskIndices,
            inserted = inserted,
            done = (local.done.map { remap(it, localPositions) } + remote.done.map { remap(it, remotePositions) }).distinct().sorted(),
            results = results,
            strandLevel = Strand.entries.associateWith { maxOf(local.strandLevel[it] ?: 1, remote.strandLevel[it] ?: 1) },
            completionsByDay = (localDays.keys + remoteDays.keys).associateWith {
                maxOf(localDays[it] ?: 0, remoteDays[it] ?: 0)
            }
        )
    }

    fun mergeSessionUpdate(before: PathState, answered: PathState, synced: PathState, completed: Boolean): PathState {
        // The visible session kept its original plan. Merge its answers into the latest plan on disk.
        val planChanged = synced.focus != before.focus || synced.shortenSession != before.shortenSession ||
            synced.activeReviewIds != before.activeReviewIds
        val earlierReviews = before.reviewQueue.associateBy { it.itemId }
        val answeredReviews = answered.reviewQueue.associateBy { it.itemId }
        val changedReviews = (earlierReviews.keys + answeredReviews.keys).filter { earlierReviews[it] != answeredReviews[it] }
        val queue = synced.reviewQueue.associateBy { it.itemId }.toMutableMap()
        changedReviews.forEach { id ->
            val review = answeredReviews[id]
            if (review == null) queue.remove(id) else queue[id] = review
        }
        val merged = mergeState(answered, synced, preferLocal = false, keepRemoteCursor = planChanged && !completed)
            .copy(reviewQueue = queue.values.toList())
        return if (completed && merged.stepProgress == 0 && merged.activeReviewIds == null) {
            merged.copy(step = initialStepForSession(merged))
        } else merged
    }

    fun inferErrorType(observation: Observation, kind: String?): PathErrorType? {
        if (observation != Observation.HELP && observation != Observation.NO) return null
        return when (kind?.trim()?.lowercase()) {
            "tone", "thanh", "dấu thanh" -> PathErrorType.TONE
            "onset", "âm", "âm đầu" -> PathErrorType.ONSET
            "rhyme", "final", "vần" -> PathErrorType.RHYME
            "sentence" -> PathErrorType.SENTENCE
            "story" -> PathErrorType.STORY
            else -> null
        }
    }

    fun errorExample(wrong: String?, correct: String?): String? {
        val answer = correct?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val attempt = wrong?.trim()?.takeIf { it.isNotEmpty() && it != answer }
        return (if (attempt == null) answer else "$attempt → $answer").take(160)
    }

    fun tagResult(result: ItemResult, kind: String?, correct: String?, wrong: String? = null): ItemResult {
        val type = inferErrorType(result.observation, kind)
        return result.copy(errorType = type, example = type?.let { errorExample(wrong, correct) })
    }

    fun describeResult(pkg: PathPackage, result: ItemResult): ItemResult {
        if (result.errorType != null || result.observation !in listOf(Observation.HELP, Observation.NO)) return result
        for (unit in pkg.units) {
            unit.listenSets.firstOrNull { it.id == result.itemId }?.let { item ->
                return tagResult(result, item.kind, item.options.getOrNull(item.answer))
            }
            when (result.itemId) {
                unit.count.id -> return tagResult(result, "sentence", unit.count.sentence)
                unit.grid.id -> return tagResult(result, "rhyme", unit.grid.real.firstOrNull())
            }
        }
        return when (result.strand) {
            Strand.M2 -> tagResult(result, "sentence", pkg.fluency.firstOrNull {
                result.itemId == it.id || result.itemId == "${it.id}.fresh"
            }?.let { if (result.transfer) it.fresh else it.chunks.firstOrNull() })
            Strand.M3, Strand.M4, Strand.M5 -> {
                val question = pkg.stories.asSequence().flatMap { (it.listenQuestions + it.readQuestions).asSequence() }
                    .firstOrNull { it.id == result.itemId }
                val sample = question?.let { it.options.getOrNull(it.answer) } ?: pkg.stories.firstNotNullOfOrNull { story ->
                    when (result.itemId) {
                        "${story.id}.kw" -> story.keyWords.firstOrNull()?.word
                        "${story.id}.pic" -> story.pictures.firstOrNull()?.word
                        else -> null
                    }
                }
                tagResult(result, "story", sample)
            }
            Strand.M1 -> {
                val sentence = pkg.units.asSequence().flatMap { (it.newWords + it.spare).asSequence() }
                    .firstOrNull { result.itemId == "${it.id}.sent" }?.sentence
                if (sentence != null) tagResult(result, "sentence", sentence) else result
            }
        }
    }

    fun recordResult(
        state: PathState,
        result: ItemResult,
        isReviewStep: Boolean = false,
        eligibleForReviewQueue: Boolean = false
    ): PathState {
        val newResults = state.results + result
        val queue = state.reviewQueue.toMutableList()
        val existingIdx = queue.indexOfFirst { it.itemId == result.itemId }

        if (isReviewStep) {
            if (existingIdx >= 0) {
                val current = queue[existingIdx]
                if (result.observation == Observation.YES) {
                    when (current.round) {
                        1 -> queue[existingIdx] = current.copy(round = 2, dueDay = result.day + 3)
                        2 -> queue[existingIdx] = current.copy(round = 3, dueDay = result.day + 7)
                        else -> queue.removeAt(existingIdx)
                    }
                } else if (result.observation == Observation.NO || result.observation == Observation.HELP) {
                    queue[existingIdx] = current.copy(round = 1, dueDay = result.day + 1)
                }
            }
        } else if (eligibleForReviewQueue && (result.observation == Observation.NO || result.observation == Observation.HELP)) {
            val fresh = ReviewItem(itemId = result.itemId, dueDay = result.day + 1, round = 1)
            if (existingIdx >= 0) queue[existingIdx] = fresh else queue += fresh
        }

        return state.copy(results = newResults, reviewQueue = queue)
    }

    fun latestObservation(state: PathState, itemId: String): ItemResult? =
        state.results.lastOrNull { it.itemId == itemId }

    fun isM1Pass2Passed(pkg: PathPackage, state: PathState, unitId: String): Boolean {
        val unit = pkg.unit(unitId)
        val nw2 = unit.newWords.getOrNull(1) ?: return false
        val wordOk = latestObservation(state, nw2.id)?.observation == Observation.YES
        val sentOk = latestObservation(state, "${nw2.id}.sent")?.observation == Observation.YES
        return wordOk && sentOk
    }

    fun isM1Pass3Passed(pkg: PathPackage, state: PathState, unitId: String): Boolean {
        val unit = pkg.unit(unitId)
        val spare = unit.spare
        val wordOk = latestObservation(state, spare.id)?.observation == Observation.YES
        val sentOk = latestObservation(state, "${spare.id}.sent")?.observation == Observation.YES
        return wordOk && sentOk
    }

    fun isM1UnitMastered(pkg: PathPackage, state: PathState, unitId: String): Boolean =
        isM1Pass2Passed(pkg, state, unitId) || isM1Pass3Passed(pkg, state, unitId)

    fun isM2UnitMastered(state: PathState, fluencyId: String): Boolean {
        val latest = latestObservation(state, "$fluencyId.fresh") ?: return false
        return latest.fluencyScore >= 3 || latest.observation == Observation.YES
    }

    fun unitsNeedingReview(pkg: PathPackage, state: PathState): List<String> =
        pkg.units.filter { u ->
            val pass2Session = pkg.sessions.firstOrNull { it.unit == u.id && it.pass == 2 }
            val attempted = state.results.any { it.itemId.startsWith("${u.id}.") }
            attempted && pass2Session != null && !isM1UnitMastered(pkg, state, u.id)
        }.map { it.rhyme }

    fun masteredUnits(pkg: PathPackage, state: PathState): List<String> =
        pkg.units.filter { isM1UnitMastered(pkg, state, it.id) }.map { it.rhyme }

    fun completeSession(pkg: PathPackage, state: PathState, today: Long = currentEpochDay()): PathState {
        val sessionsBefore = buildSessions(pkg, state)
        val currentSession = sessionsBefore.getOrNull(state.sessionIndex) ?: return state

        var newInserted = state.inserted
        if (!currentSession.isInserted && currentSession.unitPass == 2 && currentSession.baseNumber !in state.inserted) {
            val shouldInsert = when (state.focus) {
                FocusStrand.M1 -> !isM1Pass2Passed(pkg, state, currentSession.unitId)
                FocusStrand.M2 -> !isM2UnitMastered(state, currentSession.fluencyId)
                else -> false
            }
            if (shouldInsert) {
                newInserted = state.inserted + currentSession.baseNumber
            }
        }

        val shiftedDone = if (newInserted == state.inserted) state.done else
            state.done.map { if (it > state.sessionIndex) it + 1 else it }
        val newDone = (shiftedDone + state.sessionIndex).distinct()
        val completions = state.completionsByDay.orEmpty()
        val updatedTemp = state.copy(
            inserted = newInserted,
            done = newDone,
            completionsByDay = if (state.sessionIndex in state.done) state.completionsByDay
                else completions + (today to completions.getOrDefault(today, 0) + 1)
        )
        val sessionsAfter = buildSessions(pkg, updatedTemp)
        val nextIndex = sessionsAfter.indices.firstOrNull { it > state.sessionIndex && it !in newDone }
            ?: sessionsAfter.indices.firstOrNull { it !in newDone }
            ?: state.sessionIndex

        // Check level-up after finishing the last session on the map
        val allFinished = sessionsAfter.indices.all { it in newDone }
        val newLevels = state.strandLevel.toMutableMap()
        if (allFinished) {
            val m1PassedCount = pkg.units.count { isM1UnitMastered(pkg, updatedTemp, it.id) }
            if (m1PassedCount >= 3) newLevels[Strand.M1] = 2
            val m2PassedCount = pkg.fluency.count { isM2UnitMastered(updatedTemp, it.id) }
            if (m2PassedCount >= 3) newLevels[Strand.M2] = 2
        }

        val nextState = updatedTemp.copy(
            sessionIndex = nextIndex,
            stepProgress = 0,
            activeReviewIds = null,
            skippedTaskIndices = emptyList(),
            strandLevel = newLevels
        )
        return nextState.copy(step = initialStepForSession(nextState, today))
    }

    fun selectPraiseKey(state: PathState, session: GeneratedSession): String? {
        val results = state.results.filter { result ->
            result.observation != Observation.SKIP && !result.practiceOnly &&
                if (result.sessionBaseNumber != null && result.sessionInserted != null) {
                    result.sessionBaseNumber == session.baseNumber && result.sessionInserted == session.isInserted
                } else result.sessionIndex == session.index
        }
        return when {
            results.any { it.transfer && it.strand == Strand.M1 && it.observation == Observation.YES } -> "K01"
            results.any { it.transfer && it.strand == Strand.M2 && it.observation == Observation.YES } -> "K02"
            results.any { it.strand == Strand.M5 && it.observation == Observation.YES } -> "K03"
            results.any { it.strand == Strand.M4 && it.observation == Observation.YES } -> "K04"
            else -> null
        }
    }

    fun mostMissedSummary(state: PathState): String? {
        val missed = state.results.filter { it.observation == Observation.NO || it.observation == Observation.HELP }
        if (missed.isEmpty()) return null
        val topId = missed.groupingBy { it.itemId }.eachCount().maxByOrNull { it.value }?.key ?: return null
        return topId
    }
}
