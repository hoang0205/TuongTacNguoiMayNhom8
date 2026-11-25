package vn.edu.uet.learning.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
internal fun GameScreen(topic: GameTopic, kind: GameKind, textSize: TextSize, reduceMotion: Boolean = false, onExit: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var practice by rememberSaveable(topic.title, kind) { mutableStateOf(true) }
    var celebrating by remember(topic.title, kind, practice, index) { mutableStateOf(false) }
    val celebrate = { if (!reduceMotion) celebrating = true }
    val count = topic.rounds(kind)
    val scroll = rememberScrollState()
    LaunchedEffect(practice, index) { scroll.scrollTo(0) }

    fun finishRound(earnedPoint: Boolean) {
        if (earnedPoint) score++
        index++
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 840.dp).fillMaxSize().verticalScroll(scroll).padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Eyebrow(topic.title)
            if (practice) {
                Heading("Thử một lượt")
                Text("Lượt này để em làm quen.", color = Muted)
                GameAction("Bỏ qua hướng dẫn") { practice = false }
                when (kind) {
                    GameKind.BUILD -> BuildRound(
                        WordPuzzle("Chạm “bút”, rồi chạm “chì”.", listOf("bút", "chì"), listOf("chì", "bút")), textSize, celebrate
                    ) { practice = false }
                    GameKind.CARDS -> CardRound(
                        WordCard("Đôi bạn", "Hai người bạn.", "Đôi bạn cùng đọc sách."), textSize, reduceMotion
                    ) { practice = false }
                    GameKind.SPELL -> SpellRound(
                        SpellingPuzzle("Chọn chữ b để điền vào “__ông hoa”.", listOf("d", "b"), "b", "Em vừa ghép được “bông hoa”."), textSize, celebrate
                    ) { practice = false }
                }
            } else if (kind == GameKind.CARDS) {
                FlashDeck(topic.cards, textSize, reduceMotion, onExit) { scroll.scrollTo(0) }
            } else if (index == count) {
                SoftCard(color = Lilac) {
                    LineIcon(Mark.STAR)
                    Heading("Em đã hoàn thành!")
                    Text(
                        "Em trả lời đúng ngay lần đầu ở $score/$count câu.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    PrimaryAction("Chơi lại") { score = 0; index = 0 }
                    GameAction("Chọn trò khác", onClick = onExit)
                }
            } else {
                Pill("Câu ${index + 1}/$count")
                key(index) {
                    when (kind) {
                        GameKind.BUILD -> BuildRound(topic.puzzles[index], textSize, celebrate, ::finishRound)
                        GameKind.CARDS -> Unit // Handled by FlashDeck above.
                        GameKind.SPELL -> SpellRound(topic.spelling[index], textSize, celebrate, ::finishRound)
                    }
                }
            }
        }
        if (celebrating) {
            EdgeFireworks(Modifier.matchParentSize()) { celebrating = false }
        }
    }
}

private val fireworkColors = listOf(Purple, Color(0xFF309181), Color(0xFFE69736), Color(0xFFDC7291))

@Composable
private fun EdgeFireworks(modifier: Modifier, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(900, easing = LinearEasing))
        onFinished()
    }
    Canvas(modifier) {
        val reach = minOf(size.width * 0.13f, 52.dp.toPx())
        val rise = minOf(size.height * 0.18f, 96.dp.toPx())
        val time = progress.value
        if (time <= 0f || time >= 1f) return@Canvas

        repeat(2) { side ->
            val edge = if (side == 0) 0f else size.width
            val direction = if (side == 0) 1f else -1f
            val baseY = size.height * 0.60f
            fun launchPoint(t: Float) = Offset(
                edge + direction * reach * t,
                baseY - rise * t * (2f - t)
            )

            if (time < 0.32f) {
                val t = time / 0.32f
                drawLine(
                    fireworkColors[side], launchPoint((t - 0.22f).coerceAtLeast(0f)), launchPoint(t),
                    strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
                )
            } else {
                val t = (time - 0.32f) / 0.68f
                val spread = t * (2f - t)
                val center = launchPoint(1f) + Offset(0f, 14.dp.toPx() * t * t)
                repeat(12) { ray ->
                    val angle = (ray + 0.25) * PI / 6
                    val radius = reach * (if (ray % 2 == 0) 0.94f else 0.65f)
                    val vector = Offset(direction * cos(angle).toFloat(), sin(angle).toFloat()) * radius
                    drawLine(
                        fireworkColors[(ray + side) % fireworkColors.size],
                        center + vector * (spread * 0.76f), center + vector * spread,
                        strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round, alpha = 1f - t
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildRound(puzzle: WordPuzzle, size: TextSize, onCorrect: () -> Unit, onNext: (Boolean) -> Unit) {
    var selection by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var hadMistake by rememberSaveable { mutableStateOf(false) }
    var solved by rememberSaveable { mutableStateOf(false) }

    SoftCard {
        Eyebrow("Chạm các mảnh để ghép từ")
        GamePrompt(puzzle.clue, size)
        Surface(shape = RoundedCornerShape(16.dp), color = Lilac, modifier = Modifier.fillMaxWidth()) {
            FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selection.isEmpty()) Text("Chạm các mảnh bên dưới", fontSize = size.body)
                selection.forEach { index ->
                    OutlinedButton(
                        onClick = { selection = ArrayList(selection - index); feedback = null },
                        enabled = !solved,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(puzzle.pieces[index], fontSize = size.body) }
                }
            }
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
                    onCorrect()
                    feedback = "Đúng rồi! Em đã ghép được “${puzzle.answer.joinToString(" ")}”."
                } else {
                    hadMistake = true
                    val wrong = selection.indices.first { puzzle.pieces[selection[it]] != puzzle.answer[it] }
                    feedback = "Mảnh thứ ${wrong + 1} chưa khớp. Chạm vào mảnh đã ghép để bỏ và chọn lại nhé."
                }
            }
        }
    }
}

@Composable
private fun FlashDeck(
    cards: List<WordCard>,
    size: TextSize,
    reduceMotion: Boolean,
    onExit: () -> Unit,
    scrollToTop: suspend () -> Unit
) {
    var order by rememberSaveable { mutableStateOf(ArrayList(cards.indices.toList())) }
    var position by rememberSaveable { mutableIntStateOf(0) }
    var rated by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    var known by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    var finished by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(position, finished) { scrollToTop() }

    fun restart(indices: List<Int>) {
        order = ArrayList(indices)
        rated = arrayListOf()
        position = 0
        finished = false
    }
    if (finished) {
        val review = cards.indices.filterNot { it in known }
        SoftCard(color = Mint) {
            Heading("Em đã ôn xong lượt này!")
            Text("Đã nhớ ${known.size}/${cards.size} thẻ", fontSize = size.body)
            if (review.isNotEmpty()) {
                PrimaryAction("Ôn lại ${review.size} thẻ cần luyện") { restart(review) }
            }
            GameAction("Trộn thẻ và học lại") {
                known = arrayListOf()
                restart(cards.indices.shuffled())
            }
            GameAction("Chọn trò khác", onClick = onExit)
        }
        return
    }

    val id = order[position]
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Eyebrow("Thẻ ${position + 1}/${order.size}")
        Text("Đã ôn ${rated.size}/${order.size}", color = Muted)
    }
    LinearProgressIndicator(progress = { rated.size.toFloat() / order.size }, modifier = Modifier.fillMaxWidth())
    key(id) {
        CardRound(cards[id], size, reduceMotion) { remembered ->
            known = ArrayList(if (remembered) (known + id).distinct() else known - id)
            rated = ArrayList((rated + id).distinct())
            val next = (1..order.size).map { (position + it) % order.size }.firstOrNull { order[it] !in rated }
            if (next == null) finished = true else position = next
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        GameAction("Thẻ trước", enabled = position > 0) { position-- }
        GameAction("Thẻ sau", enabled = position < order.lastIndex) { position++ }
    }
}

@Composable
private fun CardRound(card: WordCard, size: TextSize, reduceMotion: Boolean, onNext: (Boolean) -> Unit) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val angle by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 240),
        label = "Lật thẻ"
    )
    val back = if (reduceMotion) revealed else angle >= 90f
    Surface(
        onClick = { revealed = !revealed },
        modifier = if (reduceMotion) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().graphicsLayer {
            rotationY = if (back) angle - 180f else angle
            cameraDistance = 14f * density
        },
        shape = RoundedCornerShape(24.dp),
        color = if (back) Mint else Lilac,
        contentColor = Ink
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 224.dp).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Eyebrow(if (back) "Mặt sau · Nghĩa của từ" else "Mặt trước · Từ vựng")
            Text(card.word, fontSize = size.prompt, lineHeight = size.promptLine,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (back) {
                Text(card.meaning, fontSize = size.body, lineHeight = size.bodyLine, textAlign = TextAlign.Center)
                Text(card.example, fontSize = size.body, lineHeight = size.bodyLine, textAlign = TextAlign.Center)
            }
            Text(if (back) "Chạm để xem lại từ" else "Chạm vào thẻ để lật",
                style = MaterialTheme.typography.bodyMedium, color = Ink)
        }
    }
    if (revealed) {
        PrimaryAction("Đã nhớ") { onNext(true) }
        GameAction("Cần ôn thêm") { onNext(false) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpellRound(puzzle: SpellingPuzzle, size: TextSize, onCorrect: () -> Unit, onNext: (Boolean) -> Unit) {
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
                    if (option == puzzle.missing) onCorrect() else hadMistake = true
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
