package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import vn.edu.uet.learning.data.ClassOverview

// Teachers only read: classes they teach, the students in a class and each student's progress (F03).
// The screen title and the way back are in the top bar.
@Composable internal fun TeacherScreen(vm: LearningViewModel) {
    val student = vm.student
    val opened = vm.openedClass
    when {
        student != null -> {
            Text("Lớp: ${opened?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = Muted)
            ProgressScreen(vm.studentProgress, vm.busy, vm::refreshStudent, forTeacher = true)
            ReadOnlyNote()
        }
        opened != null -> {
            vm.classOverview?.let { overview ->
                ClassOverviewSection(overview, vm.busy) { profileId ->
                    vm.classProfiles.find { it.id == profileId }?.let(vm::openStudent)
                }
            }
            Text("Danh sách học sinh (${vm.classProfiles.size})", style = MaterialTheme.typography.titleLarge)
            Text("Chọn một học sinh để xem tiến độ chi tiết theo kỹ năng.", color = Muted)
            vm.classProfiles.forEachIndexed { index, p ->
                RowCard(enabled = !vm.busy, onClick = { vm.openStudent(p) }) {
                    Avatar(avatarIndex(p, index))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                        ProfileSubtitle(p)
                    }
                    LineIcon(Mark.CHART)
                }
            }
            if (vm.classProfiles.isEmpty()) SoftCard { Text("Lớp này chưa có học sinh.", color = Muted) }
        }
        else -> {
            Text("Chào, ${vm.account?.displayName ?: vm.account?.username}!", style = MaterialTheme.typography.titleLarge)
            Text("Xem tiến độ của học sinh trong các lớp bạn phụ trách.", color = Muted)
            vm.classes.forEach { c ->
                RowCard(enabled = !vm.busy, onClick = { vm.openClass(c) }) {
                    LineIcon(Mark.BOOK)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(c.name, style = MaterialTheme.typography.titleLarge)
                        Text("${c.profileCount} học sinh", style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    LineIcon(Mark.ARROW)
                }
            }
            if (vm.classes.isEmpty()) SoftCard {
                Text("Tài khoản này chưa được gán lớp nào.", color = Muted)
                OutlinedButton(onClick = vm::refreshClasses, enabled = !vm.busy) { Text("Tải lại") }
            }
            ReadOnlyNote()
        }
    }
}

@Composable private fun ClassOverviewSection(overview: ClassOverview, busy: Boolean, onSelectStudent: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("${overview.activeStudents}/${overview.studentCount}", "học sinh đã có bài", Mark.PERSON, Mint, Modifier.weight(1f))
        StatCard("${overview.totalActivities}", "lượt hoạt động cả lớp", Mark.BOOK, Lilac, Modifier.weight(1f))
    }
    SoftCard {
        Text("Tổng quan theo kỹ năng", style = MaterialTheme.typography.titleLarge)
        Text("Tổng hợp từ các câu trả lời đầu hợp lệ trong 14 ngày của học sinh trong lớp.", style = MaterialTheme.typography.bodySmall, color = Muted)
        if (overview.skills.isEmpty()) {
            Text("Chưa có dữ liệu hợp lệ trong 14 ngày.", color = Muted)
        } else {
            overview.skills.forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(skillName(s.skill) ?: s.skillLabel, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text("${"%.0f".format(Locale.forLanguageTag("vi-VN"), s.accuracy * 100)}% (${s.correctAnswers}/${s.validAnswers})",
                            color = skillInk(s.skill), fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { s.accuracy.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = skillInk(s.skill),
                        trackColor = skillColor(s.skill),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
    if (overview.needsSupport.isNotEmpty()) {
        SoftCard(color = Peach) {
            Eyebrow("Cần chú ý")
            Text("Học sinh cần củng cố (${overview.needsSupport.size})", style = MaterialTheme.typography.titleMedium)
            overview.needsSupport.forEach { alert ->
                Surface(onClick = { onSelectStudent(alert.profileId) }, enabled = !busy, shape = RoundedCornerShape(16.dp),
                    color = Color.White, border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(alert.name, fontWeight = FontWeight.SemiBold)
                            Text(alert.reason, style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                        LineIcon(Mark.ARROW)
                    }
                }
            }
        }
    }
    if (overview.hardestQuestions.isNotEmpty()) {
        SoftCard {
            Text("Câu hỏi nhiều em làm sai", style = MaterialTheme.typography.titleMedium)
            Text("Tính theo lượt trả lời đầu của từng học sinh để giáo viên dễ ôn tập trên lớp.", style = MaterialTheme.typography.bodySmall, color = Muted)
            overview.hardestQuestions.forEachIndexed { idx, q ->
                if (idx > 0) HorizontalDivider(color = Line)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(q.lessonTitle, style = MaterialTheme.typography.bodySmall, color = Purple, fontWeight = FontWeight.SemiBold)
                    Text(q.prompt, style = MaterialTheme.typography.bodyLarge)
                    Text("Sai ${q.wrongCount}/${q.attempts} lượt trả lời đầu", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
    }
}

@Composable private fun ReadOnlyNote() {
    SoftCard(color = Lilac) {
        Text("Chế độ chỉ xem", style = MaterialTheme.typography.titleMedium)
        Text("Giáo viên xem được tiến độ học sinh trong lớp mình; làm bài và sửa hồ sơ do người chăm sóc của học sinh thực hiện.",
            style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable private fun RowCard(enabled: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(24.dp), color = Color.White,
        border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}
