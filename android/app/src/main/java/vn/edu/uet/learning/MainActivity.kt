package vn.edu.uet.learning

import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.adult.AdultTabScreen
import vn.edu.uet.learning.ui.components.ActiveBookScreen
import vn.edu.uet.learning.ui.components.MotionSettings
import vn.edu.uet.learning.ui.games.NonLaGameScreen
import vn.edu.uet.learning.ui.overview.FamilyReadingDialog
import vn.edu.uet.learning.ui.overview.OverviewScreen
import vn.edu.uet.learning.ui.path.PathEntry
import vn.edu.uet.learning.ui.path.PathHostScreen
import vn.edu.uet.learning.ui.path.PracticeLessonsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle=SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT),
            navigationBarStyle=SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val vm = viewModel<LearningViewModel>()
            LearningTheme(openDyslexic = vm.openDyslexic) { LearningApp(vm) }
        }
    }
}

private enum class Page(val label: String, val icon: Mark) {
    HOME("Tổng quan", Mark.HOME),
    PATH("Lộ trình", Mark.PATH),
    GAMES("Trò chơi", Mark.GAME),
    ADULT("Người lớn", Mark.ADULT),
    PRACTICE("Bài luyện thêm", Mark.BOOK)
}

@Composable private fun LearningApp(vm: LearningViewModel) {
    val context=LocalContext.current
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val speech=remember(context) { ReadAloud(context) }
    val effects=remember(context) { SoundEffects(context) }
    val mayVoice = remember(context, speech) { MayVoice(context, speech) }
    DisposableEffect(speech,effects,lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                speech.stop()
                effects.pause()
            }
            if (event == Lifecycle.Event.ON_START) {
                effects.resume()
                if (!vm.adultUnlocked()) vm.lockAdult()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer);speech.shutdown();effects.release() }
    }
    LaunchedEffect(vm.paused,vm.lesson?.id,vm.loggedIn,vm.result?.submissionId,vm.editorOpen) { speech.stop() }
    var page by rememberSaveable(vm.profile?.id) { mutableStateOf(Page.HOME) }
    var pathFocused by remember { mutableStateOf(false) }
    val pathScreenState = rememberSaveableStateHolder()
    val overviewScreenState = rememberSaveableStateHolder()
    val gamesScreenState = rememberSaveableStateHolder()
    var showWelcomeAssessment by rememberSaveable { mutableStateOf(false) }
    var pathEntry by rememberSaveable(vm.profile?.id) { mutableStateOf<PathEntry?>(null) }
    var replaySessionIndex by rememberSaveable(vm.profile?.id) { mutableStateOf<Int?>(null) }
    var adultFocused by remember { mutableStateOf(false) }
    val adultScreenState = rememberSaveableStateHolder()
    val pathScope = vm.readingPathKey
    LaunchedEffect(vm, pathScope) {
        if (pathScope != null) {
            // A frame callback precedes drawing. Wait until that frame has passed.
            repeat(2) { withFrameNanos { } }
            vm.startPathSync(pathScope)
        }
    }
    var createdProfileId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val createdProfile = vm.profiles.find { it.id == createdProfileId }
    val adultUnlocked = vm.adultUnlockedUntil > SystemClock.elapsedRealtime()
    val unlockDeadline = vm.adultUnlockedUntil
    LaunchedEffect(unlockDeadline) {
        if (unlockDeadline != 0L) {
            delay((unlockDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            if (vm.adultUnlockedUntil == unlockDeadline) {
                vm.lockAdult()
                if (effects.enabled(vm.profile?.id)) effects.play(Effect.LOCK)
            }
        }
    }
    LaunchedEffect(adultUnlocked, vm.busy) {
        if (!adultUnlocked) {
            pathScope?.let(adultScreenState::removeState)
            if (vm.profile != null) confirmLogout = false
            if (vm.editing != null) vm.closeEditor()
        }
    }
    fun selectCreatedProfile(assessment: Boolean) {
        createdProfile?.let { profile ->
            vm.selectProfile(profile) {
                showWelcomeAssessment = assessment
                createdProfileId = null
            }
        }
    }
    val mayProfileKey = pathScope ?: createdProfile?.id?.let(vm::profileStorageKey)
    var mayColor by remember(context, mayProfileKey) { mutableStateOf(MayColor.load(context, mayProfileKey)) }
    val setMayColor: (MayColor) -> Unit = { color ->
        if (mayProfileKey != null) {
            MayColor.save(context, mayProfileKey, color)
            mayColor = color
        }
    }
    val readingRate = vm.readingRate ?: speech.rate(vm.profile?.id)
    val readingVoice = vm.readingVoice
    val playEffect: (Effect) -> Unit = { effect ->
        if (effects.enabled(vm.profile?.id)) effects.play(effect)
    }
    val speakMay: (String, ((Boolean) -> Unit)?) -> Boolean = { words, onPlayback ->
        lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && mayVoice.enabled(vm.profile?.id) &&
            mayVoice.speakText(words, readingRate, readingVoice, onPlayback)
    }
    fun openPath(entry: PathEntry) {
        pathEntry = entry
        page = Page.PATH
    }
    fun closeWelcomeAssessment(scope: String) {
        pathScreenState.removeState("$scope/welcome")
        pathScreenState.removeState(scope)
        showWelcomeAssessment = false
    }
    fun openSavedPath(scope: String) {
        if (showWelcomeAssessment) closeWelcomeAssessment(scope)
        replaySessionIndex = null
        openPath(PathEntry.MAP)
    }
    val openingWelcomeAssessment = showWelcomeAssessment && pathScope != null &&
        vm.loggedIn && !vm.isTeacher && !vm.editorOpen && vm.lesson == null
    val hideNavigation = (page == Page.PATH && pathFocused) ||
        (page == Page.ADULT && adultFocused) || page == Page.PRACTICE || openingWelcomeAssessment
    var confirmClose by remember { mutableStateOf(false) }
    var gatedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun requireAdult(action: () -> Unit) {
        if (vm.isTeacher || vm.adultUnlocked()) action() else {
            playEffect(Effect.LOCK)
            gatedAction = action
        }
    }
    val inLesson = vm.loggedIn && !vm.isTeacher && !vm.editorOpen && vm.profile != null && vm.lesson != null
    val adultTab = vm.loggedIn && !vm.isTeacher && vm.profile != null && page == Page.ADULT && !vm.editorOpen && !inLesson
    val unlockMinutes = vm.adultUnlockDuration
    fun unlockAdult() {
        speech.stopMay()
        vm.unlockAdult(context)
        playEffect(Effect.UNLOCK)
    }

    val bar = when {
        !vm.loggedIn || page == Page.HOME && vm.profile != null && !vm.editorOpen -> null
        vm.isTeacher -> when {
            vm.student != null -> TopBarSpec("Tiến độ học sinh", vm::closeStudent, adult = true)
            vm.openedClass != null -> TopBarSpec(vm.openedClass!!.name, vm::closeClass, adult = true)
            else -> TopBarSpec("Lớp của bạn", null, adult = true)
        }
        vm.editorOpen -> TopBarSpec(if (vm.editing == null) "Thêm hồ sơ" else "Hồ sơ và cài đặt", vm::closeEditor, adult = true)
        createdProfile != null -> TopBarSpec("Hồ sơ đã tạo", null, adult = true)
        vm.profile == null -> TopBarSpec(if (vm.profiles.isEmpty()) "Hồ sơ của con" else "Hôm nay ai học?", null, adult = true)
        page == Page.PATH || page == Page.PRACTICE || page == Page.GAMES -> null
        !adultUnlocked -> TopBarSpec("Cổng người lớn", {
            speech.stopMay()
            page = Page.HOME
        }, adult = true)
        else -> null
    }
    val barBack = bar?.onBack
    fun leaveLesson() {
        if (vm.busy) return
        if (vm.result != null && vm.lesson?.status != null) vm.closeLesson()
        else confirmClose = true
    }
    BackHandler(enabled = inLesson || (!hideNavigation && (barBack != null || page == Page.GAMES))) {
        when {
            inLesson -> leaveLesson()
            page == Page.GAMES && barBack == null -> page = Page.HOME
            else -> barBack?.invoke()
        }
    }
    fun read(segments:List<String>) {
        if(speech.speak(segments,readingRate, readingVoice)) vm.selectPresentationMode("AUDIO")
        else Toast.makeText(context,"Bài này cần giọng đọc tiếng Việt của thiết bị.",Toast.LENGTH_LONG).show()
    }

    MotionSettings(reduceMotion = vm.reduceMotion) {
    CompositionLocalProvider(
        LocalPlayEffect provides playEffect,
        LocalMaySpeech provides speakMay,
        LocalStopMaySpeech provides speech::stopMay,
        LocalMayColor provides mayColor,
        LocalSetMayColor provides setMayColor
    ) {
        Scaffold(containerColor=Paper,
            topBar = {
                if (!inLesson && !hideNavigation && bar != null) {
                    TopBar(bar) {
                        when {
                            vm.isTeacher && vm.student != null -> IconButton(
                                onClick = vm::refreshStudent, enabled = !vm.busy,
                                modifier = Modifier.semantics { contentDescription = "Cập nhật tiến độ" }
                            ) { LineIcon(Mark.REFRESH, color = Ink) }
                            vm.loggedIn && !vm.editorOpen && createdProfile == null &&
                                !vm.isTeacher && vm.profile == null ->
                                LogoutTopBarButton(enabled = !vm.busy, onClick = { confirmLogout = true })
                        }
                    }
                }
            },
            bottomBar = {
                if (vm.loggedIn && !vm.isTeacher && vm.profile != null && !inLesson && !vm.editorOpen && !hideNavigation) {
                    Column {
                        HorizontalDivider(color = Line)
                        NavigationBar(containerColor = Card, tonalElevation = 0.dp, modifier = Modifier.heightIn(min = 64.dp)) {
                            Page.entries.filterNot { it == Page.PRACTICE }.forEach { item ->
                                val selected = page == item
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item != page) {
                                            speech.stop()
                                            playEffect(if (item == Page.ADULT && !adultUnlocked) Effect.LOCK else Effect.TAB)
                                            page = item
                                        }
                                    },
                                    icon = { LineIcon(item.icon, color = if (selected) Org else Muted) },
                                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Yel.copy(alpha = 0.55f),
                                        selectedTextColor = OrgDark,
                                        unselectedTextColor = Muted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            val viewport = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
            Box(
                if (inLesson || hideNavigation && !adultTab) viewport else viewport.statusBarsPadding().imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val screen = when {
                    !vm.loggedIn -> "login"
                    vm.isTeacher -> "teacher/${vm.openedClass?.id}/${vm.student?.id}"
                    vm.editorOpen && vm.editing != null && !adultUnlocked -> "editor-gate"
                    vm.editorOpen -> "editor"
                    inLesson -> "lesson"
                    openingWelcomeAssessment -> "welcome-assessment"
                    vm.profile == null -> if (createdProfile == null) "profiles" else "profile-created"
                    page == Page.PATH -> "path"
                    page == Page.GAMES -> "games"
                    page == Page.PRACTICE -> "practice"
                    page == Page.ADULT -> if (adultUnlocked) "adult" else "adult-gate"
                    pathScope != null -> "home"
                    else -> "unavailable"
                }
                val activeTab = when (screen) {
                    "home", "path", "games", "adult", "adult-gate" -> page
                    else -> null
                }
                ActiveBookScreen(vm.profile?.id to screen, activeTab, Modifier.fillMaxSize()) {
                    if (screen == "login") LoginScreen(vm)
                    else if (vm.loggedIn && !vm.isTeacher && vm.editorOpen) Box(Modifier.widthIn(max = 680.dp)) {
                        if (vm.editing == null || adultUnlocked) {
                            ProfileEditorScreen(vm) { createdProfileId = it }
                        } else AdultGateViewport(
                            unlockMinutes, ::unlockAdult,
                            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    else if(inLesson) LessonScreen(
                        vm,
                        onRead = ::read,
                        onStopReading = { speech.stop() },
                        onPause = { speech.stop(); vm.togglePause() },
                        onExit = ::leaveLesson,
                        requireAdult = ::requireAdult,
                        returnLabel = when {
                            vm.lesson?.status != null -> "Về bài luyện thêm"
                            page == Page.HOME -> "Về tổng quan"
                            else -> "Quay lại"
                        },
                        onEffect = playEffect
                    )
                    else if (screen == "practice" && pathScope != null) {
                        PracticeLessonsScreen(vm, pathScope, vm::openLesson, onBack = { page = Page.HOME })
                    }
                    else if (screen == "games" && pathScope != null) {
                        gamesScreenState.SaveableStateProvider(pathScope) {
                            NonLaGameScreen(
                                scope = pathScope,
                                active = page == Page.GAMES,
                                onDone = { page = Page.HOME },
                                readingSize = vm.textSize
                            )
                        }
                    }
                    else if (screen == "home" && pathScope != null) {
                        overviewScreenState.SaveableStateProvider(pathScope) {
                            var familyReadingOpen by rememberSaveable { mutableStateOf(false) }
                            OverviewScreen(
                                scope = pathScope,
                                learnerName = vm.profile?.name.orEmpty(),
                                onPath = { openPath(PathEntry.MAP) },
                                onStartSession = { openPath(PathEntry.SESSION) },
                                onReadTogether = { familyReadingOpen = true },
                                assignedPracticeCount = vm.assignedPracticeLessons.size,
                                onPractice = { page = Page.PRACTICE },
                                showStatus = vm.error != null
                            ) {
                                ErrorBanner(vm)
                            }
                            if (familyReadingOpen) {
                                FamilyReadingDialog(
                                    scope = pathScope,
                                    size = vm.textSize,
                                    onListen = if (vm.ttsEnabled) ({ passage, onPlayback ->
                                        val clip = speech.lessonClip(passage, readingVoice)
                                        if (!speech.playClips(
                                                listOf(clip), readingRate, readingVoice,
                                                lesson = true, onPlayback = onPlayback
                                            )
                                        ) {
                                            Toast.makeText(context, "Thiết bị chưa phát được giọng đọc tiếng Việt.", Toast.LENGTH_LONG).show()
                                        }
                                    }) else null,
                                    onStopListening = speech::stop,
                                    onClose = { familyReadingOpen = false }
                                )
                            }
                        }
                    }
                    else if (adultTab && adultUnlocked && pathScope != null) {
                        adultScreenState.SaveableStateProvider(pathScope) {
                            AdultTabScreen(
                                vm = vm,
                                scope = pathScope,
                                speech = speech,
                                effects = effects,
                                mayVoice = mayVoice,
                                requireAdult = ::requireAdult,
                                onSaveReadingSettings = vm::saveReadingSettings,
                                onReplaySession = { session ->
                                    replaySessionIndex = session.index
                                    openPath(PathEntry.REPLAY)
                                },
                                onRequestLogout = { confirmLogout = true },
                                onBack = {
                                    adultScreenState.removeState(pathScope)
                                    page = Page.HOME
                                },
                                onFocused = { adultFocused = it },
                                onPathSessionReset = { pathScreenState.removeState(pathScope) },
                                onPlacementSaved = { openSavedPath(pathScope) }
                            )
                        }
                    }
                    else if (vm.loggedIn && !vm.isTeacher && pathScope != null &&
                        (page == Page.PATH || openingWelcomeAssessment)
                    ) {
                        val stateKey = if (openingWelcomeAssessment) "$pathScope/welcome" else pathScope
                        pathScreenState.SaveableStateProvider(stateKey) {
                            PathHostScreen(
                                vm = vm,
                                scope = pathScope,
                                onOpenLesson = vm::openLesson,
                                requireAdult = ::requireAdult,
                                speakAssessment = { segments ->
                                    if (!speech.speak(segments, readingRate, readingVoice)) {
                                        Toast.makeText(context, "Chưa phát được giọng đọc. Con có thể nhờ người lớn đọc.", Toast.LENGTH_LONG).show()
                                    }
                                },
                                speakSession = { segments ->
                                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                                        mayVoice.narrate(
                                            segments, readingRate, readingVoice,
                                            mayEnabled = mayVoice.enabled(vm.profile?.id), lessonEnabled = vm.ttsEnabled
                                        )
                                    }
                                },
                                playRequestedSpeech = { text, completed ->
                                    val started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
                                        speech.speakSegment(text, readingRate, readingVoice, completed)
                                    if (!started) Toast.makeText(context, "Chưa phát được tiếng mẫu. Con có thể nhờ người lớn hỗ trợ.", Toast.LENGTH_SHORT).show()
                                    started
                                },
                                stopSpeech = speech::stop,
                                effect = playEffect,
                                mayEnabled = mayVoice.enabled(vm.profile?.id),
                                onExit = {
                                    if (openingWelcomeAssessment) {
                                        closeWelcomeAssessment(pathScope)
                                    } else page = Page.HOME
                                },
                                onPlacementSaved = { openSavedPath(pathScope) },
                                onAdultResults = {
                                    adultScreenState.removeState(pathScope)
                                    page = Page.ADULT
                                },
                                onDisplayModeChanged = { focused ->
                                    if (!openingWelcomeAssessment) pathFocused = focused
                                },
                                modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally),
                                assessmentOnly = openingWelcomeAssessment,
                                entry = pathEntry.takeUnless { openingWelcomeAssessment },
                                replaySessionIndex = replaySessionIndex,
                                onEntryOpened = {
                                    pathEntry = null
                                    replaySessionIndex = null
                                }
                            )
                        }
                    }
                    else if (screen == "adult-gate") {
                        AdultGateViewport(
                            unlockMinutes, ::unlockAdult,
                            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    else key(vm.loggedIn, vm.profile?.id, page, vm.openedClass?.id, vm.student?.id, createdProfile?.id) {
                        val maxWidth = if (!vm.isTeacher && vm.profile != null) 680.dp else 840.dp
                        Column(Modifier.widthIn(max = maxWidth).fillMaxWidth().navigationBarsPadding()
                            .verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=16.dp),
                            verticalArrangement=Arrangement.spacedBy(18.dp)) {
                            if (vm.loggedIn) {
                                if (vm.busy) Text("Đang tải dữ liệu…", color = Muted)
                                ErrorBanner(vm)
                            }
                            when {
                                vm.isTeacher -> TeacherScreen(vm, onLogout = { confirmLogout = true })
                                createdProfile != null -> ProfileCreatedScreen(
                                    createdProfile, vm.busy, { selectCreatedProfile(true) }, { selectCreatedProfile(false) }
                                )
                                vm.profile == null -> ProfilesScreen(vm)
                                else -> Text("Chưa mở được lộ trình.")
                            }
                        }
                    }
                }
            }
        }
        if (confirmLogout && vm.loggedIn && (vm.profile == null || adultTab && adultUnlocked)) {
            LogoutSheet(vm.isTeacher, vm.busy, onLogout = {
                speech.stop()
                pathScope?.let {
                    adultScreenState.removeState(it)
                    pathScreenState.removeState(it)
                    overviewScreenState.removeState(it)
                    gamesScreenState.removeState(it)
                }
                vm.logout()
                confirmLogout = false
                createdProfileId = null
                showWelcomeAssessment = false
            }, onDismiss = { confirmLogout = false }, learnerName = vm.profile?.name)
        }
        if(confirmClose) AlertDialog(onDismissRequest={confirmClose=false},title={Text("Rời hoạt động?")},
            text={Text(if(vm.result!=null) "Kết quả đã được máy chủ xác nhận lưu." else if(vm.locked)
                "Lượt gửi chưa nhận được xác nhận. Nên ở lại và gửi lại để biết kết quả. Rời đi sẽ xóa bản nháp trên thiết bị."
                else "Câu trả lời chưa gửi sẽ bị xóa. Con có thể chọn tạm nghỉ để giữ lại.")},
            confirmButton={TextButton(onClick={speech.stop();vm.closeLesson();confirmClose=false}){Text("Rời hoạt động")}},
            dismissButton={TextButton(onClick={confirmClose=false}){Text("Ở lại")}})
        gatedAction?.let { action ->
            AdultGate(
                unlockMinutes = unlockMinutes,
                onPass = { unlockAdult(); gatedAction = null; action() },
                onDismiss = {
                    speech.stopMay()
                    gatedAction = null
                }
            )
        }
    }
    }
}
