package vn.edu.uet.learning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.data.LearnerProfile
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun ProfilesScreen(vm: LearningViewModel) {
    if (vm.profiles.isEmpty() && !vm.busy) {
        Column(
            Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MayCloud(diameter = 112.dp, cheerful = true)
            Text("Thêm hồ sơ đầu tiên cho con", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            PrimaryButton("Thêm hồ sơ", onClick = vm::openNewProfile)
        }
    } else {
        vm.profiles.forEachIndexed { index, profile ->
            AccountRow(enabled = !vm.busy, onClick = { vm.selectProfile(profile) }) {
                ProfileAvatar(vm, profile, index)
                Column(Modifier.weight(1f)) {
                    Text(profile.name, style = LearnText.copy(fontSize = 23.sp, lineHeight = 30.sp))
                    ProfileSubtitle(vm, profile)
                }
            }
        }
        SecondaryButton("Thêm hồ sơ cho con", enabled = !vm.busy, onClick = vm::openNewProfile)
    }
}

@Composable
internal fun AccountRow(enabled: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    InkCard(enabled = enabled, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
            Text("›", color = Ink, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

@Composable
internal fun ProfileSubtitle(vm: LearningViewModel, profile: LearnerProfile) {
    profileAge(vm, profile)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
    if (profile.simulated) Text("Hồ sơ mẫu", style = MaterialTheme.typography.bodySmall, color = Muted)
}

@Composable
internal fun ProfileAvatar(vm: LearningViewModel, profile: LearnerProfile, fallback: Int) {
    val color = profileColor(vm, profile)
        ?: ProfileColors[fallback % ProfileColors.size]
    Surface(shape = CircleShape, color = color.fill, border = androidx.compose.foundation.BorderStroke(2.dp, Ink)) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Text(profile.name.take(1).uppercase(), Modifier.clearAndSetSemantics {}, color = Ink, style = LearnText)
        }
    }
}

@Composable
internal fun ProfileCreatedScreen(
    profile: LearnerProfile, busy: Boolean, onAssessment: () -> Unit, onLater: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MayCloud(diameter = 112.dp, cheerful = true)
        Text("Chào ${profile.name.replaceFirst(Regex("^bé\\s+", RegexOption.IGNORE_CASE), "")}!",
            style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        MayBubble("Làm bài kiểm tra đầu vào để Mây chọn lộ trình vừa sức.", Modifier.fillMaxWidth())
        PrimaryButton("Làm bài đầu vào", enabled = !busy, onClick = onAssessment)
        SecondaryButton("Để sau", enabled = !busy, onClick = onLater)
    }
}

@Composable
internal fun LogoutSheet(
    teacher: Boolean, busy: Boolean, onLogout: () -> Unit, onDismiss: () -> Unit, learnerName: String? = null
) {
    BookBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Đăng xuất khỏi Mây Học?", style = MaterialTheme.typography.headlineSmall)
            Text(if (teacher) "Bạn có thể tiếp tục xem tiến độ của lớp khi đăng nhập lại."
                else "Tiến độ của ${learnerName?.takeIf { it.isNotBlank() } ?: "con"} vẫn được lưu trên máy chủ. Đăng nhập lại là học tiếp.")
            PrimaryButton("Đăng xuất", enabled = !busy, color = Danger, onClick = onLogout)
            SecondaryButton("Ở lại", onClick = onDismiss)
        }
    }
}
