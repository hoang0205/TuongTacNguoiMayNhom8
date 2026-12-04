package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.*

internal sealed interface SessionTask {
    val step: SessionStep

    data class ReviewListen(val item: ListenSetItem) : SessionTask {
        override val step = SessionStep.REVIEW
    }
    data class ReviewQuestion(
        val sourceItemId: String,
        val story: PathStory,
        val question: StoryQuestion,
        val mode: StoryMode
    ) : SessionTask {
        override val step = SessionStep.REVIEW
    }
    data class Count(val item: SyllableCountItem) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class BoxItem(val item: SoundBoxItem) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class ReadCheck(
        val id: String,
        val title: String,
        val instructionKey: String,
        val text: String,
        val singleWord: Boolean,
        val spelling: String? = null,
        val pictureKey: String? = null,
        val pictureLabel: String = text,
        val transfer: Boolean
    ) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class ListenPick(val item: ListenSetItem) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class ChangeChain(val item: WordChainItem) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class GridBuild(val rhyme: String, val item: WordGridItem) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class FluencyEcho(val fluency: FluencyUnit, val fluencyPass: Int) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class FocusStoryListenOnly(val story: PathStory) : SessionTask {
        override val step = SessionStep.FOCUS
    }
    data class KeyWordCards(val story: PathStory, override val step: SessionStep) : SessionTask
    data class PictureMatch(val story: PathStory) : SessionTask {
        override val step = SessionStep.STORY
    }
    data class StoryQuestionTask(
        val story: PathStory,
        val effectiveMode: StoryMode,
        val question: StoryQuestion,
        val qIndex: Int,
        val totalQ: Int,
        val playStoryIntro: Boolean
    ) : SessionTask {
        override val step = SessionStep.STORY
    }
    data class Dialogic(val story: PathStory, override val step: SessionStep) : SessionTask
    data object FinishTask : SessionTask {
        override val step = SessionStep.FINISH
    }
}

internal fun buildSessionTasks(
    pkg: PathPackage,
    state: PathState,
    session: GeneratedSession
): List<SessionTask> {
    val tasks = mutableListOf<SessionTask>()
    val unit = pkg.unit(session.unitId)
    val fluency = pkg.fluencyUnit(session.fluencyId)
    val story = pkg.story(session.storyId)

    // 1. REVIEW step (up to 3 due items unless shortenSession is active)
    val reviewIds = state.activeReviewIds ?: if (state.shortenSession) emptyList() else
        PathEngine.dueReviews(state).map { it.itemId }
    if (reviewIds.isNotEmpty()) {
        val allListenSets = pkg.units.flatMap { it.listenSets }.associateBy { it.id }
        for (reviewId in reviewIds) {
            val listenItem = allListenSets[reviewId]
            if (listenItem != null) {
                tasks += SessionTask.ReviewListen(listenItem)
            } else {
                // Parallel question lookup per Section 6.3
                for (st in pkg.stories) {
                    val lIdx = st.listenQuestions.indexOfFirst { it.id == reviewId }
                    if (lIdx >= 0) {
                        val parallel = st.readQuestions.getOrNull(lIdx)
                        tasks += SessionTask.ReviewQuestion(
                            reviewId, st, parallel ?: st.listenQuestions[lIdx],
                            if (parallel == null) StoryMode.LISTEN else StoryMode.READ
                        )
                        break
                    }
                    val rIdx = st.readQuestions.indexOfFirst { it.id == reviewId }
                    if (rIdx >= 0) {
                        val parallel = st.listenQuestions.getOrNull(rIdx)
                        tasks += SessionTask.ReviewQuestion(
                            reviewId, st, parallel ?: st.readQuestions[rIdx],
                            if (parallel == null) StoryMode.READ else StoryMode.LISTEN
                        )
                        break
                    }
                }
            }
        }
    }

    // 2. FOCUS step
    when (state.focus) {
        FocusStrand.M1 -> {
            when (session.unitPass) {
                1 -> {
                    tasks += SessionTask.Count(unit.count)
                    unit.boxes.forEach { tasks += SessionTask.BoxItem(it) }
                    unit.samples.forEach { sample ->
                        tasks += SessionTask.ReadCheck(
                            id = sample.id,
                            title = "Đọc tiếng mẫu",
                            instructionKey = "H03",
                            text = sample.word,
                            singleWord = true,
                            spelling = sample.spelling,
                            pictureKey = sample.picture,
                            pictureLabel = sample.word,
                            transfer = false
                        )
                    }
                    val nw1 = unit.newWords[0]
                    tasks += SessionTask.ReadCheck(
                        id = nw1.id,
                        title = "Thử tiếng mới",
                        instructionKey = "H04",
                        text = nw1.word,
                        singleWord = true,
                        pictureKey = nw1.picture,
                        pictureLabel = nw1.word,
                        transfer = true
                    )
                    tasks += SessionTask.ReadCheck(
                        id = "${nw1.id}.sent",
                        title = "Thử câu mới",
                        instructionKey = "H10",
                        text = nw1.sentence,
                        singleWord = false,
                        transfer = true
                    )
                }
                2 -> {
                    unit.listenSets.forEach { tasks += SessionTask.ListenPick(it) }
                    tasks += SessionTask.ChangeChain(unit.chain)
                    tasks += SessionTask.GridBuild(unit.rhyme, unit.grid)
                    val nw2 = unit.newWords[1]
                    tasks += SessionTask.ReadCheck(
                        id = nw2.id,
                        title = "Thử tiếng mới",
                        instructionKey = "H04",
                        text = nw2.word,
                        singleWord = true,
                        pictureKey = nw2.picture,
                        pictureLabel = nw2.word,
                        transfer = true
                    )
                    tasks += SessionTask.ReadCheck(
                        id = "${nw2.id}.sent",
                        title = "Thử câu mới",
                        instructionKey = "H10",
                        text = nw2.sentence,
                        singleWord = false,
                        transfer = true
                    )
                }
                else -> {
                    // Pass 3 (inserted review session)
                    unit.samples.forEach { sample ->
                        tasks += SessionTask.ReadCheck(
                            id = sample.id,
                            title = "Ôn tiếng đã học",
                            instructionKey = "H03",
                            text = sample.word,
                            singleWord = true,
                            spelling = sample.spelling,
                            pictureKey = sample.picture,
                            pictureLabel = sample.word,
                            transfer = false
                        )
                    }
                    tasks += SessionTask.ChangeChain(unit.chain)
                    val spare = unit.spare
                    tasks += SessionTask.ReadCheck(
                        id = spare.id,
                        title = "Thử tiếng mới",
                        instructionKey = "H04",
                        text = spare.word,
                        singleWord = true,
                        pictureKey = spare.picture,
                        pictureLabel = spare.word,
                        transfer = true
                    )
                    tasks += SessionTask.ReadCheck(
                        id = "${spare.id}.sent",
                        title = "Thử câu mới",
                        instructionKey = "H10",
                        text = spare.sentence,
                        singleWord = false,
                        transfer = true
                    )
                }
            }
        }
        FocusStrand.M2 -> {
            tasks += SessionTask.FluencyEcho(fluency, session.fluencyPass)
        }
        FocusStrand.M3M4 -> {
            tasks += SessionTask.KeyWordCards(story, SessionStep.FOCUS)
            tasks += SessionTask.FocusStoryListenOnly(story)
            tasks += SessionTask.Dialogic(story, SessionStep.FOCUS)
        }
        FocusStrand.M5 -> {
            tasks += SessionTask.KeyWordCards(story, SessionStep.FOCUS)
        }
    }

    // 3. STORY step
    val didWordCardsInFocus = state.focus == FocusStrand.M3M4 || state.focus == FocusStrand.M5
    val didDialogicInFocus = state.focus == FocusStrand.M3M4

    if (!didWordCardsInFocus) {
        tasks += SessionTask.KeyWordCards(story, SessionStep.STORY)
    }
    if (session.mode == StoryMode.LISTEN) {
        tasks += SessionTask.PictureMatch(story)
    }

    // Section 6.1: "Nếu trọng tâm là M1, buổi READ vẫn cho nghe thay vì tự đọc (trẻ đang vướng giải mã; N2), nhưng dùng readQuestions."
    val questions = if (session.mode == StoryMode.LISTEN) story.listenQuestions else story.readQuestions
    val effectivePresentationMode = if (state.focus == FocusStrand.M1) StoryMode.LISTEN else session.mode

    questions.forEachIndexed { qIdx, q ->
        tasks += SessionTask.StoryQuestionTask(
            story = story,
            effectiveMode = effectivePresentationMode,
            question = q,
            qIndex = qIdx,
            totalQ = questions.size,
            playStoryIntro = qIdx == 0 && effectivePresentationMode == StoryMode.LISTEN
        )
    }

    if (session.mode == StoryMode.LISTEN && !didDialogicInFocus) {
        tasks += SessionTask.Dialogic(story, SessionStep.STORY)
    }

    // 4. FINISH step
    tasks += SessionTask.FinishTask
    return tasks
}

internal data class ExerciseMistake(val kind: String, val correct: String, val wrong: String?)

@Composable
internal fun SessionScreen(
    pkg: PathPackage,
    state: PathState,
    session: GeneratedSession,
    size: TextSize,
    voiceEnabled: Boolean,
    mayEnabled: Boolean,
    buddy: PathBuddy,
    onPickBuddy: (PathBuddy) -> Unit,
    speak: (List<String>) -> Unit,
    stopSpeech: () -> Unit,
    effect: (Effect) -> Unit,
    onUpdateState: (PathState) -> Unit,
    onComplete: (PathState) -> Unit,
    onExitToMap: () -> Unit
) {
    val tasks = remember(pkg, state.focus, state.activeReviewIds, session.index) {
        buildSessionTasks(pkg, state, session)
    }
    val safeCursor = state.stepProgress.coerceIn(0, tasks.lastIndex)
    val currentTask = tasks[safeCursor]
    val firstInStep = tasks.indexOfFirst { it.step == currentTask.step }
    val countInStep = tasks.count { it.step == currentTask.step }
    val itemInStep = safeCursor - firstInStep + 1
    val stars = remember(state.done) { state.stars }
    var showPauseDialog by rememberSaveable { mutableStateOf(false) }
    val help = remember(currentTask, pkg) { currentTask.petHelp(pkg) }
    var showPet by rememberSaveable(session.index, safeCursor) { mutableStateOf(false) }
    var liveInstruction by remember(safeCursor) { mutableStateOf<String?>(null) }
    var liveSample by remember(safeCursor) { mutableStateOf<PetPrompt?>(null) }
    var narrated by rememberSaveable(session.index, safeCursor) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var retry by remember(safeCursor) { mutableStateOf<Job?>(null) }
    val tryAgain = pkg.pet.getValue("encourage")
    val nextQuestion = pkg.pet.getValue("next")
    val narrationEnabled = voiceEnabled || mayEnabled

    LaunchedEffect(session.index, safeCursor, narrationEnabled, showPauseDialog, showPet) {
        withFrameNanos { }
        if (narrationEnabled && !narrated && !showPet && !showPauseDialog && currentTask != SessionTask.FinishTask) {
            narrated = true
            speak(
                listOfNotNull(
                    liveInstruction ?: help.instruction,
                    (liveSample ?: help.sample)?.speech,
                    if (safeCursor == 0) pkg.pet.getValue("start") else nextQuestion
                )
            )
        }
    }

    val maySpeak by rememberUpdatedState(narrationEnabled && !showPet && !showPauseDialog)
    val speakInExercise: (String) -> Unit = { words ->
        if (maySpeak && words.isNotBlank()) {
            val feedback = retry?.takeIf { it.isActive }
            feedback?.cancel()
            retry = null
            speak(if (feedback != null) listOf(tryAgain, words) else listOf(words))
        }
    }
    val exerciseEffect: (Effect) -> Unit = { response ->
        if (response == Effect.RETRY && mayEnabled) {
            retry?.cancel()
            retry = scope.launch {
                // An exercise can supply a specific replay in the same tap.
                delay(40)
                retry = null
                if (maySpeak) speak(listOfNotNull(tryAgain, (liveSample ?: help.sample)?.speech))
            }
        } else {
            effect(response)
        }
    }

    fun triggerPause() {
        retry?.cancel()
        stopSpeech()
        showPauseDialog = true
    }

    BackHandler(enabled = !showPet && !showPauseDialog) { triggerPause() }

    fun recordResult(
        result: ItemResult,
        isReviewStep: Boolean = false,
        eligibleForReviewQueue: Boolean = false,
        mistake: ExerciseMistake? = null
    ): PathState = PathEngine.recordResult(
        state,
        (mistake?.let { PathEngine.tagResult(result, it.kind, it.correct, it.wrong) } ?: result).copy(
            sessionIndex = session.index,
            step = currentTask.step,
            sessionBaseNumber = session.baseNumber,
            sessionInserted = session.isInserted
        ),
        isReviewStep,
        eligibleForReviewQueue
    )

    fun advance(nextState: PathState) {
        retry?.cancel()
        stopSpeech()
        effect(Effect.WHOOSH)
        val nextCursor = (safeCursor + 1).coerceAtMost(tasks.lastIndex)
        val nextTask = tasks[nextCursor]
        if (nextTask == SessionTask.FinishTask) onComplete(nextState)
        else onUpdateState(nextState.copy(step = nextTask.step, stepProgress = nextCursor))
    }

    Column(
        Modifier.widthIn(max = 840.dp).fillMaxSize().background(Paper)
            .statusBarsPadding().navigationBarsPadding().padding(top = 4.dp)
    ) {
        SessionProgressBar(currentTask.step, itemInStep, countInStep, stars, ::triggerPause)

        BookScreenTransition(
            targetState = session.index to safeCursor,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { (_, cursor) ->
            CompositionLocalProvider(
                LocalSessionBuddy provides buddy,
                LocalPetInstruction provides { liveInstruction = it },
                LocalPetSample provides { liveSample = it },
                LocalSessionOverlay provides (showPauseDialog || showPet),
                LocalPetNextQuestion provides { sample ->
                    if (narrationEnabled) speak(listOfNotNull(sample, nextQuestion))
                },
                LocalOpenSessionHelp provides {
                    retry?.cancel()
                    stopSpeech()
                    showPet = true
                }
            ) {
                when (val t = tasks[cursor]) {
                    is SessionTask.ReviewListen -> {
                        ListenChooseExercise(
                            item = t.item,
                            review = true,
                            instruction = pkg.instructions["H05"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    result = ItemResult(t.item.id, Strand.M1, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    isReviewStep = true,
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.ReviewQuestion -> {
                        StoryQuestionsExercise(
                            story = t.story,
                            mode = t.mode,
                            focus = state.focus,
                            question = t.question,
                            questionIndex = 0,
                            totalQuestions = 1,
                            listenBeforeQuestion = t.mode == StoryMode.LISTEN,
                            review = true,
                            instructions = pkg.instructions,
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    result = ItemResult(
                                        t.sourceItemId, if (t.mode == StoryMode.READ) Strand.M5 else Strand.M4,
                                        obs, transfer = false, day = PathEngine.currentEpochDay()
                                    ),
                                    isReviewStep = true,
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.Count -> {
                        CountSyllablesExercise(
                            item = t.item,
                            instruction = pkg.instructions["H01"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    ItemResult(t.item.id, Strand.M1, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.BoxItem -> {
                        SoundBoxesExercise(
                            item = t.item,
                            instruction = pkg.instructions["H02"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    ItemResult(t.item.id, Strand.M1, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.ReadCheck -> {
                        ReadAloudCheckExercise(
                            itemId = t.id,
                            title = t.title,
                            instruction = pkg.instructions[t.instructionKey],
                            displayText = t.text,
                            singleWord = t.singleWord,
                            spelling = t.spelling,
                            pictureKey = t.pictureKey,
                            pictureLabel = t.pictureLabel,
                            transfer = t.transfer,
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs ->
                                val updated = recordResult(
                                    ItemResult(t.id, Strand.M1, obs, transfer = t.transfer, day = PathEngine.currentEpochDay())
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.ListenPick -> {
                        ListenChooseExercise(
                            item = t.item,
                            instruction = pkg.instructions["H05"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    result = ItemResult(t.item.id, Strand.M1, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    isReviewStep = false,
                                    eligibleForReviewQueue = true,
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.ChangeChain -> {
                        ChangeOneExercise(
                            chain = t.item,
                            instruction = pkg.instructions["H06"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    ItemResult(t.item.id, Strand.M1, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.GridBuild -> {
                        BuildGridExercise(
                            rhyme = t.rhyme,
                            grid = t.item,
                            instruction = pkg.instructions["H07"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs ->
                                val updated = recordResult(
                                    ItemResult(t.item.id, Strand.M1, obs, transfer = false, day = PathEngine.currentEpochDay())
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.FluencyEcho -> {
                        EchoChoralExercise(
                            fluency = t.fluency,
                            fluencyPass = t.fluencyPass,
                            instructions = pkg.instructions,
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, score ->
                                val isTransfer = t.fluencyPass >= 2
                                val itemId = if (isTransfer) "${t.fluency.id}.fresh" else t.fluency.id
                                val updated = recordResult(
                                    ItemResult(itemId, Strand.M2, obs, transfer = isTransfer, day = PathEngine.currentEpochDay(), fluencyScore = score)
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.FocusStoryListenOnly -> {
                        StoryListeningExercise(
                            story = t.story,
                            instruction = pkg.instructions["H12"],
                            size = size,
                            speak = speakInExercise,
                            onComplete = { advance(state) }
                        )
                    }
                    is SessionTask.KeyWordCards -> {
                        WordCardsExercise(
                            storyId = "${t.story.id}:${t.step}",
                            story = t.story,
                            size = size,
                            speak = speakInExercise,
                            onComplete = {
                                val updated = recordResult(
                                    ItemResult("${t.story.id}.kw", Strand.M3, Observation.YES, transfer = false, day = PathEngine.currentEpochDay())
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.PictureMatch -> {
                        MatchPicturesExercise(
                            storyId = t.story.id,
                            pictures = t.story.pictures,
                            instruction = pkg.instructions["H11"],
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    ItemResult("${t.story.id}.pic", Strand.M3, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.StoryQuestionTask -> {
                        val strand = if (t.effectiveMode == StoryMode.LISTEN) Strand.M4 else Strand.M5
                        StoryQuestionsExercise(
                            story = t.story,
                            mode = t.effectiveMode,
                            focus = state.focus,
                            question = t.question,
                            questionIndex = t.qIndex,
                            totalQuestions = t.totalQ,
                            listenBeforeQuestion = t.playStoryIntro,
                            instructions = pkg.instructions,
                            size = size,
                            speak = speakInExercise,
                            effect = exerciseEffect,
                            onComplete = { obs, mistake ->
                                val updated = recordResult(
                                    result = ItemResult(t.question.id, strand, obs, transfer = false, day = PathEngine.currentEpochDay()),
                                    isReviewStep = false,
                                    eligibleForReviewQueue = true,
                                    mistake = mistake
                                )
                                advance(updated)
                            }
                        )
                    }
                    is SessionTask.Dialogic -> {
                        DialogicCardsExercise(
                            storyId = "${t.story.id}:${t.step}",
                            story = t.story,
                            speak = speakInExercise,
                            onComplete = { advance(state) }
                        )
                    }
                    SessionTask.FinishTask -> {
                        // Resume sessions that were paused on the former manual save screen.
                        LaunchedEffect(session.index) { onComplete(state) }
                    }
                }
            }
        }
    }
    if (showPet) {
        val guide = liveInstruction ?: help.instruction
        val sample = liveSample ?: help.sample
        val say = LocalMaySpeech.current
        SessionHelpSheet(
            hint = help.hint,
            voiceEnabled = if (sample == null) mayEnabled else voiceEnabled,
            onReplay = { if (sample != null) speak(listOf(sample.speech)) else say(guide, null) },
            onHint = { say(help.hint, null) },
            onDismiss = { showPet = false },
            onSkip = {
                showPet = false
                advance(state)
            }
        )
    }

    if (showPauseDialog) {
        SessionSheet("Nghỉ một lát nhé?", onDismiss = { showPauseDialog = false }) {
            Text("Khi quay lại, con sẽ học tiếp từ bước này.", style = MaterialTheme.typography.bodyMedium)
            Text("Màu của Mây", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium)
            SessionBuddyPicker(buddy, onPickBuddy)
            PrimaryButton("Học tiếp") { showPauseDialog = false }
            SecondaryButton("Nghỉ và về lộ trình") {
                showPauseDialog = false
                onUpdateState(state.copy(step = currentTask.step, stepProgress = safeCursor))
                onExitToMap()
            }
        }
    }
}

@Composable
private fun SessionProgressBar(
    step: SessionStep,
    itemInStep: Int,
    countInStep: Int,
    stars: Int,
    onPause: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onPause, modifier = Modifier.size(44.dp).clip(ControlShape)
                .background(Card).border(2.dp, Ink, ControlShape)
                .semantics { contentDescription = "Nghỉ giữa buổi" }
        ) { LineIcon(Mark.CLOSE, Modifier.size(22.dp), Ink) }

        Row(
            Modifier.weight(1f).height(18.dp).clip(CircleShape).background(Soft)
                .border(2.dp, Ink, CircleShape).padding(2.dp)
                .semantics { contentDescription = "Bước ${step.label}, bài $itemInStep trên $countInStep" },
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SessionStep.entries.forEach { segment ->
                val fill = when {
                    segment < step || step == SessionStep.FINISH -> 1f
                    segment == step -> itemInStep.toFloat() / countInStep
                    else -> 0f
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(Card)) {
                    if (fill > 0f) Box(Modifier.fillMaxWidth(fill).fillMaxHeight().background(Org))
                }
            }
        }

        Row(
            Modifier.height(36.dp).background(Card, CircleShape).border(2.dp, Ink, CircleShape)
                .padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CelebrationStar(21.dp)
            Text(
                stars.toString(), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clearAndSetSemantics { contentDescription = "$stars sao của con" }
            )
        }
    }
}

@Composable
internal fun SessionCompletionScreen(
    pkg: PathPackage,
    state: PathState,
    session: GeneratedSession,
    size: TextSize,
    effect: (Effect) -> Unit,
    newStars: Int,
    newSticker: Boolean,
    streakMilestone: Int?,
    buddy: PathBuddy,
    onMap: () -> Unit,
    onAdultResults: () -> Unit
) {
    val praiseKey = remember(state.results.size, session.index) { PathEngine.selectPraiseKey(state, session) }
    val finishLine = pkg.instructions["H15"] ?: "Hôm nay mình học xong rồi."
    val praiseLine = praiseKey?.let(pkg.praise::get) ?: finishLine
    val milestoneMessage = when (streakMilestone) {
        3 -> "Con đã học đều 3 ngày!"
        7 -> "Trọn một tuần luyện đọc rồi!"
        else -> null
    }
    var celebrated by rememberSaveable(session.index) { mutableStateOf(false) }
    var speakOnEntry by remember { mutableStateOf(false) }
    LaunchedEffect(session.index) {
        if (!celebrated) {
            celebrated = true
            effect(Effect.CHEER)
            for (reward in listOfNotNull(
                Effect.STAR.takeIf { newStars > 0 },
                Effect.STICKER.takeIf { newSticker },
                Effect.STREAK.takeIf { streakMilestone != null }
            )) {
                delay(520)
                effect(reward)
            }
            delay(520)
            speakOnEntry = true
        }
    }

    val streak = PathEngine.currentStreak(state.completionsByDay.orEmpty(), PathEngine.currentEpochDay())
    Column(
        Modifier.widthIn(max = 680.dp).fillMaxSize().background(Paper)
            .statusBarsPadding().navigationBarsPadding()
    ) {
        SessionScroll(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            padding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CelebrationStar(36.dp)
                CelebrationStar(48.dp)
                CelebrationStar(36.dp)
            }
            MayCloud(
                modifier = Modifier.background(buddy.backdrop, CircleShape),
                diameter = 96.dp, cheerful = true,
                line = praiseLine, speakOnEntry = speakOnEntry
            )
            Text(
                if (session.isInserted) "Xong buổi ôn!" else "Xong buổi ${session.baseNumber}!",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Con đã học vần", style = MaterialTheme.typography.bodyMedium)
                Text(
                    pkg.unit(session.unitId).rhyme, style = LearnText,
                    modifier = Modifier.background(Yel, ControlShape).border(1.5.dp, Ink, ControlShape)
                        .padding(horizontal = 10.dp)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (newStars > 0) {
                    CompletionStat("+$newStars", "sao mới", Soft, Modifier.weight(1f)) { CelebrationStar(26.dp) }
                }
                CompletionStat("$streak", "ngày học liền", GrnBg, Modifier.weight(1f)) { CompletionFlame(26.dp) }
            }
            if (milestoneMessage != null) MayBubble(milestoneMessage)
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, top = 6.dp, end = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryButton("Về lộ trình", onClick = onMap)
            TextButton(onClick = onAdultResults, modifier = Modifier.heightIn(min = 48.dp)) {
                LineIcon(Mark.LOCK, Modifier.size(18.dp), Ink)
                Spacer(Modifier.width(6.dp))
                Text("Kết quả cho người lớn", color = Ink)
            }
        }
    }
}

@Composable
private fun CompletionStat(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier,
    icon: @Composable () -> Unit
) {
    InfoCard(modifier, color = color, outline = Line) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                icon()
                Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}
