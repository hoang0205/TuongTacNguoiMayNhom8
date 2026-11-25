package vn.edu.uet.learning.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

private val sentenceBreak = Regex("(?<=[.!?…])\\s+|\\n+")
private val printedWord = Regex("\\S+")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadingPanel(vm: LearningViewModel, speech: ReadAloud, onRead: (List<String>) -> Unit) {
    val story = vm.lesson ?: return
    StoryPicture(story.id)
    story.source?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Muted) }
    ReadingPassage(story.id, story.content, vm.textSize, vm.ttsEnabled, speech, speech.choice(vm.profile?.id).rate,
        onFollow = { vm.selectPresentationMode("AUDIO") }, onRead = onRead)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadingPassage(
    id: String, content: String, textSize: TextSize, ttsEnabled: Boolean, speech: ReadAloud,
    initialRate: Float, onFollow: () -> Unit, onRead: (List<String>) -> Unit
) {
    val sentences = remember(content) { content.trim().split(sentenceBreak).filter { it.isNotBlank() } }
    var focus by rememberSaveable(id) { mutableStateOf(false) }
    var index by rememberSaveable(id) { mutableIntStateOf(0) }
    var rate by rememberSaveable(id) { mutableFloatStateOf(initialRate) }
    if (!ttsEnabled || sentences.isEmpty()) {
        Text(content, fontSize = textSize.body, lineHeight = textSize.bodyLine)
        return
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectChip("Cả đoạn", !focus) { speech.stop(); focus = false }
        SelectChip("Từng câu", focus) { speech.stop(); focus = true }
    }
    if (!focus) {
        Text(content, fontSize = textSize.body, lineHeight = textSize.bodyLine)
        PrimaryAction("Nghe cả đoạn") { onRead(listOf(content)) }
        return
    }

    val sentence = sentences[index.coerceIn(sentences.indices)]
    val parts = remember(sentence) { printedWord.findAll(sentence).toList() }
    val words = remember(parts) { parts.map { it.value } }
    fun listen(start: Int, single: Boolean) {
        if (speech.follow(words, start, single, rate)) onFollow()
    }
    Eyebrow("Câu ${index + 1} / ${sentences.size}")
    val current = speech.activeWord?.let(parts::getOrNull)
    val text = buildAnnotatedString {
        append(sentence)
        current?.range?.let {
            addStyle(SpanStyle(background = Lilac, color = Ink, textDecoration = TextDecoration.Underline), it.first, it.last + 1)
        }
    }
    if (speech.followAvailable) {
        ClickableText(text = text, style = MaterialTheme.typography.bodyLarge.copy(
            color = Ink, fontSize = textSize.body, lineHeight = textSize.bodyLine),
            onClick = { position ->
                val word = parts.indexOfFirst { position in it.range }
                if (word >= 0) listen(word, true)
            })
        Text("Chạm một tiếng để nghe lại.", style = MaterialTheme.typography.bodySmall, color = Muted)
        PrimaryAction(if (speech.following) "Dừng nghe" else "Nghe từng tiếng") {
            if (speech.following) speech.stop() else listen(0, false)
        }
        Eyebrow("Tốc độ đọc")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SPEECH_RATES.forEach { (value, label) ->
                SelectChip(label, rate == value) { speech.stop(); rate = value }
            }
        }
        if (speech.followFailed) Text("Máy chưa phát được tiếng này. Em có thể thử lại hoặc chọn Cả đoạn.")
    } else {
        Text(sentence, fontSize = textSize.body, lineHeight = textSize.bodyLine)
        Text("Để nghe từng tiếng, hãy bật giọng đọc tiếng Việt trên điện thoại.", color = Muted)
        OutlinedButton(onClick = { onRead(listOf(content)) }) { Text("Nghe cả đoạn") }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(enabled = index > 0, onClick = { speech.stop(); index-- }) { Text("Câu trước") }
        OutlinedButton(enabled = index < sentences.lastIndex, onClick = { speech.stop(); index++ }) { Text("Câu sau") }
    }
}

// Context only: a scene should not reveal count, colour, or sequence answers.
@Composable
private fun StoryPicture(id: String) {
    val scene = when (id) {
        "detail-basic-1" -> "Mưa ngoài sân trường"
        "detail-basic-2", "detail-extended-2", "sequence-basic-2" -> "Góc vườn"
        "sequence-extended-2", "detail-extended-1" -> "Góc sách"
        else -> return
    }
    Canvas(Modifier.fillMaxWidth().height(82.dp).clip(RoundedCornerShape(16.dp)).background(
        if (scene == "Góc vườn") Mint else Lilac).semantics { contentDescription = scene }) {
        val unit = size.height / 80f
        withTransform({ translate(size.width / 2f - 70f * unit, 0f); scale(unit, unit, Offset.Zero) }) {
            when (scene) {
                "Mưa ngoài sân trường" -> {
                    drawRoundRect(Color.White, Offset(34f,23f), Size(72f,17f), androidx.compose.ui.geometry.CornerRadius(9f))
                    drawCircle(Color.White,14f,Offset(60f,23f))
                    drawCircle(Color.White,10f,Offset(78f,22f))
                    for (x in listOf(44f,64f,84f,104f)) drawLine(Purple,Offset(x,46f),Offset(x-5f,57f),2.5f)
                    drawOval(Color(0xFFC7D9E8),Offset(31f,61f),Size(78f,7f))
                }
                "Góc vườn" -> {
                    val leaf = Color(0xFF427B5F)
                    drawOval(Color(0xFFBCD9BD),Offset(30f,59f),Size(80f,9f))
                    drawLine(leaf,Offset(70f,62f),Offset(70f,30f),3f)
                    drawPath(Path().apply { moveTo(70f,48f); quadraticTo(42f,49f,44f,25f); quadraticTo(67f,24f,70f,48f);close() },leaf)
                    drawPath(Path().apply { moveTo(70f,38f); quadraticTo(69f,14f,94f,14f); quadraticTo(94f,34f,70f,38f);close() },Color(0xFF639568))
                }
                else -> {
                    for (side in listOf(-1,1)) {
                        val page = Path().apply { moveTo(70f,27f); quadraticTo(70f+20*side,15f,70f+45*side,22f); lineTo(70f+45*side,57f); quadraticTo(70f+20*side,52f,70f,64f); close() }
                        drawPath(page,Color.White); drawPath(page,Purple,style=Stroke(2f))
                    }
                }
            }
        }
    }
}
