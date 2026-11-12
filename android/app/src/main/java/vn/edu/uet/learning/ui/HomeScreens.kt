package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.BuildConfig
import vn.edu.uet.learning.data.*

@Composable internal fun LoginScreen(vm: LearningViewModel) {
    var url by rememberSaveable { mutableStateOf(BuildConfig.API_BASE_URL) }
    var username by rememberSaveable { mutableStateOf("parent") }
    var password by remember { mutableStateOf("demo12345") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var connection by rememberSaveable { mutableStateOf(false) }
    SoftCard(color = Lilac) {
        Eyebrow("MỘT HÀNH TRÌNH NHỎ, NHIỀU KHÁM PHÁ")
        Text("Học theo cách\ncủa con.", style = MaterialTheme.typography.headlineLarge)
        Text("Đọc, lắng nghe và khám phá.\nMỗi bước tiến đều đáng được ghi nhận.", color = Muted)
        StudyArtwork()
    }
    SoftCard {
        Text("Chào người đồng hành!", style = MaterialTheme.typography.titleLarge)
        Text("Đăng nhập để cùng con bắt đầu buổi học.", color = Muted)
        OutlinedTextField(username, { username=it }, label = { Text("Tên đăng nhập") },
            modifier = Modifier.fillMaxWidth(), singleLine=true, shape=RoundedCornerShape(16.dp))
        OutlinedTextField(password, { password=it }, label = { Text("Mật khẩu") }, modifier=Modifier.fillMaxWidth(),
            singleLine=true, shape=RoundedCornerShape(16.dp),
            visualTransformation=if(showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick={showPassword=!showPassword}) { Text(if(showPassword) "Ẩn" else "Hiện") } })
        PrimaryAction(if(vm.busy) "Đang kết nối…" else "Cùng con bắt đầu", !vm.busy && username.isNotBlank() && password.isNotBlank() && url.isNotBlank()) {
            vm.login(url,username,password)
        }
        TextButton(onClick={connection=!connection}, modifier=Modifier.align(Alignment.CenterHorizontally)) {
            LineIcon(Mark.SETTINGS, Modifier.size(18.dp), Muted); Spacer(Modifier.width(8.dp));Text("Cài đặt kết nối", color=Muted)
        }
        if(connection) {
            OutlinedTextField(url, {url=it}, label={Text("Địa chỉ máy chủ /api/")}, modifier=Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(16.dp))
            Text("Bản mẫu: parent / demo12345. Địa chỉ mặc định dành cho máy ảo Android.",style=MaterialTheme.typography.bodySmall,color=Muted)
        }
    }
}

@Composable internal fun ProfilesScreen(vm: LearningViewModel) {
    Spacer(Modifier.height(4.dp))
    Eyebrow("SẴN SÀNG CHO MỘT KHÁM PHÁ MỚI")
    Heading("Hôm nay,\nai sẽ cùng học?")
    Text("Chọn hồ sơ của con để tiếp tục hành trình.",color=Muted)
    vm.profiles.forEachIndexed { index,p ->
        Surface(onClick={vm.selectProfile(p)},enabled=!vm.busy,shape=RoundedCornerShape(24.dp),color=Color.White,border=BorderStroke(1.dp,Line),modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.padding(20.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                Avatar(index)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text(p.name,style=MaterialTheme.typography.titleLarge)
                    Text(p.description,style=MaterialTheme.typography.bodySmall,color=Muted)
                }
                LineIcon(Mark.ARROW)
            }
        }
    }
    SoftCard(color=Mint) {
        Text("Một nhịp học phù hợp với con",style=MaterialTheme.typography.titleMedium,color=skillInk("SEQUENCE"))
        Text("Con có thể nghe đọc, phóng to chữ hoặc tạm nghỉ bất cứ khi nào cần.",color=skillInk("SEQUENCE"))
    }
    if(vm.profiles.isEmpty()) Text("Tài khoản này chưa có hồ sơ học tập.",color=Muted)
}

@Composable internal fun HomeScreen(vm: LearningViewModel, onRecommend: () -> Unit, onLibrary: () -> Unit, onProgress: () -> Unit, onSwitchProfile: () -> Unit) {
    val progress=vm.progress
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Avatar(vm.profiles.indexOfFirst { it.id==vm.profile?.id }.coerceAtLeast(0))
        Column(Modifier.weight(1f)) {
            Text("Chào, ${vm.profile?.name}!",style=MaterialTheme.typography.titleMedium)
            Text("Mình cùng học một điều mới nhé.",style=MaterialTheme.typography.bodySmall,color=Muted)
        }
        TextButton(onClick=onSwitchProfile,enabled=!vm.busy) { Text("Đổi hồ sơ") }
    }
    Heading("Hôm nay mình\nhọc gì nhỉ?")
    if(progress!=null) {
        SoftCard(color=Lilac) {
            Eyebrow("GỢI Ý DÀNH CHO EM")
            StudyArtwork(Modifier.height(145.dp))
            Text(progress.recommendation.title,style=MaterialTheme.typography.headlineSmall)
            Text(progress.recommendation.childMessage,color=Color(0xFF5E577C),fontSize=if(vm.largeText) 22.sp else 16.sp)
            PrimaryAction("Khám phá bài này",!vm.busy,onRecommend)
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        StatCard("${progress?.completedActivities ?: 0}","hoạt động đã lưu",Mark.CHECK,Mint,Modifier.weight(1f))
        StatCard("${vm.lessons.map{it.skill}.distinct().size}","kỹ năng khám phá",Mark.STAR,Peach,Modifier.weight(1f))
    }
    SectionTitle("Góc khám phá","Xem tất cả",onLibrary)
    Text("Một bài ngắn, một điều thú vị.",color=Muted)
    LessonGrid(vm.lessons.filter{it.level=="BASIC"}.distinctBy{it.skill}.take(3),vm.busy,vm::openLesson)
    Surface(onClick=onProgress,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),color=Mint) {
        Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            LineIcon(Mark.CHART,color=skillInk("SEQUENCE"))
            Column(Modifier.weight(1f)) {
                Text("Dành cho người đồng hành",style=MaterialTheme.typography.titleMedium)
                Text("Xem tiến độ và hiểu gợi ý học tập",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
            LineIcon(Mark.ARROW,color=skillInk("SEQUENCE"))
        }
    }
}

@Composable private fun StatCard(value:String,label:String,mark:Mark,color:Color,modifier:Modifier) {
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
    var skill by rememberSaveable { mutableStateOf("ALL") }
    var level by rememberSaveable { mutableStateOf("ALL") }
    Eyebrow("MỖI BÀI HỌC LÀ MỘT CÁNH CỬA")
    Heading("Góc khám phá")
    Text("Cùng người lớn chọn một bài vừa sức với em.",color=Muted)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "Tất cả","DETAIL" to "Thông tin","SEQUENCE" to "Trình tự","MAIN_IDEA" to "Ý chính").forEach { (id,label) ->
            FilterChip(selected=skill==id,onClick={skill=id},label={Text(label)},shape=RoundedCornerShape(14.dp))
        }
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "Mọi mức bài","BASIC" to "Cơ bản","EXTENDED" to "Mở rộng").forEach { (id,label) ->
            FilterChip(selected=level==id,onClick={level=id},label={Text(label)},shape=RoundedCornerShape(14.dp))
        }
    }
    val filtered=vm.lessons.filter{(skill=="ALL" || it.skill==skill)&&(level=="ALL" || it.level==level)}
    Text("${filtered.size} bài học",style=MaterialTheme.typography.bodySmall,color=Muted)
    LessonGrid(filtered,vm.busy,vm::openLesson)
    if(filtered.isEmpty()) SoftCard { Text("Chưa có bài ở lựa chọn này. Em thử chọn kỹ năng khác nhé.") }
}

@Composable private fun LessonGrid(lessons:List<Lesson>,busy:Boolean,onOpen:(Lesson)->Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns=if(maxWidth>=600.dp) 2 else 1
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            lessons.chunked(columns).forEach { row ->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    row.forEach { lesson -> LessonCard(lesson,busy,Modifier.weight(1f)){onOpen(lesson)} }
                    if(row.size<columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable private fun LessonCard(lesson:Lesson,busy:Boolean,modifier:Modifier,onClick:()->Unit) {
    Surface(onClick=onClick,enabled=!busy,modifier=modifier,shape=RoundedCornerShape(22.dp),color=Color.White,border=BorderStroke(1.dp,Line)) {
        Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(54.dp).background(skillColor(lesson.skill),RoundedCornerShape(17.dp)),contentAlignment=Alignment.Center) {
                LineIcon(if(lesson.skill=="SEQUENCE") Mark.ARROW else if(lesson.skill=="MAIN_IDEA") Mark.STAR else Mark.BOOK,color=skillInk(lesson.skill))
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(lesson.skillLabel,style=MaterialTheme.typography.bodySmall,color=skillInk(lesson.skill))
                Text(lesson.title,style=MaterialTheme.typography.titleMedium)
                Text("${levelLabel(lesson.level)} · ${lesson.questions.size} câu hỏi",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
            LineIcon(Mark.ARROW,Modifier.size(19.dp),Muted)
        }
    }
}

@Composable internal fun ProgressScreen(progress:Progress?,busy:Boolean,onRefresh:()->Unit,forTeacher:Boolean=false) {
    Eyebrow(if(forTeacher) "TIẾN ĐỘ HỌC SINH" else "DÀNH CHO NGƯỜI ĐỒNG HÀNH")
    Heading("Từng bước tiến nhỏ")
    Text(if(forTeacher) "Kết quả theo kỹ năng để giáo viên nắm tình hình của học sinh." else "Hiểu cách con học, cùng con chọn bước tiếp theo.",color=Muted)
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
                    Text(m.skillLabel,Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                    Text("${m.correctAnswers}/${m.validAnswers}",color=skillInk(m.skill),fontWeight=FontWeight.Bold)
                }
                LinearProgressIndicator(progress={m.accuracy.toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(8.dp),color=skillInk(m.skill),trackColor=skillColor(m.skill),strokeCap=androidx.compose.ui.graphics.StrokeCap.Round)
                Text("${levelLabel(m.level)} · ${if(m.mode=="AUDIO") "Nghe kèm văn bản" else "Đọc văn bản"} · ${"%.0f".format(java.util.Locale.forLanguageTag("vi-VN"),m.accuracy*100)}% đúng",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
        }
    }
    SoftCard(color=Lilac) {
        Eyebrow("VÌ SAO CÓ GỢI Ý NÀY?")
        Text(progress.recommendation.title,style=MaterialTheme.typography.titleLarge)
        Text(progress.recommendation.reason,color=Color(0xFF5E577C))
    }
    SoftCard {
        Text("Bối cảnh hỗ trợ",style=MaterialTheme.typography.titleMedium)
        Text("${progress.assistedAnswers} câu có trợ giúp nội dung\n${progress.unknownAssistanceAnswers} câu chưa rõ mức trợ giúp",color=Muted)
        Text("Số hoạt động hoàn thành được tính riêng với tỷ lệ trả lời đúng. Dữ liệu hiện tại là mô phỏng.",style=MaterialTheme.typography.bodySmall,color=Muted)
        OutlinedButton(onClick=onRefresh,enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text("Cập nhật tiến độ") }
    }
}
