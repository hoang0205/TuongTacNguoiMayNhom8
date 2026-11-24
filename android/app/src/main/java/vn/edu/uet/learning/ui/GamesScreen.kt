package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun GamesLobby(topicIndex: Int, onTopic: (Int) -> Unit, onPlay: (GameKind) -> Unit) {
    SoftCard(color = Lilac) {
        Eyebrow("Tiếng Việt lớp 3 · Tập 1")
        Heading("Chơi cùng tiếng Việt")
        Text("Chọn một chủ điểm rồi thử trò em thích.", style = MaterialTheme.typography.bodyLarge)
    }
    SoftCard {
        Text("Chủ điểm", style = MaterialTheme.typography.titleLarge)
        gameTopics.forEachIndexed { index, topic ->
            SelectChip(topic.title, selected = topicIndex == index) { onTopic(index) }
        }
    }
    GameKind.entries.forEach { kind ->
        val color = when (kind) {
            GameKind.BUILD -> Lilac
            GameKind.CARDS -> Mint
            GameKind.SPELL -> Peach
        }
        SoftCard {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).background(color, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(kind.badge, color = Ink, style = MaterialTheme.typography.titleMedium)
                }
                Column(Modifier.weight(1f)) {
                    Text(kind.label, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${gameTopics[topicIndex].rounds(kind)} ${if (kind == GameKind.CARDS) "thẻ" else "câu"}",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text(kind.description, style = MaterialTheme.typography.bodyLarge)
            PrimaryAction("Chơi ${kind.label.lowercase()}") { onPlay(kind) }
        }
    }
}

@Composable
internal fun GameScreen(topic: GameTopic, kind: GameKind, textSize: TextSize, onExit: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    val count = topic.rounds(kind)
    val scroll = rememberScrollState()
    LaunchedEffect(index) { scroll.scrollTo(0) }

    fun finishRound(earnedPoint: Boolean) {
        if (earnedPoint) score++
        index++
    }

    Column(
        Modifier.widthIn(max = 840.dp).fillMaxSize().verticalScroll(scroll).padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Eyebrow(topic.title)
        if (index == count) {
            SoftCard(color = Lilac) {
                LineIcon(Mark.STAR)
                Heading(if (kind == GameKind.CARDS) "Em đã xem hết thẻ!" else "Em đã hoàn thành!")
                Text(
                    if (kind == GameKind.CARDS) "Em đã chọn “Đã nhớ” cho $score/$count thẻ."
                    else "Em trả lời đúng ngay lần đầu ở $score/$count câu.",
                    style = MaterialTheme.typography.bodyLarge
                )
                PrimaryAction("Chơi lại") { score = 0; index = 0 }
                GameAction("Chọn trò khác", onClick = onExit)
            }
        } else {
            Pill("${if (kind == GameKind.CARDS) "Thẻ" else "Câu"} ${index + 1}/$count")
            key(index) {
                when (kind) {
                    GameKind.BUILD -> BuildRound(topic.puzzles[index], textSize, ::finishRound)
                    GameKind.CARDS -> CardRound(topic.cards[index], textSize, ::finishRound)
                    GameKind.SPELL -> SpellRound(topic.spelling[index], textSize, ::finishRound)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildRound(puzzle: WordPuzzle, size: TextSize, onNext: (Boolean) -> Unit) {
    var selection by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var hadMistake by rememberSaveable { mutableStateOf(false) }
    var solved by rememberSaveable { mutableStateOf(false) }

    SoftCard {
        Eyebrow("Chạm các mảnh để ghép từ")
        GamePrompt(puzzle.clue, size)
        Surface(shape = RoundedCornerShape(16.dp), color = Lilac, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (selection.isEmpty()) "Từ em ghép sẽ hiện ở đây" else selection.joinToString(" ") { puzzle.pieces[it] },
                Modifier.padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite },
                fontSize = size.body, lineHeight = size.bodyLine
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            puzzle.pieces.forEachIndexed { index, piece ->
                GameAction(
                    piece,
                    enabled = !solved && index !in selection && selection.size < puzzle.answer.size,
                    size = size
                ) {
                    selection = ArrayList(selection + index)
                    feedback = null
                }
            }
        }
        feedback?.let { GameFeedback(it, solved) }
        if (solved) {
            PrimaryAction("Tiếp tục") { onNext(!hadMistake) }
        } else {
            GameAction("Bỏ mảnh cuối", enabled = selection.isNotEmpty()) {
                selection = ArrayList(selection.dropLast(1))
                feedback = null
            }
            PrimaryAction("Kiểm tra", enabled = selection.size == puzzle.answer.size) {
                solved = selection.map { puzzle.pieces[it] } == puzzle.answer
                if (solved) {
                    feedback = "Đúng rồi! Em đã ghép được “${puzzle.answer.joinToString(" ")}”."
                } else {
                    hadMistake = true
                    feedback = "Em thử bỏ mảnh cuối và sắp xếp lại nhé."
                }
            }
        }
    }
}

@Composable
private fun CardRound(card: WordCard, size: TextSize, onNext: (Boolean) -> Unit) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    SoftCard(color = Mint) {
        Eyebrow(if (revealed) "Nghĩa của từ" else "Em biết từ này chưa?")
        GamePrompt(card.word, size)
        if (revealed) {
            Column(
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(card.meaning, fontSize = size.body, lineHeight = size.bodyLine)
                Text(card.example, fontSize = size.body, lineHeight = size.bodyLine, color = Ink)
            }
            PrimaryAction("Đã nhớ") { onNext(true) }
            GameAction("Cần ôn thêm") { onNext(false) }
        } else {
            PrimaryAction("Lật thẻ") { revealed = true }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpellRound(puzzle: SpellingPuzzle, size: TextSize, onNext: (Boolean) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    var hadMistake by rememberSaveable { mutableStateOf(false) }
    val solved = chosen == puzzle.missing

    SoftCard {
        Eyebrow("Chọn chữ điền vào chỗ trống")
        GamePrompt(if (solved) puzzle.sentence.replace("__", puzzle.missing) else puzzle.sentence, size)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            puzzle.choices.forEach { option ->
                GameAction(option, enabled = !solved, size = size) {
                    chosen = option
                    if (option != puzzle.missing) hadMistake = true
                }
            }
        }
        if (solved) {
            GameFeedback("Đúng rồi! ${puzzle.explanation}", true)
            PrimaryAction("Tiếp tục") { onNext(!hadMistake) }
        } else if (chosen != null) {
            GameFeedback("“$chosen” chưa đúng. Em chọn chữ khác nhé.", false)
        }
    }
}

@Composable
private fun GamePrompt(text: String, size: TextSize) {
    Text(text, fontSize = size.prompt, lineHeight = size.promptLine, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun GameAction(text: String, enabled: Boolean = true, size: TextSize? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.widthIn(min = 56.dp).heightIn(min = 52.dp),
        border = BorderStroke(1.dp, if (enabled) Purple else Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
    ) {
        if (size == null) Text(text) else Text(text, fontSize = size.body, lineHeight = size.bodyLine)
    }
}

@Composable
private fun GameFeedback(text: String, correct: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(14.dp),
        color = if (correct) Mint else Peach,
        contentColor = Ink
    ) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyLarge)
    }
}
