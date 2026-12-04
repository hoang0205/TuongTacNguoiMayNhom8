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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

private enum class PathRoute { MAP, SESSION, COMPLETION, LEVEL_UP, PRACTICE_LESSONS, PLACEMENT, ASSESSMENT_REPORT }
internal enum class PathEntry { MAP, SESSION, REPLAY }

@Composable
internal fun PathHostScreen(
    vm: LearningViewModel,
    scope: String,
    onOpenLesson: (Lesson) -> Unit,
    requireAdult: ((() -> Unit) -> Unit),
    speakAssessment: (List<String>) -> Unit,
    speakSession: (List<String>) -> Unit,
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
        PathLoading()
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
        if (current == null || !state.canStudy(hasPlacement)) {
            route = PathRoute.MAP
            return
        }
        stopSpeech()
        if (replayIndex != null) sessionUi.removeState("replay")
        replayIndex = null
        var next = state
        if (state.sessionIndex != current.index) {
            next = next.copy(sessionIndex = current.index, stepProgress = 0, activeReviewIds = null)
            next = next.copy(step = PathEngine.initialStepForSession(next))
        }
        if (next.activeReviewIds == null) {
            val reviewIds = if (next.shortenSession) emptyList()
                else PathEngine.dueReviews(next).map { it.itemId }
            next = next.copy(activeReviewIds = reviewIds)
        }
        updateState(next)
        route = PathRoute.SESSION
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
            PathRoute.SESSION -> {
                val replaySession = replayIndex?.let(sessions::getOrNull)
                val displayedSession = replaySession ?: activeSession
                val buddyKey = PathBuddy.preferenceKey(scope, displayedSession)
                var buddy by remember(buddyKey) { mutableStateOf(PathBuddy.load(context, buddyKey)) }
                val sessionState = if (replaySession == null) state else state.copy(
                    sessionIndex = replaySession.index,
                    stepProgress = replayCursor,
                    activeReviewIds = emptyList()
                )
                val uiKey = if (replaySession == null) "session" else "replay"
                sessionUi.SaveableStateProvider(uiKey) {
                    SessionScreen(
                        pkg = pkg,
                        state = sessionState,
                        session = displayedSession,
                        size = vm.textSize,
                        voiceEnabled = vm.ttsEnabled,
                        mayEnabled = mayEnabled,
                        buddy = buddy,
                        onPickBuddy = {
                            buddy = it
                            PathBuddy.save(context, buddyKey, it)
                        },
                        speak = speakSession,
                        stopSpeech = stopSpeech,
                        effect = effect,
                        onUpdateState = { next ->
                            if (replaySession == null) updateState(next) else replayCursor = next.stepProgress
                        },
                        onComplete = { finished ->
                            if (route == PathRoute.SESSION) {
                                advancedStrand = null
                                newStars = 0
                                newSticker = false
                                streakMilestone = if (replaySession == null) {
                                    val today = PathEngine.currentEpochDay()
                                    val completed = PathEngine.completeSession(pkg, finished, today)
                                        .withSessionLength(shortened, startingNext = true)
                                    advancedStrand = listOf(Strand.M1, Strand.M2).firstOrNull { strand ->
                                        (completed.strandLevel[strand] ?: 1) > (finished.strandLevel[strand] ?: 1)
                                    }
                                    newStars = completed.stars - finished.stars
                                    val unitSessions = sessions.filter { !it.isInserted && it.unitId == displayedSession.unitId }
                                    newSticker = unitSessions.isNotEmpty() &&
                                        unitSessions.any { it.index !in finished.done } &&
                                        unitSessions.all { it.index in completed.done }
                                    updateState(completed)
                                    celebratedIndex = finished.sessionIndex.takeIf { it !in finished.done }
                                    PathEngine.reachedStreakMilestone(finished, completed, today)
                                } else null
                                completedIndex = sessionState.sessionIndex
                                sessionUi.removeState(uiKey)
                                route = if (advancedStrand == null) PathRoute.COMPLETION else PathRoute.LEVEL_UP
                            }
                        },
                        onExitToMap = {
                            stopSpeech()
                            if (replaySession != null) sessionUi.removeState(uiKey)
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
                    mapPage = MapPage.GARDEN
                    route = PathRoute.MAP
                }
                BackHandler(onBack = ::returnToMap)
                val completedSession = sessions.getOrNull(completedIndex) ?: activeSession
                val buddyKey = PathBuddy.preferenceKey(scope, completedSession)
                val buddy = remember(buddyKey) { PathBuddy.load(context, buddyKey) }
                SessionCompletionScreen(
                    pkg = pkg,
                    state = state,
                    session = completedSession,
                    size = vm.textSize,
                    effect = effect,
                    newStars = newStars,
                    newSticker = newSticker,
                    streakMilestone = streakMilestone,
                    buddy = buddy,
                    onMap = ::returnToMap,
                    onAdultResults = {
                        requireAdult {
                            returnToMap()
                            onAdultResults()
                        }
                    }
                )
            }
            PathRoute.LEVEL_UP -> {
                fun continueToCompletion() {
                    stopSpeech()
                    advancedStrand = null
                    route = PathRoute.COMPLETION
                }
                BackHandler(onBack = ::continueToCompletion)
                PathLevelUp(advancedStrand ?: Strand.M1, ::continueToCompletion)
            }
            PathRoute.PRACTICE_LESSONS -> PracticeLessonsScreen(
                lessons = vm.assignedPracticeLessons,
                results = vm.progress?.lessons.orEmpty(),
                onOpen = onOpenLesson,
                onBack = { route = PathRoute.MAP },
                scope = scope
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
                        val updated = state.copy(focus = mapped, stepProgress = 0, activeReviewIds = null)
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
    CURRENT("Đang học", Yel),
    DONE("Đã xong", GrnBg),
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
    var expandedIndex by rememberSaveable { mutableStateOf(current?.index) }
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
        if (showLockNotice && ready) MayBubble(LockedSessionNotice, Modifier.fillMaxWidth())
    }

    sessions.getOrNull(previewIndex ?: -1)?.let { session ->
        SessionPreview(
            pkg = pkg,
            state = state,
            session = session,
            done = session.index in state.done,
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
    val stars = remember(state.done) { state.stars }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        MayCloud(diameter = 48.dp, line = "Chào con!")
        Text(
            name?.trim()?.takeIf { it.isNotEmpty() }?.let { "Chào $it" } ?: "Chào con",
            Modifier.weight(1f), style = LearnText.copy(fontSize = 23.sp, lineHeight = 28.sp),
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Text("$streak ngày liền", style = MaterialTheme.typography.labelSmall, color = Muted)
        LineIcon(Mark.STAR, Modifier.size(19.dp), OrgDark)
        Text("$stars sao", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun GardenMap(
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
    val rowHeight = 76.dp
    val target = remember { BringIntoViewRequester() }
    val scroll = rememberScrollState()
    val destination = current?.index ?: celebratedIndex
    val motion = rememberDecorationMotion()
    val doneIndices = remember(state.done) { state.done.toSet() }
    val transition = remember { Animatable(1f) }
    var activeCelebration by remember { mutableStateOf(celebratedIndex) }
    var positioned by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (activeCelebration != null) onCelebrationStarted()
        if (destination != null && destination > 1 && scroll.value == 0) {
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
            Modifier.fillMaxWidth().background(Meadow).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SecondaryButton("Chặng 1 ▾", Modifier.widthIn(max = 148.dp), onClick = onChapters)
            Text(baseProgress, Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.labelMedium)
        }
        Column(Modifier.fillMaxWidth().weight(1f)
            .bottomScrollFade(Meadow) { scroll.canScrollForward }
            .verticalScroll(scroll)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(rowHeight * sessions.size)) {
                val mapWidth = maxWidth
                VillageMapCanvas(
                    nodeCount = sessions.size,
                    currentIndex = current?.index ?: -1,
                    doneIndices = doneIndices,
                    celebratedIndex = activeCelebration.takeIf { motion },
                    transition = { transition.value },
                    modifier = Modifier.matchParentSize()
                )
                Column(Modifier.fillMaxSize()) {
                    sessions.forEach { session ->
                        key(session.index) {
                            val status = session.status(state, current)
                            val offset = mapWidth * (villageNodeBias(session.index) / 2f)
                            val focusModifier = if (session.index == destination) {
                                Modifier.bringIntoViewRequester(target)
                            } else Modifier
                            Box(Modifier.fillMaxWidth().height(rowHeight).then(focusModifier), contentAlignment = Alignment.Center) {
                                SessionMapNode(
                                    session, status, Modifier.offset(x = offset),
                                    onClick = { onSession(session) }
                                )
                                val label = when {
                                    status == SessionStatus.CURRENT && session.isInserted -> "Hôm nay\nÔn lại"
                                    status == SessionStatus.CURRENT -> "Hôm nay"
                                    session.isInserted -> "Ôn lại"
                                    else -> null
                                }
                                if (label != null) {
                                    MapNodeLabel(label, Modifier.offset(
                                        x = offset + if (offset < 0.dp) 76.dp else (-76).dp
                                    ))
                                }
                                if (session.index == 0 && onPractice != null) {
                                    IconButton(
                                        onClick = onPractice,
                                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
                                            .background(Yel, CircleShape).border(2.dp, Ink, CircleShape)
                                            .semantics { contentDescription = "Bài luyện thêm" }
                                    ) { LineIcon(Mark.STAR, Modifier.size(29.dp), OrgDark) }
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
private fun SessionMapNode(session: GeneratedSession, status: SessionStatus, modifier: Modifier, onClick: () -> Unit) {
    val fill = when {
        status == SessionStatus.DONE -> GrnBg
        session.isInserted -> ReviewPurple
        else -> status.color
    }
    val outline = if (session.isInserted && status == SessionStatus.CURRENT) OrgDark else Ink
    val mode = if (session.mode == StoryMode.READ) "đọc" else "nghe"
    val badge = when (status) {
        SessionStatus.DONE -> Mark.CHECK
        SessionStatus.LOCKED -> Mark.LOCK
        SessionStatus.CURRENT -> if (session.mode == StoryMode.READ) Mark.BOOK else null
    }
    Box(
        modifier.size(66.dp).bookClickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "${session.displayLabel}, vần ${session.unitId}, $mode"
                stateDescription = status.label
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(62.dp).background(fill, CircleShape).border(2.5.dp, outline, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text(session.unitId, style = LearnText.copy(fontSize = 26.sp)) }
        Box(
            Modifier.align(Alignment.BottomEnd).size(23.dp).background(Card, CircleShape).border(1.dp, Ink, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (badge == null) ListenBadge(Modifier.size(15.dp))
            else LineIcon(badge, Modifier.size(14.dp), if (status == SessionStatus.DONE) Grn else Ink)
        }
    }
}

@Composable
private fun MapNodeLabel(label: String, modifier: Modifier) {
    Text(
        label, modifier.background(Card, ControlShape).border(1.5.dp, Ink, ControlShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = LearnText.copy(fontSize = 15.sp, lineHeight = 20.sp)
    )
}

@Composable
private fun RouteHeading(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BookBackButton(onBack)
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InkCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Chặng 1", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                RouteStatus(if (chapterDone) SessionStatus.DONE else SessionStatus.CURRENT)
            }
            Text(rhymes.joinToString(", "), style = LearnText)
            Text(baseProgress, style = MaterialTheme.typography.bodySmall)
            PrimaryButton("Xem các buổi", onClick = onOpen)
        }
        for (chapter in 2..3) {
            InfoCard(Modifier.alpha(.55f), color = Soft, outline = Line) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Chặng $chapter", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    LineIcon(Mark.LOCK, Modifier.size(21.dp).semantics { contentDescription = "Đang khoá" }, Muted)
                }
                Text("Vần mới", style = LearnText.copy(fontSize = 19.sp, lineHeight = 24.sp))
                Text(
                    if (chapter == 2 && advanced) "Đang chuẩn bị" else "Mở sau Chặng ${chapter - 1}",
                    style = MaterialTheme.typography.bodySmall, color = Muted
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(groups, key = { it.key }) { (rhyme, group) ->
            InfoCard(color = Card, outline = Line) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(pkg.unit(rhyme).rhyme, Modifier.weight(1f),
                        style = LearnText.copy(fontSize = 29.sp, lineHeight = 34.sp))
                    val landmarkStatus = when {
                        group.filterNot { it.isInserted }.all { it.index in state.done } -> SessionStatus.DONE
                        group.any { it.index == current?.index } -> SessionStatus.CURRENT
                        else -> SessionStatus.LOCKED
                    }
                    when (landmarkStatus) {
                        SessionStatus.DONE -> LineIcon(Mark.CHECK, Modifier.size(21.dp)
                            .semantics { contentDescription = "Đã xong" }, Grn)
                        SessionStatus.CURRENT -> RouteStatus(landmarkStatus)
                        SessionStatus.LOCKED -> LineIcon(Mark.LOCK, Modifier.size(21.dp)
                            .semantics { contentDescription = "Đang khoá" }, Muted)
                    }
                }
                group.forEach { session ->
                    key(session.index) {
                        val status = session.status(state, current)
                        val expanded = session.index == expandedIndex
                        val verb = if (session.mode == StoryMode.READ) "Đọc" else "Nghe"
                        Column(
                            Modifier.fillMaxWidth().background(
                                if (session.isInserted) ReviewPurple else Paper, ControlShape
                            ).border(1.dp, Line, ControlShape).padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().clip(ControlShape).bookClickable {
                                    onExpand(session.index)
                                }.semantics { stateDescription = if (expanded) "Đang mở" else "Đang thu gọn" }
                                    .heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        session.displayLabel, Modifier.weight(1f),
                                        style = LearnText.copy(fontSize = 19.sp, lineHeight = 25.sp)
                                    )
                                    RouteStatus(status)
                                }
                                Text(
                                    "$verb: ${pkg.story(session.storyId).title}",
                                    style = LearnText.copy(fontSize = 17.sp, lineHeight = 23.sp)
                                )
                            }
                            if (expanded) {
                                val tasks = sessionTasks(pkg, state, session, status != SessionStatus.CURRENT)
                                SessionTaskGroups(tasks, compact = false)
                                SecondaryButton(if (status == SessionStatus.DONE) "Học lại" else "Học buổi này") {
                                    onPreview(session)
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
private fun RouteStatus(status: SessionStatus) {
    Text(
        status.label,
        Modifier.background(status.color, ControlShape).padding(horizontal = 8.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall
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
    onDismiss: () -> Unit,
    onStart: () -> Unit
) {
    val tasks = sessionTasks(pkg, state, session, done)
    BookBottomSheet(onDismissRequest = onDismiss) { closeThen ->
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false)
                    .bottomScrollFade(Card) { scroll.canScrollForward }
                    .verticalScroll(scroll).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(session.displayLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = { closeThen(onDismiss) },
                        modifier = Modifier.semantics { contentDescription = "Đóng xem trước" }
                    ) {
                        LineIcon(Mark.CLOSE, color = Ink)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pkg.unit(session.unitId).rhyme, style = LearnText.copy(fontSize = 54.sp, lineHeight = 62.sp))
                        Text(pkg.story(session.storyId).title, style = LearnText.copy(fontSize = 20.sp, lineHeight = 26.sp))
                    }
                    MayCloud(
                        diameter = 68.dp, cheerful = done,
                        line = if (done) "Con đã học xong buổi này!" else "Hôm nay mình học cùng nhau nhé!"
                    )
                }
                SessionTaskGroups(tasks, compact = true)
            }
            PrimaryButton("Học thôi") { closeThen(onStart) }
        }
    }
}

@Composable
private fun SessionTaskGroups(tasks: List<SessionTask>, compact: Boolean) {
    val groups = listOf(SessionStep.REVIEW to "Ôn", SessionStep.FOCUS to "Học", SessionStep.STORY to "Đọc truyện")
    val colors = listOf(ReviewPurple, Soft, GrnBg)
    val grouped = remember(tasks) { tasks.groupBy { it.step } }
    if (compact) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            groups.forEachIndexed { index, (step, title) ->
                val count = grouped[step].orEmpty().size
                if (step == SessionStep.REVIEW && count == 0) return@forEachIndexed
                Column(
                    Modifier.weight(1f).background(colors[index], ControlShape).padding(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(title, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    Text("$count bài", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    } else {
        groups.forEach { (step, title) ->
            val items = grouped[step].orEmpty()
            if (step == SessionStep.REVIEW && items.isEmpty()) return@forEach
            Column {
                Text("$title: ${items.size} bài", style = MaterialTheme.typography.titleSmall)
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

private fun SessionTask.previewTitle(): String = when (this) {
    is SessionTask.ReviewListen, is SessionTask.ListenPick -> "Nghe và chọn"
    is SessionTask.ReviewQuestion, is SessionTask.StoryQuestionTask -> "Trả lời câu hỏi"
    is SessionTask.Count -> "Đếm tiếng"
    is SessionTask.BoxItem -> "Tách âm, vần và thanh"
    is SessionTask.ReadCheck -> if (singleWord) "Đọc tiếng" else "Đọc câu"
    is SessionTask.ChangeChain -> "Đổi một phần"
    is SessionTask.GridBuild -> "Ghép tiếng"
    is SessionTask.FluencyEcho -> "Đọc theo cụm"
    is SessionTask.FocusStoryListenOnly -> "Nghe truyện"
    is SessionTask.KeyWordCards -> "Học từ khó"
    is SessionTask.PictureMatch -> "Nối từ với tranh"
    is SessionTask.Dialogic -> "Trò chuyện"
    SessionTask.FinishTask -> "Hoàn thành"
}

@Composable
private fun FirstPathScreen(modifier: Modifier) {
    val scroll = rememberScrollState()
    Column(
        modifier.fillMaxWidth().bottomScrollFade(Paper) { scroll.canScrollForward }
            .verticalScroll(scroll).padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MayCloud(diameter = 72.dp, line = "Mời người lớn cùng con làm bài kiểm tra đầu vào.")
        Text("Bắt đầu lộ trình", style = LearnText.copy(fontSize = 31.sp), textAlign = TextAlign.Center)
        MayBubble("Mời người lớn cùng con làm bài kiểm tra đầu vào.")
        BoxWithConstraints(Modifier.fillMaxWidth().height(156.dp).clip(CardShape).border(2.dp, Ink, CardShape)) {
            val mapWidth = maxWidth
            VillageMapCanvas(3, -1, emptySet(), null, { 1f }, Modifier.matchParentSize())
            Column(Modifier.fillMaxSize().clearAndSetSemantics {}) {
                repeat(3) { index ->
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.offset(x = mapWidth * (villageNodeBias(index) / 2f)).size(38.dp)
                                .background(Soft, CircleShape).border(2.dp, Ink, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            LineIcon(Mark.LOCK, Modifier.size(21.dp), Muted)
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
    val line = if (strand == Strand.M1) "Con đã tự đọc tiếng mới!" else "Con đã đọc trôi chảy hơn rồi!"
    LaunchedEffect(Unit) {
        if (!celebrated) {
            celebrated = true
            playEffect(Effect.LEVEL_UP)
            delay(600)
            speakOnEntry = true
        }
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (diameter in listOf(40.dp, 54.dp, 40.dp)) LineIcon(Mark.STAR, Modifier.size(diameter), OrgDark)
        }
        MayCloud(diameter = 112.dp, cheerful = true, line = line, speakOnEntry = speakOnEntry)
        Text("Con lên chặng mới!", style = LearnText.copy(fontSize = 32.sp), textAlign = TextAlign.Center)
        InfoCard(color = GrnBg) {
            Text(strand.title, style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("✓ Chặng 1", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text("★ Chặng 2", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = OrgDark)
            }
        }
        PrimaryButton("Tiếp", onClick = onContinue)
    }
}
