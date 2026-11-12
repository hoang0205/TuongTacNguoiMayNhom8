package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Teachers only read: classes they teach, the students in a class and each student's progress (F03).
@Composable internal fun TeacherScreen(vm: LearningViewModel) {
    val student = vm.student
    val opened = vm.openedClass
    when {
        student != null -> {
            BackLink(opened?.name ?: "Lớp học", vm.busy, vm::closeStudent)
            Pill("Học sinh: ${student.name}", Mint, skillInk("SEQUENCE"))
            ProgressScreen(vm.studentProgress, vm.busy, vm::refreshStudent, forTeacher = true)
            ReadOnlyNote()
        }
        opened != null -> {
            BackLink("Các lớp của bạn", vm.busy, vm::closeClass)
            Eyebrow("DANH SÁCH HỌC SINH")
            Heading(opened.name)
            Text("Chọn một học sinh để xem tiến độ theo kỹ năng.", color = Muted)
            vm.classProfiles.forEachIndexed { index, p ->
                RowCard(enabled = !vm.busy, onClick = { vm.openStudent(p) }) {
                    Avatar(index)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    LineIcon(Mark.CHART)
                }
            }
            if (vm.classProfiles.isEmpty()) SoftCard { Text("Lớp này chưa có học sinh.", color = Muted) }
        }
        else -> {
            Spacer(Modifier.height(4.dp))
            Eyebrow("DÀNH CHO GIÁO VIÊN")
            Heading("Chào, ${vm.account?.displayName ?: vm.account?.username}!")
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

@Composable private fun ReadOnlyNote() {
    SoftCard(color = Lilac) {
        Text("Chế độ chỉ xem", style = MaterialTheme.typography.titleMedium)
        Text("Giáo viên xem được tiến độ học sinh trong lớp mình; làm bài và sửa hồ sơ do người chăm sóc của học sinh thực hiện.",
            style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable private fun BackLink(label: String, busy: Boolean, onBack: () -> Unit) {
    TextButton(onClick = onBack, enabled = !busy, contentPadding = PaddingValues(horizontal = 0.dp)) {
        LineIcon(Mark.BACK, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(label)
    }
}

@Composable private fun RowCard(enabled: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(24.dp), color = Color.White,
        border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}
