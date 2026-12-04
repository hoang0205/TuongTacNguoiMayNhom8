package vn.edu.uet.learning.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.edu.uet.learning.BuildConfig
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.components.*

private val IntroCopy = listOf(
    "Mỗi ngày một buổi ngắn, con tự đọc từng tiếng",
    "Lộ trình vừa sức, tự ôn chỗ con còn vướng",
    "Bố mẹ xem con tiến bộ trong 10 giây"
)

@Composable
internal fun LoginScreen(vm: LearningViewModel) {
    var url by rememberSaveable { mutableStateOf(BuildConfig.API_BASE_URL) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(vm, context) { vm.attachPathStorage(context) }
    val liveStatus = Modifier.semantics { liveRegion = LiveRegionMode.Polite }

    BoxWithConstraints(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < 620.dp
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight).padding(horizontal = 24.dp, vertical = if (compact) 12.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 18.dp, Alignment.CenterVertically)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(
                    painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 92.dp else 128.dp).background(Yel, CardShape)
                )
                Text("Mây Học", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            }

            WelcomePager(compact, autoAdvance = !showForm && !vm.busy)

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!showForm) vm.error?.let { message ->
                    InfoCard(color = PinkBg, outline = Danger.copy(alpha = .4f)) { Text(message, liveStatus) }
                }
                PrimaryButton("Đăng nhập", Modifier.fillMaxWidth(), enabled = !vm.busy) {
                    vm.dismissError()
                    showForm = true
                }
                SecondaryButton(
                    if (vm.busy && !showForm) "Đang kết nối…" else "Xem thử",
                    Modifier.fillMaxWidth().then(liveStatus),
                    enabled = !vm.busy && url.isNotBlank()
                ) { vm.tryDemo(url) }
            }
        }
    }
    if (showForm && !vm.loggedIn) {
        BookBottomSheet(onDismissRequest = { showForm = false }) {
            LoginForm(
                vm, url, onUrlChange = { url = it },
                onLogin = { username, password -> vm.login(url, username, password) { showForm = false } }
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
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { index ->
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WelcomeIllustration(index, Modifier.fillMaxWidth().height(if (compact) 104.dp else 150.dp))
                Text(
                    IntroCopy[index], color = Ink, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                IntroCopy.indices.forEach { index ->
                    val selected = index == page
                    Box(
                        Modifier.size(48.dp).selectable(selected, role = Role.Tab) {
                            scope.launch {
                                if (motion) pager.animateScrollToPage(index, animationSpec = Motion.tweenSpec())
                                else pager.scrollToPage(index)
                            }
                        }.semantics { contentDescription = "Trang ${index + 1} trên ${IntroCopy.size}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size(width = if (selected) 20.dp else 8.dp, height = 8.dp)
                                .background(if (selected) Org else Muted, CircleShape)
                        )
                    }
                }
            }
            IconButton(
                onClick = { paused = !paused }, enabled = motion,
                modifier = Modifier.semantics {
                    contentDescription = if (paused) "Tiếp tục tự chuyển trang" else "Tạm dừng tự chuyển trang"
                }
            ) {
                Canvas(Modifier.size(20.dp)) {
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
    onUrlChange: (String) -> Unit,
    onLogin: (String, String) -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var revealPassword by remember { mutableStateOf(false) }
    var connection by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val canLogin = !vm.busy && username.isNotBlank() && password.isNotBlank() && url.isNotBlank()
    val credentialError = vm.error?.startsWith("Tên đăng nhập hoặc mật khẩu") == true
    fun login() {
        if (!canLogin) return
        onLogin(username.trim(), password)
    }
    Column(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Đăng nhập", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                username, { username = it }, label = { Text("Tên đăng nhập") }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, readOnly = vm.busy, shape = ControlShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) })
            )
            OutlinedTextField(
                password, {
                    password = it
                    if (credentialError) vm.dismissError()
                },
                label = { Text("Mật khẩu") }, modifier = Modifier.fillMaxWidth(), singleLine = true, readOnly = vm.busy,
                shape = ControlShape, isError = credentialError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { login() }),
                visualTransformation = if (revealPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val label = if (revealPassword) "Ẩn" else "Hiện"
                    TextButton(onClick = { revealPassword = !revealPassword }, enabled = !vm.busy,
                        modifier = Modifier.semantics { contentDescription = "$label mật khẩu" }) { Text(label) }
                }
            )
            SettingRow("Cài đặt kết nối", onClick = { connection = !connection }) {
                Text(if (connection) "⌄" else "›", color = Muted, style = MaterialTheme.typography.titleLarge)
            }
            if (connection) {
                OutlinedTextField(
                    url, onUrlChange, label = { Text("Địa chỉ máy chủ") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, readOnly = vm.busy, shape = ControlShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { login() })
                )
            }
        }
        vm.error?.let {
            InfoCard(color = PinkBg, outline = Danger.copy(alpha = .4f)) {
                Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Ink)
            }
        }
        PrimaryButton(
            if (vm.busy) "Đang kết nối…" else "Đăng nhập",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }, enabled = canLogin, onClick = ::login
        )
    }
}
