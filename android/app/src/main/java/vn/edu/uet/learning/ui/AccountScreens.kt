package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.uet.learning.data.LearnerProfile
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.path.PathContentLoader
import vn.edu.uet.learning.ui.path.PathEngine
import vn.edu.uet.learning.ui.path.PathStore
import vn.edu.uet.learning.ui.path.nextSession

private val ProfileOutline = Color(0xFFCFB79A)

@Composable
internal fun ProfilesScreen(vm: LearningViewModel) {
    if (vm.profiles.isEmpty() && !vm.busy) {
        AccountWelcome {
            MayCloud(diameter = 112.dp, cheerful = true, line = "Thêm hồ sơ đầu tiên cho con")
            WelcomeHeading("Thêm hồ sơ đầu tiên cho con")
            AccountAction("Thêm hồ sơ", primary = true, onClick = vm::openNewProfile)
        }
    } else {
        val context = LocalContext.current
        val scopes = vm.profiles.filterNot { it.simulated }.associate { it.id to vm.profileStorageKey(it.id) }
        val rhymes by produceState(emptyMap<String, String>(), context, scopes) {
            if (scopes.isEmpty()) {
                value = emptyMap()
            } else {
                value = withContext(Dispatchers.IO) {
                    val path = PathContentLoader.load(context)
                    scopes.mapNotNull { (id, scope) ->
                        val state = scope?.let { PathStore.load(context, it) } ?: return@mapNotNull null
                        val session = state.nextSession(PathEngine.buildSessions(path, state)) ?: return@mapNotNull null
                        id to path.unit(session.unitId).rhyme
                    }.toMap()
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            vm.profiles.forEachIndexed { index, profile ->
                AccountRow(enabled = !vm.busy, onClick = { vm.selectProfile(profile) }) {
                    ProfileAvatar(vm, profile, index)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(profile.name, style = LearnText.copy(fontSize = 23.sp, lineHeight = 26.sp))
                        ProfileSubtitle(vm, profile)
                        rhymes[profile.id]?.let { rhyme ->
                            val rhymeStyle = LearnText.toSpanStyle().copy(fontSize = 16.sp)
                            Text(
                                buildAnnotatedString {
                                    append("Chặng 1, vần ")
                                    withStyle(rhymeStyle) { append(rhyme) }
                                }, style = MaterialTheme.typography.bodySmall, color = Ink
                            )
                        }
                    }
                }
            }
            AccountAction("Thêm hồ sơ cho con", enabled = !vm.busy, onClick = vm::openNewProfile)
        }
    }
}

@Composable
internal fun AccountRow(enabled: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    val play = LocalPlayEffect.current
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Card).border(1.5.dp, ProfileOutline, shape)
            .clickable(enabled = enabled, role = Role.Button) {
                play(Effect.TAP)
                onClick()
            }
            .heightIn(min = 80.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        content()
        Text("›", color = Ink, fontSize = 22.sp, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
internal fun ProfileSubtitle(vm: LearningViewModel, profile: LearnerProfile) {
    profileAge(vm, profile)?.let {
        Text(it, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp), color = Ink)
    }
    if (profile.simulated) {
        Text(
            "Hồ sơ mẫu", Modifier.background(Soft, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
            color = Muted, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
internal fun ProfileAvatar(vm: LearningViewModel, profile: LearnerProfile, fallback: Int) {
    val color = profileColor(vm, profile) ?: ProfileColors[fallback % ProfileColors.size]
    Surface(shape = CircleShape, color = color.fill, border = BorderStroke(2.dp, Ink)) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Text(
                profile.name.take(1).uppercase(), Modifier.clearAndSetSemantics {}, color = Ink,
                style = LearnText.copy(fontSize = 22.sp, lineHeight = 26.sp)
            )
        }
    }
}

@Composable
internal fun ProfileCreatedScreen(
    profile: LearnerProfile, busy: Boolean, onAssessment: () -> Unit, onLater: () -> Unit
) {
    val name = profile.name.replaceFirst(Regex("^bé\\s+", RegexOption.IGNORE_CASE), "")
    val guidance = "Làm bài kiểm tra đầu vào để Mây chọn lộ trình vừa sức"
    AccountWelcome(compactBar = true) {
        MayCloud(diameter = 112.dp, cheerful = true, line = guidance)
        WelcomeHeading("Chào bé $name!")
        MayBubble(guidance, Modifier.fillMaxWidth().padding(start = 8.dp), showMay = false)
        AccountAction("Làm bài đầu vào", primary = true, enabled = !busy, onClick = onAssessment)
        AccountAction("Để sau", enabled = !busy, onClick = onLater)
    }
}

@Composable
private fun AccountWelcome(compactBar: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val bars = WindowInsets.systemBars
    // These screens sit inside the account host's scroll column, which has 16 dp of padding at each end.
    val height = with(density) { (window.height - bars.getTop(density) - bars.getBottom(density)).toDp() }
    val titleBar = if (compactBar) ProfileCreatedBarHeight else AccountTitleBarHeight
    val body = (height - titleBar - 33.dp).coerceAtLeast(0.dp)
    Column(
        Modifier.fillMaxWidth().heightIn(min = body),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        content = content
    )
}

@Composable
private fun WelcomeHeading(title: String) {
    Text(
        title, Modifier.semantics { heading() }, textAlign = TextAlign.Center, color = Ink,
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, lineHeight = 28.sp)
    )
}

@Composable
internal fun LogoutSheet(
    teacher: Boolean, busy: Boolean, onLogout: () -> Unit, onDismiss: () -> Unit, learnerName: String? = null
) {
    AccountSheet("Đăng xuất khỏi Mây Học?", onDismiss, closeLabel = "Đóng xác nhận") { close ->
        Text(
            if (teacher) "Lần sau đăng nhập lại, bạn có thể tiếp tục xem tiến độ của lớp."
            else "Tiến độ của ${learnerName?.takeIf { it.isNotBlank() } ?: "con"} vẫn được lưu trên máy chủ. Lần sau đăng nhập lại là học tiếp.",
            color = Ink, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp)
        )
        AccountAction("Đăng xuất", primary = true, destructive = true, enabled = !busy, onClick = onLogout)
        AccountAction("Ở lại", onClick = close)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountSheet(
    title: String,
    onDismiss: () -> Unit,
    closeLabel: String = "Đóng",
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val play by rememberUpdatedState(LocalPlayEffect.current)
    DisposableEffect(Unit) {
        play(Effect.SHEET_OPEN)
        onDispose { play(Effect.SHEET_CLOSE) }
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch {
            state.hide()
            if (!state.isVisible) onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        sheetMaxWidth = 640.dp,
        shape = shape,
        containerColor = Paper,
        contentColor = Ink,
        scrimColor = Ink.copy(alpha = .4f),
        dragHandle = null
    ) {
        Column(
            Modifier.fillMaxWidth().border(2.dp, Ink, shape).verticalScroll(rememberScrollState())
                .padding(horizontal = 15.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title, Modifier.weight(1f).semantics { heading() }, color = Ink,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, lineHeight = 27.sp)
                )
                AccountIconButton(Mark.CLOSE, closeLabel, raised = true, onClick = close)
            }
            content(close)
        }
    }
}

@Composable
internal fun AccountAction(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    destructive: Boolean = false,
    sheetSubmit: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(if (primary) 16.dp else 11.dp)
    val bg = when {
        destructive -> Color(0xFFA32E29)
        primary -> Org
        else -> Card
    }
    val shadow = if (destructive) Color(0xFF6B201D) else OrgDark
    val interaction = remember { MutableInteractionSource() }
    val play = LocalPlayEffect.current
    Box(
        modifier.fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                play(Effect.TAP)
                onClick()
            }
            .pressScale(interaction, enabled)
            .then(if (primary) Modifier.padding(bottom = 4.dp) else Modifier)
    ) {
        if (primary) {
            Box(Modifier.matchParentSize().offset(y = 4.dp).background(shadow.copy(alpha = if (enabled) 1f else .65f), shape))
        }
        Box(
            Modifier.fillMaxWidth().background(if (enabled || !primary) bg else lerp(bg, Paper, .35f), shape)
                .border(if (primary) 2.5.dp else 1.5.dp, if (enabled) Ink else Ink.copy(alpha = .65f), shape)
                .heightIn(min = if (sheetSubmit) 48.dp else if (primary) 50.dp else 44.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val size = if (sheetSubmit) 17.sp else if (primary) 20.sp else 14.sp
            Text(
                label, textAlign = TextAlign.Center, color = if (primary) Color.White else if (enabled) Ink else Muted,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = size, lineHeight = size * 1.2f,
                    fontWeight = if (primary) FontWeight.ExtraBold else FontWeight.Bold
                )
            )
        }
    }
}
