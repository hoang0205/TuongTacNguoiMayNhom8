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
@Composable internal fun ProfileEditorScreen(vm: LearningViewModel, speech: ReadAloud, effects: Effects) {
    val target = vm.editing
    val stored = if (target == null) null else vm.settings
    val storedVoice = speech.choice(target?.id)
    var name by rememberSaveable { mutableStateOf(target?.name ?: "") }
    var avatar by rememberSaveable { mutableStateOf(target?.avatar ?: "LILAC") }
    var ageGroup by rememberSaveable { mutableStateOf(target?.ageGroup) }
    var textSize by rememberSaveable { mutableStateOf(stored?.let { TextSize.of(it) } ?: TextSize.MEDIUM) }
    var tts by rememberSaveable { mutableStateOf(stored?.ttsEnabled ?: true) }
    var reduceMotion by rememberSaveable { mutableStateOf(stored?.reduceMotion ?: false) }
    var goalSkill by rememberSaveable { mutableStateOf(stored?.goalSkill) }
    var goalLevel by rememberSaveable { mutableStateOf(stored?.goalLevel) }
    var voice by rememberSaveable { mutableStateOf(storedVoice.voice) }
    var rate by rememberSaveable { mutableFloatStateOf(storedVoice.rate) }
    var sounds by rememberSaveable { mutableStateOf(effects.enabled(target?.id)) }
    var confirmArchive by rememberSaveable { mutableStateOf(false) }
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
                TextSizeOptions(textSize) { textSize = it }
                SwitchRow("Nghe đọc", "Hiện nút đọc to đoạn văn bằng giọng tiếng Việt của máy.", tts) { tts = it }
                if (tts) VoiceOptions(speech, voice, rate, { voice = it }, { rate = it })
                SwitchRow("Âm thanh hiệu ứng", "Tiếng cổ vũ khi xong bài và tiếng nhỏ khi hiện kết quả từng câu. Lưu trên máy này.", sounds) { sounds = it }
                SwitchRow("Giảm chuyển động", "Tắt hiệu ứng pháo hoa và xoay thẻ trong trò chơi để trẻ đỡ phân tán.", reduceMotion) { reduceMotion = it }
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
            if (target != null) {
                SoftCard {
                    Text("Quản lý hồ sơ và dữ liệu", style = MaterialTheme.typography.titleMedium)
                    Text("Bạn có thể ngừng dùng và ẩn hồ sơ này khỏi danh sách. Kết quả cũ sẽ không còn hiển thị trong ứng dụng.",
                        style = MaterialTheme.typography.bodySmall, color = Muted)
                    OutlinedButton(
                        onClick = { confirmArchive = true },
                        enabled = !vm.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3261E))
                    ) { Text("Xóa hồ sơ này") }
                }
            }
        }
        Surface(color = Color.White, shadowElevation = 8.dp) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp)) {
                PrimaryAction(if (vm.busy) "Đang lưu…" else if (target == null) "Tạo hồ sơ" else "Lưu thay đổi", !vm.busy && trimmed.isNotEmpty()) {
                    vm.saveProfile(ProfileInput(trimmed, avatar, ageGroup), SettingsInput(textSize.name, textSize == TextSize.LARGE, tts, reduceMotion, goalSkill, goalLevel, 0)) { id ->
                        speech.save(id, VoiceChoice(voice, rate))
                        effects.setEnabled(id, sounds)
                    }
                }
            }
        }
    }
    if (confirmArchive && target != null) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("Xóa hồ sơ ${target.name}?") },
            text = { Text("Hồ sơ sẽ bị ẩn khỏi danh sách và không còn dùng để học trên tài khoản này.") },
            confirmButton = {
                TextButton(onClick = { confirmArchive = false; vm.archiveProfile(target.id) }) {
                    Text("Xóa hồ sơ", color = Color(0xFFB3261E))
                }
            },
            dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Giữ lại") } }
        )
    }
}

// Three sizes for the story and questions, with a line of story text at the chosen size so parents see the effect.
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun TextSizeOptions(size: TextSize, onSize: (TextSize) -> Unit) {
    Text("Cỡ chữ", style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextSize.entries.forEach { item -> SelectChip(item.label, size == item) { onSize(item) } }
    }
    Surface(color = Paper, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Sáng nay trời mưa. Lan mang chiếc ô màu vàng đến trường.", Modifier.padding(16.dp), fontSize = size.body, lineHeight = size.bodyLine)
    }
    Text("Áp dụng cho đoạn truyện và câu hỏi trong bài. Lựa chọn được lưu cho hồ sơ này.", style = MaterialTheme.typography.bodySmall, color = Muted)
}

// Bundled voices by name, with sex and region so parents can pick without playing each one; "Nghe thử" plays a sample.
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun VoiceOptions(speech: ReadAloud, voice: String?, rate: Float, onVoice: (String) -> Unit, onRate: (Float) -> Unit) {
    if (!speech.ready) {
        Text("Máy này chưa có giọng đọc tiếng Việt. Người lớn có thể cài trong Cài đặt › Chuyển văn bản thành giọng nói.",
            style = MaterialTheme.typography.bodySmall, color = Muted)
        return
    }
    val current = speech.voiceFor(VoiceChoice(voice, rate))
    if (speech.voices.isNotEmpty()) {
        Text("Giọng đọc", style = MaterialTheme.typography.bodySmall, color = Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            speech.voices.forEach { item -> SelectChip(voiceLabel(item), current?.id == item.id) { onVoice(item.id) } }
        }
    }
    Text("Tốc độ đọc", style = MaterialTheme.typography.bodySmall, color = Muted)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SPEECH_RATES.forEach { (value, label) -> SelectChip(label, rate == value) { onRate(value) } }
    }
    OutlinedButton({ speech.speak(listOf(VOICE_SAMPLE), VoiceChoice(current?.id, rate)) }, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(15.dp)) {
        LineIcon(Mark.AUDIO, Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Nghe thử")
    }
    Text(if (speech.voices.isEmpty()) "Dùng giọng tiếng Việt của điện thoại. Lựa chọn lưu trên máy này."
        else "Giọng đọc do máy tạo bằng VieNeu-TTS và có sẵn trong ứng dụng, không cần mạng. Đoạn nào chưa có giọng tạo sẵn " +
            "sẽ đọc bằng giọng của điện thoại. Lựa chọn lưu trên máy này.", style = MaterialTheme.typography.bodySmall, color = Muted)
}

// "Nữ · Nam" from the model reads as "nữ, miền Nam": the region must not be mistaken for "nam" (male).
private fun voiceLabel(v: BundledVoice): String {
    val parts = v.detail?.split(" · ").orEmpty()
    return if (parts.size < 2) v.name else "${v.name} (${parts[0].lowercase()}, miền ${parts[1]})"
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
