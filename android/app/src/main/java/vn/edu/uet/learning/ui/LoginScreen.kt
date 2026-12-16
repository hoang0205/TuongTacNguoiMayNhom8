package vn.edu.uet.learning.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.edu.uet.learning.BuildConfig
import vn.edu.uet.learning.data.ConnectionPrefs
import vn.edu.uet.learning.data.ServerDiscovery
import vn.edu.uet.learning.ui.components.*

private val IntroCopy = listOf(
    "Mỗi ngày một buổi ngắn, con tự đọc từng tiếng",
    "Lộ trình vừa sức, tự ôn chỗ con còn vướng",
    "Bố mẹ xem con tiến bộ trong 10 giây"
)

@Composable
internal fun LoginScreen(vm: LearningViewModel) {
    val context = LocalContext.current
    val prefs = remember(context) { ConnectionPrefs(context) }
    var url by rememberSaveable { mutableStateOf(prefs.serverUrl()) }
    var savedUsername by rememberSaveable { mutableStateOf(prefs.username()) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var registerMode by rememberSaveable { mutableStateOf(false) }
    var discoveryStatus by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(vm, context) {
        vm.attachPathStorage(context)
        if (!prefs.hasSavedUrl()) {
            val found = ServerDiscovery.findInLan()
            if (found != null) {
                url = found
                prefs.saveUrl(found)
                discoveryStatus = "Đã tự tìm thấy máy chủ: $found"
            }
        }
    }
    val liveStatus = Modifier.semantics { liveRegion = LiveRegionMode.Polite }

    BoxWithConstraints(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < 620.dp
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight).padding(horizontal = 17.dp, vertical = if (compact) 12.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                MayLetterCloud(
                    rhyme = "a",
                    greeting = "Chào con!",
                    diameter = 64.dp,
                    modifier = Modifier.size(64.dp)
                        .background(Yel, RoundedCornerShape(15.dp))
                        .border(2.dp, Ink, RoundedCornerShape(15.dp))
                )
                Text(
                    "Mây Học", Modifier.semantics { heading() }, color = Ink,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp, lineHeight = 38.sp)
                )
            }
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            WelcomePager(compact, autoAdvance = !showForm && !vm.busy)
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            Spacer(Modifier.weight(1f))

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!showForm) vm.error?.let { message ->
                    InfoCard(color = PinkBg, outline = Danger.copy(alpha = .4f)) { Text(message, liveStatus) }
                }
                AccountAction("Đăng nhập", primary = true, enabled = !vm.busy) {
                    vm.dismissError()
                    registerMode = false
                    showForm = true
                }
                AccountAction(
                    if (vm.busy && !showForm) "Đang kết nối…" else "Xem thử",
                    liveStatus,
                    enabled = !vm.busy && url.isNotBlank()
                ) { vm.tryDemo(url) }
            }
        }
    }
    if (showForm && !vm.loggedIn) {
        AccountSheet(
            if (registerMode) "Đăng ký tài khoản" else "Đăng nhập",
            onDismiss = { showForm = false }
        ) {
            LoginForm(
                vm = vm,
                url = url,
                initialUsername = savedUsername,
                registerMode = registerMode,
                discoveryStatus = discoveryStatus,
                onModeChange = {
                    vm.dismissError()
                    registerMode = it
                },
                onUrlChange = {
                    url = it
                    discoveryStatus = null
                },
                onDiscover = { found ->
                    url = found
                    prefs.saveUrl(found)
                    discoveryStatus = "Đã tìm thấy máy chủ: $found"
                },
                onLogin = { username, password ->
                    vm.login(url, username, password) {
                        prefs.save(url, username)
                        savedUsername = username
                        showForm = false
                    }
                },
                onRegister = { username, password, displayName, role ->
                    vm.register(url, username, password, displayName, role) {
                        prefs.save(url, username)
                        savedUsername = username
                        showForm = false
                    }
                }
            )
        }
    }
}

@Composable
private fun WelcomePager(compact: Boolean, autoAdvance: Boolean) {
    val pager = rememberPagerState { IntroCopy.size }
    var paused by rememberSaveable { mutableStateOf(false) }
    val motion = rememberMotionEnabled()
    val autoplay = rememberDecorationMotion() && autoAdvance && !paused
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val scrolling = pager.isScrollInProgress

    LaunchedEffect(autoplay, page, scrolling) {
        if (autoplay && !scrolling) {
            delay(4_000)
            scope.launch { pager.animateScrollToPage((page + 1) % IntroCopy.size, animationSpec = Motion.tweenSpec()) }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(20.dp)
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().clip(shape).border(2.5.dp, Ink, shape)
        ) { index ->
            val background = when (index) {
                0 -> Soft
                1 -> GrnBg
                else -> PinkBg
            }
            Column(
                Modifier.fillMaxWidth().background(background)
                    .padding(horizontal = 12.dp, vertical = if (compact) 10.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WelcomeIllustration(
                    index,
                    Modifier.widthIn(max = 300.dp).fillMaxWidth().height(if (compact) 110.dp else 165.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    active = index == page && autoAdvance && !paused
                )
                Box(Modifier.widthIn(max = 246.dp).heightIn(min = 46.dp), contentAlignment = Alignment.TopCenter) {
                    Text(
                        IntroCopy[index], color = Ink, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                IntroCopy.indices.forEach { index ->
                    val selected = index == page
                    Box(
                        Modifier.size(44.dp).selectable(selected, role = Role.Tab) {
                            scope.launch {
                                if (motion) pager.animateScrollToPage(index, animationSpec = Motion.tweenSpec())
                                else pager.scrollToPage(index)
                            }
                        }.semantics { contentDescription = "Trang ${index + 1} trên ${IntroCopy.size}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size(width = if (selected) 20.dp else 8.dp, height = 8.dp)
                                .background(if (selected) Org else Card, CircleShape).border(1.dp, Ink, CircleShape)
                        )
                    }
                }
            }
            IconButton(
                onClick = { paused = !paused }, enabled = motion,
                modifier = Modifier.align(Alignment.CenterEnd).semantics {
                    contentDescription = if (paused) "Tiếp tục tự chuyển trang" else "Tạm dừng tự chuyển trang"
                }
            ) {
                Canvas(Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    if (paused) {
                        drawPath(Path().apply {
                            moveTo(w * .25f, h * .13f)
                            lineTo(w * .85f, h * .5f)
                            lineTo(w * .25f, h * .87f)
                            close()
                        }, Ink)
                    } else {
                        drawRect(Ink, Offset(w * .25f, h * .16f), Size(w * .16f, h * .68f))
                        drawRect(Ink, Offset(w * .59f, h * .16f), Size(w * .16f, h * .68f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginForm(
    vm: LearningViewModel,
    url: String,
    initialUsername: String,
    registerMode: Boolean,
    discoveryStatus: String?,
    onModeChange: (Boolean) -> Unit,
    onUrlChange: (String) -> Unit,
    onDiscover: (String) -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit
) {
    var username by rememberSaveable { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("PARENT") }
    var revealPassword by remember { mutableStateOf(false) }
    var connection by rememberSaveable { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val canSubmit = !vm.busy && username.isNotBlank() && password.isNotBlank() && url.isNotBlank() &&
        (!registerMode || password.length >= 6)
    val credentialError = !registerMode && vm.error?.startsWith("Tên đăng nhập hoặc mật khẩu") == true
    fun submit() {
        if (!canSubmit) return
        focus.clearFocus()
        keyboard?.hide()
        if (registerMode) onRegister(username.trim(), password, displayName.trim(), role)
        else onLogin(username.trim(), password)
    }
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier.fillMaxWidth().background(Card, shape).border(1.5.dp, Ink, shape).padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SegmentedControl(
            listOf(false to "Đăng nhập", true to "Đăng ký mới"),
            registerMode,
            enabled = !vm.busy,
            onSelect = onModeChange
        )
        AccountField(
            username, { username = it }, label = "Tên đăng nhập", readOnly = vm.busy,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) })
        )
        if (registerMode) {
            AccountField(
                displayName, { displayName = it.take(40) }, label = "Tên hiển thị (không bắt buộc)", readOnly = vm.busy,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) })
            )
            SegmentedControl(
                listOf("PARENT" to "Phụ huynh", "TEACHER" to "Giáo viên"),
                role,
                enabled = !vm.busy
            ) { role = it }
        }
        AccountField(
            password, {
                password = it
                if (credentialError) vm.dismissError()
            },
            label = if (registerMode) "Mật khẩu (tối thiểu 6 ký tự)" else "Mật khẩu",
            readOnly = vm.busy, error = credentialError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            visualTransformation = if (revealPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                val label = if (revealPassword) "Ẩn" else "Hiện"
                TextButton(
                    onClick = { revealPassword = !revealPassword }, enabled = !vm.busy,
                    modifier = Modifier.semantics { contentDescription = "$label mật khẩu" },
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(label, color = OrgDark, textDecoration = TextDecoration.Underline)
                }
            }
        )
        vm.error?.let { message ->
            val errorShape = RoundedCornerShape(12.dp)
            Text(
                message, Modifier.fillMaxWidth().background(Color(0xFFFBE3DC), errorShape)
                    .border(1.5.dp, Color(0xFFD7A89C), errorShape).padding(horizontal = 10.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = Color(0xFF782922), style = MaterialTheme.typography.bodySmall
            )
        }
        AccountAction(
            if (vm.busy) "Đang kết nối…" else if (registerMode) "Tạo tài khoản" else "Đăng nhập",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            enabled = canSubmit, primary = true, sheetSubmit = true, onClick = ::submit
        )
        Row(
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button) { connection = !connection }
                .semantics { stateDescription = if (connection) "Đang mở" else "Đang đóng" }
                .heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Cài đặt kết nối", style = MaterialTheme.typography.labelMedium, color = Ink)
            Text(if (connection) "⌄" else "›", color = Ink, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {})
        }
        if (connection) {
            AccountField(
                url, onUrlChange, label = "Địa chỉ máy chủ", readOnly = vm.busy || scanning,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
            OutlinedButton(
                onClick = {
                    if (scanning) return@OutlinedButton
                    scanning = true
                    scanMessage = null
                    scope.launch {
                        val found = ServerDiscovery.findInLan()
                        scanning = false
                        if (found != null) {
                            onDiscover(found)
                            scanMessage = "Đã tìm thấy máy chủ trong Wi-Fi."
                        } else {
                            scanMessage = "Không tìm thấy máy chủ trong mạng Wi-Fi hiện tại."
                        }
                    }
                },
                enabled = !vm.busy && !scanning,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = ControlShape
            ) {
                Text(if (scanning) "Đang tìm máy chủ trong Wi-Fi…" else "Tự tìm máy chủ trong Wi-Fi")
            }
            (scanMessage ?: discoveryStatus)?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Composable
private fun AccountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    readOnly: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    error: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.clearAndSetSemantics {}, color = Ink, style = MaterialTheme.typography.bodySmall)
        BasicTextField(
            value, onValueChange,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics {
                contentDescription = label
            },
            textStyle = MaterialTheme.typography.bodySmall.copy(color = Ink),
            singleLine = true,
            readOnly = readOnly,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = SolidColor(Ink),
            decorationBox = { input ->
                val focusBorder = if (focused || error) {
                    Modifier.border(2.dp, Color(0xFF246B94), shape)
                } else Modifier
                Row(
                    Modifier.fillMaxWidth().then(focusBorder).padding(3.dp)
                        .border(if (error) 2.dp else 1.5.dp, if (error) Color(0xFFA32E29) else Ink, shape)
                        .heightIn(min = 44.dp).padding(start = 8.dp, end = if (trailing == null) 8.dp else 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) { input() }
                    trailing?.invoke()
                }
            }
        )
    }
}

@Preview(showBackground = true, name = "Login Screen")
@Composable
private fun LoginScreenPreview() {
    PreviewScreen {
        LoginScreen(vm = remember { previewLoggedOutViewModel() })
    }
}
