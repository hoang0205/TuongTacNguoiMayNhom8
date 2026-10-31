package vn.edu.uet.learning

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.LearningViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF17685B), secondary = Color(0xFF42665D),
                background = Color(0xFFF5F8F3), surface = Color.White,
                primaryContainer = Color(0xFFD8EDE3)
            )) { LearningApp() }
        }
    }
}

@Composable
private fun LearningApp(vm: LearningViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var speech by remember { mutableStateOf<TextToSpeech?>(null) }
    var speechReady by remember { mutableStateOf(false) }
    DisposableEffect(context, lifecycle) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = speech?.setLanguage(Locale.forLanguageTag("vi-VN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                speechReady = result >= TextToSpeech.LANG_AVAILABLE
            }
        }
        speech = engine
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) engine.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); engine.stop(); engine.shutdown(); speech = null }
    }
    LaunchedEffect(vm.paused, vm.lesson?.id, vm.loggedIn) { speech?.stop() }
    var confirmClose by remember { mutableStateOf(false) }
    var confirmAdvance by remember { mutableStateOf(false) }
    var adultConfirmed by remember { mutableStateOf(false) }
    var childWants by remember { mutableStateOf(false) }
    var showAdult by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = vm.lesson != null) { if (!vm.busy) confirmClose = true }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
            .widthIn(max = 760.dp).padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("MÂY HỌC", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("Mỗi ngày, một bước nhỏ", style = MaterialTheme.typography.bodySmall)
                }
                if (vm.loggedIn) TextButton(onClick = { speech?.stop(); vm.logout() }, enabled = !vm.busy) { Text("Đăng xuất") }
            }
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.error?.let { message ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(message)
                        TextButton(onClick = vm::dismissError) { Text("Đóng thông báo") }
                    }
                }
            }
            when {
                !vm.loggedIn -> Login(vm)
                vm.profile == null -> {
                    Title("Chào người đồng hành!")
                    Text("Chọn một hồ sơ để bắt đầu. Tất cả hồ sơ dưới đây dùng dữ liệu mô phỏng.")
                    vm.profiles.forEach { p ->
                        Card(Modifier.fillMaxWidth().clickable(enabled = !vm.busy) { vm.selectProfile(p) }) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(p.name, style = MaterialTheme.typography.titleLarge)
                                Text(p.description)
                                Text("Mở hồ sơ →", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (vm.profiles.isEmpty()) Text("Tài khoản này chưa có hồ sơ mẫu.")
                }
                vm.lesson != null -> {
                    LessonScreen(vm, onRead = {
                        if (speechReady) {
                            vm.selectPresentationMode("AUDIO")
                            val l = vm.lesson!!
                            speech?.speak(l.content + ". " + l.questions.joinToString(". ") { q -> q.prompt + ". " + q.options.joinToString(". ") },
                                TextToSpeech.QUEUE_FLUSH, null, "lesson")
                        } else Toast.makeText(context, "Hãy cài giọng đọc tiếng Việt trong cài đặt chuyển văn bản thành giọng nói của thiết bị.", Toast.LENGTH_LONG).show()
                    }, onPause = { speech?.stop(); vm.togglePause() }, onClose = { speech?.stop(); confirmClose = true })
                }
                else -> {
                    TextButton(onClick = { vm.logout() }, enabled = !vm.busy) { Text("← Đổi tài khoản / hồ sơ") }
                    Title("Chào ${vm.profile!!.name}!")
                    Text("Hôm nay em muốn khám phá điều gì?")
                    OutlinedButton(onClick = vm::toggleLargeText) { Text(if (vm.largeText) "Chữ lớn: đang bật" else "Bật chữ lớn") }
                    vm.progress?.let { p ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("${p.completedActivities} hoạt động đã hoàn thành", style = MaterialTheme.typography.titleMedium)
                                Text(p.recommendation.childMessage, fontSize = if (vm.largeText) 24.sp else 20.sp)
                                Text(p.recommendation.title)
                                Button(onClick = {
                                    if (p.recommendation.needsAdultConfirmation) {
                                        adultConfirmed = false; childWants = false; confirmAdvance = true
                                    } else vm.lessons.find { it.id == p.recommendation.lessonId }?.let(vm::openLesson)
                                }, enabled = !vm.busy) { Text("Xem bài gợi ý") }
                            }
                        }
                        OutlinedButton(onClick = { showAdult = !showAdult }) { Text(if (showAdult) "Ẩn tiến độ chi tiết" else "Dành cho người lớn: xem tiến độ") }
                        if (showAdult) AdultProgress(p, vm::refresh, vm.busy)
                    }
                    Title("Góc khám phá")
                    Text("Người lớn cùng trẻ lựa chọn mức bài phù hợp.")
                    vm.lessons.forEach { item ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(item.skillLabel + " • " + levelLabel(item.level), color = MaterialTheme.colorScheme.primary)
                                Text(item.title, style = MaterialTheme.typography.titleLarge)
                                Text("${item.questions.size} câu hỏi • Văn bản và nghe đọc")
                                Button(onClick = { vm.openLesson(item) }, enabled = !vm.busy) { Text("Chọn bài") }
                            }
                        }
                    }
                }
            }
            Text("Nguyên mẫu nhóm 8 • Dữ liệu mô phỏng", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
    if (confirmClose) AlertDialog(onDismissRequest = { confirmClose = false }, title = { Text("Rời hoạt động?") },
        text = { Text(if (vm.result != null) "Kết quả đã được máy chủ xác nhận lưu." else if (vm.locked)
            "Lượt gửi chưa nhận được xác nhận. Nên ở lại và gửi lại để biết kết quả. Rời đi sẽ xóa bản nháp trên thiết bị."
            else "Câu trả lời chưa gửi sẽ bị xóa. Em có thể chọn tạm nghỉ để giữ lại.") },
        confirmButton = { TextButton(onClick = { speech?.stop(); vm.closeLesson(); confirmClose = false }) { Text("Rời hoạt động") } },
        dismissButton = { TextButton(onClick = { confirmClose = false }) { Text("Ở lại") } })
    if (confirmAdvance) AlertDialog(onDismissRequest = { confirmAdvance = false }, title = { Text("Cùng chọn bước tiếp theo") },
        text = { Column {
            Text("Gợi ý là lựa chọn thử nghiệm. Em vẫn có thể tiếp tục ở mức hiện tại hoặc tạm nghỉ.")
            CheckRow("Trẻ muốn tiếp tục", childWants) { childWants = !childWants }
            CheckRow("Người lớn xác nhận thử mức mở rộng", adultConfirmed) { adultConfirmed = !adultConfirmed }
        } },
        confirmButton = { TextButton(enabled = childWants && adultConfirmed, onClick = {
            vm.lessons.find { it.id == vm.progress?.recommendation?.lessonId }?.let(vm::openLesson); confirmAdvance = false
        }) { Text("Thử bài mới") } },
        dismissButton = { TextButton(onClick = { confirmAdvance = false }) { Text("Để sau") } })
}

@Composable private fun Login(vm: LearningViewModel) {
    var url by rememberSaveable { mutableStateOf(BuildConfig.API_BASE_URL) }
    var username by rememberSaveable { mutableStateOf("parent") }
    // The password is not saved across process death.
    var password by remember { mutableStateOf("demo12345") }
    Title("Cùng con khám phá")
    Text("Học theo nhịp độ của con. Theo dõi tiến bộ và lựa chọn hoạt động phù hợp.")
    Card {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Đăng nhập người lớn", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Tài khoản") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Mật khẩu") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Địa chỉ máy chủ /api/") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Tài khoản mẫu: parent / demo12345. Địa chỉ mặc định dành cho máy ảo Android.", style = MaterialTheme.typography.bodySmall)
            Button(onClick = { vm.login(url, username, password) }, enabled = !vm.busy && username.isNotBlank() && password.isNotBlank() && url.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Bắt đầu") }
        }
    }
}

@Composable private fun LessonScreen(vm: LearningViewModel, onRead: () -> Unit, onPause: () -> Unit, onClose: () -> Unit) {
    val lesson = vm.lesson!!
    val size = if (vm.largeText) 25.sp else 20.sp
    TextButton(onClick = onClose, enabled = !vm.busy) { Text("← Về góc khám phá") }
    Title(lesson.title)
    Text(lesson.skillLabel + " • " + levelLabel(lesson.level))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = vm::toggleLargeText) { Text(if (vm.largeText) "Chữ lớn: bật" else "Chữ lớn") }
        OutlinedButton(onClick = onPause, enabled = !vm.busy) { Text(if (vm.paused) "Tiếp tục" else "Tạm nghỉ") }
    }
    when {
        vm.paused -> {
            Card { Column(Modifier.padding(24.dp)) { Text("Mình nghỉ một chút nhé!", fontSize = size); Text("Bản nháp được giữ lại. Bấm Tiếp tục khi em sẵn sàng.") } }
        }
        vm.result != null -> {
            val result = vm.result!!
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Đã lưu bài của em!", style = MaterialTheme.typography.headlineSmall)
                    Text("Em trả lời đúng ${result.correct}/${result.total} câu. Mình cùng xem lại nhé.", fontSize = size)
                    result.feedback.forEachIndexed { index, f ->
                        Text("Câu ${index + 1}: ${if (f.correct) "Đúng rồi!" else "Cùng tìm hiểu thêm nhé."}\n${f.explanation}", fontSize = size)
                    }
                    Button(onClick = { vm.closeLesson() }) { Text("Xem tiến độ và bài tiếp theo") }
                }
            }
        }
        else -> {
            Card { Text(lesson.content, Modifier.padding(24.dp), fontSize = size, lineHeight = if (vm.largeText) 38.sp else 31.sp) }
            OutlinedButton(onClick = onRead, enabled = !vm.locked && !vm.busy) { Text("Nghe nội dung và câu hỏi") }
            Text(if (vm.mode == "AUDIO") "Chế độ ghi nhận: nghe kèm văn bản" else "Chế độ ghi nhận: đọc văn bản", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = vm::help, enabled = !vm.locked) { Text("Em cần giúp") }
            if (vm.helped) Text("Em hãy tìm thông tin trong bài, chạm vào một đáp án cho mỗi câu rồi bấm Gửi bài. Em có thể nhờ người lớn đọc lại hướng dẫn.", fontSize = size)
            lesson.questions.forEachIndexed { index, q ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Câu ${index + 1}. ${q.prompt}", fontSize = size, fontWeight = FontWeight.SemiBold)
                        q.options.forEachIndexed { answerIndex, text ->
                            val selected = vm.choices[q.id] == answerIndex
                            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(12.dp))
                                .selectable(selected = selected, enabled = !vm.locked && !vm.busy, role = Role.RadioButton,
                                    onClick = { vm.choose(q.id, answerIndex) }).padding(8.dp)) {
                                RadioButton(selected = selected, onClick = null)
                                Text(text, Modifier.padding(start = 12.dp, top = 10.dp), fontSize = size)
                            }
                        }
                    }
                }
            }
            Text("Người lớn xác nhận mức trợ giúp nội dung", fontWeight = FontWeight.Bold)
            Text("Chữ lớn, nghe đọc và TalkBack là phương tiện tiếp cận, không phải giúp trả lời. Nút Em cần giúp ở đây chỉ hướng dẫn thao tác.", style = MaterialTheme.typography.bodySmall)
            listOf("UNKNOWN" to "Chưa rõ / chưa xác nhận", "NONE" to "Không được gợi ý nội dung hay làm thay", "HINT" to "Có gợi ý nội dung", "ADULT" to "Người lớn giúp trả lời").forEach { (value, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = vm.assistance == value, role = Role.RadioButton,
                    enabled = !vm.locked, onClick = { vm.confirmAssistance(value) }).padding(8.dp)) {
                    RadioButton(selected = vm.assistance == value, onClick = null)
                    Text(label, Modifier.padding(start = 12.dp, top = 10.dp))
                }
            }
            if (vm.locked) Text("Đang giữ nguyên lượt gửi để thử lại an toàn. Chưa có xác nhận lưu thành công.", color = MaterialTheme.colorScheme.error)
            Button(onClick = vm::submit, enabled = vm.canSubmit, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(if (vm.locked) "Gửi lại lượt trước" else "Gửi bài", fontSize = 20.sp) }
        }
    }
}

@Composable private fun AdultProgress(progress: Progress, onRefresh: () -> Unit, busy: Boolean) {
    Card {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tiến độ có bối cảnh", style = MaterialTheme.typography.titleLarge)
            Text("${progress.completedActivities} lượt hoạt động đã lưu • ${progress.allAnswers} câu trả lời")
            Text("${progress.assistedAnswers} câu có trợ giúp nội dung • ${progress.unknownAssistanceAnswers} câu chưa rõ trợ giúp")
            Text("Các nhóm dưới đây chỉ tính lượt trả lời đầu hợp lệ trong 14 ngày. Hoàn thành hoạt động được tính riêng với tỷ lệ đúng.")
            if (progress.metrics.isEmpty()) Text("Chưa có câu đầu hợp lệ để tổng hợp.")
            progress.metrics.forEach { m ->
                HorizontalDivider()
                Text("${m.skillLabel} • ${levelLabel(m.level)} • ${if (m.mode == "AUDIO") "Nghe kèm văn bản" else "Đọc văn bản"}")
                Text("${m.correctAnswers}/${m.validAnswers} câu đúng (${"%.0f".format(m.accuracy * 100)}%)")
            }
            HorizontalDivider()
            Text("Căn cứ gợi ý", fontWeight = FontWeight.Bold)
            Text(progress.recommendation.reason)
            Text("Dữ liệu mẫu không chứng minh hiệu quả học tập hay khả năng chẩn đoán.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onRefresh, enabled = !busy) { Text("Cập nhật tiến độ") }
        }
    }
}

@Composable private fun Title(text: String) { Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
@Composable private fun CheckRow(text: String, checked: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Checkbox, onClick = onClick).padding(vertical = 8.dp)) {
        Checkbox(checked = checked, onCheckedChange = null); Text(text, Modifier.padding(start = 8.dp, top = 8.dp))
    }
}
private fun levelLabel(level: String) = if (level == "BASIC") "Cơ bản" else "Mở rộng"
