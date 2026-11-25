package vn.edu.uet.learning.ui

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.edu.uet.learning.R

internal enum class BookActivity(val label: String, @DrawableRes val icon: Int? = null) {
    WARM("Khởi động", R.drawable.book_warm),
    READ("Đọc văn bản", R.drawable.book_read),
    ASK("Trả lời câu hỏi", R.drawable.book_ask),
    WORDS("Luyện từ và câu", R.drawable.book_words),
    WRITE("Luyện viết đoạn", R.drawable.book_write),
    APPLY("Vận dụng", R.drawable.book_apply),
    MODEL("Mẫu"),
    HINT("Gợi ý")
}

@Composable
internal fun BookSymbol(activity: BookActivity, modifier: Modifier = Modifier.size(38.dp)) {
    val icon = activity.icon
    if (icon != null) {
        Image(painterResource(icon), contentDescription = null, modifier = modifier)
    } else {
        Box(modifier.background(Peach, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text(if (activity == BookActivity.MODEL) "M:" else "G:", color = Ink, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActivityHeading(activity: BookActivity) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        BookSymbol(activity)
        Text(activity.label, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExploreLibrary(vm: LearningViewModel, speech: ReadAloud) {
    var textbook by rememberSaveable { mutableStateOf(true) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    var legend by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectChip("Bài đọc SGK", textbook) { textbook = true }
        SelectChip("Luyện kỹ năng", !textbook) { textbook = false }
    }
    if (!textbook) {
        LibraryScreen(vm)
        return
    }

    SoftCard(color = Mint) {
        Eyebrow("Kết nối tri thức với cuộc sống")
        Heading("Tiếng Việt 3 · Tập một")
        TextButton(onClick = { legend = true }) { Text("Xem kí hiệu trong sách") }
    }
    bookReadings.forEach { book ->
        if (book.number == 1 || book.number == 9) {
            Text(if (book.number == 1) "Những trải nghiệm thú vị" else "Cổng trường rộng mở",
                Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        }
        Surface(onClick = { selected = book.number }, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp), color = Color.White) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(book.image), null,
                    Modifier.size(width = 80.dp, height = 76.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Eyebrow("Bài ${book.number} · Trang ${book.pages}")
                    Text(book.title, fontSize = vm.textSize.body, lineHeight = vm.textSize.bodyLine,
                        fontWeight = FontWeight.SemiBold)
                }
                LineIcon(Mark.ARROW, Modifier.size(20.dp), Purple)
            }
        }
    }
    if (legend) AlertDialog(onDismissRequest = { legend = false }, title = { Text("Kí hiệu trong sách") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BookActivity.entries.forEach { ActivityHeading(it) }
            }
        }, confirmButton = { TextButton(onClick = { legend = false }) { Text("Đóng") } })

    bookReadings.find { it.number == selected }?.let { book ->
        key(book.number) { BookReader(book, vm, speech, onClose = { selected = null }) }
    }
}

@Composable
private fun BookReader(book: BookReading, vm: LearningViewModel, speech: ReadAloud, onClose: () -> Unit) {
    val context = LocalContext.current
    val size = vm.textSize
    val voice = speech.choice(vm.profile?.id)
    var practice by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    val readingScroll = rememberScrollState()
    val practiceScroll = rememberScrollState()
    val sections = rememberSaveableStateHolder()
    DisposableEffect(speech) { onDispose { speech.stop() } }
    fun back() { if (practice) practice = false else onClose() }

    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Paper) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = ::back) {
                        LineIcon(Mark.BACK, Modifier.size(20.dp))
                        Text(if (practice) "Bài đọc" else "Khám phá")
                    }
                    Spacer(Modifier.weight(1f))
                    Eyebrow("Bài ${book.number} · Trang ${book.pages}")
                }
                HorizontalDivider()
                Column(Modifier.widthIn(max = 760.dp).fillMaxWidth()
                    .verticalScroll(if (practice) practiceScroll else readingScroll).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Heading(book.title)
                    if (practice) {
                        sections.SaveableStateProvider("exercises") {
                            BookExercises(book, size, draft) { draft = it }
                        }
                        PrimaryAction("Về danh sách bài đọc", onClick = onClose)
                    } else {
                        Image(painterResource(book.image), book.imageDescription,
                            Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Fit)
                        SoftCard(color = Mint) {
                            ActivityHeading(BookActivity.WARM)
                            Text(book.warmUp, fontSize = size.body, lineHeight = size.bodyLine)
                        }
                        SoftCard {
                            ActivityHeading(BookActivity.READ)
                            Text(book.author, style = MaterialTheme.typography.bodyMedium, color = Muted)
                            sections.SaveableStateProvider("passage") {
                                ReadingPassage("book-${book.number}", book.passage, size, vm.ttsEnabled, speech,
                                voice.rate, onFollow = {}, onRead = { segments ->
                                    if (!speech.speak(segments, voice)) {
                                        Toast.makeText(context, "Hãy bật giọng đọc tiếng Việt trên thiết bị.",
                                            Toast.LENGTH_LONG).show()
                                    }
                                })
                            }
                        }
                        PrimaryAction("Trả lời câu hỏi") { speech.stop(); practice = true }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookExercises(book: BookReading, size: TextSize, draft: String, onDraft: (String) -> Unit) {
    var answer by rememberSaveable { mutableStateOf<Int?>(null) }
    var hint by rememberSaveable { mutableStateOf(false) }
    var example by rememberSaveable { mutableStateOf(false) }
    SoftCard {
        ActivityHeading(BookActivity.ASK)
        Text(book.question, fontSize = size.prompt, lineHeight = size.promptLine)
        book.answers.forEachIndexed { index, choice ->
            OutlinedButton(onClick = { answer = index }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                if (answer == index && index == book.correct) LineIcon(Mark.CHECK, Modifier.size(20.dp))
                Text(choice, fontSize = size.body, lineHeight = size.bodyLine)
            }
        }
        answer?.let { picked ->
            Text(if (picked == book.correct) "Đúng rồi! ${book.answers[picked]}."
                else "Em vừa chọn “${book.answers[picked]}”. Hãy xem gợi ý rồi thử lại nhé.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontSize = size.body, lineHeight = size.bodyLine)
        }
        TextButton(onClick = { hint = !hint }) {
            BookSymbol(BookActivity.HINT, Modifier.size(32.dp))
            Text(if (hint) "  Ẩn gợi ý" else "  Xem gợi ý")
        }
        if (hint) Text(book.hint, fontSize = size.body, lineHeight = size.bodyLine)
    }
    SoftCard {
        ActivityHeading(BookActivity.WORDS)
        Text(book.languageTask, fontSize = size.body, lineHeight = size.bodyLine)
    }
    SoftCard {
        ActivityHeading(BookActivity.WRITE)
        Text(book.writingTask, fontSize = size.body, lineHeight = size.bodyLine)
        OutlinedTextField(
            value = draft, onValueChange = onDraft, modifier = Modifier.fillMaxWidth(),
            minLines = 2, label = { Text("Bài viết của em") },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = size.body, lineHeight = size.bodyLine)
        )
        TextButton(onClick = { example = !example }) {
            BookSymbol(BookActivity.MODEL, Modifier.size(32.dp))
            Text(if (example) "  Ẩn câu mẫu" else "  Xem câu mẫu")
        }
        if (example) Text(book.example, fontSize = size.body, lineHeight = size.bodyLine)
    }
    SoftCard(color = Mint) {
        ActivityHeading(BookActivity.APPLY)
        Text(book.applyTask, fontSize = size.body, lineHeight = size.bodyLine)
    }
}
