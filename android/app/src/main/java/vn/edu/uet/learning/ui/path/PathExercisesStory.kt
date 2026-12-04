package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

@Composable
private fun StoryIllustration(
    story: PathStory,
    height: Dp,
    picture: StoryPicture? = story.pictures.firstOrNull(),
    modifier: Modifier = Modifier
) {
    val resource = pathPictureResource(picture?.picture)
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.fillMaxWidth().height(height).clip(shape).background(Sky).border(2.dp, Ink, shape),
        contentAlignment = Alignment.Center
    ) {
        if (resource != 0) {
            PathIllustrationImage(resource, picture?.word, Modifier.fillMaxSize())
        } else {
            SessionStoryVignette(story.id, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int, label: String) {
    Row(
        Modifier.semantics { contentDescription = "$label ${current + 1} trên $count" },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(count) { index ->
            Box(
                Modifier.size(9.dp).background(if (index == current) Org else Soft, CircleShape)
                    .border(1.dp, if (index == current) OrgDark else Line, CircleShape)
            )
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
    SideEffect { reportSample(PetPrompt("Nghe từ mẫu", item.word)) }
    ExerciseFrame(
        title = "Từ trong truyện",
        instructionText = null,
        hint = "Con nghe nghĩa của từ nhé.",
        footer = {
            PrimaryButton(if (index < keyWords.lastIndex) "Từ tiếp theo" else "Tiếp") {
                if (index < keyWords.lastIndex) {
                    playEffect(Effect.FLIP)
                    index++
                    nextQuestion(keyWords[index].word)
                } else {
                    onComplete()
                }
            }
        }
    ) {
        InkCard {
            val picture = story.pictures.firstOrNull { it.word.equals(item.word, ignoreCase = true) }
                ?: story.pictures.firstOrNull()
            StoryIllustration(story, 96.dp, picture)
            Text(
                item.word, Modifier.fillMaxWidth(), style = LearnText, fontSize = size.prompt * 1.4f,
                lineHeight = size.promptLine * 1.4f, textAlign = TextAlign.Center
            )
            Text(item.meaning, style = LearnText, fontSize = size.body, lineHeight = size.bodyLine)
        }
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PathActionBtn("Nghe nghĩa", clickEffect = Effect.TAP, modifier = Modifier.weight(1f).fillMaxHeight()) { speak(item.meaning) }
            PathActionBtn("Ví dụ", clickEffect = Effect.FLIP, modifier = Modifier.weight(1f).fillMaxHeight()) {
                showExample = true
                speak(item.example)
            }
            PathActionBtn("Nghe câu hỏi", clickEffect = Effect.FLIP, modifier = Modifier.weight(1f).fillMaxHeight()) {
                showQuestion = true
                speak(item.ask)
            }
        }
        PageDots(keyWords.size, index, "Thẻ từ")
        if (showExample || showQuestion) {
            InfoCard(color = Card, outline = Line) {
                if (showExample) Text(item.example, style = LearnText, fontSize = size.body, lineHeight = size.bodyLine)
                if (showQuestion) Text(item.ask, style = LearnText, fontSize = size.body, lineHeight = size.bodyLine)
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
    var expectedWord by rememberSaveable(storyId) { mutableStateOf<String?>(null) }
    var feedback by rememberSaveable(storyId) { mutableStateOf<String?>(null) }

    val allDone = matchedWords.size == pictures.size
    ExerciseFrame(
        title = "Nối từ với tranh",
        instructionText = instruction,
        hint = "Chạm thẻ từ, rồi chạm tranh.",
        footer = when {
            allDone -> ({
                ExerciseFeedback(correct = true) {
                    val mistake = expectedWord?.let { ExerciseMistake("story", it, wrongWord) }
                    onComplete(if (mistakes == 0) Observation.YES else Observation.HELP, mistake)
                }
            })
            feedback != null -> ({ ExerciseFeedback(false, feedback.orEmpty()) })
            else -> null
        }
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth - 8.dp) / 2
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shuffledPictures.chunked(2).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        row.forEach { pic ->
                            val isMatched = pic.word in matchedWords
                            val resource = pathPictureResource(pic.picture)
                            InkCard(
                                modifier = Modifier.width(cardWidth),
                                color = if (isMatched) GrnBg else Card,
                                enabled = !isMatched,
                                onClick = {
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
                                        feedback = "Con thử tranh khác nhé."
                                        effect(Effect.RETRY)
                                    }
                                }
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(72.dp).clip(ControlShape).background(Sky),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (resource != 0) {
                                        PathIllustrationImage(resource, "Tranh ${pic.word}", Modifier.fillMaxSize())
                                    } else {
                                        Text(pic.word, style = LearnText, fontSize = size.body)
                                    }
                                    if (isMatched) {
                                        LineIcon(Mark.CHECK, Modifier.align(Alignment.TopEnd).size(22.dp), Grn)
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
                    }
                }
            }
        }
        pictures.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    val isMatched = item.word in matchedWords
                    PathActionBtn(
                        text = item.word,
                        selected = selectedWord == item.word || isMatched,
                        correct = isMatched,
                        enabled = !isMatched,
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
        footer = { SecondaryButton("Tiếp", minHeight = 56.dp, onClick = onComplete) }
    ) {
        ListeningPassage(story, size, speak)
    }
}

@Composable
private fun ListeningPassage(story: PathStory, size: TextSize, speak: (String) -> Unit) {
    var activeSentence by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    val overlayOpen = LocalSessionOverlay.current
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

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StoryIllustration(story, 92.dp, modifier = Modifier.weight(1f))
        SessionAudioButton("Nghe cả bài") { playing = true }
    }
    StoryPassageCard {
        story.sentences.forEachIndexed { index, sentence ->
            PassageSentence(sentence, size, if (activeSentence == index) Yel else Card) {
                playing = false
                activeSentence = index
                speak(sentence)
            }
        }
    }
}

@Composable
private fun StoryPassageCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Card, CardShape).border(2.dp, Ink, CardShape)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        content = content
    )
}

@Composable
private fun PassageSentence(
    sentence: String,
    size: TextSize,
    color: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).bookClickable(onClick = onClick)
            .clip(shape).background(color).padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(sentence, style = LearnText, fontSize = size.body, lineHeight = size.bodyLine)
    }
}

@Composable
internal fun StoryQuestionsExercise(
    story: PathStory,
    mode: StoryMode,
    focus: FocusStrand,
    question: StoryQuestion,
    questionIndex: Int,
    totalQuestions: Int,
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
    val sample = if (listeningIntro) PetPrompt("Nghe lại truyện", story.sentences.joinToString(" "))
    else PetPrompt("Nghe câu hỏi", question.prompt)
    SideEffect { reportSample(sample) }

    val title = when {
        review -> "Ôn câu hỏi truyện"
        mode == StoryMode.READ -> "Đọc và trả lời"
        else -> "Nghe và trả lời"
    }

    if (listeningIntro) {
        ExerciseFrame(
            title, instructions["H12"], "Con nghe truyện trước nhé.",
            footer = { PrimaryButton("Đến câu hỏi") { listeningIntro = false } }
        ) {
            Text(story.title, style = LearnText, fontSize = size.prompt, textAlign = TextAlign.Center)
            ListeningPassage(story, size, speak)
        }
        return
    }

    val awaitingEvidence = requiresEvidenceTap && answerDone && !evidenceTapped
    val currentInstruction = when {
        awaitingEvidence -> instructions["H13"]
        mistakes == 1 && !answerDone -> instructions["H14"]
        else -> null
    }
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
                awaitingEvidence && evidenceHintShown -> ExerciseFeedback(false, "Chạm câu tô vàng nhé.")
                !answerDone && mistakes > 0 -> ExerciseFeedback(false, "Thử lại nhé, con.")
                !answerDone && requiresEvidenceTap -> PrimaryButton("Tiếp", enabled = false) {}
            }
        }
    ) {
        if (mode == StoryMode.READ) {
            if (focus == FocusStrand.M1) {
                SecondaryButton("Nghe cả bài") { speak(story.sentences.joinToString(" ")) }
            }
            StoryPassageCard {
                story.sentences.forEachIndexed { index, sentence ->
                    val isEvidenceTarget = index == question.evidence
                    val color = when {
                        isEvidenceTarget && evidenceTapped -> GrnBg
                        isEvidenceTarget && mistakes >= 1 -> Yel
                        else -> Card
                    }
                    PassageSentence(sentence, size, color) {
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
                SessionSpeaker("Nghe câu hỏi") { speak(question.prompt) }
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoryIllustration(story, 96.dp, modifier = Modifier.weight(1f))
                SessionSpeaker("Nghe câu hỏi", large = true, primary = !answerDone) { speak(question.prompt) }
            }
        }

        Spacer(Modifier.weight(1f))
        val columns = when {
            question.options.any { it.length > 20 } -> 1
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
                            textStyle = LearnText.copy(fontSize = size.body, lineHeight = size.bodyLine),
                            minHeightDp = 56,
                            selected = isRightShown,
                            correct = isRightShown,
                            wrong = !answerDone && index == eliminated.lastOrNull(),
                            enabled = !answerDone && index !in eliminated,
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
        if (mode == StoryMode.LISTEN && mistakes > 0 && !answerDone) {
            val sentence = story.sentences[question.evidence]
            Row(
                Modifier.fillMaxWidth().background(Card, ControlShape)
                    .border(1.5.dp, Line, ControlShape).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(sentence, Modifier.weight(1f), style = LearnText, fontSize = size.body, lineHeight = size.bodyLine)
                SessionSpeaker("Nghe lại câu gợi ý") { speak(sentence) }
            }
        }
        if (awaitingEvidence) MayBubble(instructions["H13"] ?: "Chạm câu có đáp án.")
        if (hasResult) {
            MayBubble(question.explain)
        }
        if (totalQuestions > 1) PageDots(totalQuestions, questionIndex, "Câu hỏi")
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
    SideEffect { reportSample(PetPrompt("Nghe câu gợi ý", prompt)) }

    ExerciseFrame(
        "Trò chuyện cùng con", null, "Con kể điều con nhớ.",
        footer = {
            val label = when {
                !asked -> "Hỏi con"
                index < prompts.lastIndex -> "Câu tiếp theo"
                else -> "Xong"
            }
            PrimaryButton(label) {
                if (!asked) {
                    asked = true
                    speak(prompt)
                } else if (index < prompts.lastIndex) {
                    index++
                    nextQuestion(prompts[index])
                } else {
                    onComplete()
                }
            }
        }
    ) {
        StoryIllustration(story, 152.dp)
        AdultTray(title = "Người lớn hỏi con") {
            Text(prompt, style = MaterialTheme.typography.bodyLarge, fontSize = 20.sp, lineHeight = 28.sp)
        }
        if (asked) MayBubble("Con kể theo ý mình.")
        PageDots(prompts.size, index, "Câu hỏi")
        TextButton(onClick = onComplete, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Bỏ qua", color = Ink)
        }
    }
}
