package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import vn.edu.uet.learning.R
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

private enum class PathRoute { MAP, PREPARING, SESSION, COMPLETION, LEVEL_UP, PRACTICE_LESSONS, PLACEMENT, ASSESSMENT_REPORT }
internal enum class PathEntry { MAP, SESSION, REPLAY }

@Composable
internal fun PathHostScreen(
    vm: LearningViewModel,
    scope: String,
    onOpenLesson: (Lesson) -> Unit,
    requireAdult: ((() -> Unit) -> Unit),
    speakAssessment: (List<String>) -> Unit,
    speakSession: (List<String>) -> Unit,
    playRequestedSpeech: PathSpeechPlayback,
    mayEnabled: Boolean,
    stopSpeech: () -> Unit,
    effect: (Effect) -> Unit,
    onExit: () -> Unit,
    onPlacementSaved: () -> Unit,
    onAdultResults: () -> Unit,
    onDisplayModeChanged: (focused: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    assessmentOnly: Boolean = false,
    entry: PathEntry? = null,
    replaySessionIndex: Int? = null,
    onEntryOpened: () -> Unit = {}
) {
    val context = LocalContext.current
    val snapshot = rememberPathSnapshot(scope)
    if (snapshot == null) {
        if (entry == PathEntry.SESSION) {
            BackHandler {
                onEntryOpened()
                onExit()
            }
            PathSessionPreparing()
        } else PathLoading()
        return
    }
    val pkg = snapshot.pkg
    var storedState by remember(scope, snapshot.state) { mutableStateOf(snapshot.state) }
    var hasPlacement by remember(scope, snapshot.hasPlacement) { mutableStateOf(snapshot.hasPlacement) }
    val shortened = vm.shortenedPathSession
    val state = remember(storedState, shortened) { storedState.withSessionLength(shortened) }
    var route by rememberSaveable(scope, assessmentOnly) {
        mutableStateOf(
            when {
                !assessmentOnly && entry == PathEntry.SESSION -> PathRoute.PREPARING
                !assessmentOnly -> PathRoute.MAP
                hasPlacement -> PathRoute.ASSESSMENT_REPORT
                else -> PathRoute.PLACEMENT
            }
        )
    }
    DisposableEffect(route) { onDispose { stopSpeech() } }
    var mapPage by rememberSaveable(scope) { mutableStateOf(MapPage.GARDEN) }
    val sessionUi = rememberSaveableStateHolder()
    var replayIndex by rememberSaveable(scope) { mutableStateOf<Int?>(null) }
    var replayCursor by rememberSaveable(scope) { mutableIntStateOf(0) }
    var sessionPlan by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var completedIndex by rememberSaveable(scope) { mutableIntStateOf(0) }
    var newStars by rememberSaveable(scope) { mutableIntStateOf(0) }
    var newSticker by rememberSaveable(scope) { mutableStateOf(false) }
    var celebratedIndex by rememberSaveable(scope) { mutableStateOf<Int?>(null) }
    var streakMilestone by rememberSaveable(scope) { mutableStateOf<Int?>(null) }
    var advancedStrand by rememberSaveable(scope) { mutableStateOf<Strand?>(null) }

    fun updateState(next: PathState) {
        storedState = PathStore.save(context, scope, next, from = storedState)
    }

    val sessions = remember(pkg, state.inserted) {
        PathEngine.buildSessions(pkg, state)
    }
    val current = state.nextSession(sessions)
    val activeSession = current ?: sessions[state.sessionIndex.coerceIn(sessions.indices)]

    fun startCurrent() {
        stopSpeech()
        route = PathRoute.PREPARING
    }

    LaunchedEffect(scope, route) {
        if (route != PathRoute.PREPARING) return@LaunchedEffect
        vm.awaitInitialPathDownload(scope)
        // Read after the download because the snapshot collector can still be reloading.
        val (local, placement) = withContext(Dispatchers.IO) {
            PathStore.load(context, scope) to PathStore.hasPlacement(context, scope)
        }
        if (route != PathRoute.PREPARING) return@LaunchedEffect
        storedState = local
        hasPlacement = placement
        val latest = local.withSessionLength(vm.shortenedPathSession)
        val nextSession = latest.nextSession(PathEngine.buildSessions(pkg, latest))
        if (nextSession == null || !latest.canStudy(placement)) {
            route = PathRoute.MAP
            return@LaunchedEffect
        }

        if (replayIndex != null) sessionUi.removeState("replay")
        replayIndex = null
        var draft = latest
        if (latest.sessionIndex != nextSession.index) {
            draft = latest.copy(sessionIndex = nextSession.index, stepProgress = 0, activeReviewIds = null, skippedTaskIndices = emptyList())
            draft = draft.copy(step = PathEngine.initialStepForSession(draft))
        }
        if (draft.activeReviewIds == null) {
            val reviewIds = if (draft.shortenSession) emptyList()
                else PathEngine.dueReviews(draft).map { it.itemId }
            draft = draft.copy(activeReviewIds = reviewIds)
        }
        val plan = "${nextSession.baseNumber}:${nextSession.isInserted}:${draft.focus}:${draft.activeReviewIds}"
        if (sessionPlan != plan) sessionUi.removeState("session")
        sessionPlan = plan
        vm.openPathSession = OpenPathSession(scope, nextSession, draft, savedFrom = local)
        route = PathRoute.SESSION
    }

    fun saveSessionUpdate(open: OpenPathSession, next: PathState, completed: Boolean = false) {
        storedState = PathStore.save(context, scope, next, from = open.savedFrom, fromSession = true, completed = completed)
        if (!completed) vm.openPathSession = open.copy(state = next, savedFrom = next)
    }

    fun startReplay(index: Int) {
        if (index !in sessions.indices || index !in state.done) {
            route = PathRoute.MAP
            return
        }
        stopSpeech()
        sessionUi.removeState("replay")
        replayIndex = index
        replayCursor = 0
        vm.openPathSession = OpenPathSession(scope, sessions[index], state, replay = true)
        route = PathRoute.SESSION
    }

    LaunchedEffect(scope, entry, replaySessionIndex) {
        when (entry) {
            PathEntry.MAP -> {
                mapPage = MapPage.GARDEN
                route = PathRoute.MAP
            }
            PathEntry.SESSION -> startCurrent()
            PathEntry.REPLAY -> replaySessionIndex?.let(::startReplay) ?: run { route = PathRoute.MAP }
            null -> return@LaunchedEffect
        }
        onEntryOpened()
    }
    SideEffect { onDisplayModeChanged(route != PathRoute.MAP) }
    DisposableEffect(Unit) {
        onDispose {
            onDisplayModeChanged(false)
            stopSpeech()
        }
    }

    val mapUi = rememberSaveableStateHolder()
    BookScreenTransition(route, modifier = Modifier.fillMaxSize()) { destination ->
        when (destination) {
            PathRoute.MAP -> {
                BackHandler { onExit() }
                mapUi.SaveableStateProvider(PathRoute.MAP.name) {
                    PathMapScreen(
                        pkg = pkg,
                        state = state,
                        sessions = sessions,
                        ready = state.canStudy(hasPlacement),
                        learnerName = vm.profile?.name,
                        page = mapPage,
                        onPage = { mapPage = it },
                        celebratedIndex = celebratedIndex,
                        onCelebrationStarted = { celebratedIndex = null },
                        onStartCurrent = ::startCurrent,
                        practiceLessonCount = vm.assignedPracticeLessons.size,
                        onOpenPractice = { route = PathRoute.PRACTICE_LESSONS },
                        onOpenPlacement = {
                            stopSpeech()
                            requireAdult {
                                route = if (hasPlacement) PathRoute.ASSESSMENT_REPORT else PathRoute.PLACEMENT
                            }
                        },
                        onReviewCompletedSession = ::startReplay,
                        modifier = modifier
                    )
                }
            }
            PathRoute.PREPARING -> {
                BackHandler { route = PathRoute.MAP }
                PathSessionPreparing()
            }
            PathRoute.SESSION -> {
                val open = vm.openPathSession?.takeIf { it.scope == scope }
                if (open == null) {
                    // A retained draft survives rotation. Restore from storage after process death.
                    LaunchedEffect(Unit) {
                        val replay = replayIndex?.let(sessions::getOrNull)
                        if (replay != null) vm.openPathSession = OpenPathSession(scope, replay, state, replay = true)
                        else route = PathRoute.PREPARING
                    }
                    PathSessionPreparing()
                    return@BookScreenTransition
                }
                val displayedSession = open.session
                val sessionState = if (open.replay) open.state.copy(
                    sessionIndex = displayedSession.index,
                    stepProgress = replayCursor,
                    activeReviewIds = emptyList(),
                    skippedTaskIndices = emptyList()
                ) else open.state
                val uiKey = if (open.replay) "replay" else "session"
                sessionUi.SaveableStateProvider(uiKey) {
                    SessionScreen(
                        pkg = pkg,
                        state = sessionState,
                        session = displayedSession,
                        size = vm.textSize,
                        voiceEnabled = vm.ttsEnabled,
                        mayEnabled = mayEnabled,
                        speak = speakSession,
                        playRequestedSpeech = playRequestedSpeech,
                        stopSpeech = stopSpeech,
                        effect = effect,
                        onUpdateState = { next ->
                            if (open.replay) replayCursor = next.stepProgress else saveSessionUpdate(open, next)
                        },
                        onComplete = { finished ->
                            if (route == PathRoute.SESSION) {
                                advancedStrand = null
                                newStars = 0
                                newSticker = false
                                streakMilestone = if (!open.replay) {
                                    val today = PathEngine.currentEpochDay()
                                    val completed = PathEngine.completeSession(pkg, finished, today)
                                        .withSessionLength(shortened, startingNext = true)
                                    advancedStrand = listOf(Strand.M1, Strand.M2).firstOrNull { strand ->
                                        (completed.strandLevel[strand] ?: 1) > (finished.strandLevel[strand] ?: 1)
                                    }
                                    newStars = completed.stars - finished.stars
                                    val unitSessions = PathEngine.buildSessions(pkg, finished)
                                        .filter { !it.isInserted && it.unitId == displayedSession.unitId }
                                    newSticker = unitSessions.isNotEmpty() &&
                                        unitSessions.any { it.index !in finished.done } &&
                                        unitSessions.all { it.index in completed.done }
                                    saveSessionUpdate(open, completed, completed = true)
                                    celebratedIndex = PathEngine.buildSessions(pkg, storedState).firstOrNull {
                                        it.baseNumber == displayedSession.baseNumber && it.isInserted == displayedSession.isInserted
                                    }?.index?.takeIf { finished.sessionIndex !in finished.done }
                                    PathEngine.reachedStreakMilestone(finished, completed, today)
                                } else null
                                completedIndex = sessionState.sessionIndex
                                sessionUi.removeState(uiKey)
                                route = PathRoute.COMPLETION
                            }
                        },
                        onExitToMap = {
                            stopSpeech()
                            if (open.replay) sessionUi.removeState(uiKey)
                            vm.openPathSession = null
                            replayIndex = null
                            route = PathRoute.MAP
                        }
                    )
                }
            }
            PathRoute.COMPLETION -> {
                fun returnToMap() {
                    stopSpeech()
                    replayIndex = null
                    vm.openPathSession = null
                    mapPage = MapPage.GARDEN
                    route = PathRoute.MAP
                }
                BackHandler(onBack = ::returnToMap)
                val completedSession = vm.openPathSession?.takeIf { it.scope == scope }?.session
                    ?: sessions.getOrNull(completedIndex) ?: activeSession
                SessionCompletionScreen(
                    pkg = pkg,
                    state = state,
                    session = completedSession,
                    size = vm.textSize,
                    effect = effect,
                    newStars = newStars,
                    newSticker = newSticker,
                    streakMilestone = streakMilestone,
                    onMap = {
                        if (advancedStrand == null) returnToMap() else route = PathRoute.LEVEL_UP
                    },
                    onAdultResults = {
                        requireAdult {
                            returnToMap()
                            onAdultResults()
                        }
                    }
                )
            }
            PathRoute.LEVEL_UP -> {
                fun returnToMap() {
                    stopSpeech()
                    advancedStrand = null
                    replayIndex = null
                    vm.openPathSession = null
                    mapPage = MapPage.GARDEN
                    route = PathRoute.MAP
                }
                BackHandler(onBack = ::returnToMap)
                PathLevelUp(advancedStrand ?: Strand.M1, ::returnToMap)
            }
            PathRoute.PRACTICE_LESSONS -> PracticeLessonsScreen(
                vm = vm,
                scope = scope,
                onOpen = onOpenLesson,
                onBack = { route = PathRoute.MAP }
            )
            PathRoute.PLACEMENT, PathRoute.ASSESSMENT_REPORT -> {
                val showReport = destination == PathRoute.ASSESSMENT_REPORT
                ReadingPathScreen(
                    vm = vm,
                    scope = scope,
                    adult = requireAdult,
                    play = speakAssessment,
                    stop = stopSpeech,
                    effect = effect,
                    onBack = {
                        hasPlacement = PathStore.hasPlacement(context, scope)
                        if (assessmentOnly) onExit()
                        else route = PathRoute.MAP
                    },
                    onFocusSelected = { focus ->
                        hasPlacement = true
                        sessionUi.removeState("session")
                        val mapped = focusToStrand(focus)
                        val updated = state.copy(focus = mapped, stepProgress = 0, activeReviewIds = null, skippedTaskIndices = emptyList())
                        updateState(updated.copy(step = PathEngine.initialStepForSession(updated)))
                        onPlacementSaved()
                    },
                    modifier = modifier,
                    showAssessmentReport = showReport,
                    reportBackLabel = if (assessmentOnly) "Về tổng quan" else "Về lộ trình"
                )
            }
        }
    }
}

private enum class MapPage { GARDEN, CHAPTERS, SESSIONS }
private enum class SessionStatus(val label: String, val color: Color) {
    CURRENT("Đang học", Color(0xFFFFE5A0)),
    DONE("Xong", GrnBg),
    LOCKED("Khoá", Soft)
}

private fun GeneratedSession.status(state: PathState, current: GeneratedSession?): SessionStatus = when {
    index in state.done -> SessionStatus.DONE
    index == current?.index -> SessionStatus.CURRENT
    else -> SessionStatus.LOCKED
}

private const val LockedSessionNotice = "Học xong buổi trước rồi mở nhé"
private val ReviewPurple = Color(0xFFE6D6FA)

@Composable
private fun PathMapScreen(
    pkg: PathPackage,
    state: PathState,
    sessions: List<GeneratedSession>,
    ready: Boolean,
    learnerName: String?,
    page: MapPage,
    onPage: (MapPage) -> Unit,
    celebratedIndex: Int?,
    onCelebrationStarted: () -> Unit,
    onStartCurrent: () -> Unit,
    practiceLessonCount: Int,
    onOpenPractice: () -> Unit,
    onOpenPlacement: () -> Unit,
    onReviewCompletedSession: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val current = remember(state, sessions) { state.nextSession(sessions) }
    val baseSessions = remember(sessions) { sessions.filterNot { it.isInserted } }
    val baseDone = remember(baseSessions, state.done) { baseSessions.count { it.index in state.done } }
    val rhymes = remember(pkg, baseSessions) { baseSessions.map { pkg.unit(it.unitId).rhyme }.distinct() }
    var expandedIndex by rememberSaveable(current?.index) { mutableStateOf(current?.index) }
    var previewIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var showLockNotice by rememberSaveable { mutableStateOf(false) }
    val playEffect = LocalPlayEffect.current
    val say = LocalMaySpeech.current

    fun showPreview(session: GeneratedSession) {
        showLockNotice = session.status(state, current) == SessionStatus.LOCKED
        if (showLockNotice) {
            playEffect(Effect.LOCK)
            say(LockedSessionNotice, null)
        } else previewIndex = session.index
    }

    BackHandler(enabled = ready && page != MapPage.GARDEN) {
        showLockNotice = false
        onPage(if (page == MapPage.SESSIONS) MapPage.CHAPTERS else MapPage.GARDEN)
    }

    Column(
        modifier.widthIn(max = 680.dp).fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!ready) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The large Mây below is the interactive mascot for this page.
                Text("Lộ trình", style = MaterialTheme.typography.headlineSmall)
            }
            FirstPathScreen(Modifier.weight(1f))
            if (practiceLessonCount > 0) {
                SecondaryButton("Bài luyện thêm", onClick = onOpenPractice)
            }
            PrimaryButton("Làm bài đầu vào", onClick = onOpenPlacement)
        } else {
            val pageUi = rememberSaveableStateHolder()
            BookScreenTransition(page, Modifier.weight(1f).fillMaxWidth()) { destination ->
                pageUi.SaveableStateProvider(destination.name) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (destination) {
                            MapPage.GARDEN -> {
                                GardenHeader(learnerName, state)
                                GardenMap(
                                    pkg = pkg,
                                    sessions = sessions,
                                    state = state,
                                    current = current,
                                    baseProgress = "$baseDone/${baseSessions.size} buổi",
                                    celebratedIndex = celebratedIndex,
                                    onCelebrationStarted = onCelebrationStarted,
                                    onChapters = {
                                        showLockNotice = false
                                        onPage(MapPage.CHAPTERS)
                                    },
                                    onPractice = onOpenPractice.takeIf { practiceLessonCount > 0 },
                                    onSession = ::showPreview,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            MapPage.CHAPTERS -> {
                                RouteHeading("Các chặng") { onPage(MapPage.GARDEN) }
                                ChapterList(
                                    baseProgress = "$baseDone/${baseSessions.size} buổi",
                                    chapterDone = baseDone == baseSessions.size,
                                    advanced = state.strandLevel.values.any { it > 1 },
                                    rhymes = rhymes,
                                    onOpen = { onPage(MapPage.SESSIONS) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            MapPage.SESSIONS -> {
                                RouteHeading("Các buổi của Chặng 1") {
                                    showLockNotice = false
                                    onPage(MapPage.CHAPTERS)
                                }
                                ChapterSessions(
                                    pkg, state, sessions, current, expandedIndex,
                                    onExpand = { index ->
                                        showLockNotice = false
                                        expandedIndex = index.takeUnless { it == expandedIndex }
                                    },
                                    onPreview = ::showPreview,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showLockNotice && ready) {
            MayBubble(LockedSessionNotice, Modifier.fillMaxWidth(), showMay = page != MapPage.GARDEN)
        }
    }

    sessions.getOrNull(previewIndex ?: -1)?.let { session ->
        SessionPreview(
            pkg = pkg,
            state = state,
            session = session,
            done = session.index in state.done,
            showMay = page == MapPage.SESSIONS,
            onDismiss = { previewIndex = null },
            onStart = {
                previewIndex = null
                if (session.index in state.done) onReviewCompletedSession(session.index)
                else if (session.index == current?.index) onStartCurrent()
            }
        )
    }
}

@Composable
private fun GardenHeader(name: String?, state: PathState) {
    val today = PathEngine.currentEpochDay()
    val streak = remember(state.completionsByDay, today) {
        PathEngine.currentStreak(state.completionsByDay.orEmpty(), today)
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        MayCloud(diameter = 44.dp, line = "Chào con!")
        Text(
            name?.trim()?.takeIf { it.isNotEmpty() }?.let { "Chào $it" } ?: "Chào con",
            Modifier.weight(1f), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        GardenCounter(streak, "$streak ngày liền") { StreakFlame(Modifier.size(18.dp), streak > 0) }
        GardenCounter(state.stars, "${state.stars} sao") { PathStar(Modifier.size(18.dp)) }
    }
}

@Composable
private fun GardenCounter(value: Int, description: String, icon: @Composable () -> Unit) {
    Row(
        Modifier.background(Card, CircleShape).border(1.5.dp, Ink, CircleShape)
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(value.toString(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
private fun GardenMap(
    pkg: PathPackage,
    sessions: List<GeneratedSession>,
    state: PathState,
    current: GeneratedSession?,
    baseProgress: String,
    celebratedIndex: Int?,
    onCelebrationStarted: () -> Unit,
    onChapters: () -> Unit,
    onPractice: (() -> Unit)?,
    onSession: (GeneratedSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
    val labels = remember(sessions) {
        sessions.map { session ->
            when {
                session.isInserted -> "Ôn lại"
                session.mode == StoryMode.READ -> "Đọc"
                else -> "Nghe"
            }
        }
    }
    val labelSizes = remember(labels, textMeasurer, labelStyle, density) {
        labels.map { label ->
            val size = textMeasurer.measure(label, labelStyle, softWrap = false).size
            with(density) { DpSize(size.width.toDp() + 12.dp, size.height.toDp() + 4.dp) }
        }
    }
    val milestones = remember(sessions) {
        sessions.filterNot { it.isInserted }.distinctBy { it.unitId }.mapNotNull { session ->
            val detail = when (session.unitId) {
                "an" -> VillageDetail.FENCE
                "at" -> VillageDetail.WINDMILL
                "om" -> VillageDetail.POND
                "op" -> VillageDetail.BRIDGE
                else -> null
            }
            detail?.let { session.index to it }
        }.toMap()
    }
    val target = remember { BringIntoViewRequester() }
    val scroll = rememberScrollState()
    val destination = current?.index ?: celebratedIndex
    val motion = rememberDecorationMotion()
    val doneIndices = remember(state.done) { state.done.toSet() }
    val upcomingIndex = current?.let { active ->
        sessions.firstOrNull { it.index > active.index && it.index !in doneIndices }?.index
    }
    val transition = remember { Animatable(1f) }
    var activeCelebration by remember { mutableStateOf(celebratedIndex) }
    var positioned by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (activeCelebration != null) onCelebrationStarted()
        if (destination != null && destination > 1 && (scroll.value == 0 || activeCelebration != null)) {
            withFrameNanos { }
            target.bringIntoView()
        }
        positioned = true
    }
    LaunchedEffect(positioned, motion, activeCelebration) {
        if (positioned && activeCelebration != null) {
            if (motion) {
                transition.snapTo(0f)
                transition.animateTo(1f, Motion.tweenSpec(Motion.CelebrationMillis))
            } else transition.snapTo(1f)
            activeCelebration = null
        }
    }

    Column(modifier.fillMaxWidth().clip(CardShape).background(Meadow).border(2.dp, Ink, CardShape)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                Modifier.clip(CircleShape).background(Card).border(2.5.dp, Ink, CircleShape)
                    .bookClickable(onClick = onChapters)
                    .heightIn(min = 56.dp).padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chặng 1 ▾", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
            }
            Text(
                baseProgress,
                Modifier.background(Card, CircleShape).border(1.5.dp, Ink, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f)
                .bottomScrollFade(Meadow) { scroll.canScrollForward }
                .verticalScroll(scroll)
        ) {
            val mapWidth = maxWidth
            val rowHeight = with(density) {
                val labelHeight = labelSizes.maxOfOrNull { it.height } ?: 0.dp
                maxOf(150.dp, mapNodeDiameter(current = true) / 2 + MapLabelGap + labelHeight + 45.dp).roundToPx().toDp()
            }
            val practiceIndex = 1.coerceAtMost(sessions.lastIndex)
            Box(Modifier.fillMaxWidth().height(rowHeight * sessions.size + 18.dp)) {
                Box(Modifier.fillMaxWidth().height(rowHeight * sessions.size)) {
                    VillageMapCanvas(
                        nodeCount = sessions.size,
                        currentIndex = current?.index ?: -1,
                        doneIndices = doneIndices,
                        celebratedIndex = activeCelebration.takeIf { motion },
                        transition = { transition.value },
                        modifier = Modifier.matchParentSize(),
                        labelSizes = labelSizes,
                        milestones = milestones,
                        practiceIndex = practiceIndex.takeIf { onPractice != null },
                        motion = motion
                    )
                    Column(Modifier.fillMaxSize()) {
                        sessions.forEach { session ->
                            key(session.index) {
                                val status = session.status(state, current)
                                val offset = mapWidth * (villageNodeBias(session.index) / 2f)
                                val focusModifier = if (session.index == destination) {
                                    Modifier.bringIntoViewRequester(target)
                                } else Modifier
                                Box(
                                    Modifier.fillMaxWidth().height(rowHeight).then(focusModifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val nodeSize = mapNodeDiameter(status == SessionStatus.CURRENT)
                                    val rhyme = pkg.unit(session.unitId).rhyme
                                    SessionMapNode(
                                        session, rhyme, labels[session.index], status, session.index == upcomingIndex,
                                        Modifier.absoluteOffset(x = offset),
                                        onClick = { onSession(session) }
                                    )
                                    val labelSize = labelSizes[session.index]
                                    Text(
                                        labels[session.index],
                                        Modifier.absoluteOffset(
                                            x = offset, y = nodeSize / 2 + MapLabelGap + labelSize.height / 2
                                        ).background(Card, CircleShape).border(1.dp, Ink, CircleShape)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .clearAndSetSemantics {},
                                        style = labelStyle, softWrap = false
                                    )
                                    if (status == SessionStatus.CURRENT && mapWidth >= 280.dp &&
                                        (session.index != practiceIndex || onPractice == null)
                                    ) {
                                        val away = if (offset < 0.dp) 1 else -1
                                        MayBubble("Hôm nay", Modifier.absoluteOffset(x = offset + 108.dp * away),
                                            showMay = false)
                                    }
                                    if (session.index == practiceIndex && onPractice != null) {
                                        MapPracticeMarker(
                                            Modifier.align(AbsoluteAlignment.CenterLeft).absolutePadding(left = 12.dp),
                                            onPractice
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapPracticeMarker(modifier: Modifier, onOpen: () -> Unit) {
    Column(
        modifier.bookClickable(onClick = onOpen).semantics { contentDescription = "Bài luyện thêm" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().offset(2.dp, 3.dp).background(Ink, CircleShape))
            Box(Modifier.matchParentSize().background(Yel, CircleShape).border(2.5.dp, Ink, CircleShape))
            PathStar(Modifier.size(40.dp))
        }
        Text(
            "Bài thêm", Modifier.background(Card, CircleShape).border(1.5.dp, Ink, CircleShape)
                .padding(horizontal = 7.dp, vertical = 3.dp).clearAndSetSemantics {},
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun SessionMapNode(
    session: GeneratedSession,
    rhyme: String,
    label: String,
    status: SessionStatus,
    upcoming: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val current = status == SessionStatus.CURRENT
    val done = status == SessionStatus.DONE
    val locked = status == SessionStatus.LOCKED && !upcoming
    val fill = when {
        session.isInserted && locked -> Color(0xFFF0E7F6)
        session.isInserted -> ReviewPurple
        done -> Grn
        current -> Yel
        locked -> Color(0xFFF9F4E9)
        else -> Color(0xFFF4EBD9)
    }
    val textColor = when {
        locked -> Muted
        done && !session.isInserted -> Card
        else -> Ink
    }
    MapLessonDisc(
        rhyme = rhyme,
        current = current,
        fill = fill,
        textColor = textColor,
        mode = session.mode,
        statusMark = when {
            done -> Mark.CHECK
            locked -> Mark.LOCK
            else -> null
        },
        modifier = modifier.size(mapNodeDiameter(current)).bookClickable(onClick = onClick)
            .semantics {
                contentDescription = if (session.isInserted) "$label $rhyme" else "${session.displayLabel}, $label $rhyme"
                stateDescription = if (upcoming) "Sắp tới, khoá" else status.label
                role = Role.Button
            }
    )
}

@Composable
private fun RouteHeading(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RouteIconButton(Mark.BACK, "Quay lại", onBack)
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun RouteIconButton(icon: Mark, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(56.dp).bookClickable(onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Spacer(Modifier.matchParentSize().padding(end = 3.dp, bottom = 3.dp)
            .offset(3.dp, 3.dp).background(Ink, ControlShape))
        Box(
            Modifier.matchParentSize().padding(end = 3.dp, bottom = 3.dp)
                .background(Card, ControlShape).border(2.dp, Ink, ControlShape),
            contentAlignment = Alignment.Center
        ) { LineIcon(icon, color = Ink) }
    }
}

@Composable
private fun RouteCard(color: Color = Card, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Spacer(Modifier.matchParentSize().offset(4.dp, 4.dp).background(Ink, CardShape))
        Column(
            Modifier.fillMaxWidth().background(color, CardShape).border(2.5.dp, Ink, CardShape)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            content = content
        )
    }
}

@Composable
private fun ChapterList(
    baseProgress: String,
    chapterDone: Boolean,
    advanced: Boolean,
    rhymes: List<String>,
    onOpen: () -> Unit,
    modifier: Modifier
) {
    val scroll = rememberScrollState()
    Column(
        modifier.fillMaxWidth().bottomScrollFade(Paper) { scroll.canScrollForward }
            .verticalScroll(scroll).padding(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        RouteCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Chặng 1", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                RouteStatus(if (chapterDone) SessionStatus.DONE else SessionStatus.CURRENT,
                    label = if (chapterDone) "Đã xong" else "Đang học")
            }
            Text(rhymes.joinToString(", "), style = LearnText.copy(fontSize = 25.sp, lineHeight = 31.sp))
            Text(baseProgress, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(9.dp))
            PrimaryButton("Xem các buổi", Modifier.fillMaxWidth(), onClick = onOpen)
        }
        for (chapter in 2..3) {
            RouteCard(color = Color(0xFFF5EAD9)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Chặng $chapter", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    LineIcon(Mark.LOCK, Modifier.size(19.dp).semantics { contentDescription = "Đang khoá" }, Ink)
                }
                Text("Vần mới", style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (chapter == 2 && advanced) "Đang chuẩn bị" else "Mở khi xong Chặng ${chapter - 1}",
                    style = MaterialTheme.typography.labelSmall, color = Muted
                )
            }
        }
    }
}

@Composable
private fun ChapterSessions(
    pkg: PathPackage,
    state: PathState,
    sessions: List<GeneratedSession>,
    current: GeneratedSession?,
    expandedIndex: Int?,
    onExpand: (Int) -> Unit,
    onPreview: (GeneratedSession) -> Unit,
    modifier: Modifier
) {
    val groups = remember(sessions) { sessions.groupBy { it.unitId }.entries.toList() }
    val list = rememberLazyListState()
    LazyColumn(
        modifier.fillMaxWidth().bottomScrollFade(Paper) { list.canScrollForward },
        state = list,
        contentPadding = PaddingValues(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        items(groups, key = { it.key }) { (rhyme, group) ->
            RouteCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(pkg.unit(rhyme).rhyme, Modifier.weight(1f),
                        style = LearnText.copy(fontSize = 27.sp, lineHeight = 33.sp))
                    when {
                        group.filterNot { it.isInserted }.all { it.index in state.done } ->
                            LineIcon(Mark.CHECK, Modifier.size(19.dp)
                                .semantics { contentDescription = "Đã xong" }, Ink)
                        group.any { it.index == current?.index } -> RouteStatus(SessionStatus.CURRENT)
                        else -> LineIcon(Mark.LOCK, Modifier.size(19.dp)
                            .semantics { contentDescription = "Đang khoá" }, Ink)
                    }
                }
                group.forEach { session ->
                    key(session.index) {
                        val status = session.status(state, current)
                        val expanded = session.index == expandedIndex
                        val verb = if (session.mode == StoryMode.READ) "Đọc" else "Nghe"
                        HorizontalDivider(color = Line)
                        Column(
                            Modifier.fillMaxWidth()
                                .then(if (session.isInserted) Modifier.background(ReviewPurple.copy(alpha = .45f)) else Modifier)
                                .bookClickable { onExpand(session.index) }
                                .semantics { stateDescription = if (expanded) "Đang mở" else "Đang thu gọn" }
                                .heightIn(min = 56.dp).padding(vertical = 5.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    session.displayLabel, Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                RouteStatus(status)
                            }
                            Text(
                                "$verb: ${pkg.story(session.storyId).title}",
                                style = MaterialTheme.typography.bodySmall, color = Muted
                            )
                        }
                        if (expanded) {
                            val tasks = sessionTasks(pkg, state, session, status != SessionStatus.CURRENT)
                            SessionTaskGroups(tasks, compact = false)
                            Spacer(Modifier.height(7.dp))
                            SecondaryButton(
                                if (status == SessionStatus.DONE) "Học lại" else "Học buổi này",
                                Modifier.fillMaxWidth(), minHeight = 56.dp
                            ) { onPreview(session) }
                            Spacer(Modifier.height(3.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteStatus(status: SessionStatus, label: String = status.label) {
    Text(
        label,
        Modifier.background(status.color, CircleShape).padding(horizontal = 7.dp, vertical = 2.dp),
        color = if (status == SessionStatus.DONE) Color(0xFF315A3A) else Ink,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold)
    )
}

@Composable
private fun sessionTasks(pkg: PathPackage, state: PathState, session: GeneratedSession, withoutReviews: Boolean): List<SessionTask> =
    remember(pkg, state, session, withoutReviews) {
        val previewState = if (withoutReviews) state.copy(activeReviewIds = emptyList()) else state
        buildSessionTasks(pkg, previewState, session)
    }

@Composable
private fun SessionPreview(
    pkg: PathPackage,
    state: PathState,
    session: GeneratedSession,
    done: Boolean,
    showMay: Boolean,
    onDismiss: () -> Unit,
    onStart: () -> Unit
) {
    val tasks = sessionTasks(pkg, state, session, done)
    BookBottomSheet(onDismissRequest = onDismiss, containerColor = Paper) { closeThen ->
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false)
                    .bottomScrollFade(Paper) { scroll.canScrollForward }
                    .verticalScroll(scroll).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(session.displayLabel, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    RouteIconButton(Mark.CLOSE, "Đóng xem trước") { closeThen(onDismiss) }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pkg.unit(session.unitId).rhyme, style = LearnText.copy(fontSize = 56.sp, lineHeight = 64.sp))
                        Text(pkg.story(session.storyId).title, style = MaterialTheme.typography.titleMedium, color = Muted)
                    }
                    if (showMay) {
                        MayCloud(diameter = 86.dp, cheerful = done, line = "Mình học cùng nhau nhé!")
                    }
                }
                SessionTaskGroups(tasks, compact = true)
            }
            PrimaryButton("Học thôi", Modifier.fillMaxWidth()) { closeThen(onStart) }
        }
    }
}

@Composable
private fun SessionTaskGroups(tasks: List<SessionTask>, compact: Boolean) {
    val groups = listOf(SessionStep.REVIEW to "Ôn", SessionStep.FOCUS to "Học", SessionStep.STORY to "Đọc truyện")
    val grouped = remember(tasks) { tasks.groupBy { it.step } }
    val shape = RoundedCornerShape(12.dp)
    if (compact) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            groups.zip(listOf("Ôn", "Học", "Đọc")).forEach { (group, title) ->
                Column(
                    Modifier.weight(1f).background(Card, shape).border(1.dp, Ink, shape)
                        .padding(horizontal = 3.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(title, style = MaterialTheme.typography.labelSmall)
                    Text(
                        grouped[group.first].orEmpty().size.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    } else {
        Column(
            Modifier.fillMaxWidth().background(Paper, shape).border(1.dp, Line, shape)
                .padding(horizontal = 9.dp)
        ) {
            groups.forEachIndexed { index, (step, title) ->
                if (index > 0) HorizontalDivider(color = Line)
                val items = grouped[step].orEmpty()
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text("$title: ${items.size} bài", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    if (items.isNotEmpty()) {
                        Text(
                            items.map { it.previewTitle() }.distinct().joinToString(", "),
                            style = MaterialTheme.typography.bodySmall, color = Muted
                        )
                    }
                }
            }
        }
    }
}

private fun SessionTask.previewTitle(): String = when (this) {
    is SessionTask.ReviewListen -> "Nghe chọn tiếng"
    is SessionTask.ListenPick -> "Nghe và chọn"
    is SessionTask.ReviewQuestion, is SessionTask.StoryQuestionTask -> "Trả lời câu hỏi"
    is SessionTask.Count -> "Đếm tiếng"
    is SessionTask.BoxItem -> "Ô âm"
    is SessionTask.ReadCheck -> title
    is SessionTask.ChangeChain -> "Đổi một phần"
    is SessionTask.GridBuild -> "Ghép tiếng"
    is SessionTask.FluencyEcho -> "Đọc theo cụm"
    is SessionTask.FocusStoryListenOnly -> "Nghe truyện"
    is SessionTask.KeyWordCards -> "Thẻ từ khó"
    is SessionTask.PictureMatch -> "Nối từ với tranh"
    is SessionTask.Dialogic -> "Trò chuyện"
    SessionTask.FinishTask -> "Hoàn thành"
}

@Composable
private fun FirstPathScreen(modifier: Modifier) {
    val scroll = rememberScrollState()
    val invitation = "Mời người lớn cùng con làm bài kiểm tra đầu vào."
    BoxWithConstraints(modifier.fillMaxWidth().bottomScrollFade(Paper) { scroll.canScrollForward }) {
        val viewportHeight = maxHeight
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = viewportHeight).padding(bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MayCloud(diameter = 112.dp, line = invitation)
            Text(
                "Bắt đầu lộ trình", Modifier.padding(top = 8.dp, bottom = 6.dp),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center
            )
            Text(
                invitation, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
            )
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(240.dp).alpha(.5f).clip(CardShape)
                    .border(2.dp, Ink, CardShape).clearAndSetSemantics {}
            ) {
                val mapWidth = maxWidth
                VillageMapCanvas(3, -1, emptySet(), null, { 1f }, Modifier.matchParentSize(), compact = true)
                Column(Modifier.fillMaxSize()) {
                    repeat(3) { index ->
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.absoluteOffset(x = mapWidth * (villageNodeBias(index, compact = true) / 2f))
                                    .size(56.dp), contentAlignment = Alignment.Center
                            ) {
                                Spacer(Modifier.matchParentSize().offset(3.dp, 3.dp).background(Ink, CircleShape))
                                Box(
                                    Modifier.matchParentSize().background(Card, CircleShape).border(2.dp, Ink, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) { LineIcon(Mark.LOCK, Modifier.size(20.dp), Muted) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PathLevelUp(strand: Strand, onContinue: () -> Unit) {
    val playEffect = LocalPlayEffect.current
    var celebrated by rememberSaveable { mutableStateOf(false) }
    var speakOnEntry by remember { mutableStateOf(false) }
    val line = if (strand == Strand.M1) "Con đã tự đọc tiếng mới." else "Con đã đọc trôi chảy hơn rồi!"
    LaunchedEffect(Unit) {
        if (!celebrated) {
            celebrated = true
            playEffect(Effect.LEVEL_UP)
            delay(600)
            speakOnEntry = true
        }
    }
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).bottomScrollFade(Paper) { scroll.canScrollForward }) {
            val viewportHeight = maxHeight
            Column(
                Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = viewportHeight).padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.Bottom) {
                    PathStar(Modifier.size(44.dp))
                    StorybookSticker(R.drawable.st_cup_nho, Modifier.offset(y = (-12).dp).size(56.dp))
                    PathStar(Modifier.size(44.dp))
                }
                MayCloud(diameter = 112.dp, cheerful = true, line = line, speakOnEntry = speakOnEntry)
                Text(
                    "Con lên chặng mới!", textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(line, color = Muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                RouteCard {
                    Text(strand.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 3.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom
                    ) {
                        LevelStep("Chặng 1", 64.dp, GrnBg, Modifier.weight(1f, fill = false)) {
                            LineIcon(Mark.CHECK, Modifier.size(18.dp), Grn)
                        }
                        LevelStep("Chặng 2", 92.dp, Yel, Modifier.weight(1f, fill = false)) {
                            PathStar(Modifier.size(40.dp))
                        }
                    }
                }
            }
        }
        PrimaryButton("Về lộ trình", Modifier.fillMaxWidth(), onClick = onContinue)
    }
}

@Composable
private fun LevelStep(
    title: String, height: Dp, color: Color, modifier: Modifier, icon: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    Box(modifier.width(106.dp).heightIn(min = height)) {
        if (color == Yel) Spacer(Modifier.matchParentSize().offset(3.dp, 3.dp).background(Ink, shape))
        Column(
            Modifier.width(106.dp).heightIn(min = height).background(color, shape)
                .border(2.dp, Ink, shape).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            icon()
            Text(title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Preview(showBackground = true, name = "Path Map (Garden)")
@Composable
private fun PathMapGardenPreview() {
    PreviewScreen {
        val pkg = remember { previewPathPackage() }
        val state = remember { previewPathState() }
        val sessions = remember(pkg, state) { PathEngine.buildSessions(pkg, state) }
        PathMapScreen(
            pkg = pkg,
            state = state,
            sessions = sessions,
            ready = true,
            learnerName = PreviewLearner.name,
            page = MapPage.GARDEN,
            onPage = {},
            celebratedIndex = null,
            onCelebrationStarted = {},
            onStartCurrent = {},
            practiceLessonCount = 2,
            onOpenPractice = {},
            onOpenPlacement = {},
            onReviewCompletedSession = {}
        )
    }
}

@Preview(showBackground = true, name = "Path Map (Sessions)")
@Composable
private fun PathMapSessionsPreview() {
    PreviewScreen {
        val pkg = remember { previewPathPackage() }
        val state = remember { previewPathState() }
        val sessions = remember(pkg, state) { PathEngine.buildSessions(pkg, state) }
        PathMapScreen(
            pkg = pkg,
            state = state,
            sessions = sessions,
            ready = true,
            learnerName = PreviewLearner.name,
            page = MapPage.SESSIONS,
            onPage = {},
            celebratedIndex = null,
            onCelebrationStarted = {},
            onStartCurrent = {},
            practiceLessonCount = 2,
            onOpenPractice = {},
            onOpenPlacement = {},
            onReviewCompletedSession = {}
        )
    }
}

@Preview(showBackground = true, name = "First Path Intro")
@Composable
private fun FirstPathScreenPreview() {
    PreviewScreen {
        FirstPathScreen(Modifier.fillMaxSize())
    }
}
