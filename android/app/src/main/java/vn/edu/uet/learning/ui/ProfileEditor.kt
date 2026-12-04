package vn.edu.uet.learning.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.path.AdultPageBody
import vn.edu.uet.learning.ui.path.AdultPageFooter
import vn.edu.uet.learning.ui.path.AdultPathBar
import vn.edu.uet.learning.ui.path.PathState

internal data class ProfileColor(val key: String, val label: String, val fill: Color)

internal val ProfileColors = listOf(
    ProfileColor("LILAC", "Tím", Color(0xFFDED4F5)),
    ProfileColor("MINT", "Xanh ngọc", Color(0xFFA7DCD0)),
    ProfileColor("PEACH", "Cam", Color(0xFFFFD0A5)),
    ProfileColor("PINK", "Hồng", Color(0xFFEFBACA)),
    ProfileColor("SKY", "Xanh trời", Color(0xFFC6E5F6)),
    ProfileColor("SUN", "Vàng", Color(0xFFFFE2A3))
)

private val ProfileAges = listOf("6-7" to "6–7 tuổi", "8-9" to "8–9 tuổi", "10-11" to "10–11 tuổi")

internal fun profileColor(vm: LearningViewModel, profile: LearnerProfile): ProfileColor? =
    ProfileColors.find { it.key == profile.avatar }

internal fun profileAge(vm: LearningViewModel, profile: LearnerProfile): String? =
    ProfileAges.find { it.first == profile.ageGroup }?.second

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileEditorScreen(
    vm: LearningViewModel, onCreated: (String) -> Unit
) {
    val target = vm.editing
    val stored = if (target == null) null else vm.settings
    val existingColor = if (target == null) ProfileColors.first() else profileColor(vm, target) ?: ProfileColors.first()
    val existingAge = ProfileAges.firstOrNull { it.first == target?.ageGroup }?.first ?: ProfileAges.first().first
    var name by rememberSaveable { mutableStateOf(target?.name ?: "") }
    var avatar by rememberSaveable { mutableStateOf(existingColor.key) }
    var ageGroup by rememberSaveable { mutableStateOf(existingAge) }
    val trimmed = name.trim()

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            ErrorBanner(vm)
            InkCard {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Tên gọi của con") }, placeholder = { Text("Ví dụ: Bé Na") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, readOnly = vm.busy, shape = ControlShape,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Muted, focusedBorderColor = Purple))
                Text("Màu hồ sơ", style = MaterialTheme.typography.bodySmall, color = Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    ProfileColors.forEach { color ->
                        val selected = avatar == color.key
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(color.fill)
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) Ink else Muted, CircleShape)
                                .selectable(selected, enabled = !vm.busy, role = Role.RadioButton, onClick = { avatar = color.key })
                                .semantics { contentDescription = "Màu ${color.label}" },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) LineIcon(Mark.CHECK, Modifier.size(20.dp), Ink)
                        }
                    }
                }
                Text("Nhóm tuổi", style = MaterialTheme.typography.bodySmall, color = Muted)
                SegmentedControl(ProfileAges, ageGroup, enabled = !vm.busy) { ageGroup = it }
                Text("Chỉ lưu tên gọi và nhóm tuổi, không cần ngày sinh hay họ tên đầy đủ.",
                    style = MaterialTheme.typography.bodySmall, color = Muted)
            }

        }
        Surface(color = Paper) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp)) {
                PrimaryButton(if (vm.busy) "Đang lưu…" else if (target == null) "Tạo hồ sơ" else "Lưu thay đổi", enabled = !vm.busy && trimmed.isNotEmpty()) {
                    vm.saveProfile(
                        ProfileInput(trimmed, ProfileColors.find { it.key == avatar }?.key ?: existingColor.key,
                            ProfileAges.find { it.first == ageGroup }?.first ?: existingAge),
                        SettingsInput(
                            (stored?.let { TextSize.of(it) } ?: TextSize.MEDIUM).name, stored?.largeText ?: false,
                            stored?.ttsEnabled ?: true, stored?.goalSkill, stored?.goalLevel, stored?.version ?: 0
                        )
                    ) { id ->
                        if (target == null) onCreated(id)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdultSettingsScreen(
    vm: LearningViewModel,
    scope: String,
    speech: ReadAloud,
    effects: SoundEffects,
    mayVoice: MayVoice,
    state: PathState,
    onSave: (SettingsInput, () -> Unit) -> Unit,
    onLogout: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val profile = vm.profile ?: return
    val stored = vm.settings
    val savedSize = vm.textSize
    val savedTts = vm.ttsEnabled
    val savedVoice = vm.readingVoice
    val savedRate = vm.readingRate ?: speech.rate(profile.id)
    val savedLength = vm.shortenedPathSession ?: state.shortenSession
    val storedUnlockMinutes = vm.adultUnlockDuration
    var size by rememberSaveable(scope, savedSize) { mutableStateOf(savedSize) }
    var tts by rememberSaveable(scope, savedTts) { mutableStateOf(savedTts) }
    var voice by rememberSaveable(scope, savedVoice) { mutableStateOf(savedVoice) }
    var rate by rememberSaveable(scope, savedRate) { mutableFloatStateOf(savedRate) }
    var sounds by remember(scope) { mutableStateOf(effects.enabled(profile.id)) }
    var maySpeaks by remember(scope) { mutableStateOf(mayVoice.enabled(profile.id)) }
    var shorten by rememberSaveable(scope, savedLength) { mutableStateOf(savedLength) }
    var unlockMinutes by rememberSaveable(scope, storedUnlockMinutes) { mutableIntStateOf(storedUnlockMinutes) }
    var saved by rememberSaveable(scope) { mutableStateOf(false) }
    var sampleUnavailable by remember { mutableStateOf(false) }
    var voiceMenu by remember { mutableStateOf(false) }
    val voiceOptions = speech.voiceOptions
    val voiceLabel = voiceOptions.firstOrNull { it.first == voice }?.second ?: "Giọng đã lưu"
    val close = { if (!vm.busy) onBack() }
    val changed = size != savedSize || tts != savedTts || voice != savedVoice || rate != savedRate ||
        shorten != savedLength || unlockMinutes != storedUnlockMinutes
    val profileTint = profileColor(vm, profile)

    DisposableEffect(speech) { onDispose { speech.stop() } }
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize()) {
        AdultPathBar("Cài đặt", "Về khu vực người lớn", close)
        AdultPageBody(Modifier.weight(1f)) {
            ErrorBanner(vm)
            SettingsHeading("Hồ sơ của con")
            SettingRow("Tên con") { Text(profile.name) }
            profileAge(vm, profile)?.let { age -> SettingRow("Nhóm tuổi") { Text(age) } }
            if (profileTint != null) SettingRow("Màu hồ sơ") {
                Box(Modifier.size(18.dp).background(profileTint.fill, CircleShape).border(1.dp, Line, CircleShape))
                Text(profileTint.label)
            }
            SettingRow("Sửa hồ sơ", enabled = !vm.busy, onClick = vm::openEditProfile) { Text("›") }
            SettingRow("Đổi hồ sơ", enabled = !vm.busy, onClick = vm::switchProfile) { Text("›") }

            SettingsHeading("Buổi học")
            SettingRow("Độ dài") {
                SegmentedControl(listOf(false to "Đầy đủ", true to "Ngắn"), shorten, Modifier.weight(1.55f), enabled = !vm.busy) {
                    shorten = it
                    saved = false
                }
            }
            if (shorten) {
                val queued = state.reviewQueue.size
                MayBubble(
                    if (queued == 0) "Buổi ngắn sẽ bỏ bước ôn đầu buổi."
                    else "Buổi ngắn sẽ bỏ bước ôn. $queued bài ôn đang chờ sẽ được giữ lại.",
                    spoken = if (queued == 0) "Buổi ngắn sẽ bỏ bước ôn đầu buổi."
                    else "Buổi ngắn sẽ bỏ bước ôn. Các bài ôn đang chờ sẽ được giữ lại."
                )
            }

            SettingsHeading("Đọc và nghe")
            SettingRow("Cỡ chữ") {
                SegmentedControl(TextSize.entries.map { it to it.label }, size, Modifier.weight(1.75f), enabled = !vm.busy) {
                    size = it
                    saved = false
                }
            }
            InfoCard(color = Sky, outline = Line) {
                Text("Sáng nay trời mưa. Lan mang chiếc ô màu vàng đến trường.",
                    style = LearnText.copy(fontSize = size.body, lineHeight = size.bodyLine))
            }
            SettingRow("Nghe đọc") {
                Switch(checked = tts, enabled = !vm.busy, onCheckedChange = {
                    tts = it
                    saved = false
                    if (!it) speech.stop()
                })
            }
            SettingRow("Giọng đọc", enabled = !vm.busy && tts, onClick = { voiceMenu = true }) {
                Box(Modifier.weight(1.5f)) {
                    Row(
                        Modifier.fillMaxWidth().clip(ControlShape).background(Paper)
                            .border(1.dp, Line, ControlShape).padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(voiceLabel, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Ink)
                        Text("▾", color = Muted)
                    }
                    DropdownMenu(expanded = voiceMenu, onDismissRequest = { voiceMenu = false }) {
                        voiceOptions.forEach { (id, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                voice = id
                                voiceMenu = false
                                sampleUnavailable = false
                                saved = false
                            })
                        }
                    }
                }
            }
            SettingRow("Tốc độ đọc") {
                SegmentedControl(SPEECH_RATES, rate, Modifier.weight(1.75f), enabled = !vm.busy && tts) {
                    rate = it
                    saved = false
                }
            }
            SecondaryButton("Nghe thử", enabled = tts && !vm.busy) {
                sampleUnavailable = !speech.speak(listOf(VOICE_SAMPLE), rate, voice)
            }
            if (sampleUnavailable && tts) MayBubble("Chưa phát được giọng đọc tiếng Việt.")
            SettingRow("Âm thanh hiệu ứng") {
                Switch(checked = sounds, enabled = !vm.busy, onCheckedChange = {
                    sounds = it
                    effects.setEnabled(profile.id, it)
                })
            }
            SettingRow("Mây nói") {
                Switch(checked = maySpeaks, enabled = !vm.busy, onCheckedChange = {
                    maySpeaks = it
                    mayVoice.setEnabled(profile.id, it)
                })
            }

            SettingsHeading("Khoá người lớn")
            SettingRow("Thời gian mở") {
                SegmentedControl(listOf(5, 10, 30).map { it to "$it phút" }, unlockMinutes,
                    Modifier.weight(1.75f), enabled = !vm.busy) {
                    unlockMinutes = it
                    saved = false
                }
            }

            SettingsHeading("Tài khoản")
            SettingRow("Đăng xuất", enabled = !vm.busy, onClick = onLogout) { Text("›") }
            if (saved) Text("Đã lưu cài đặt.", color = Grn)
            HorizontalDivider(color = Line)
            val resetOutline = Color(0xFFDFB7A8)
            Row(
                Modifier.fillMaxWidth().clip(ControlShape).background(PinkBg)
                    .border(1.dp, resetOutline, ControlShape)
                    .clickable(enabled = !vm.busy, role = Role.Button, onClick = onReset)
                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Xoá tiến độ", Modifier.weight(1f), color = Danger, fontWeight = FontWeight.SemiBold)
                Text("›", color = Danger)
            }
        }
        AdultPageFooter {
            PrimaryButton(if (vm.busy) "Đang lưu…" else "Lưu cài đặt", enabled = !vm.busy &&
                changed && stored != null) {
                if (stored != null) {
                    onSave(SettingsInput(
                        textSize = size.name,
                        largeText = size == TextSize.LARGE,
                        ttsEnabled = tts,
                        goalSkill = stored.goalSkill,
                        goalLevel = stored.goalLevel,
                        version = stored.version,
                        readingSpeed = when (rate) {
                            .75f -> "SLOW"
                            1.25f -> "FAST"
                            else -> "NORMAL"
                        },
                        voice = voice,
                        sessionLength = if (shorten) "SHORT" else "FULL",
                        adultUnlockMinutes = unlockMinutes,
                        resetVoice = voice == null
                    )) {
                        saved = true
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeading(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
}

@Composable
internal fun DeleteProgressScreen(name: String, onBack: () -> Unit, onDelete: () -> Unit) {
    var confirmation by rememberSaveable(name) { mutableStateOf("") }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().imePadding()) {
        AdultPathBar("Xoá tiến độ", "Về cài đặt", onBack)
        AdultPageBody(Modifier.weight(1f)) {
            InfoCard(color = PinkBg, outline = Color(0xFFDFB7A8)) {
                SettingsHeading("Tiến độ sẽ xoá")
                Text("Tiến độ lộ trình, kết quả đã ghi và các bài ôn đang chờ trên thiết bị này.")
            }
            InfoCard(color = Card, outline = Line) {
                SettingsHeading("Dữ liệu được giữ")
                Text("Hồ sơ $name, bài kiểm tra đầu vào và các bài luyện thêm đã tạo.")
            }
            Text("Gõ tên con “$name” để xác nhận.")
            OutlinedTextField(confirmation, { confirmation = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Tên con") }, singleLine = true, shape = ControlShape)
            SecondaryButton("Giữ lại", onClick = onBack)
        }
        AdultPageFooter {
            PrimaryButton("Xoá tiến độ", enabled = name.isNotBlank() && confirmation.trim() == name.trim(),
                color = Danger, onClick = onDelete)
        }
    }
}
