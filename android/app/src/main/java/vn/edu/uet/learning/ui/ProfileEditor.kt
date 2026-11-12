package vn.edu.uet.learning.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.data.*

internal val AVATARS = listOf("LILAC" to "Tím", "MINT" to "Xanh", "PEACH" to "Cam")
internal val AGE_GROUPS = listOf("6-7" to "6–7 tuổi", "8-9" to "8–9 tuổi", "10-11" to "10–11 tuổi")

// Avatar colour chosen for the profile, or the list position for profiles without one.
internal fun avatarIndex(p: LearnerProfile?, fallback: Int) = AVATARS.indexOfFirst { it.first == p?.avatar }.takeIf { it >= 0 } ?: fallback
internal fun goalLabel(s: ProfileSettings?): String? =
    listOfNotNull(skillName(s?.goalSkill), s?.goalLevel?.let(::levelLabel)).joinToString(" · ").ifEmpty { null }

// Fills the screen itself so the save button stays pinned below the scrolling form.
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun ProfileEditorScreen(vm: LearningViewModel) {
    val target = vm.editing
    val stored = if (target == null) null else vm.settings
    var name by rememberSaveable { mutableStateOf(target?.name ?: "") }
    var avatar by rememberSaveable { mutableStateOf(target?.avatar ?: "LILAC") }
    var ageGroup by rememberSaveable { mutableStateOf(target?.ageGroup) }
    var largeText by rememberSaveable { mutableStateOf(stored?.largeText ?: false) }
    var tts by rememberSaveable { mutableStateOf(stored?.ttsEnabled ?: true) }
    var goalSkill by rememberSaveable { mutableStateOf(stored?.goalSkill) }
    var goalLevel by rememberSaveable { mutableStateOf(stored?.goalLevel) }
    val trimmed = name.trim()

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            ErrorBanner(vm)
            Text("Chỉ lưu tên gọi và nhóm tuổi, không cần ngày sinh hay họ tên đầy đủ.", color = Muted)
            SoftCard {
                Text("Thông tin hồ sơ", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Tên gọi của con") }, placeholder = { Text("Ví dụ: Bé Na") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Muted, focusedBorderColor = Purple))
                Text("Màu hồ sơ", style = MaterialTheme.typography.bodySmall, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AVATARS.forEachIndexed { index, (key, label) ->
                        val selected = avatar == key
                        Box(Modifier
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { avatar = key })
                            .semantics { contentDescription = "Màu $label" }
                            .border(if (selected) 3.dp else 1.dp, if (selected) Purple else Line, RoundedCornerShape(22.dp))
                            .padding(4.dp)) { Avatar(index) }
                    }
                }
                Text("Nhóm tuổi", style = MaterialTheme.typography.bodySmall, color = Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AGE_GROUPS.forEach { (key, label) -> SelectChip(label, ageGroup == key) { ageGroup = if (ageGroup == key) null else key } }
                }
            }
            SoftCard {
                Text("Hỗ trợ khi học", style = MaterialTheme.typography.titleMedium)
                SwitchRow("Chữ lớn", "Phóng to đoạn văn và câu hỏi. Con cũng bật/tắt được ngay trong bài; lựa chọn được lưu cho hồ sơ này.", largeText) { largeText = it }
                SwitchRow("Nghe đọc", "Hiện nút đọc to đoạn văn bằng giọng tiếng Việt của máy.", tts) { tts = it }
            }
            SoftCard {
                Text("Mục tiêu học", style = MaterialTheme.typography.titleMedium)
                Text("Hiện trên trang chủ, chọn sẵn bộ lọc kho bài và chọn bài đầu tiên khi con chưa có kết quả. Không bắt buộc.",
                    style = MaterialTheme.typography.bodySmall, color = Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SKILL_NAMES.forEach { (key, label) -> SelectChip(label, goalSkill == key) { goalSkill = if (goalSkill == key) null else key } }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BASIC", "EXTENDED").forEach { key -> SelectChip(levelLabel(key), goalLevel == key) { goalLevel = if (goalLevel == key) null else key } }
                }
            }
        }
        Surface(color = Color.White, shadowElevation = 8.dp) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp)) {
                PrimaryAction(if (vm.busy) "Đang lưu…" else if (target == null) "Tạo hồ sơ" else "Lưu thay đổi", !vm.busy && trimmed.isNotEmpty()) {
                    vm.saveProfile(ProfileInput(trimmed, avatar, ageGroup), SettingsInput(largeText, tts, goalSkill, goalLevel, 0))
                }
            }
        }
    }
}

@Composable private fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        ContrastSwitch(checked)
    }
}
