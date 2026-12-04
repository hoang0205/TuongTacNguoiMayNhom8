package vn.edu.uet.learning.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import vn.edu.uet.learning.ui.path.AdultFlatButton
import vn.edu.uet.learning.ui.path.AdultPanel
import vn.edu.uet.learning.ui.path.AdultSegments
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
            SettingsGroup("Hồ sơ của con") {
                SettingsRow("Tên con") { Text(profile.name.replace('\u00b7', ','), fontWeight = FontWeight.Bold) }
                profileAge(vm, profile)?.let { age -> SettingsRow("Nhóm tuổi") { Text(age, fontWeight = FontWeight.Bold) } }
                if (profileTint != null) SettingsRow("Màu") {
                    Box(Modifier.size(13.dp).background(profileTint.fill, CircleShape).border(1.dp, Ink, CircleShape))
                    Text(profileTint.label, fontWeight = FontWeight.Bold)
                }
                SettingsRow("Sửa hồ sơ", enabled = !vm.busy, onClick = vm::openEditProfile) { Text("›") }
                SettingsRow("Đổi hồ sơ", enabled = !vm.busy, onClick = vm::switchProfile) { Text("›") }
            }

            SettingsGroup("Buổi học") {
                SettingsRow("Độ dài") {
                    AdultSegments(listOf(false to "Đầy đủ", true to "Ngắn"), shorten,
                        Modifier.weight(1.4f), enabled = !vm.busy) {
                        shorten = it
                        saved = false
                    }
                }
                if (shorten) {
                    val queued = state.reviewQueue.size
                    Text(
                        if (queued == 0) "Bỏ bước ôn đầu buổi. Hiện chưa có bài ôn chờ."
                        else "Bỏ bước ôn đầu buổi. $queued bài ôn sẽ dồn sang buổi sau.",
                        style = MaterialTheme.typography.bodySmall, color = Muted
                    )
                }
            }

            SettingsGroup("Đọc và nghe") {
                SettingsRow("Cỡ chữ") {
                    AdultSegments(TextSize.entries.map { it to it.label }, size, Modifier.weight(1.75f), enabled = !vm.busy) {
                        size = it
                        saved = false
                    }
                }
                Surface(color = Color(0xFFFFF6D6), border = BorderStroke(1.dp, Line), shape = ControlShape) {
                    Text("Cây bàng có tán lá to.", Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                        style = LearnText.copy(fontSize = size.prompt, lineHeight = size.promptLine), color = Ink)
                }
                SettingsRow("Giọng đọc", enabled = !vm.busy && tts, onClick = { voiceMenu = true }) {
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
                SettingsRow("Tốc độ đọc") {
                    AdultSegments(SPEECH_RATES, rate, Modifier.weight(1.75f), enabled = !vm.busy && tts) {
                        rate = it
                        saved = false
                    }
                }
                Box(Modifier.widthIn(max = 124.dp)) {
                    AdultFlatButton("Nghe thử", enabled = tts && !vm.busy) {
                        sampleUnavailable = !speech.speak(listOf("Cây bàng có tán lá to."), rate, voice)
                    }
                }
                if (sampleUnavailable && tts) Text("Chưa phát được giọng đọc tiếng Việt.", color = Danger,
                    style = MaterialTheme.typography.bodySmall)
                SettingsRow("Nghe đọc") {
                    Switch(checked = tts, enabled = !vm.busy, onCheckedChange = {
                        tts = it
                        saved = false
                        if (!it) speech.stop()
                    })
                }
                SettingsRow("Âm thanh hiệu ứng") {
                    Switch(checked = sounds, enabled = !vm.busy, onCheckedChange = {
                        sounds = it
                        effects.setEnabled(profile.id, it)
                    })
                }
            }

            SettingsGroup("Mây của con") {
                MayColorPicker(enabled = !vm.busy)
                SettingsRow("Mây nói") {
                    Switch(checked = maySpeaks, enabled = !vm.busy, onCheckedChange = {
                        maySpeaks = it
                        mayVoice.setEnabled(profile.id, it)
                    })
            }

            }

            SettingsGroup("Khoá người lớn") {
                SettingsRow("Thời gian mở") {
                    AdultSegments(listOf(5, 10, 30).map { it to "$it phút" }, unlockMinutes,
                        Modifier.weight(1.75f), enabled = !vm.busy) {
                        unlockMinutes = it
                        saved = false
                    }
            }

            }

            SettingsGroup("Tài khoản") {
                SettingsRow("Đăng xuất", enabled = !vm.busy, onClick = onLogout) { Text("›") }
            }
            if (saved) Text("Đã lưu cài đặt.", color = Grn)
            AdultPanel(outline = Danger.copy(alpha = .55f)) {
                SettingsRow("Xoá tiến độ", enabled = !vm.busy, onClick = onReset, tint = Danger) { Text("›", color = Danger) }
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
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    AdultPanel(outline = Line) {
        SettingsHeading(title)
        content()
    }
}

@Composable
private fun SettingsRow(
    label: String,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    tint: Color = Ink,
    value: @Composable RowScope.() -> Unit
) {
    val action = if (onClick == null) Modifier else Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().then(action).heightIn(min = 44.dp).padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = tint)
            value()
        }
        HorizontalDivider(color = Line)
    }
}

@Composable
private fun SettingsHeading(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
}

@Composable
internal fun DeleteProgressScreen(name: String, onBack: () -> Unit, onDelete: () -> Unit) {
    var confirmation by rememberSaveable(name) { mutableStateOf("") }
    val shownName = name.replace('\u00b7', ',')
    val confirmed = name.isNotBlank() && confirmation.trim() in setOf(name.trim(), shownName.trim())
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().imePadding()) {
        AdultPathBar("Xoá tiến độ", "Về cài đặt", onBack)
        AdultPageBody(Modifier.weight(1f)) {
            AdultPanel(outline = Danger) {
                Text("Tiến độ sẽ xoá", style = MaterialTheme.typography.titleMedium, color = Danger)
                Text("Tiến độ lộ trình, kết quả đã ghi và các bài ôn đang chờ trên thiết bị này.", color = Ink)
            }
            AdultPanel {
                SettingsHeading("Dữ liệu được giữ")
                Text("Hồ sơ $shownName, bài kiểm tra đầu vào và các bài luyện thêm đã tạo.", color = Ink)
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val label = "Gõ tên con “$shownName” để xác nhận"
                Text(label, style = MaterialTheme.typography.bodyMedium, color = Ink)
                OutlinedTextField(
                    confirmation, { confirmation = it },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
                    singleLine = true, shape = ControlShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Card, unfocusedContainerColor = Card,
                        unfocusedBorderColor = Ink, focusedBorderColor = Danger
                    )
                )
            }
            AdultFlatButton("Giữ lại", onClick = onBack)
        }
        AdultPageFooter {
            if (confirmed) {
                PrimaryButton("Xoá tiến độ", color = Danger, onClick = onDelete)
            } else {
                Box(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    Box(Modifier.matchParentSize().offset(y = 4.dp).background(Danger.copy(alpha = .38f), ControlShape))
                    Surface(
                        onClick = onDelete, enabled = false, modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFC4796D), shape = ControlShape,
                        border = BorderStroke(2.5.dp, Ink.copy(alpha = .45f))
                    ) {
                        Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
                            Text("Xoá tiến độ", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
