package vn.edu.uet.learning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
            vm.classes.forEach { group ->
                AccountRow(enabled = !vm.busy, onClick = { vm.openClass(group) }) {
                    LineIcon(Mark.BOOK, color = Ink)
                    Column(Modifier.weight(1f)) {
                        Text(group.name, style = MaterialTheme.typography.titleMedium)
                        Text("${group.profileCount} học sinh", style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
            if (vm.classes.isEmpty() && !vm.busy) {
                InfoCard { Text("Tài khoản này chưa được gán lớp nào.") }
                SecondaryButton("Tải lại", onClick = vm::refreshClasses)
            }
            if (onLogout != null) {
                Text("Tài khoản giáo viên", style = MaterialTheme.typography.titleMedium, color = Ink)
                AccountRow(enabled = !vm.busy, onClick = onLogout) {
                    Text("Đăng xuất", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("›", color = Muted)
                }
            }
        }
    }
}
