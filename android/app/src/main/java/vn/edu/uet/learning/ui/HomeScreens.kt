package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.edu.uet.learning.BuildConfig
import vn.edu.uet.learning.data.*

@Composable internal fun ErrorBanner(vm: LearningViewModel) {
    vm.error?.let { message ->
        SoftCard(color = MaterialTheme.colorScheme.errorContainer) {
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = vm::dismissError) { Text("Đóng thông báo") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun LoginScreen(vm: LearningViewModel) {
    val context = LocalContext.current
    val prefs = remember(context) { ConnectionPrefs(context) }
    val scope = rememberCoroutineScope()
    var url by rememberSaveable { mutableStateOf(prefs.serverUrl()) }
    var username by rememberSaveable { mutableStateOf(prefs.username()) }
    var password by remember { mutableStateOf(if (prefs.username() == "parent") "demo12345" else "") }
    var confirmPassword by remember { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("PARENT") }
    var registerMode by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var connection by rememberSaveable { mutableStateOf(false) }
    var discovering by remember { mutableStateOf(false) }
    var discoveryNote by remember { mutableStateOf<String?>(null) }

    // On a real phone with no saved URL yet, try discovering the backend in the same Wi-Fi once.
    LaunchedEffect(Unit) {
        val isEmulator = android.os.Build.FINGERPRINT.contains("generic", true) ||
            android.os.Build.MODEL.contains("Emulator", true) ||
            android.os.Build.MODEL.contains("Android SDK built for", true)
        if (!prefs.hasSavedUrl() && !isEmulator) {
            discovering = true
            val found = ServerDiscovery.findInLan()
            discovering = false
            if (found != null) {
                url = found
                prefs.saveUrl(found)
                discoveryNote = "Đã tự tìm thấy máy chủ trong Wi-Fi: $found"
            }
        }
    }

    fun scanLan() {
        if (discovering) return
        scope.launch {
            discovering = true
            discoveryNote = "Đang tìm máy chủ trong cùng Wi-Fi…"
            val found = ServerDiscovery.findInLan()
            discovering = false
            if (found != null) {
                url = found
                prefs.saveUrl(found)
                discoveryNote = "Đã tìm thấy máy chủ: $found"
            } else {
                discoveryNote = "Chưa thấy máy chủ trong Wi-Fi. Kiểm tra backend đang chạy cùng mạng hoặc nhập IP thủ công."
            }
        }
    }

    SoftCard(color = Lilac) {
        Eyebrow("Một hành trình nhỏ, nhiều khám phá")
        Text("Học theo cách\ncủa con.", style = MaterialTheme.typography.headlineLarge)
        Text("Đọc, lắng nghe và khám phá.\nMỗi bước tiến đều đáng được ghi nhận.", color = Muted)
        StudyArtwork()
    }
    SoftCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip("Đăng nhập", !registerMode) { registerMode = false; vm.dismissError() }
            SelectChip("Đăng ký tài khoản", registerMode) {
                if (!registerMode) {
                    if (username == "parent" && password == "demo12345") { username = ""; password = "" }
                    confirmPassword = ""
                }
                registerMode = true; vm.dismissError()
            }
        }
        Text(if (registerMode) "Tạo tài khoản người lớn" else "Chào người đồng hành!", style = MaterialTheme.typography.titleLarge)
        Text(if (registerMode) "Đăng ký tài khoản phụ huynh hoặc giáo viên để bắt đầu sử dụng."
            else "Đăng nhập để cùng con bắt đầu buổi học.", color = Muted)
        if (registerMode) {
            OutlinedTextField(displayName, { displayName = it.take(40) }, label = { Text("Tên hiển thị (không bắt buộc)") },
                placeholder = { Text("Ví dụ: Mẹ bé Na") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        }
        OutlinedTextField(username, { username = it }, label = { Text("Tên đăng nhập") },
            placeholder = { if (registerMode) Text("3–32 ký tự, không dấu cách") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Mật khẩu") },
            placeholder = { if (registerMode) Text("Ít nhất 6 ký tự") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Ẩn" else "Hiện") } })
        if (registerMode) {
            OutlinedTextField(confirmPassword, { confirmPassword = it }, label = { Text("Nhập lại mật khẩu") },
                modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                isError = confirmPassword.isNotEmpty() && confirmPassword != password)
            if (confirmPassword.isNotEmpty() && confirmPassword != password) {
                Text("Mật khẩu nhập lại chưa khớp.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text("Vai trò", style = MaterialTheme.typography.bodySmall, color = Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("Phụ huynh", role == "PARENT") { role = "PARENT" }
                SelectChip("Giáo viên", role == "TEACHER") { role = "TEACHER" }
            }
            val canRegister = !vm.busy && username.trim().length >= 3 && password.length >= 6 && confirmPassword == password && url.isNotBlank()
            PrimaryAction(if (vm.busy) "Đang tạo tài khoản…" else "Tạo tài khoản và bắt đầu", canRegister) {
                vm.register(url, username, password, displayName, role) { prefs.save(url, username) }
            }
        } else {
            PrimaryAction(if (vm.busy) "Đang kết nối…" else "Cùng con bắt đầu", !vm.busy && username.isNotBlank() && password.isNotBlank() && url.isNotBlank()) {
                vm.login(url, username, password) { prefs.save(url, username) }
            }
        }
        discoveryNote?.let { note ->
            Text(note, style = MaterialTheme.typography.bodySmall, color = Purple)
        }
        TextButton(onClick = { connection = !connection }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            LineIcon(Mark.SETTINGS, Modifier.size(18.dp), Muted); Spacer(Modifier.width(8.dp))
            Text(if (connection) "Ẩn cài đặt kết nối" else "Cài đặt kết nối", color = Muted)
        }
        if (connection) {
            OutlinedButton(onClick = ::scanLan, enabled = !discovering && !vm.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(15.dp)) {
                Text(if (discovering) "Đang tìm máy chủ trong Wi-Fi…" else "Tự tìm máy chủ trong Wi-Fi")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("Máy ảo", url == BuildConfig.API_BASE_URL) { url = BuildConfig.API_BASE_URL; prefs.saveUrl(url) }
                SelectChip("USB (127.0.0.1)", url == "http://127.0.0.1:8081/api/") { url = "http://127.0.0.1:8081/api/"; prefs.saveUrl(url) }
            }
            OutlinedTextField(url, { url = it; prefs.saveUrl(it) }, label = { Text("Địa chỉ máy chủ /api/") },
                modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
            Text("Địa chỉ được tự động lưu cho các lần mở sau. Tài khoản mẫu: parent / demo12345 hoặc teacher / demo12345.",
                style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

// Second line of a profile card: demo profiles are marked as such instead of showing internal notes.
@Composable internal fun ProfileSubtitle(p: LearnerProfile) {
    if(p.simulated) Pill("Hồ sơ mẫu",Paper,Muted)
    else Text(p.description,style=MaterialTheme.typography.bodySmall,color=Muted)
}

@Composable internal fun ProfilesScreen(vm: LearningViewModel, onAdd: () -> Unit) {
    Heading("Hôm nay,\nai sẽ cùng học?")
    Text("Chọn hồ sơ của con để tiếp tục hành trình.",color=Muted)
    vm.profiles.forEachIndexed { index,p ->
        Surface(onClick={vm.selectProfile(p)},enabled=!vm.busy,shape=RoundedCornerShape(24.dp),color=Color.White,border=BorderStroke(1.dp,Line),modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.padding(20.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                Avatar(avatarIndex(p,index))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text(p.name,style=MaterialTheme.typography.titleLarge)
                    ProfileSubtitle(p)
                }
                LineIcon(Mark.ARROW)
            }
        }
    }
    if(vm.profiles.isEmpty()) Text("Tài khoản này chưa có hồ sơ học tập. Bấm \"Thêm hồ sơ cho con\" để bắt đầu.",color=Muted)
    OutlinedButton(onClick=onAdd,enabled=!vm.busy,modifier=Modifier.fillMaxWidth().heightIn(min=56.dp),shape=RoundedCornerShape(18.dp)) {
        LineIcon(Mark.PERSON,Modifier.size(20.dp));Spacer(Modifier.width(10.dp));Text("Thêm hồ sơ cho con")
    }
}

@Composable internal fun HomeScreen(vm: LearningViewModel, onRecommend: () -> Unit, onLibrary: () -> Unit) {
    val progress=vm.progress
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Avatar(avatarIndex(vm.profile,vm.profiles.indexOfFirst { it.id==vm.profile?.id }.coerceAtLeast(0)))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text("Chào, ${vm.profile?.name}!",style=MaterialTheme.typography.titleLarge)
            Text("Hôm nay mình học gì nhỉ?",color=Muted)
        }
    }
    val suggestion = progress?.recommendation
    val canOpen = suggestion != null && vm.lessons.any { it.id == suggestion.lessonId }
    if (canOpen && suggestion != null) {
        SoftCard(color = Lilac) {
            Eyebrow("Bài đọc hôm nay")
            Text(suggestion.title, style = MaterialTheme.typography.headlineMedium)
            Text(suggestion.childMessage, fontSize = vm.textSize.message)
            PrimaryAction("Mở bài đọc", !vm.busy, onRecommend)
        }
    }
    OutlinedButton(onClick = onLibrary, enabled = !vm.busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        LineIcon(Mark.BOOK)
        Spacer(Modifier.width(10.dp))
        Text(if (canOpen) "Chọn bài khác" else "Chọn bài đọc")
    }
    progress?.lessons?.let { results -> Journey(vm.lessons, results.map { it.lessonId }.toSet()) }
}

// Each lesson done at least once lights one station. Only the child's own path: no streaks, no comparison (F2).
@Composable private fun Journey(lessons:List<Lesson>,done:Set<String>) {
    val count=lessons.count { it.id in done }
    SoftCard {
        Eyebrow("Chặng đường của em",skillInk("SEQUENCE"))
        Text("Em đã đi qua $count/${lessons.size} bài",style=MaterialTheme.typography.titleMedium)
        // Read once as the sentence above; the stations repeat it as a picture, with a tick so colour is not needed.
        // Rows are cut by hand so a connector never dangles at the start of a wrapped row.
        BoxWithConstraints(Modifier.clearAndSetSemantics{}) {
            val dot=30.dp*LocalDensity.current.fontScale.times(.8f).coerceAtLeast(1f)
            val gap=10.dp
            val perRow=((maxWidth+gap)/(dot+gap)).toInt().coerceAtLeast(1)
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                lessons.chunked(perRow).forEachIndexed { r,row ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        row.forEachIndexed { i,lesson ->
                            val lit=lesson.id in done
                            if(i>0) Box(Modifier.width(gap).height(3.dp).background(if(lit) skillInk("SEQUENCE") else Line))
                            Box(Modifier.size(dot).background(if(lit) Mint else Color.White,CircleShape)
                                .border(if(lit) 2.dp else 1.dp,if(lit) skillInk("SEQUENCE") else Line,CircleShape),contentAlignment=Alignment.Center) {
                                if(lit) LineIcon(Mark.CHECK,Modifier.size(16.dp),skillInk("SEQUENCE"))
                                else Text("${r*perRow+i+1}",style=MaterialTheme.typography.bodySmall,color=Muted)
                            }
                        }
                    }
                }
            }
        }
        Text(when(count) {
            0 -> "Mỗi bài em học xong sẽ thắp sáng một trạm."
            lessons.size -> "Em đã đi hết chặng đường. Học lại bài nào cũng được nhé!"
            else -> "Còn ${lessons.size-count} trạm nữa. Em cứ đi theo nhịp của mình nhé."
        },style=MaterialTheme.typography.bodySmall,color=Muted)
    }
}

@Composable internal fun StatCard(value:String,label:String,mark:Mark,color:Color,modifier:Modifier) {
    SoftCard(modifier,color) {
        LineIcon(mark,color=Ink)
        Text(value,style=MaterialTheme.typography.headlineMedium)
        Text(label,style=MaterialTheme.typography.bodySmall,color=Ink)
    }
}

@Composable internal fun SectionTitle(title:String,action:String?=null,onAction:()->Unit={}) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
        if(action!=null) TextButton(onClick=onAction) { Text(action) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun LibraryScreen(vm:LearningViewModel) {
    val goalSkill=vm.settings?.goalSkill
    val goalLevel=vm.settings?.goalLevel
    // Opens on the profile's goal when one is set; the child can still pick any filter.
    var skill by rememberSaveable { mutableStateOf(goalSkill ?: "ALL") }
    var level by rememberSaveable { mutableStateOf(goalLevel ?: "ALL") }
    Text("Cùng người lớn chọn một bài vừa sức với em.",color=Muted)
    if((goalSkill!=null || goalLevel!=null) && skill==(goalSkill ?: "ALL") && level==(goalLevel ?: "ALL")) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Đang lọc theo mục tiêu của em.",Modifier.weight(1f),style=MaterialTheme.typography.bodySmall,color=Muted)
            TextButton(onClick={skill="ALL";level="ALL"}) { Text("Xem mọi bài") }
        }
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        (listOf("ALL" to "Mọi kỹ năng")+SKILL_NAMES).forEach { (id,label) -> SelectChip(label,skill==id) { skill=id } }
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "Mọi mức bài","BASIC" to "Cơ bản","EXTENDED" to "Mở rộng").forEach { (id,label) -> SelectChip(label,level==id) { level=id } }
    }
    val filtered=vm.lessons.filter{(skill=="ALL" || it.skill==skill)&&(level=="ALL" || it.level==level)}
    Text("${filtered.size} bài học",style=MaterialTheme.typography.bodySmall,color=Muted)
    LessonGrid(filtered,vm.progress,vm.busy,vm::openLesson)
    if(filtered.isEmpty()) SoftCard { Text("Chưa có bài ở lựa chọn này. Em thử chọn kỹ năng khác nhé.") }
}

@Composable private fun LessonGrid(lessons:List<Lesson>,progress:Progress?,busy:Boolean,onOpen:(Lesson)->Unit) {
    val results=progress?.lessons?.associateBy{it.lessonId}
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns=if(maxWidth>=600.dp) 2 else 1
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            lessons.chunked(columns).forEach { row ->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    row.forEach { lesson -> LessonCard(lesson,results?.let{it[lesson.id] ?: NOT_DONE},busy,Modifier.weight(1f)){onOpen(lesson)} }
                    if(row.size<columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// Marks a lesson the profile has not done yet, as opposed to null: no progress loaded.
private val NOT_DONE=LessonResult("",0,0,0)

// A done lesson shows its latest score in a ring on the right, e.g. "2/3", in the colours of the lesson's skill icon
// whatever the score: a low score is not shown as a warning.
@Composable private fun LessonCard(lesson:Lesson,result:LessonResult?,busy:Boolean,modifier:Modifier,onClick:()->Unit) {
    Surface(onClick=onClick,enabled=!busy,modifier=modifier,shape=RoundedCornerShape(22.dp),color=Color.White,border=BorderStroke(1.dp,Line)) {
        Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(54.dp).background(skillColor(lesson.skill),RoundedCornerShape(17.dp)),contentAlignment=Alignment.Center) {
                LineIcon(if(lesson.skill=="SEQUENCE") Mark.ARROW else if(lesson.skill=="MAIN_IDEA") Mark.STAR else Mark.BOOK,color=skillInk(lesson.skill))
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(skillName(lesson.skill) ?: lesson.skillLabel,style=MaterialTheme.typography.bodySmall,color=skillInk(lesson.skill))
                Text(lesson.title,style=MaterialTheme.typography.titleMedium)
                Text("${levelLabel(lesson.level)} · ${lesson.questions.size} câu hỏi",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
            if(result!=null && result.attempts>0) Box(Modifier.size(48.dp).background(skillColor(lesson.skill),CircleShape).border(1.5.dp,skillInk(lesson.skill),CircleShape)
                .clearAndSetSemantics{contentDescription="Đã làm, ${result.correct} trên ${result.total} câu đúng"},contentAlignment=Alignment.Center) {
                Text("${result.correct}/${result.total}",style=MaterialTheme.typography.labelLarge,color=skillInk(lesson.skill),fontWeight=FontWeight.Bold)
            }
        }
    }
}

@Composable internal fun ProgressScreen(progress:Progress?,busy:Boolean,onRefresh:()->Unit,forTeacher:Boolean=false,onSettings:(()->Unit)?=null) {
    Text(if(forTeacher) "Kết quả theo kỹ năng để giáo viên nắm tình hình của học sinh." else "Hiểu cách con học, cùng con chọn bước tiếp theo.",color=Muted)
    if(onSettings!=null) OutlinedButton(onClick=onSettings,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=RoundedCornerShape(16.dp)) {
        LineIcon(Mark.SETTINGS,Modifier.size(20.dp));Spacer(Modifier.width(10.dp));Text("Hồ sơ và cài đặt của con")
    }
    if(progress==null) { Text("Chưa tải được tiến độ.");OutlinedButton(onClick=onRefresh,enabled=!busy){Text("Thử tải lại")};return }
    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        StatCard("${progress.completedActivities}","lượt hoạt động đã lưu",Mark.BOOK,Lilac,Modifier.weight(1f))
        StatCard("${progress.allAnswers}","câu trả lời đã ghi nhận",Mark.CHART,Mint,Modifier.weight(1f))
    }
    SoftCard {
        Text("Kết quả theo kỹ năng",style=MaterialTheme.typography.titleLarge)
        Text("Chỉ tính lượt trả lời đầu hợp lệ trong 14 ngày; tách riêng mức bài và cách tiếp nhận nội dung.",style=MaterialTheme.typography.bodySmall,color=Muted)
        if(progress.metrics.isEmpty()) Text("Chưa có câu đầu hợp lệ. Tiến độ sẽ xuất hiện sau khi con học và mức trợ giúp được xác nhận.",color=Muted)
        progress.metrics.forEach { m ->
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(skillName(m.skill) ?: m.skillLabel,Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                    Text("${m.correctAnswers}/${m.validAnswers}",color=skillInk(m.skill),fontWeight=FontWeight.Bold)
                }
                LinearProgressIndicator(progress={m.accuracy.toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(8.dp),color=skillInk(m.skill),trackColor=skillColor(m.skill),strokeCap=androidx.compose.ui.graphics.StrokeCap.Round)
                Text("${levelLabel(m.level)} · ${if(m.mode=="AUDIO") "Nghe kèm văn bản" else "Đọc văn bản"} · ${"%.0f".format(java.util.Locale.forLanguageTag("vi-VN"),m.accuracy*100)}% đúng",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
        }
    }
    SoftCard(color=Lilac) {
        Eyebrow("Vì sao có gợi ý này?")
        Text(progress.recommendation.title,style=MaterialTheme.typography.titleLarge)
        Text(progress.recommendation.reason,color=Color(0xFF5E577C))
    }
    val recent=progress.recentSubmissions.orEmpty()
    if(recent.isNotEmpty()) {
        var showAll by rememberSaveable { mutableStateOf(false) }
        val visible=if(showAll) recent else recent.take(5)
        SoftCard {
            Text("Lịch sử làm bài gần đây",style=MaterialTheme.typography.titleLarge)
            Text("Ghi nhận mới nhất ở trên cùng để người lớn xem chi tiết từng lần học.",style=MaterialTheme.typography.bodySmall,color=Muted)
            visible.forEachIndexed { idx, item ->
                if(idx>0) HorizontalDivider(color=Line)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text(item.lessonTitle,fontWeight=FontWeight.SemiBold)
                        Text("${skillName(item.skill) ?: item.skill} · ${levelLabel(item.level)} · ${if(item.mode=="AUDIO") "Nghe" else "Đọc"}",
                            style=MaterialTheme.typography.bodySmall,color=Muted)
                        Text("${assistanceLabel(item.assistance)} · ${formatSubmissionTime(item.createdAt)}",
                            style=MaterialTheme.typography.bodySmall,color=Muted)
                    }
                    Box(Modifier.background(skillColor(item.skill),RoundedCornerShape(12.dp)).padding(horizontal=12.dp,vertical=6.dp)) {
                        Text("${item.correct}/${item.total}",color=skillInk(item.skill),fontWeight=FontWeight.Bold)
                    }
                }
            }
            if(recent.size>5) TextButton(onClick={showAll=!showAll}) { Text(if(showAll) "Thu gọn" else "Xem tất cả (${recent.size})") }
        }
    }
    SoftCard {
        Text("Bối cảnh hỗ trợ",style=MaterialTheme.typography.titleMedium)
        Text("${progress.assistedAnswers} câu có trợ giúp nội dung\n${progress.unknownAssistanceAnswers} câu chưa rõ mức trợ giúp",color=Muted)
        Text("Số hoạt động hoàn thành được tính riêng với tỷ lệ trả lời đúng. Dữ liệu hiện tại là mô phỏng.",style=MaterialTheme.typography.bodySmall,color=Muted)
        OutlinedButton(onClick=onRefresh,enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text("Cập nhật tiến độ") }
    }
}

private fun assistanceLabel(code:String)=when(code) {
    "NONE" -> "Tự làm"
    "HINT" -> "Có gợi ý"
    "ADULT" -> "Người lớn hỗ trợ"
    else -> "Chưa rõ trợ giúp"
}

private fun formatSubmissionTime(iso:String):String=try {
    val instant=java.time.Instant.parse(iso)
    java.time.format.DateTimeFormatter.ofPattern("dd/MM · HH:mm",java.util.Locale.forLanguageTag("vi-VN"))
        .withZone(java.time.ZoneId.systemDefault()).format(instant)
} catch(_:Exception) { iso }
