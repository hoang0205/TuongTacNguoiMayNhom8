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
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun ExerciseFrame(
    title: String,
    instructionText: String?,
    hint: String,
    footer: (@Composable () -> Unit)? = null,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reportInstruction = LocalPetInstruction.current
    val petHints = LocalSessionMayHints.current
    SideEffect { reportInstruction(instructionText) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 65.dp).padding(horizontal = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(hint, fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            }
            val hints = remember(petHints, hint) {
                (petHints.dropLast(1) + hint + petHints.takeLast(1)).filter { it.isNotBlank() }.distinct()
            }
            SessionCornerMay(hints)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val viewport = this.maxHeight
            SessionScroll(Modifier.fillMaxSize(), padding = PaddingValues(horizontal = 15.dp)) {
                Layout(
                    modifier = Modifier.fillMaxWidth().heightIn(min = viewport),
                    content = {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = content
                        )
                        if (bottom != null) {
                            Column(
                                Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                content = bottom
                            )
                        }
                    }
                ) { measurables, constraints ->
                    val natural = constraints.copy(minHeight = 0)
                    val middle = measurables.first().measure(natural)
                    val lower = measurables.getOrNull(1)?.measure(natural)
                    val inset = 8.dp.roundToPx()
                    val lowerHeight = (lower?.height ?: 0) + if (lower != null) inset else 0
                    val height = maxOf(constraints.minHeight, middle.height + lowerHeight + inset * 2)
                    layout(constraints.maxWidth, height) {
                        middle.placeRelative(0, (height - lowerHeight - middle.height) / 2)
                        lower?.placeRelative(0, height - inset - lower.height)
                    }
                }
            }
        }
        if (footer != null) footer()
    }
}

internal fun Modifier.sessionSurface(
    color: Color = Card,
    shape: Shape = ControlShape,
    outline: Color = Ink,
    borderWidth: Dp = 2.5.dp,
    shadow: Color = outline,
    shadowX: Dp = 3.dp,
    shadowY: Dp = 3.dp
): Modifier = padding(end = shadowX, bottom = shadowY)
    .drawBehind {
        val silhouette = shape.createOutline(size, layoutDirection, this)
        val x = shadowX.toPx()
        val y = shadowY.toPx()
        withTransform({ translate(x, y) }) {
            drawOutline(silhouette, shadow)
        }
    }
    .background(color, shape)
    .border(borderWidth, outline, shape)

@Composable
internal fun SessionPrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, bottom = 12.dp)) {
        Box(
            Modifier.fillMaxWidth().bookClickable(enabled = enabled, onClick = onClick)
                .sessionSurface(
                    color = if (enabled) Org else Org.copy(alpha = .65f).compositeOver(Paper),
                    outline = if (enabled) Ink else Muted,
                    shadow = if (enabled) OrgDark else Muted,
                    shadowX = 0.dp, shadowY = 4.dp
                )
                .heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text, color = Color.White, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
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
    dimmed: Boolean = false,
    textStyle: TextStyle? = null,
    clickEffect: Effect = Effect.SELECT,
    flat: Boolean = false,
    leftAligned: Boolean = false,
    checkmark: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val color = when {
        wrong -> PinkBg
        correct -> GrnBg
        selected -> Yel.copy(alpha = .5f).compositeOver(Card)
        else -> Card
    }
    val outline = when {
        wrong -> Danger
        correct -> Grn
        selected && !flat -> Ink
        else -> Ink
    }
    Box(
        modifier.fillMaxWidth().heightIn(min = minHeightDp.dp).bookClickable(enabled = enabled, effect = clickEffect, onClick = onClick)
            .alpha(if (dimmed) .55f else 1f)
            .sessionSurface(
                color, shape, outline, if (flat) 1.5.dp else 2.5.dp,
                shadowX = if (flat) 0.dp else 3.dp,
                shadowY = if (flat) 0.dp else 3.dp
            )
            .semantics {
                this.selected = selected
                if (dimmed) stateDescription = if (wrong) "Đã thử sai" else "Đã xong"
            }.padding(horizontal = if (leftAligned) 10.dp else 6.dp, vertical = 4.dp),
        contentAlignment = if (leftAligned) Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            text = text,
            style = textStyle ?: if (readingText) LearnText.copy(fontSize = 29.sp, lineHeight = 35.sp)
            else MaterialTheme.typography.labelLarge,
            color = if (correct) Grn else Ink,
            textAlign = if (leftAligned) TextAlign.Start else TextAlign.Center
        )
        if (checkmark) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = 9.dp, y = (-10).dp)
                    .size(27.dp).background(Grn, CircleShape).border(2.dp, Ink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                LineIcon(Mark.CHECK, Modifier.size(16.dp), Color.White)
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
        Modifier.bookClickable(onClick = onClick)
            .sessionSurface(if (primary) Org else Card, shape, shadow = if (primary) OrgDark else Ink,
                shadowX = if (primary) 0.dp else 3.dp, shadowY = 4.dp)
            .size(if (large) 112.dp else 44.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        SessionAudioMark(if (large) 46.dp else 23.dp, if (primary) Color.White else Ink)
    }
}

@Composable
internal fun SessionAudioButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.bookClickable(onClick = onClick).sessionSurface()
            .heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        SessionAudioMark(21.dp, Ink)
        Text(label, style = MaterialTheme.typography.labelLarge, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

private fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp) = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
    )
}

@Composable
internal fun AdultTray(title: String = "Người lớn chấm", content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Card, ControlShape).dashedBorder(Muted, 16.dp, 2.dp).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        content = {
            Text(title, color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
            .background(if (correct) GrnBg else PinkBg)
            .drawBehind { drawLine(Ink, Offset.Zero, Offset(size.width, 0f), 2.dp.toPx()) }
            .padding(start = 15.dp, end = 15.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            line,
            Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Nghe Mây nói") { say(line, null) }
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = if (correct) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tiếp", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                        LineIcon(Mark.ARROW, Modifier.size(17.dp), Color.White)
                    }
                }
            }
        } else if (onContinue != null) {
            Box(Modifier.width(104.dp)) {
                PrimaryButton("Tiếp", onClick = onContinue)
            }
        }
    }
}

@Composable
internal fun StimulusCard(
    text: String,
    size: TextSize,
    singleWord: Boolean = false,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFFF6D6)
) {
    Box(modifier.fillMaxWidth().sessionSurface(color, CardShape, shadowX = 4.dp, shadowY = 4.dp)
        .padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth().padding(vertical = if (singleWord) 6.dp else 0.dp),
            fontSize = if (singleWord) size.prompt * (60f / 23f) else size.prompt * (25f / 23f),
            lineHeight = if (singleWord) size.promptLine * (69f / 32f) else size.promptLine * (35f / 32f),
            style = LearnText,
            color = Ink,
            textAlign = TextAlign.Center
        )
    }
}

// =========================================================================
// 5.1 CountSyllables (M1-1 Đếm tiếng)
// =========================================================================

internal fun toggleSyllableCircle(selected: List<Int>, index: Int): ArrayList<Int> =
    ArrayList(selected).apply { if (!remove(index)) add(index) }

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
    var litCircles by rememberSaveable(item.id) { mutableStateOf(arrayListOf<Int>()) }
    val litCount = litCircles.size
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
                    SessionPrimaryButton("Xong", enabled = litCount > 0) {
                        if (litCount == item.syllables) {
                            effect(Effect.CORRECT)
                            done = true
                            hintMessage = null
                        } else {
                            if (wrongCount == null) wrongCount = litCount
                            attempts++
                            effect(Effect.RETRY)
                            speak(item.sentence)
                            hintMessage = "Con nghe lại và đếm từng tiếng nhé."
                        }
                    }
                }
            }
        },
        bottom = {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val availableWidth = this.maxWidth
                val gap = 10.dp
                val columns = if (availableWidth >= 254.dp) 4 else 3
                val diameter = ((availableWidth - gap * (columns - 1)) / columns - 3.dp).coerceAtMost(56.dp)
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    (0 until maxCircles).chunked(columns).forEach { range ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
                        ) {
                            for (idx in range) {
                                val isLit = idx in litCircles
                                Box(
                                    modifier = Modifier
                                        .bookClickable(enabled = !done, effect = Effect.SELECT) {
                                            litCircles = toggleSyllableCircle(litCircles, idx)
                                            hintMessage = null
                                        }
                                        .sessionSurface(if (isLit) Yel else Card, CircleShape)
                                        .size(diameter)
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
    ) {
        StimulusCard(item.sentence, size, color = Color(0xFFFFF6D6))
        SessionAudioButton("Nghe câu mẫu") { speak(item.sentence) }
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
    speak: ((String) -> Unit)?,
    effect: (Effect) -> Unit,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    var chosenOnset by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var chosenRhyme by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var chosenTone by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    var selectedSlot by rememberSaveable(item.id) { mutableStateOf<Int?>(null) }
    var rejectedCards by rememberSaveable(item.id) { mutableStateOf(arrayListOf<String>()) }
    var wrongSlot by rememberSaveable(item.id) { mutableIntStateOf(-1) }
    var wrongCard by rememberSaveable(item.id) { mutableStateOf<String?>(null) }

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
    val needsRetry = chosenParts.mapIndexed { index, part ->
        part == null && pools[index].any { card -> "$index/$card" in rejectedCards }
    }
    val retrying = needsRetry[activeSlot]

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
            effect(Effect.CORRECT)
        } else {
            if (wrongCard == null) {
                wrongSlot = slotIndex
                wrongCard = cardValue
            }
            effect(Effect.RETRY)
            rejectedCards = ArrayList(rejectedCards).apply { add("$slotIndex/$cardValue") }
        }
    }

    ExerciseFrame(
        "Ghép tiếng", instruction, "Chọn thẻ chữ cho từng ô.",
        footer = {
            when {
                allCorrect -> ExerciseFeedback(correct = true) {
                    val mistake = wrongCard?.let { card ->
                        when (wrongSlot) {
                            0 -> ExerciseMistake("onset", item.onset, card)
                            1 -> ExerciseMistake("rhyme", item.rhyme, card)
                            else -> ExerciseMistake("tone", item.tone, card)
                        }
                    }
                    onComplete(if (mistake == null) Observation.YES else Observation.HELP, mistake)
                }
                retrying -> Box(
                    Modifier.fillMaxWidth().heightIn(min = 68.dp).background(PinkBg)
                        .padding(horizontal = 15.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        "Con chọn lại thẻ ở ô ${SlotNames[activeSlot]} nhé.",
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink
                    )
                }
                else -> SessionPrimaryButton("Tiếp", enabled = false) {}
            }
        },
        bottom = {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chosenParts.forEachIndexed { index, filled ->
                    SyllableSlot(
                        index, filled ?: "…", Modifier.weight(1f).fillMaxHeight(),
                        active = activeSlot == index && !allCorrect,
                        highlightFill = true,
                        filled = filled != null,
                        needsRetry = needsRetry[index],
                        onClick = if (filled == null) ({ selectedSlot = index }) else null
                    )
                }
            }
            if (!allCorrect) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pools[activeSlot].forEach { card ->
                    val rejected = "$activeSlot/$card" in rejectedCards
                    val used = chosenParts[activeSlot] == card
                    PathActionBtn(
                        text = card,
                        readingText = activeSlot != 2,
                        modifier = Modifier.weight(1f),
                        correct = used,
                        enabled = !allCorrect && !rejected,
                        wrong = rejected,
                        dimmed = rejected || used
                    ) { tryPlaceInSlot(activeSlot, card) }
                }
            }
        }
    ) {
        StimulusCard(item.word, size, singleWord = true)
        if (item.word == "hát") SingingIllustration()
        if (speak != null) {
            val audioLabel = when {
                allCorrect -> "Đọc liền"
                retrying -> "Nghe lại tiếng mẫu"
                else -> "Nghe tiếng mẫu"
            }
            SessionAudioButton(audioLabel) {
                if (allCorrect) effect(Effect.CORRECT)
                speak(item.word)
            }
        }
    }
}

private val SlotNames = listOf("Âm đầu", "Vần", "Dấu thanh")

@Composable
private fun SyllableSlot(
    index: Int,
    value: String,
    modifier: Modifier,
    active: Boolean,
    filled: Boolean = false,
    onClick: (() -> Unit)? = null,
    highlightFill: Boolean = false,
    needsRetry: Boolean = false
) {
    val shape = RoundedCornerShape(18.dp)
    val action = if (onClick == null) Modifier else Modifier.bookClickable(onClick = onClick)
    Column(
        modifier.then(action).semantics {
            if (onClick != null) selected = active
            if (filled) stateDescription = "Đã đúng"
        }.sessionSurface(
            color = when {
                needsRetry -> PinkBg
                filled -> GrnBg
                active && highlightFill -> Yel.copy(alpha = .5f).compositeOver(Card)
                else -> Card
            },
            shape = shape,
            outline = when {
                needsRetry -> Danger
                active && !highlightFill -> Org
                else -> Ink
            },
            borderWidth = if (needsRetry && active) 3.5.dp else 2.5.dp,
            shadow = Ink
        ).heightIn(min = 56.dp).padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(SlotNames[index], style = MaterialTheme.typography.labelMedium, color = Ink, fontWeight = FontWeight.Bold)
        val shownValue = when {
            !needsRetry -> value
            active -> "Chọn lại"
            else -> "Cần sửa"
        }
        Text(shownValue,
            style = if (needsRetry || index == 2 && value.length > 1) MaterialTheme.typography.titleMedium
            else LearnText.copy(fontSize = 24.sp, lineHeight = 30.sp), textAlign = TextAlign.Center)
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
        displayText else null
    SideEffect { reportSample(sample) }

    ExerciseFrame(
        title, instruction, "Con đọc to nhé.",
        footer = {
            SessionPrimaryButton("Tiếp", enabled = graded != null) { graded?.let(onComplete) }
        },
        bottom = {
            AdultTray {
                listOf(
                    Observation.YES to "Tự làm được",
                    Observation.HELP to "Cần hỗ trợ",
                    Observation.NO to "Chưa làm được"
                ).forEach { (obs, label) ->
                    PathActionBtn(label, selected = graded == obs, minHeightDp = 44, flat = true, leftAligned = true) {
                        graded = obs
                        if (obs == Observation.YES) effect(Effect.CORRECT) else effect(Effect.RETRY)
                    }
                }
            }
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
                SessionAudioButton("Nghe mẫu", Modifier.weight(1f)) { speak(displayText) }
                if (!spelling.isNullOrBlank()) {
                    SessionAudioButton("Đánh vần", Modifier.weight(1f)) { speak(spelling) }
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
    listen: (String) -> Unit,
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
                result == Observation.NO -> ExerciseFeedback(false, "Con sẽ gặp lại tiếng này.") { onComplete(result, mistake) }
                result != null -> ExerciseFeedback(correct = true) { onComplete(result, mistake) }
                mistakes > 0 -> ExerciseFeedback(false, "Thử lại nhé. Mây nhắc con nghe lại.")
                else -> Text(
                    "Chạm tiếng con vừa nghe.", Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 10.dp),
                    style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center
                )
            }
        },
        bottom = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item.options.forEachIndexed { idx, option ->
                    val isEliminated = idx in eliminated
                    val isChosenCorrect = resolved != null && idx == item.answer
                    PathActionBtn(
                        text = option,
                        readingText = true,
                        selected = isChosenCorrect,
                        correct = isChosenCorrect,
                        wrong = isEliminated,
                        enabled = !isEliminated && resolved == null,
                        dimmed = isEliminated,
                        checkmark = isChosenCorrect && result != Observation.NO,
                        minHeightDp = 56,
                        textStyle = LearnText.copy(fontSize = size.prompt * 1.13f, lineHeight = size.promptLine),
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
    ) {
        MayBubble(
            when {
                result == Observation.YES || result == Observation.HELP -> "Con chọn đúng rồi!"
                mistakes > 0 -> "Mây đọc lại nhé!"
                else -> "Con nghe nhé!"
            },
            showMay = false
        )
        SessionSpeaker("Nghe tiếng", large = true, primary = result == null) { listen(targetWord) }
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
    listenTarget: (String) -> Unit,
    effect: (Effect) -> Unit,
    onComplete: (Observation, ExerciseMistake?) -> Unit
) {
    val nextQuestion = LocalPetNextQuestion.current
    var stepIndex by rememberSaveable(chain.id) { mutableIntStateOf(0) }
    var cardPicked by rememberSaveable(chain.id) { mutableStateOf(false) }
    var mistakeParts by rememberSaveable(chain.id) { mutableStateOf<ArrayList<String>?>(null) }

    val currentWord = chain.steps[stepIndex]
    val nextWord = chain.steps.getOrNull(stepIndex + 1)

    var rejectedChoices by rememberSaveable(chain.id, stepIndex) { mutableStateOf(arrayListOf<String>()) }
    if (nextWord == null) {
        ExerciseFrame(
            "Đổi một phần", instruction, "Con đã đổi hết chuỗi tiếng.",
            footer = {
                SessionPrimaryButton("Tiếp") {
                    val mistake = mistakeParts?.let { (kind, correct, wrong) -> ExerciseMistake(kind, correct, wrong) }
                    onComplete(if (mistake == null) Observation.YES else Observation.HELP, mistake)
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
        "Đổi một phần", instruction,
        if (cardPicked) "Con đọc tiếng mới rồi bấm Bước tiếp theo." else "Con thay thẻ được viền để tạo tiếng đích.",
        footer = {
            SessionPrimaryButton("Bước tiếp theo", enabled = cardPicked) {
                if (cardPicked) {
                    cardPicked = false
                    stepIndex++
                    if (stepIndex < chain.steps.lastIndex) nextQuestion(null)
                }
            }
        },
        bottom = {
            if (rejectedChoices.isNotEmpty() && !cardPicked) {
                MayBubble("Thử thẻ khác nhé.", showMay = false)
            }
            if (!cardPicked) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        val rejected = option in rejectedChoices
                        PathActionBtn(
                            option, readingText = changedSlot != 2, modifier = Modifier.weight(1f),
                            enabled = !rejected, wrong = rejected, dimmed = rejected
                        ) {
                            if (cardPicked || option in rejectedChoices) return@PathActionBtn
                            if (option == correctReplacement) {
                                cardPicked = true
                                effect(Effect.CORRECT)
                            } else {
                                rejectedChoices = ArrayList(rejectedChoices).apply { add(option) }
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
            }
        }
    ) {
        ChainHistory(chain.steps.take(stepIndex + if (cardPicked) 1 else 0))
        if (!cardPicked) Text("Đổi thành: $nextWord", style = MaterialTheme.typography.titleLarge)
        StimulusCard(shownWord, size, singleWord = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(shownParts.onset, shownParts.rhyme, shownParts.tone).forEachIndexed { index, value ->
                SyllableSlot(
                    index, value, Modifier.weight(1f),
                    active = index == changedSlot && !cardPicked,
                    filled = index == changedSlot && cardPicked
                )
            }
        }
        SessionAudioButton("Nghe tiếng đích") { listenTarget(nextWord) }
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
    var selectedOnset by rememberSaveable(grid.id) { mutableStateOf<String?>(null) }
    var selectedTone by rememberSaveable(grid.id) { mutableStateOf<String?>(null) }
    var basket by rememberSaveable(grid.id) { mutableStateOf(arrayListOf<String>()) }

    val goal = 4
    val complete = basket.size >= goal
    val availableTones = remember(grid, rhyme) {
        grid.tones.filter { tone ->
            grid.onsets.any { combineVietnameseWord(it, rhyme, tone, grid.real) in grid.real }
        }
    }
    val onset = selectedOnset
    val tone = selectedTone?.takeIf { it in availableTones }
    val builtWord = if (onset != null && tone != null) combineVietnameseWord(onset, rhyme, tone, grid.real) else null
    val isReal = builtWord != null && builtWord in grid.real
    val inBasket = builtWord != null && builtWord in basket

    ExerciseFrame(
        "Ghép tiếng vào rổ", instruction, "Ghép $goal tiếng khác nhau.",
        footer = {
            SessionPrimaryButton("Tiếp", enabled = complete) {
                if (basket.size >= goal) onComplete(Observation.YES)
            }
        },
        bottom = {
            GridChoiceRow("Âm đầu", grid.onsets, selectedOnset, readingText = true) { selectedOnset = it }
            val usedTones = if (onset == null) emptyList() else availableTones.filter {
                combineVietnameseWord(onset, rhyme, it, grid.real) in basket
            }
            GridChoiceRow("Dấu thanh", availableTones, tone, readingText = false, usedOptions = usedTones) { selectedTone = it }
            Column(
                Modifier.fillMaxWidth().semantics { contentDescription = "Rổ tiếng" }
                    .background(Soft, ControlShape).border(2.5.dp, Ink, ControlShape).padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    if (complete) "Đã đủ $goal tiếng. Con có thể bấm Tiếp."
                    else "Đã ghép ${basket.size}/$goal tiếng",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelLarge
                )
                (0 until maxOf(goal, basket.size)).chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { index ->
                            val word = basket.getOrNull(index)
                            Box(
                                Modifier.weight(1f).heightIn(min = 30.dp)
                                    .dashedBorder(Muted, 8.dp, 1.dp)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (word != null) {
                                    Text(word, style = LearnText.copy(fontSize = 20.sp, lineHeight = 27.sp), textAlign = TextAlign.Center)
                                }
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            PathActionBtn(
                text = if (inBasket) "Đã có trong rổ" else "Cho vào rổ",
                enabled = isReal && !inBasket,
                dimmed = !isReal || inBasket,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (builtWord != null && builtWord in grid.real && builtWord !in basket) {
                    basket = ArrayList(basket).apply { add(builtWord) }
                    effect(Effect.DROP)
                    speak(builtWord)
                }
            }
        }
    ) {
        StimulusCard(builtWord ?: rhyme, size, singleWord = true)
        if (isReal) {
            SessionAudioButton("Nghe tiếng", onClick = { speak(builtWord) })
        } else if (builtWord != null) {
            val canKeepOnset = availableTones.any { option ->
                val candidate = combineVietnameseWord(requireNotNull(onset), rhyme, option, grid.real)
                candidate in grid.real && candidate !in basket
            }
            MayBubble(
                if (canKeepOnset) "Tiếng này chưa có trong bài. Giữ âm đầu $onset và thử dấu khác nhé."
                else "Tiếng này chưa có trong bài. Con thử âm đầu khác nhé.",
                showMay = false
            )
        }
    }
}

@Composable
private fun GridChoiceRow(
    label: String,
    options: List<String>,
    selected: String?,
    readingText: Boolean,
    usedOptions: List<String> = emptyList(),
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        options.chunked(if (readingText) 4 else 3).forEach { group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                group.forEach { option ->
                    val used = option in usedOptions
                    PathActionBtn(
                        option, selected = option == selected && !used, readingText = readingText,
                        modifier = Modifier.widthIn(min = 56.dp, max = 76.dp), correct = used,
                        textStyle = LearnText.copy(fontSize = 21.sp, lineHeight = 28.sp),
                        enabled = !used, dimmed = used
                    ) { onSelect(option) }
                }
            }
        }
    }
}

// =========================================================================
// 5.7 EchoChoral (M2-1, M2-2, M2-3, và M2-7 ở lần 2)
// =========================================================================

private val FluencyLevels = listOf(
    "Mức 1: Đọc từng tiếng một",
    "Mức 2: Đọc cụm 2 tiếng",
    "Mức 3: Đọc cụm 3–4 tiếng",
    "Mức 4: Đọc theo cụm nghĩa"
)

@Composable
internal fun EchoChoralExercise(
    fluency: FluencyUnit,
    fluencyPass: Int,
    instructions: Map<String, String>,
    size: TextSize,
    speak: (String) -> Unit,
    playSegment: PathSpeechPlayback,
    stopSpeech: () -> Unit,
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

    val overlayOpen = LocalSessionPlaybackBlocked.current
    LaunchedEffect(choralPlaying, subPhase, overlayOpen) {
        if (overlayOpen || subPhase != 2) {
            choralHighlight = -1
            choralPlaying = false
        } else if (choralPlaying) {
            for ((index, chunk) in fluency.chunks.withIndex()) {
                choralHighlight = index
                if (!awaitPathSpeech(chunk, playSegment)) break
            }
            choralHighlight = -1
            choralPlaying = false
        }
    }

    val reportSample = LocalPetSample.current
    val sample = when (subPhase) {
        0 -> fluency.hardWords.firstOrNull()
        1 -> fluency.chunks[chunkIndex]
        2 -> fluency.chunks.joinToString(" ")
        else -> fluency.fresh.takeIf { chosenRubric > 0 }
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
                0 -> SessionPrimaryButton("Đọc theo mẫu") { subPhase = 1; chunkIndex = 0 }
                1 -> SessionPrimaryButton(if (chunkIndex < fluency.chunks.lastIndex) "Cụm tiếp theo" else "Đọc cả đoạn") {
                    if (chunkIndex < fluency.chunks.lastIndex) {
                        chunkIndex++
                        speak(fluency.chunks[chunkIndex])
                    } else {
                        subPhase = 2
                    }
                }
                2 -> SessionPrimaryButton(if (fluencyPass >= 2) "Thử đọc câu mới" else "Xong phần đọc") {
                    choralPlaying = false
                    stopSpeech()
                    if (fluencyPass >= 2) {
                        subPhase = 3
                    } else {
                        onComplete(Observation.SKIP, 0)
                    }
                }
                else -> SessionPrimaryButton("Tiếp", enabled = chosenRubric > 0) {
                    val obs = if (chosenRubric >= 3) Observation.YES else Observation.HELP
                    onComplete(obs, chosenRubric)
                }
            }
        },
        bottom = if (subPhase == 3) {
            {
                AdultTray {
                    FluencyLevels.forEachIndexed { index, label ->
                        val score = index + 1
                        PathActionBtn(label, selected = chosenRubric == score, minHeightDp = 44, flat = true, leftAligned = true) {
                            chosenRubric = score
                            if (score >= 3) effect(Effect.CORRECT) else effect(Effect.RETRY)
                        }
                    }
                }
            }
        } else null
    ) {
        when (subPhase) {
            0 -> fluency.hardWords.forEach { word ->
                StimulusCard(word, size)
                SessionAudioButton("Nghe từ mẫu") { speak(word) }
            }
            1, 2 -> {
                val highlighted = if (subPhase == 1) chunkIndex else choralHighlight
                val passage = buildAnnotatedString {
                    fluency.chunks.forEachIndexed { index, chunk ->
                        if (index != 0) append(' ')
                        val styles = TextLinkStyles(style = SpanStyle(background = if (index == highlighted) Yel else Color.Transparent))
                        withLink(LinkAnnotation.Clickable(index.toString(), styles) {
                            choralPlaying = false
                            choralHighlight = -1
                            chunkIndex = index
                            speak(chunk)
                        }) { append(chunk) }
                    }
                }
                InkCard {
                    Text(passage, style = LearnText, fontSize = size.prompt * (25f / 23f), lineHeight = size.promptLine * 1.25f)
                }
                if (subPhase == 1) {
                    SessionAudioButton("Nghe cụm mẫu") { speak(fluency.chunks[chunkIndex]) }
                } else {
                    SessionAudioButton("Đọc đồng thanh") { choralPlaying = true }
                }
            }
            else -> {
                StimulusCard(fluency.fresh, size)
                if (chosenRubric > 0) {
                    SessionAudioButton("Nghe mẫu câu mới") { speak(fluency.fresh) }
                }
            }
        }
    }
}
