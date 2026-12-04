package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun ExerciseFrame(
    title: String,
    instructionText: String?,
    hint: String,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reportInstruction = LocalPetInstruction.current
    val openHelp = LocalOpenSessionHelp.current
    SideEffect { reportInstruction(instructionText) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            if (openHelp != null) {
                MayCloud(
                    modifier = Modifier.background(LocalSessionBuddy.current.backdrop, CircleShape),
                    diameter = 56.dp,
                    line = "Cố lên, Mây ở đây với con!",
                    onHelp = openHelp
                )
            }
        }
        SessionScroll(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = content
        )
        if (footer != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) { footer() }
        }
    }
}

@Composable
internal fun SessionScroll(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val scroll = rememberScrollState()
    Box(modifier.drawWithContent {
        drawContent()
        val fade = 14.dp.toPx().coerceAtMost(size.height / 2f)
        if (fade > 0f && scroll.canScrollBackward) {
            drawRect(
                Brush.verticalGradient(listOf(Paper, Paper.copy(alpha = 0f)), endY = fade),
                size = Size(size.width, fade)
            )
        }
        if (fade > 0f && scroll.canScrollForward) {
            val bottom = size.height - fade
            drawRect(
                Brush.verticalGradient(listOf(Paper.copy(alpha = 0f), Paper), startY = bottom, endY = size.height),
                topLeft = Offset(0f, bottom),
                size = Size(size.width, fade)
            )
        }
    }, propagateMinConstraints = true) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).padding(padding),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
internal fun PathActionBtn(
    text: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    minHeightDp: Int = 56,
    readingText: Boolean = false,
    modifier: Modifier = Modifier,
    correct: Boolean = false,
    wrong: Boolean = false,
    supportingText: String? = null,
    textStyle: TextStyle? = null,
    clickEffect: Effect = Effect.SELECT,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val color = when {
        wrong -> PinkBg
        correct -> GrnBg
        selected -> Soft
        !enabled -> Paper
        else -> Card
    }
    val outline = when {
        wrong -> Danger
        correct -> Grn
        selected -> Org
        !enabled -> Line
        else -> Ink
    }
    Box(
        modifier.fillMaxWidth().heightIn(min = minHeightDp.dp).bookClickable(enabled = enabled, effect = clickEffect, onClick = onClick)
            .clip(shape).background(color).border(2.dp, outline, shape)
            .semantics { this.selected = selected }.padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = textStyle ?: if (readingText) LearnText.copy(fontSize = 26.sp, lineHeight = 32.sp)
                else MaterialTheme.typography.labelLarge,
                color = if (enabled || selected || wrong) Ink else Muted,
                textAlign = TextAlign.Center
            )
            if (supportingText != null) {
                Text(supportingText, style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun SessionSpeaker(
    label: String,
    large: Boolean = false,
    primary: Boolean = large,
    onClick: () -> Unit
) {
    val shape = CircleShape
    Box(
        Modifier.size(if (large) 104.dp else 48.dp).bookClickable(onClick = onClick).clip(shape)
            .background(if (primary) Org else Card).border(2.5.dp, Ink, shape)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        LineIcon(Mark.AUDIO, Modifier.size(if (large) 44.dp else 23.dp), if (primary) Color.White else Ink)
    }
}

@Composable
internal fun SessionAudioButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.heightIn(min = 48.dp).clip(ControlShape).background(Card)
            .border(2.dp, Ink, ControlShape).bookClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LineIcon(Mark.AUDIO, Modifier.size(22.dp), Ink)
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun AdultTray(title: String = "Người lớn chấm", content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Card, CardShape).drawBehind {
            val stroke = 1.5.dp.toPx()
            drawRoundRect(
                color = Muted,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(22.dp.toPx()),
                style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
            )
        }.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = {
            Text(title, color = Muted, style = MaterialTheme.typography.labelMedium)
            content()
        }
    )
}

@Composable
internal fun ExerciseFeedback(
    correct: Boolean,
    message: String = "Thử lại nhé",
    onContinue: (() -> Unit)? = null
) {
    val say = LocalMaySpeech.current
    val line = if (correct) "Đúng rồi!" else message
    Row(
        Modifier.fillMaxWidth()
            .background(if (correct) GrnBg else PinkBg, ControlShape)
            .border(1.5.dp, if (correct) Grn else Danger, ControlShape)
            .padding(horizontal = 12.dp, vertical = if (onContinue == null) 10.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            line,
            Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Nghe Mây nói") { say(line, null) }
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = if (correct) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            color = if (correct) Grn else Ink
        )
        if (onContinue != null && correct) {
            Box(Modifier.width(104.dp).padding(bottom = 4.dp)) {
                Box(Modifier.matchParentSize().offset(y = 4.dp).background(Color(0xFF24502F), ControlShape))
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .bookClickable(onClick = onContinue)
                        .clip(ControlShape).background(Grn).border(2.5.dp, Ink, ControlShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Tiếp", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        } else if (onContinue != null) {
            PrimaryButton("Tiếp", Modifier.width(104.dp), onClick = onContinue)
        }
    }
}

@Composable
internal fun StimulusCard(
    text: String,
    size: TextSize,
    singleWord: Boolean = false,
    modifier: Modifier = Modifier,
    color: Color = if (singleWord) Soft else Card
) {
    InkCard(modifier = modifier, color = color) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth().padding(vertical = if (singleWord) 6.dp else 0.dp),
            fontSize = if (singleWord) size.prompt * 1.42f else size.prompt,
            lineHeight = if (singleWord) size.promptLine * 1.4f else size.promptLine,
            style = LearnText,
            color = Ink,
            textAlign = TextAlign.Center
        )
    }
}

// =========================================================================
// 5.1 CountSyllables (M1-1 Đếm tiếng)
// =========================================================================

@Composable
internal fun CountSyllablesExercise(
    item: SyllableCountItem,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    val maxCircles = 7
    var litCount by rememberSaveable(item.id) { mutableIntStateOf(0) }
    var attempts by rememberSaveable(item.id) { mutableIntStateOf(0) }
    var wrongCount by rememberSaveable(item.id) { mutableStateOf<Int?>(null) }
    var done by rememberSaveable(item.id) { mutableStateOf(false) }
    var hintMessage by rememberSaveable(item.id) { mutableStateOf<String?>(null) }

    ExerciseFrame(
        "Đếm tiếng", instruction, "Mỗi tiếng, chạm một chấm.",
        footer = {
            if (done) {
                ExerciseFeedback(correct = true) {
                    onComplete(if (attempts == 0) Observation.YES else Observation.HELP,
                        wrongCount?.let { ExerciseMistake("sentence", "${item.syllables} tiếng", "$it tiếng") })
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    hintMessage?.let { ExerciseFeedback(correct = false, message = it) }
                    PrimaryButton("Xong", enabled = litCount > 0) {
                        if (litCount == item.syllables) {
                            effect(Effect.CORRECT)
                            done = true
                            hintMessage = null
                        } else {
                            if (wrongCount == null) wrongCount = litCount
                            attempts++
                            effect(Effect.RETRY)
                            speak(item.sentence)
                            hintMessage = "Nghe và đếm lại nhé."
                        }
                    }
                }
            }
        }
    ) {
        StimulusCard(item.sentence, size, color = Color(0xFFFFF6D6))
        SessionAudioButton("Nghe câu mẫu") { speak(item.sentence) }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 10.dp
            val columns = if (maxWidth >= 254.dp) 4 else 3
            val diameter = ((maxWidth - gap * (columns - 1)) / columns).coerceAtMost(64.dp)
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                (0 until maxCircles).chunked(columns).forEach { range ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
                    ) {
                        for (idx in range) {
                            val isLit = idx < litCount
                            Box(
                                modifier = Modifier
                                    .size(diameter)
                                    .bookClickable(enabled = !done, effect = Effect.SELECT) {
                                        litCount = if (litCount == idx + 1) idx else idx + 1
                                        hintMessage = null
                                    }
                                    .clip(CircleShape)
                                    .background(if (isLit) Yel else Card)
                                    .border(2.dp, Ink, CircleShape)
                                    .semantics {
                                        contentDescription = "Chấm ${idx + 1}"
                                        selected = isLit
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5.2 SoundBoxes (M1-2 Hộp tiếng: Âm đầu │ Vần │ Thanh)
// =========================================================================

@Composable
internal fun SoundBoxesExercise(
    item: SoundBoxItem,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    var chosenOnset by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var chosenRhyme by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var chosenTone by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var selectedSlot by rememberSaveable(item.id) { mutableStateOf<Int?>(null) }
    var rejectedCard by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var wrongSlot by rememberSaveable(item.id) { mutableIntStateOf(-1) }
    var wrongCard by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var blended by rememberSaveable(item.id) { mutableStateOf(false) }
    var hint by rememberSaveable(item.id) { mutableStateOf<String?>(null) }

    val onsetPool = remember(item.id) {
        (listOf(item.onset) + listOf("b", "c", "h", "nh", "g", "m").filter { it != item.onset }.take(2)).sorted()
    }
    val rhymePool = remember(item.id) {
        (listOf(item.rhyme) + listOf("an", "at", "om", "op").filter { it != item.rhyme }.take(2)).sorted()
    }
    val tonePool = remember(item.id) {
        (listOf(item.tone) + listOf("ngang", "huyền", "sắc", "hỏi", "ngã", "nặng").filter { it != item.tone }.take(2)).sorted()
    }

    val chosenParts = listOf(chosenOnset, chosenRhyme, chosenTone)
    val pendingSlot = chosenParts.indexOfFirst { it == null }
    val allCorrect = pendingSlot == -1
    val activeSlot = selectedSlot ?: pendingSlot.takeIf { it >= 0 } ?: 2
    val pools = listOf(onsetPool, rhymePool, tonePool)

    fun tryPlaceInSlot(slotIndex: Int, cardValue: String) {
        val expected = when (slotIndex) {
            0 -> item.onset
            1 -> item.rhyme
            else -> item.tone
        }
        if (cardValue == expected) {
            when (slotIndex) {
                0 -> chosenOnset = cardValue
                1 -> chosenRhyme = cardValue
                else -> chosenTone = cardValue
            }
            selectedSlot = slotIndex.takeIf { chosenParts.count { it == null } == 1 }
            rejectedCard = null
            hint = null
            effect(Effect.CORRECT)
        } else {
            if (wrongCard == null) {
                wrongSlot = slotIndex
                wrongCard = cardValue
            }
            effect(Effect.RETRY)
            speak(item.word)
            rejectedCard = cardValue
            hint = "Con thử thẻ khác nhé."
        }
    }

    ExerciseFrame(
        "Ghép tiếng", instruction, "Chọn thẻ chữ cho từng ô.",
        footer = if (allCorrect) {
            {
                ExerciseFeedback(correct = true) {
                    val mistake = wrongCard?.let { card ->
                        when (wrongSlot) {
                            0 -> ExerciseMistake("onset", item.onset, card)
                            1 -> ExerciseMistake("rhyme", item.rhyme, card)
                            else -> ExerciseMistake("tone", item.tone, card)
                        }
                    }
                    onComplete(if (mistake == null) Observation.YES else Observation.HELP, mistake)
                }
            }
        } else if (hint != null) {
            { ExerciseFeedback(correct = false, message = hint.orEmpty()) }
        } else null
    ) {
        StimulusCard(item.word, size, singleWord = true)
        if (item.word == "hát") SingingIllustration()
        SessionSpeaker(if (allCorrect) "Đọc liền" else "Nghe tiếng mẫu") {
            if (allCorrect) {
                blended = true
                effect(Effect.CORRECT)
            }
            speak(item.word)
        }
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chosenParts.forEachIndexed { index, filled ->
                SyllableSlot(
                    index, filled ?: "…", Modifier.weight(1f).fillMaxHeight(),
                    active = activeSlot == index && !allCorrect,
                    filled = filled != null,
                    onClick = {
                        if (!blended) {
                            when (index) {
                                0 -> chosenOnset = null
                                1 -> chosenRhyme = null
                                else -> chosenTone = null
                            }
                            selectedSlot = index
                            hint = null
                            rejectedCard = null
                        }
                    }
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pools[activeSlot].forEach { card ->
                PathActionBtn(
                    text = card,
                    readingText = activeSlot != 2,
                    modifier = Modifier.weight(1f),
                    selected = allCorrect && chosenParts[activeSlot] == card,
                    enabled = !allCorrect,
                    wrong = rejectedCard == card
                ) { tryPlaceInSlot(activeSlot, card) }
            }
        }
    }
}

private val SlotNames = listOf("Âm đầu", "Vần", "Thanh")

@Composable
private fun SyllableSlot(
    index: Int,
    value: String,
    modifier: Modifier,
    active: Boolean,
    filled: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(18.dp)
    val action = if (onClick == null) Modifier else Modifier.bookClickable(onClick = onClick)
    Column(
        modifier.heightIn(min = 72.dp).then(action).clip(shape).background(if (filled) GrnBg else Card)
            .border(2.dp, if (active) Org else Ink, shape).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(SlotNames[index], style = MaterialTheme.typography.labelSmall, color = Muted)
        Text(value, style = LearnText.copy(fontSize = 24.sp, lineHeight = 30.sp))
    }
}

// =========================================================================
// 5.3 ReadAloudCheck (M1-3, tiếng mới, câu M1, câu M2)
// =========================================================================

@Composable
internal fun ReadAloudCheckExercise(
    itemId: String,
    title: String,
    instruction: String?,
    displayText: String,
    singleWord: Boolean,
    spelling: String? = null,
    pictureKey: String? = null,
    pictureLabel: String = displayText,
    transfer: Boolean,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation) -> Unit
) {
    var graded by rememberSaveable(itemId) { mutableStateOf<Observation?>(null) }
    val reportSample = LocalPetSample.current
    val sample = if (!transfer || graded != null)
        PetPrompt(if (singleWord) "Nghe tiếng mẫu" else "Nghe câu mẫu", displayText) else null
    SideEffect { reportSample(sample) }

    ExerciseFrame(
        title, instruction, "Con đọc to nhé.",
        footer = {
            PrimaryButton("Tiếp", enabled = graded != null) { graded?.let(onComplete) }
        }
    ) {
        val picture = pathPictureResource(pictureKey)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StimulusCard(displayText, size, singleWord, modifier = Modifier.weight(1f))
            if (graded != null && picture != 0) {
                PathIllustrationImage(
                    picture, pictureLabel, Modifier.size(76.dp).clip(ControlShape).background(Sky)
                )
            }
        }
        if (!transfer || graded != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Nghe mẫu", Modifier.weight(1f)) { speak(displayText) }
                if (!spelling.isNullOrBlank()) {
                    SecondaryButton("Đánh vần", Modifier.weight(1f)) { speak(spelling) }
                }
            }
        }
        AdultTray {
            listOf(
                Observation.YES to "Tự làm được",
                Observation.HELP to "Cần hỗ trợ",
                Observation.NO to "Chưa làm được"
            ).forEach { (obs, label) ->
                PathActionBtn(label, selected = graded == obs, minHeightDp = 44) {
                    graded = obs
                    if (obs == Observation.YES) effect(Effect.CORRECT) else effect(Effect.RETRY)
                }
            }
        }
    }
}

// =========================================================================
// 5.4 ListenChoose (M1-7 Nghe chọn tiếng)
// =========================================================================

@Composable
internal fun ListenChooseExercise(
    item: ListenSetItem,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    review: Boolean = false,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    val targetWord = item.options[item.answer]
    var eliminated by rememberSaveable(item.id) { mutableStateOf(listOf<Int>()) }
    var mistakes by rememberSaveable(item.id) { mutableIntStateOf(0) }
    var resolved by rememberSaveable(item.id) { mutableStateOf<Observation?>(null) }

    val result = resolved
    val mistake = eliminated.firstOrNull()?.let { ExerciseMistake(item.kind, targetWord, item.options[it]) }
    ExerciseFrame(
        title = if (review) "Ôn tiếng đã nghe" else "Nghe và chọn tiếng",
        instructionText = instruction,
        hint = "Chạm loa để nghe tiếng.",
        footer = {
            when {
                result == Observation.NO -> ExerciseFeedback(false, "Tiếng đúng là “$targetWord”.") { onComplete(result, mistake) }
                result != null -> ExerciseFeedback(correct = true) { onComplete(result, mistake) }
                mistakes > 0 -> ExerciseFeedback(false, "Nghe lại nhé, con.")
                else -> Text(
                    "Chạm tiếng con vừa nghe.", Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center
                )
            }
        }
    ) {
        MayBubble("Con nghe nhé!")
        SessionSpeaker("Nghe tiếng", large = true, primary = result == null) { speak(targetWord) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item.options.forEachIndexed { idx, option ->
                val isEliminated = idx in eliminated
                val isChosenCorrect = resolved != null && idx == item.answer
                PathActionBtn(
                    text = option,
                    readingText = true,
                    selected = isChosenCorrect,
                    correct = isChosenCorrect,
                    wrong = idx == eliminated.lastOrNull() && result == null,
                    enabled = !isEliminated && resolved == null,
                    minHeightDp = 72,
                    modifier = Modifier.weight(1f)
                ) {
                    if (idx == item.answer) {
                        effect(Effect.CORRECT)
                        speak(targetWord)
                        resolved = if (mistakes == 0) Observation.YES else Observation.HELP
                    } else {
                        mistakes++
                        effect(Effect.RETRY)
                        eliminated = eliminated + idx
                        speak(targetWord)
                        if (mistakes >= 2) resolved = Observation.NO
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5.5 ChangeOne (M1-5 Đổi một phần)
// =========================================================================

internal data class DecomposedSyllable(val onset: String, val rhyme: String, val tone: String)

internal fun decomposeVietnameseSyllable(word: String): DecomposedSyllable {
    return when (word) {
        "ca" -> DecomposedSyllable("c", "a", "ngang")
        "cá" -> DecomposedSyllable("c", "a", "sắc")
        "can" -> DecomposedSyllable("c", "an", "ngang")
        "cán" -> DecomposedSyllable("c", "an", "sắc")
        "bán" -> DecomposedSyllable("b", "an", "sắc")
        "bàn" -> DecomposedSyllable("b", "an", "huyền")
        "cát" -> DecomposedSyllable("c", "at", "sắc")
        "hát" -> DecomposedSyllable("h", "at", "sắc")
        "hạt" -> DecomposedSyllable("h", "at", "nặng")
        "đo" -> DecomposedSyllable("đ", "o", "ngang")
        "đó" -> DecomposedSyllable("đ", "o", "sắc")
        "đóm" -> DecomposedSyllable("đ", "om", "sắc")
        "khóm" -> DecomposedSyllable("kh", "om", "sắc")
        "khom" -> DecomposedSyllable("kh", "om", "ngang")
        "ho" -> DecomposedSyllable("h", "o", "ngang")
        "họ" -> DecomposedSyllable("h", "o", "nặng")
        "họp" -> DecomposedSyllable("h", "op", "nặng")
        "cọp" -> DecomposedSyllable("c", "op", "nặng")
        else -> DecomposedSyllable(word.take(1), word.drop(1).ifEmpty { "a" }, "ngang")
    }
}

@Composable
internal fun ChangeOneExercise(
    chain: WordChainItem,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    val nextQuestion = LocalPetNextQuestion.current
    var stepIndex by rememberSaveable(chain.id) { mutableIntStateOf(0) }
    var cardPicked by rememberSaveable(chain.id) { mutableStateOf(false) }
    var adultGraded by rememberSaveable(chain.id) { mutableStateOf<Boolean?>(null) }
    var hadHelp by rememberSaveable(chain.id) { mutableStateOf(false) }

    var mistakeParts by rememberSaveable(chain.id) { mutableStateOf<ArrayList<String>?>(null) }

    val currentWord = chain.steps[stepIndex]
    val nextWord = chain.steps.getOrNull(stepIndex + 1)

    var choiceMissed by rememberSaveable(chain.id, stepIndex) { mutableStateOf(false) }
    if (nextWord == null) {
        ExerciseFrame(
            "Đổi một phần", instruction, "Con đã đổi hết chuỗi tiếng.",
            footer = {
                ExerciseFeedback(correct = true) {
                    val mistake = mistakeParts?.let { (kind, correct, wrong) -> ExerciseMistake(kind, correct, wrong) }
                    onComplete(if (hadHelp) Observation.HELP else Observation.YES, mistake)
                }
            }
        ) {
            ChainHistory(chain.steps.dropLast(1))
            StimulusCard(currentWord, size, singleWord = true)
        }
        return
    }

    val cur = decomposeVietnameseSyllable(currentWord)
    val nxt = decomposeVietnameseSyllable(nextWord)
    val changedSlot = when {
        cur.onset != nxt.onset -> 0
        cur.rhyme != nxt.rhyme -> 1
        else -> 2
    }
    val correctReplacement = when (changedSlot) {
        0 -> nxt.onset
        1 -> nxt.rhyme
        else -> nxt.tone
    }
    val options = remember(stepIndex, chain.id) {
        val pool = when (changedSlot) {
            0 -> listOf("b", "c", "h", "kh", "đ")
            1 -> listOf("a", "an", "at", "o", "om", "op")
            else -> listOf("ngang", "huyền", "sắc", "nặng")
        }
        (listOf(correctReplacement) + pool.filter { it != correctReplacement && it != listOf(cur.onset, cur.rhyme, cur.tone)[changedSlot] }.take(2)).sorted()
    }

    val shownWord = if (cardPicked) nextWord else currentWord
    val shownParts = if (cardPicked) nxt else cur
    ExerciseFrame(
        "Đổi một phần", instruction, "Con thay một thẻ rồi đọc.",
        footer = if (cardPicked) {
            {
                PrimaryButton("Bước tiếp theo", enabled = adultGraded != null) {
                    stepIndex++
                    cardPicked = false
                    adultGraded = null
                    if (stepIndex < chain.steps.lastIndex) nextQuestion(null)
                }
            }
        } else if (choiceMissed) {
            { ExerciseFeedback(false, "Thử thẻ khác nhé.") }
        } else null
    ) {
        ChainHistory(chain.steps.take(stepIndex + if (cardPicked) 1 else 0))
        StimulusCard(shownWord, size, singleWord = true)
        SessionSpeaker("Nghe tiếng đang đổi") { speak(shownWord) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(shownParts.onset, shownParts.rhyme, shownParts.tone).forEachIndexed { index, value ->
                SyllableSlot(
                    index, value, Modifier.weight(1f),
                    active = index == changedSlot && !cardPicked,
                    filled = index == changedSlot && cardPicked
                )
            }
        }
        if (!cardPicked) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    PathActionBtn(option, readingText = changedSlot != 2, modifier = Modifier.weight(1f)) {
                        if (option == correctReplacement) {
                            effect(Effect.CORRECT)
                            cardPicked = true
                        } else {
                            hadHelp = true
                            choiceMissed = true
                            if (mistakeParts == null) {
                                val kind = when (changedSlot) {
                                    0 -> "onset"
                                    1 -> "rhyme"
                                    else -> "tone"
                                }
                                mistakeParts = arrayListOf(kind, correctReplacement, option)
                            }
                            effect(Effect.RETRY)
                        }
                    }
                }
            }
        } else {
            AdultTray {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PathActionBtn("Đúng", selected = adultGraded == true, minHeightDp = 44, modifier = Modifier.weight(1f)) {
                        adultGraded = true
                        effect(Effect.CORRECT)
                        speak(nextWord)
                    }
                    PathActionBtn("Chưa", selected = adultGraded == false, minHeightDp = 44, modifier = Modifier.weight(1f)) {
                        adultGraded = false
                        hadHelp = true
                        effect(Effect.RETRY)
                        speak(nextWord)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChainHistory(words: List<String>) {
    if (words.isEmpty()) return
    val scroll = rememberScrollState()
    LaunchedEffect(words.size, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        words.forEachIndexed { index, word ->
            if (index > 0) LineIcon(Mark.ARROW, Modifier.size(17.dp), Muted)
            Text(word, Modifier.background(Card, ControlShape).border(1.5.dp, Ink, ControlShape)
                .padding(horizontal = 10.dp), style = LearnText)
        }
    }
}

// =========================================================================
// 5.6 BuildGrid (M1-4 Ghép tiếng)
// =========================================================================

internal fun combineVietnameseWord(
    onset: String,
    rhyme: String,
    tone: String,
    realWords: List<String>
): String {
    // Match against known real words first
    val candidate = realWords.firstOrNull { word ->
        val d = decomposeOrMatch(word, onset, rhyme, tone)
        d
    }
    if (candidate != null) return candidate
    return "$onset$rhyme ($tone)"
}

private fun decomposeOrMatch(word: String, onset: String, rhyme: String, tone: String): Boolean {
    if (!word.startsWith(onset)) return false
    val rest = word.removePrefix(onset)
    val toneMap = mapOf(
        "an" to mapOf("ngang" to "an", "huyền" to "àn", "hỏi" to "ản", "ngã" to "ãn", "sắc" to "án", "nặng" to "ạn"),
        "at" to mapOf("sắc" to "át", "nặng" to "ạt"),
        "om" to mapOf("ngang" to "om", "huyền" to "òm", "hỏi" to "ỏm", "ngã" to "õm", "sắc" to "óm", "nặng" to "ọm"),
        "op" to mapOf("sắc" to "óp", "nặng" to "ọp")
    )
    return toneMap[rhyme]?.get(tone) == rest
}

@Composable
internal fun BuildGridExercise(
    rhyme: String,
    grid: WordGridItem,
    instruction: String?,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation) -> Unit
) {
    var selectedOnset by rememberSaveable(grid.id) { mutableStateOf(grid.onsets.first()) }
    var selectedTone by rememberSaveable(grid.id) { mutableStateOf<String?>(null) }
    var basket by rememberSaveable(grid.id) { mutableStateOf(arrayListOf<String>()) }

    val builtWord = selectedTone?.let { combineVietnameseWord(selectedOnset, rhyme, it, grid.real) }
    val isReal = builtWord != null && builtWord in grid.real
    val inBasket = builtWord != null && builtWord in basket

    ExerciseFrame(
        "Ghép tiếng vào rổ", instruction, "Con chọn âm đầu và thanh.",
        footer = { PrimaryButton(if (basket.size >= 4) "Tiếp" else "Xong") { onComplete(Observation.YES) } }
    ) {
        StimulusCard(builtWord ?: rhyme, size, singleWord = true)
        GridChoiceRow("Âm đầu", grid.onsets, selectedOnset, readingText = true) { selectedOnset = it }
        GridChoiceRow(if (selectedTone == null) "Chọn thanh" else "Thanh", grid.tones, selectedTone, readingText = false) { selectedTone = it }
        InfoCard(color = Meadow) {
            Text("Rổ tiếng có nghĩa", style = MaterialTheme.typography.labelMedium)
            (0 until maxOf(4, basket.size)).chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { index ->
                        Box(
                            Modifier.weight(1f).heightIn(min = 40.dp).background(Card, ControlShape)
                                .border(1.dp, Ink, ControlShape).padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(basket.getOrNull(index).orEmpty(), style = LearnText.copy(fontSize = 22.sp), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        SecondaryButton(
            text = if (inBasket) "Đã có trong rổ" else "Cho vào rổ",
            enabled = isReal && !inBasket,
            minHeight = 56.dp
        ) {
            if (builtWord != null && !inBasket) {
                basket = ArrayList(basket).apply { add(builtWord) }
                effect(Effect.DROP)
                speak(builtWord)
            }
        }
        if (isReal) {
            SessionAudioButton("Nghe tiếng vừa ghép") { speak(builtWord) }
        } else if (selectedTone != null) {
            MayBubble("Thử đổi một phần nhé.")
        }
        Text("Người lớn hỏi con tiếng này dùng để nói gì.", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
private fun GridChoiceRow(
    label: String,
    options: List<String>,
    selected: String?,
    readingText: Boolean,
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        options.chunked(if (readingText) 4 else 3).forEach { group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEach { option ->
                    PathActionBtn(
                        option, selected = option == selected, readingText = readingText, modifier = Modifier.weight(1f)
                    ) { onSelect(option) }
                }
            }
        }
    }
}

// =========================================================================
// 5.7 EchoChoral (M2-1, M2-2, M2-3, và M2-7 ở lần 2)
// =========================================================================

private val FLUENCY_LEVELS = listOf(
    1 to ("Mức 1, Đọc từng tiếng một" to "Dừng sau hầu hết các tiếng."),
    2 to ("Mức 2, Đọc cụm 2 tiếng" to "Chủ yếu đọc từng cụm 2 tiếng; ngắt nhiều chỗ không theo nghĩa."),
    3 to ("Mức 3, Đọc cụm 3–4 tiếng" to "Đọc cụm 3–4 tiếng; vài chỗ ngắt sai; có dừng ở dấu chấm."),
    4 to ("Mức 4, Đọc theo cụm nghĩa" to "Đọc theo cụm nghĩa, ngắt đúng ở dấu phẩy và dấu chấm, giọng tự nhiên.")
)

@Composable
internal fun EchoChoralExercise(
    fluency: FluencyUnit,
    fluencyPass: Int,
    instructions: Map<String, String>,
    size: TextSize,
    speak: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation, Int) -> Unit
) {
    // subPhase: 0 = hardWords (M2-1), 1 = echo chunks (M2-2, H08), 2 = choral full sentence (M2-3, H09), 3 = fresh transfer (M2-7, H10)
    var subPhase by rememberSaveable(fluency.id, fluencyPass) { mutableIntStateOf(0) }
    var chunkIndex by rememberSaveable(fluency.id, fluencyPass) { mutableIntStateOf(0) }
    var choralHighlight by remember { mutableIntStateOf(-1) }
    var choralPlaying by remember { mutableStateOf(false) }
    var chosenRubric by rememberSaveable(fluency.id, fluencyPass) { mutableIntStateOf(0) }

    val instrKey = when (subPhase) {
        0 -> "H03"
        1 -> "H08"
        2 -> "H09"
        else -> "H10"
    }

    val overlayOpen = LocalSessionOverlay.current
    LaunchedEffect(choralPlaying, subPhase, overlayOpen) {
        if (overlayOpen || subPhase != 2) {
            choralHighlight = -1
            choralPlaying = false
        } else if (choralPlaying) {
            speak(fluency.chunks.joinToString(" "))
            for (i in fluency.chunks.indices) {
                choralHighlight = i
                delay(950)
            }
            choralHighlight = -1
            choralPlaying = false
        }
    }

    val reportSample = LocalPetSample.current
    val sample = when (subPhase) {
        0 -> fluency.hardWords.firstOrNull()?.let { PetPrompt("Nghe từ mẫu", it) }
        1 -> PetPrompt("Nghe cụm từ mẫu", fluency.chunks[chunkIndex])
        2 -> PetPrompt("Nghe đoạn mẫu", fluency.chunks.joinToString(" "))
        else -> if (chosenRubric > 0) PetPrompt("Nghe câu mẫu", fluency.fresh) else null
    }
    SideEffect { reportSample(sample) }

    ExerciseFrame(
        title = when (subPhase) {
            0 -> "Tập đọc từ khó"
            1 -> "Đọc theo cụm"
            2 -> "Cùng đọc cả đoạn"
            else -> "Tự đọc câu mới"
        },
        instructionText = instructions[instrKey],
        hint = when (subPhase) {
            0 -> "Con nghe rồi đọc theo nhé."
            1 -> "Nghe rồi đọc phần tô vàng."
            2 -> "Con đọc cùng người lớn."
            else -> "Con tự đọc câu này nhé."
        },
        footer = {
            when (subPhase) {
                0 -> PrimaryButton("Đọc theo mẫu") { subPhase = 1; chunkIndex = 0 }
                1 -> PrimaryButton(if (chunkIndex < fluency.chunks.lastIndex) "Cụm tiếp theo" else "Đọc cả đoạn") {
                    if (chunkIndex < fluency.chunks.lastIndex) {
                        chunkIndex++
                        speak(fluency.chunks[chunkIndex])
                    } else {
                        subPhase = 2
                    }
                }
                2 -> PrimaryButton(if (fluencyPass >= 2) "Thử đọc câu mới" else "Xong phần đọc") {
                    if (fluencyPass >= 2) {
                        subPhase = 3
                    } else {
                        effect(Effect.CORRECT)
                        onComplete(Observation.YES, 3)
                    }
                }
                else -> PrimaryButton("Tiếp", enabled = chosenRubric > 0) {
                    val obs = if (chosenRubric >= 3) Observation.YES else Observation.HELP
                    onComplete(obs, chosenRubric)
                }
            }
        }
    ) {
        when (subPhase) {
            0 -> fluency.hardWords.forEach { word ->
                StimulusCard(word, size, singleWord = true)
                SessionSpeaker("Nghe từ mẫu $word") { speak(word) }
            }
            1, 2 -> {
                val highlighted = if (subPhase == 1) chunkIndex else choralHighlight
                val passage = buildAnnotatedString {
                    fluency.chunks.forEachIndexed { index, chunk ->
                        if (index != 0) append(' ')
                        if (index == highlighted) withStyle(SpanStyle(background = Yel)) { append(chunk) }
                        else append(chunk)
                    }
                }
                InkCard {
                    Text(passage, style = LearnText, fontSize = size.prompt, lineHeight = size.promptLine)
                }
                if (subPhase == 1) {
                    SessionSpeaker("Nghe cụm mẫu") { speak(fluency.chunks[chunkIndex]) }
                } else {
                    SecondaryButton("Đọc đồng thanh") { choralPlaying = true }
                }
            }
            else -> {
                StimulusCard(fluency.fresh, size)
                if (chosenRubric > 0) {
                    SecondaryButton("Nghe mẫu câu mới") { speak(fluency.fresh) }
                }
            }
        }
        if (subPhase == 3) {
            AdultTray {
                FLUENCY_LEVELS.forEach { (score, pair) ->
                    val (headline, description) = pair
                    val selected = chosenRubric == score
                    PathActionBtn(headline, selected = selected, minHeightDp = 44, supportingText = description) {
                        chosenRubric = score
                        if (score >= 3) effect(Effect.CORRECT) else effect(Effect.RETRY)
                    }
                }
            }
        }
    }
}
