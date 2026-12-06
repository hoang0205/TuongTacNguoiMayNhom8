package vn.edu.uet.learning.ui.path

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

@Composable
private fun StoryIllustration(story: PathStory, height: Dp, pictureKey: String? = sessionStoryPicture(story.id)) {
    Box(
        Modifier.fillMaxWidth().sessionSurface(Sky, CardShape, shadowX = 4.dp, shadowY = 4.dp)
            .height(height).clip(CardShape).padding(2.5.dp),
        contentAlignment = Alignment.Center
    ) {
        SessionPictureArt(pictureKey, story.title, Modifier.fillMaxSize()) {
            SessionStoryVignette(story.id, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int, label: String, onSelect: ((Int) -> Unit)? = null) {
    Row(
        Modifier.semantics { contentDescription = "$label ${current + 1} trên $count" },
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(count) { index ->
            Box(
                Modifier.size(if (count > 5) 40.dp else 56.dp, 48.dp).then(
                    if (onSelect != null) Modifier.selectable(selected = index == current, onClick = { onSelect(index) })
                    else Modifier
                ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(13.dp).background(if (index == current) Yel else Card, CircleShape)
                        .border(2.dp, Ink, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun WordCardsExercise(
    storyId: String,
    story: PathStory,
    size: TextSize,
    speak: (String) -> Unit,
    onComplete: () -> Unit
) {
    val keyWords = story.keyWords
    val playEffect = LocalPlayEffect.current
    var index by rememberSaveable(storyId) { mutableIntStateOf(0) }
    var showExample by rememberSaveable(storyId, index) { mutableStateOf(false) }
    var showQuestion by rememberSaveable(storyId, index) { mutableStateOf(false) }
    val item = keyWords.getOrNull(index)
    if (item == null) {
        LaunchedEffect(Unit) { onComplete() }
        return
    }

    val reportSample = LocalPetSample.current
    val nextQuestion = LocalPetNextQuestion.current
    SideEffect { reportSample(item.word) }
    fun openWord(page: Int) {
        if (page != index) {
            playEffect(Effect.FLIP)
            index = page
            nextQuestion(keyWords[page].word)
        }
    }
    ExerciseFrame(
        title = "Từ trong truyện",
        instructionText = null,
        hint = "Chạm loa để nghe nghĩa.",
        footer = {
            SessionPrimaryButton(if (index < keyWords.lastIndex) "Từ tiếp theo" else "Tiếp") {
                if (index < keyWords.lastIndex) openWord(index + 1) else onComplete()
            }
        },
        bottom = { PageDots(keyWords.size, index, "Thẻ từ", ::openWord) }
    ) {
        InkCard {
            val pictureKey = if (story.id == "chiec-o" && index == 0) "cong_truong" else sessionStoryPicture(story.id)
            StoryIllustration(story, 90.dp, pictureKey)
            Text(
                item.word, Modifier.fillMaxWidth(), style = LearnText, fontSize = size.prompt * (39f / 23f),
                lineHeight = size.promptLine * 1.4f, textAlign = TextAlign.Center
            )
            Text(
                item.meaning, Modifier.fillMaxWidth(), style = LearnText,
                fontSize = size.body * 1.1f, lineHeight = size.bodyLine, textAlign = TextAlign.Center
            )
            if (showExample) {
                Text(item.example, Modifier.fillMaxWidth(), style = LearnText,
                    fontSize = size.body, lineHeight = size.bodyLine, textAlign = TextAlign.Center)
            }
            if (showQuestion) {
                Text(item.ask, Modifier.fillMaxWidth(), style = LearnText,
                    fontSize = size.body, lineHeight = size.bodyLine, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionAudioButton("Nghe nghĩa", Modifier.weight(1f).fillMaxHeight()) { speak("${item.word}. ${item.meaning}") }
            SessionAudioButton("Ví dụ", Modifier.weight(1f).fillMaxHeight()) {
                showExample = true
                speak(item.example)
            }
        }
        if (showExample) {
            SessionAudioButton("Nghe câu hỏi") {
                showQuestion = true
                speak(item.ask)
            }
        }
    }
}

@Composable
internal fun MatchPicturesExercise(
    storyId: String,
    pictures: List<StoryPicture>,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    val shuffledPictures = remember(pictures) { pictures.drop(1) + pictures.take(1) }
    var selectedWord by rememberSaveable(storyId) { mutableStateOf<String?>(null) }
    var matchedWords by rememberSaveable(storyId) { mutableStateOf(arrayListOf<String>()) }
    var mistakes by rememberSaveable(storyId) { mutableIntStateOf(0) }
    var wrongWord by rememberSaveable(storyId) { mutableStateOf<String?>(null) }
    var wrongPicture by remember(storyId) { mutableStateOf<String?>(null) }
    val motion = rememberMotionEnabled()
    var expectedWord by rememberSaveable(storyId) { mutableStateOf<String?>(null) }
    var feedback by rememberSaveable(storyId) { mutableStateOf<String?>(null) }

    val allDone = matchedWords.size == pictures.size
    ExerciseFrame(
        title = "Nối từ với tranh",
        instructionText = instruction,
        hint = "Chạm thẻ từ, rồi chạm tranh.",
        footer = {
            if (allDone) {
                ExerciseFeedback(correct = true) {
                    val mistake = expectedWord?.let { ExerciseMistake("story", it, wrongWord) }
                    onComplete(if (mistakes == 0) Observation.YES else Observation.HELP, mistake)
                }
            } else {
                SessionPrimaryButton("Tiếp", enabled = false) {}
            }
        },
        bottom = {
            feedback?.let { MayBubble(it, showMay = false) }
            pictures.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        val isMatched = item.word in matchedWords
                        PathActionBtn(
                            text = item.word,
                            selected = selectedWord == item.word,
                            correct = isMatched,
                            enabled = !isMatched,
                            dimmed = isMatched,
                            readingText = true,
                            modifier = Modifier.weight(1f)
                        ) {
                            selectedWord = item.word
                            feedback = null
                            speak(item.word)
                        }
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth - 8.dp) / 2
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shuffledPictures.chunked(2).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { pic ->
                            val isMatched = pic.word in matchedWords
                            val shake = remember { Animatable(0f) }
                            LaunchedEffect(mistakes, wrongPicture, isMatched, motion) {
                                shake.snapTo(0f)
                                if (motion && !isMatched && wrongPicture == pic.word) {
                                    shake.animateTo(0f, keyframes {
                                        durationMillis = 280
                                        -5f at 55
                                        5f at 115
                                        -3f at 180
                                        2f at 230
                                    })
                                }
                            }
                            Box(
                                Modifier.width(cardWidth)
                                    .graphicsLayer { translationX = shake.value.dp.toPx() }
                                    .semantics { if (isMatched) stateDescription = "Đã nối đúng" }
                                    .bookClickable(enabled = !isMatched) {
                                        val currentWord = selectedWord
                                        if (currentWord == null) {
                                            feedback = "Chọn một từ trước nhé."
                                        } else if (currentWord == pic.word) {
                                            matchedWords = ArrayList(matchedWords).apply { add(pic.word) }
                                            selectedWord = null
                                            feedback = null
                                            effect(Effect.MATCH)
                                        } else {
                                            if (wrongWord == null) {
                                                wrongWord = currentWord
                                                expectedWord = pic.word
                                            }
                                            mistakes++
                                            wrongPicture = pic.word
                                            feedback = "Con thử tranh khác nhé."
                                            effect(Effect.RETRY)
                                        }
                                    }.sessionSurface(if (isMatched) GrnBg else Sky)
                                    .heightIn(min = 90.dp).padding(2.5.dp)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(86.dp).clip(ControlShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        Modifier.matchParentSize().alpha(if (isMatched) .45f else 1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SessionPictureArt(pic.picture, "Tranh ${pic.word}", Modifier.fillMaxSize()) {
                                            Text(pic.word, style = LearnText, fontSize = size.body, textAlign = TextAlign.Center)
                                        }
                                    }
                                    if (isMatched) {
                                        Box(
                                            Modifier.align(Alignment.TopEnd).padding(3.dp)
                                                .size(23.dp).background(GrnBg, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LineIcon(Mark.CHECK, Modifier.size(18.dp), Grn)
                                        }
                                        Text(
                                            pic.word,
                                            Modifier.align(Alignment.BottomCenter).background(Card, ControlShape)
                                                .padding(horizontal = 6.dp),
                                            style = LearnText, fontSize = size.body, lineHeight = size.bodyLine,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        if (row.size == 1) {
                            Box(Modifier.width(cardWidth).sessionSurface(Sky, shadowX = 0.dp, shadowY = 0.dp).height(90.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StoryListeningExercise(
    story: PathStory,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    onComplete: () -> Unit
) {
    ExerciseFrame(
        story.title, instruction, "Con nghe truyện nhé.",
        footer = { SessionPrimaryButton("Tiếp", onClick = onComplete) }
    ) {
        ListeningPassage(story, size, speak)
    }
}

@Composable
private fun ListeningPassage(story: PathStory, size: TextSize, speak: (String) -> Unit) {
    var activeSentence by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    val overlayOpen = LocalSessionPlaybackBlocked.current
    LaunchedEffect(playing, overlayOpen) {
        if (overlayOpen) {
            activeSentence = -1
            playing = false
        } else if (playing) {
            for (index in story.sentences.indices) {
                activeSentence = index
                speak(story.sentences[index])
                delay(2400)
            }
            activeSentence = -1
            playing = false
        }
    }

    StoryIllustration(story, 168.dp)
    StoryPassageCard {
        story.sentences.forEachIndexed { index, sentence ->
            PassageSentence(sentence, size, if (activeSentence == index) Yel else Card) {
                playing = false
                activeSentence = index
                speak(sentence)
            }
        }
    }
    SessionAudioButton("Nghe cả bài") { playing = true }
}

@Composable
private fun StoryPassageCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Card, ControlShape).border(2.5.dp, Ink, ControlShape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        content = content
    )
}

@Composable
private fun PassageSentence(
    sentence: String,
    size: TextSize,
    color: Color,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = if (compact) 36.dp else 48.dp).bookClickable(onClick = onClick)
            .clip(shape).background(color).padding(horizontal = 5.dp, vertical = 3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(sentence, style = LearnText, fontSize = size.body * 1.05f, lineHeight = size.bodyLine * .86f)
    }
}

@Composable
internal fun StoryQuestionsExercise(
    story: PathStory,
    mode: StoryMode,
    focus: FocusStrand,
    question: StoryQuestion,
    listenBeforeQuestion: Boolean,
    instructions: Map<String, String>,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    review: Boolean = false,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    var listeningIntro by rememberSaveable(question.id) { mutableStateOf(mode == StoryMode.LISTEN && listenBeforeQuestion) }
    var mistakes by rememberSaveable(question.id) { mutableIntStateOf(0) }
    var eliminated by rememberSaveable(question.id) { mutableStateOf(listOf<Int>()) }
    var answerDone by rememberSaveable(question.id) { mutableStateOf(false) }
    var finalObs by rememberSaveable(question.id) { mutableStateOf<Observation?>(null) }

    val requiresEvidenceTap = mode == StoryMode.READ
    var evidenceTapped by rememberSaveable(question.id) { mutableStateOf(false) }
    var evidenceHintShown by rememberSaveable(question.id) { mutableStateOf(false) }

    val reportSample = LocalPetSample.current
    val sample = if (listeningIntro) story.sentences.joinToString(" ")
    else question.prompt
    SideEffect { reportSample(sample) }

    val title = when {
        review -> "Ôn câu hỏi truyện"
        mode == StoryMode.READ -> "Tìm câu trong truyện"
        else -> "Câu hỏi truyện"
    }

    if (listeningIntro) {
        ExerciseFrame(
            title, instructions["H12"], "Con nghe truyện trước nhé.",
            footer = { SessionPrimaryButton("Đến câu hỏi") { listeningIntro = false } }
        ) {
            StoryIllustration(story, 168.dp)
            Text(story.title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            SessionSpeaker("Nghe truyện", large = true, primary = false) { speak(story.sentences.joinToString(" ")) }
        }
        return
    }

    val awaitingEvidence = requiresEvidenceTap && answerDone && !evidenceTapped
    val currentInstruction = when {
        awaitingEvidence -> instructions["H13"]
        mistakes == 1 && !answerDone -> instructions["H14"]
        else -> null
    }
    val spokenQuestion = (listOf(question.prompt) + question.options).joinToString(". ")
    val hasResult = answerDone && (!requiresEvidenceTap || evidenceTapped)
    val mistake = eliminated.firstOrNull()?.let {
        ExerciseMistake("story", question.options[question.answer], question.options[it])
    }

    ExerciseFrame(
        title, currentInstruction, if (awaitingEvidence) "Chạm câu có đáp án." else "Con chọn câu trả lời.",
        footer = {
            when {
                hasResult && finalObs == Observation.NO ->
                    ExerciseFeedback(false, "Mây nhắc con nhé.") { onComplete(finalObs ?: Observation.YES, mistake) }
                hasResult -> ExerciseFeedback(correct = true) { onComplete(finalObs ?: Observation.YES, mistake) }
                !answerDone && mistakes > 0 -> ExerciseFeedback(false, "Thử lại nhé, con.")
                requiresEvidenceTap -> SessionPrimaryButton("Tiếp", enabled = false) {}
            }
        },
        bottom = {
            val columns = when {
                question.options.any { it.length >= 8 } -> 1
                question.options.size == 4 -> 2
                else -> 3
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                question.options.withIndex().toList().chunked(columns).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { (index, option) ->
                            val isRightShown = answerDone && index == question.answer
                            PathActionBtn(
                                text = option,
                                textStyle = LearnText.copy(fontSize = size.prompt, lineHeight = size.promptLine),
                                minHeightDp = 56,
                                selected = isRightShown,
                                correct = isRightShown,
                                wrong = index in eliminated,
                                enabled = !answerDone && index !in eliminated,
                                dimmed = index in eliminated,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) {
                                if (index == question.answer) {
                                    effect(Effect.CORRECT)
                                    answerDone = true
                                    finalObs = if (mistakes == 0) Observation.YES else Observation.HELP
                                } else {
                                    mistakes++
                                    effect(Effect.RETRY)
                                    eliminated = eliminated + index
                                    if (mistakes == 1) {
                                        speak(story.sentences[question.evidence])
                                    } else {
                                        answerDone = true
                                        finalObs = Observation.NO
                                        speak(question.explain)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (awaitingEvidence) {
                MayBubble(if (evidenceHintShown) "Con tìm câu khác nhé." else "Chạm câu cho biết đáp án.", showMay = false)
            }
            if (hasResult && finalObs == Observation.NO) MayBubble(question.explain, showMay = false)
        }
    ) {
        if (mode == StoryMode.READ) {
            if (focus == FocusStrand.M1) {
                SessionAudioButton("Nghe cả bài") { speak(story.sentences.joinToString(" ")) }
            }
            StoryPassageCard {
                story.sentences.forEachIndexed { index, sentence ->
                    val isEvidenceTarget = index == question.evidence
                    val color = when {
                        isEvidenceTarget && evidenceTapped -> GrnBg
                        isEvidenceTarget && mistakes >= 1 -> Yel
                        else -> Card
                    }
                    PassageSentence(sentence, size, color, compact = true) {
                        if (awaitingEvidence) {
                            if (isEvidenceTarget) {
                                effect(Effect.CORRECT)
                                evidenceTapped = true
                            } else {
                                effect(Effect.RETRY)
                                evidenceHintShown = true
                            }
                        } else {
                            speak(sentence)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    question.prompt, Modifier.weight(1f), style = LearnText,
                    fontSize = size.prompt, lineHeight = size.promptLine
                )
                SessionSpeaker("Nghe câu hỏi") { speak(spokenQuestion) }
            }
        } else {
            StoryIllustration(story, 90.dp)
            SessionAudioButton("Nghe câu hỏi") { speak(spokenQuestion) }
            if (mistakes > 0 && !answerDone) {
                val sentence = story.sentences[question.evidence]
                StimulusCard(sentence, size)
            }
        }
    }
}

@Composable
internal fun DialogicCardsExercise(
    storyId: String,
    story: PathStory,
    speak: (String) -> Unit,
    onComplete: () -> Unit
) {
    val prompts = story.dialogic
    var index by rememberSaveable(storyId) { mutableIntStateOf(0) }
    var asked by rememberSaveable(storyId, index) { mutableStateOf(false) }
    val prompt = prompts.getOrNull(index)
    if (prompt == null) {
        LaunchedEffect(Unit) { onComplete() }
        return
    }
    val reportSample = LocalPetSample.current
    val nextQuestion = LocalPetNextQuestion.current
    SideEffect { reportSample(prompt) }

    fun goToPrompt(page: Int) {
        if (page == index) return
        index = page
        asked = false
        nextQuestion(prompts[page])
    }
    fun advancePrompt() {
        if (index < prompts.lastIndex) goToPrompt(index + 1) else onComplete()
    }

    ExerciseFrame(
        "Trò chuyện cùng con", null, "Con kể điều con nhớ.",
        footer = {
            val label = when {
                !asked -> "Hỏi con"
                index < prompts.lastIndex -> "Câu tiếp theo"
                else -> "Tiếp"
            }
            SessionPrimaryButton(label) {
                if (!asked) {
                    asked = true
                    speak(prompt)
                } else {
                    advancePrompt()
                }
            }
        },
        bottom = {
            PageDots(prompts.size, index, "Câu hỏi", ::goToPrompt)
            if (asked) {
                MayBubble("Con kể theo ý mình.", showMay = false)
            } else {
                SecondaryButton("Bỏ qua", minHeight = 56.dp, onClick = ::advancePrompt)
            }
        }
    ) {
        StoryIllustration(story, 168.dp)
        AdultTray(title = "Người lớn hỏi con") {
            Text(prompt, style = MaterialTheme.typography.titleMedium, fontSize = 20.sp, lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold)
        }
    }
}
