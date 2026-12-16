package vn.edu.uet.learning.ui.adult

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.google.gson.Gson
import kotlinx.coroutines.launch
import vn.edu.uet.learning.data.SettingsInput
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.path.*
import vn.edu.uet.learning.ui.components.BookScreenTransition

private enum class AdultDestination { OVERVIEW, ASSIGN, COMPOSE, HISTORY, SETTINGS, DELETE, REPORT, CHECK }

@Composable
internal fun AdultTabScreen(
    vm: LearningViewModel,
    scope: String,
    speech: ReadAloud,
    effects: SoundEffects,
    mayVoice: MayVoice,
    requireAdult: ((() -> Unit) -> Unit),
    onSaveReadingSettings: (SettingsInput, () -> Unit) -> Unit,
    onReplaySession: (GeneratedSession) -> Unit,
    onRequestLogout: () -> Unit,
    onBack: () -> Unit,
    onPlacementSaved: () -> Unit,
    onFocused: (Boolean) -> Unit = {},
    onPathSessionReset: () -> Unit = {}
) {
    val context = LocalContext.current
    val name = vm.profile?.name ?: return
    val snapshot = rememberPathSnapshot(scope)
    if (snapshot == null) {
        PathLoading()
        return
    }
    val pkg = snapshot.pkg
    var state by remember(scope, snapshot.state) { mutableStateOf(snapshot.state) }
    var hasPlacement by remember(scope, snapshot.hasPlacement) { mutableStateOf(snapshot.hasPlacement) }
    val sessions = remember(pkg, state.inserted) { PathEngine.buildSessions(pkg, state) }
    var page by rememberSaveable(scope) { mutableStateOf(AdultDestination.OVERVIEW) }
    var topic by rememberSaveable(scope) { mutableStateOf<PracticeTopic?>(null) }
    var startWithAi by rememberSaveable(scope) { mutableStateOf(false) }
    var editingDraftId by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var localDraftKey by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var viewingDetail by remember { mutableStateOf(false) }
    val assessment = remember(context, scope, page, hasPlacement) {
        if (hasPlacement) runCatching {
            val raw = context.getSharedPreferences(ReadingPlanPreferences, 0).getString(scope, null)
            Gson().fromJson(raw, ReadingPlan::class.java)
        }.getOrNull() else null
    }
    val lastAssessmentLabel = if (hasPlacement) assessmentDateLabel(assessment?.assessedOn) else null
    val suggestedFocus = remember(assessment) {
        assessment?.baseline?.let { suggestPath(it).first }?.let(::focusToStrand)
    }
    val pageState = rememberSaveableStateHolder()
    val notice = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun updateState(next: PathState) {
        state = PathStore.save(context, scope, next, from = state)
    }

    fun showOverview() {
        vm.dismissError()
        page = AdultDestination.OVERVIEW
    }

    fun assigned() {
        pageState.removeState(AdultDestination.ASSIGN.name)
        showOverview()
        coroutineScope.launch { notice.showSnackbar("Đã giao bài luyện cho $name.") }
    }

    SideEffect { onFocused(page != AdultDestination.OVERVIEW || viewingDetail) }
    DisposableEffect(Unit) { onDispose { onFocused(false) } }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalAdultLock provides vm::lockAdult) {
            BookScreenTransition(page, Modifier.fillMaxSize()) { destination ->
                pageState.SaveableStateProvider(destination.name) {
                    when (destination) {
                        AdultDestination.OVERVIEW -> AdultPathScreen(
                            vm = vm,
                            pkg = pkg,
                            state = state,
                            sessions = sessions,
                            learnerName = name,
                            requireAdult = requireAdult,
                            onUpdateState = {
                                updateState(it)
                                onPathSessionReset()
                            },
                            onOpenAssessmentReport = { page = AdultDestination.REPORT },
                            hasAssessment = hasPlacement,
                            lastAssessmentLabel = lastAssessmentLabel,
                            suggestedFocus = suggestedFocus,
                            onCheckAgain = { page = AdultDestination.CHECK },
                            onBack = onBack,
                            onSettings = { page = AdultDestination.SETTINGS },
                            onSwitchProfile = vm::switchProfile,
                            onLock = vm::lockAdult,
                            onAssign = { target, useAi ->
                                vm.dismissError()
                                topic = target
                                startWithAi = useAi
                                page = AdultDestination.ASSIGN
                            },
                            onOpenPracticeHistory = { page = AdultDestination.HISTORY },
                            onReplay = onReplaySession,
                            assignedCount = vm.assignedPracticeLessons.size,
                            onDetailVisibilityChanged = { viewingDetail = it }
                        )
                        AdultDestination.ASSIGN -> AssignPracticeScreen(vm, scope, topic, requireAdult, startWithAi,
                            onBack = {
                                pageState.removeState(AdultDestination.ASSIGN.name)
                                showOverview()
                            },
                            onCompose = { lesson, key ->
                                vm.dismissError()
                                editingDraftId = lesson?.id
                                localDraftKey = key
                                pageState.removeState(AdultDestination.COMPOSE.name)
                                page = AdultDestination.COMPOSE
                            },
                            onAssigned = ::assigned
                        )
                        AdultDestination.COMPOSE -> PracticeLessonEditor(
                            vm,
                            vm.practiceAuthoring.firstOrNull { it.id == editingDraftId },
                            editingDraftId,
                            localDraftKey,
                            requireAdult,
                            onClose = {
                                vm.dismissError()
                                pageState.removeState(AdultDestination.COMPOSE.name)
                                page = AdultDestination.ASSIGN
                            },
                            onSaved = {
                                pageState.removeState(AdultDestination.COMPOSE.name)
                                assigned()
                            }
                        )
                        AdultDestination.HISTORY -> PracticeHistoryScreen(vm, scope, name, onBack = {
                            pageState.removeState(AdultDestination.HISTORY.name)
                            showOverview()
                        })
                        AdultDestination.SETTINGS -> AdultSettingsScreen(vm, scope, speech, effects, mayVoice, state,
                            onSave = { input, onSaved -> requireAdult { onSaveReadingSettings(input, onSaved) } },
                            onLogout = { requireAdult(onRequestLogout) },
                            onReset = { requireAdult { page = AdultDestination.DELETE } },
                            onBack = ::showOverview
                        )
                        AdultDestination.DELETE -> {
                            val backToSettings = {
                                pageState.removeState(AdultDestination.DELETE.name)
                                page = AdultDestination.SETTINGS
                            }
                            DeleteProgressScreen(name, onBack = backToSettings) {
                                requireAdult {
                                    if (vm.canResetProgress && vm.readingPathKey == scope && !vm.busy) {
                                        state = PathStore.clear(context, scope)
                                        vm.clearPracticeAfterProgressReset(scope)
                                        vm.startPathSync(scope)
                                        onPathSessionReset()
                                        pageState.removeState(AdultDestination.OVERVIEW.name)
                                        backToSettings()
                                    }
                                }
                            }
                        }
                        AdultDestination.REPORT, AdultDestination.CHECK -> ReadingPathScreen(
                            vm = vm,
                            scope = scope,
                            adult = requireAdult,
                            play = { speech.speak(it, vm.readingRate ?: speech.rate(vm.profile?.id), vm.readingVoice) },
                            stop = speech::stop,
                            effect = { if (effects.enabled(vm.profile?.id)) effects.play(it) },
                            onBack = {
                                pageState.removeState(destination.name)
                                showOverview()
                            },
                            onFocusSelected = { focus ->
                                hasPlacement = true
                                val updated = state.copy(focus = focusToStrand(focus), stepProgress = 0, activeReviewIds = null, skippedTaskIndices = emptyList())
                                updateState(updated.copy(step = PathEngine.initialStepForSession(updated)))
                                onPathSessionReset()
                                pageState.removeState(destination.name)
                                showOverview()
                                onPlacementSaved()
                            },
                            startFollowUp = destination == AdultDestination.CHECK && hasPlacement,
                            showAssessmentReport = destination == AdultDestination.REPORT,
                            reportBackLabel = "Về điều chỉnh"
                        )
                    }
                }
            }
        }
        SnackbarHost(notice, Modifier.align(Alignment.BottomCenter))
    }
}

@Preview(showBackground = true, name = "Adult Tab Screen")
@Composable
private fun AdultTabScreenPreview() {
    PreviewScreen {
        val context = LocalContext.current
        val speech = remember(context) { ReadAloud(context, preview = true) }
        val effects = remember(context) { SoundEffects(context, preview = true) }
        val mayVoice = remember(context, speech) { MayVoice(context, speech) }
        AdultTabScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            speech = speech,
            effects = effects,
            mayVoice = mayVoice,
            requireAdult = { it() },
            onSaveReadingSettings = { _, _ -> },
            onReplaySession = {},
            onRequestLogout = {},
            onBack = {},
            onPlacementSaved = {}
        )
    }
}
