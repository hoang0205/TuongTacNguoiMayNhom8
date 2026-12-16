package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.Locale
import vn.edu.uet.learning.data.ClassOverview
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun TeacherScreen(vm: LearningViewModel, onLogout: (() -> Unit)? = null) {
    val student = vm.student
    val opened = vm.openedClass
    when {
        student != null -> {
            Text("Chỉ xem", Modifier.background(Soft, CircleShape).padding(horizontal = 9.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium, color = Ink)
            TeacherProgressScreen(vm)
        }
        opened != null -> {
            vm.classOverview?.let { overview ->
                ClassOverviewPanel(overview, vm.busy) { profileId ->
                    vm.classProfiles.find { it.id == profileId }?.let(vm::openStudent)
                }
            }
            Text("${vm.classProfiles.size} học sinh", color = Muted)
            vm.classProfiles.forEachIndexed { index, profile ->
                AccountRow(enabled = !vm.busy, onClick = { vm.openStudent(profile) }) {
                    ProfileAvatar(vm, profile, index)
                    Column(Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleMedium)
                        ProfileSubtitle(vm, profile)
                    }
                }
            }
            if (vm.classProfiles.isEmpty() && !vm.busy) InfoCard { Text("Lớp này chưa có học sinh.") }
        }
        else -> {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lớp phụ trách", style = MaterialTheme.typography.titleMedium, color = Ink)
                if (vm.classes.isNotEmpty()) {
                    Text(
                        "${vm.classes.size} lớp",
                        Modifier.background(Soft, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Muted
                    )
                }
            }
            vm.classes.forEach { group ->
                AccountRow(enabled = !vm.busy, onClick = { vm.openClass(group) }) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Sky,
                        border = BorderStroke(1.5.dp, Ink)
                    ) {
                        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                            LineIcon(Mark.BOOK, Modifier.size(22.dp), color = Ink)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(group.name, style = MaterialTheme.typography.titleMedium, color = Ink)
                        Text("${group.profileCount} học sinh", style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
            if (vm.classes.isEmpty() && !vm.busy) {
                InfoCard { Text("Tài khoản này chưa được gán lớp nào.") }
                SecondaryButton("Tải lại", onClick = vm::refreshClasses)
            }
            if (onLogout != null) {
                var showRename by rememberSaveable { mutableStateOf(false) }
                var showPassword by rememberSaveable { mutableStateOf(false) }
                var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
                val teacherName = vm.account?.displayName?.takeIf { it.isNotBlank() } ?: vm.account?.username.orEmpty()
                HorizontalDivider(color = Line)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Tài khoản giáo viên", style = MaterialTheme.typography.titleMedium, color = Ink)
                        if (teacherName.isNotBlank()) {
                            Text(teacherName, style = MaterialTheme.typography.bodyMedium, color = Muted)
                        }
                    }
                    Text(
                        "Giáo viên",
                        Modifier.background(Soft, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = OrgDark
                    )
                }
                statusMessage?.let { Text(it, color = Grn, style = MaterialTheme.typography.bodySmall) }
                AccountRow(enabled = !vm.busy, onClick = { vm.dismissError(); showRename = true }) {
                    Text("Đổi tên hiển thị", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
                AccountRow(enabled = !vm.busy, onClick = { vm.dismissError(); showPassword = true }) {
                    Text("Đổi mật khẩu", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
                LogoutButton(enabled = !vm.busy, onClick = onLogout)
                if (showRename) {
                    RenameAccountSheet(vm, onDismiss = { showRename = false }) {
                        showRename = false
                        statusMessage = "Đã cập nhật tên hiển thị."
                    }
                }
                if (showPassword) {
                    ChangePasswordSheet(vm, onDismiss = { showPassword = false }) {
                        showPassword = false
                        statusMessage = "Đã đổi mật khẩu thành công."
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassOverviewPanel(overview: ClassOverview, busy: Boolean, onSelectStudent: (String) -> Unit) {
    InfoCard {
        Text("Tổng quan lớp", style = MaterialTheme.typography.titleMedium, color = Ink)
        Text(
            "${overview.activeStudents}/${overview.studentCount} học sinh đã có bài · ${overview.totalActivities} lượt hoạt động",
            style = MaterialTheme.typography.bodySmall, color = Muted
        )
        if (overview.skills.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            overview.skills.forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(skillName(s.skill) ?: s.skillLabel, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(
                            "${"%.0f".format(Locale.forLanguageTag("vi-VN"), s.accuracy * 100)}% (${s.correctAnswers}/${s.validAnswers})",
                            color = skillInk(s.skill), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall
                        )
                    }
                    LinearProgressIndicator(
                        progress = { s.accuracy.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = skillInk(s.skill),
                        trackColor = skillColor(s.skill),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
    if (overview.needsSupport.isNotEmpty()) {
        InfoCard(color = Peach) {
            Text("Học sinh cần củng cố (${overview.needsSupport.size})", style = MaterialTheme.typography.titleMedium, color = Ink)
            overview.needsSupport.forEach { alert ->
                AccountRow(enabled = !busy, onClick = { onSelectStudent(alert.profileId) }) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(alert.name, fontWeight = FontWeight.SemiBold)
                        Text(alert.reason, style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }
    }
    if (overview.hardestQuestions.isNotEmpty()) {
        InfoCard {
            Text("Câu hỏi nhiều em làm sai", style = MaterialTheme.typography.titleMedium, color = Ink)
            overview.hardestQuestions.forEachIndexed { idx, q ->
                if (idx > 0) HorizontalDivider(color = Line)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(q.lessonTitle, style = MaterialTheme.typography.bodySmall, color = OrgDark, fontWeight = FontWeight.SemiBold)
                    Text(q.prompt, style = MaterialTheme.typography.bodyMedium)
                    Text("Sai ${q.wrongCount}/${q.attempts} lượt trả lời đầu", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Teacher Classes")
@Composable
private fun TeacherClassesPreview() {
    PreviewScreen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            TeacherScreen(vm = remember { previewTeacherViewModel() }, onLogout = {})
        }
    }
}

@Preview(showBackground = true, name = "Teacher Class Overview")
@Composable
private fun TeacherClassOverviewPreview() {
    PreviewScreen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            TeacherScreen(vm = remember { previewTeacherViewModel(openedClass = PreviewClasses.first()) }, onLogout = {})
        }
    }
}
