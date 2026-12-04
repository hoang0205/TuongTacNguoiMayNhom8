package vn.edu.uet.learning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun TeacherScreen(vm: LearningViewModel) {
    val student = vm.student
    val opened = vm.openedClass
    when {
        student != null -> {
            InfoCard(color = Sky, outline = Line) {
                Text(student.name, style = MaterialTheme.typography.titleLarge)
                opened?.let { Text(it.name, style = MaterialTheme.typography.bodySmall, color = Muted) }
                Text("Chỉ xem", style = MaterialTheme.typography.labelMedium, color = Ink)
            }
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
        }
    }
}
