package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.data.PathSummaryScope
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.adult.*
import vn.edu.uet.learning.ui.components.*

internal val LocalAdultLock = compositionLocalOf<(() -> Unit)?> { null }

private enum class AdultSection { PROGRESS, ADJUST }

@Composable
internal fun AdultPathScreen(
    vm: LearningViewModel,
    pkg: PathPackage,
    state: PathState,
    sessions: List<GeneratedSession>,
    learnerName: String?,
    requireAdult: ((() -> Unit) -> Unit),
    onUpdateState: (PathState) -> Unit,
    onOpenAssessmentReport: () -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onSwitchProfile: () -> Unit,
    onLock: () -> Unit,
    onAssign: (PracticeTopic?, Boolean) -> Unit,
    onOpenPracticeHistory: () -> Unit,
    onReplay: (GeneratedSession) -> Unit,
    assignedCount: Int,
    onCheckAgain: () -> Unit,
    hasAssessment: Boolean,
    lastAssessmentLabel: String?,
    suggestedFocus: FocusStrand?,
    onDetailVisibilityChanged: (Boolean) -> Unit
) {
    var section by rememberSaveable { mutableStateOf(AdultSection.PROGRESS) }
    var scope by rememberSaveable { mutableStateOf(PathSummaryScope.WEEK) }
    var selection by rememberSaveable { mutableStateOf<Int?>(null) }
    var detailIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusSheet by rememberSaveable { mutableStateOf(false) }
    val results by rememberAdultResults(pkg, sessions, state.results)

    val viewingDetail = sessions.firstOrNull { it.index == detailIndex }
    SideEffect { onDetailVisibilityChanged(viewingDetail != null) }
    if (viewingDetail != null) {
        SessionDetailScreen(viewingDetail, pkg, results[viewingDetail.index].orEmpty(), onBack = { detailIndex = null },
            onReplay = if (viewingDetail.index in state.done) {
                { requireAdult { onReplay(viewingDetail) } }
            } else null)
        return
    }

    val name = learnerName.orEmpty()
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        AdultHeader(if (name.isBlank()) "Người lớn" else "Người lớn của ${name.replace('\u00b7', ',')}") {
            Box(
                Modifier.size(44.dp).clip(ControlShape).background(Card).border(1.5.dp, Ink, ControlShape)
                    .clickable(role = Role.Button) { requireAdult(onSettings) }
                    .semantics { contentDescription = "Cài đặt" },
                contentAlignment = Alignment.Center
            ) { AdultSymbol(AdultGlyph.GEAR, Ink) }
            AdultLockChip(onLock)
        }
        vm.profile?.let { activeProfile ->
            Box(Modifier.fillMaxWidth().background(Paper), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.widthIn(max = 680.dp).fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(ControlShape)
                        .background(Card)
                        .border(1.dp, Line, ControlShape)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tint = profileColor(vm, activeProfile) ?: ProfileColors.first()
                    Surface(shape = CircleShape, color = tint.fill, border = BorderStroke(1.5.dp, Ink)) {
                        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Text(
                                activeProfile.name.take(1).uppercase(),
                                color = Ink,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            activeProfile.name.replace('\u00b7', ','),
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        profileAge(vm, activeProfile)?.let { age ->
                            Text(age, style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                    }
                    OutlinedButton(
                        onClick = { requireAdult(onSwitchProfile) },
                        enabled = !vm.busy,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Ink),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Soft,
                            contentColor = Ink
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            LineIcon(Mark.PERSON, Modifier.size(16.dp), color = Ink)
                            Text("Đổi bé", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().background(Paper), contentAlignment = Alignment.Center) {
            AdultSegments(
                listOf(AdultSection.PROGRESS to "Tiến độ", AdultSection.ADJUST to "Điều chỉnh"),
                section, Modifier.widthIn(max = 680.dp).padding(horizontal = 12.dp, vertical = 7.dp)
            ) { section = it }
        }

        key(section) {
            if (section == AdultSection.PROGRESS) {
                val summary by rememberPathSummary(vm, scope, state)
                PathProgressCard(
                    name = name.ifBlank { "Con" },
                    report = summary,
                    scope = scope,
                    selectedIndex = selection,
                    onScope = { scope = it; selection = null },
                    onSelect = { selection = if (selection == it) null else it },
                    results = results,
                    onAssign = { topic -> requireAdult { onAssign(topic, false) } },
                    onDetail = { index -> sessions.firstOrNull { it.index == index }?.let { detailIndex = index } },
                    modifier = Modifier.weight(1f),
                    weeklyAdvice = {
                        WeeklyAdvicePanel(vm, requireAdult) { onAssign(it, true) }
                    }
                )
            } else {
                AdultPageBody(Modifier.weight(1f), spacing = 9.dp) {
                    AdultTool(AdultGlyph.ASSIGN, Color(0xFFEDDEF2), Color(0xFF493346), "Giao bài luyện",
                        if (assignedCount == 0) "Chưa có bài chờ làm" else "$assignedCount bài đang chờ làm") {
                        requireAdult { onAssign(null, false) }
                    }
                    AdultTool(AdultGlyph.HISTORY, Soft, OrgDark, "Lịch sử bài đã giao", "Xem trạng thái và kết quả") {
                        requireAdult(onOpenPracticeHistory)
                    }
                    AdultTool(AdultGlyph.FOCUS, Color(0xFFFFD9B5), Color(0xFF733A1F), "Đổi trọng tâm", "Đang luyện ${state.focus.title.lowercase()}") {
                        requireAdult { focusSheet = true }
                    }
                    InkCard {
                        AdultToolLabel(AdultGlyph.TEST, Color(0xFFD7ECF3), Color(0xFF285168), "Kiểm tra lại",
                            lastAssessmentLabel ?: "Chưa kiểm tra",
                            onClick = { requireAdult(onCheckAgain) }
                        )
                        TextButton(onClick = { requireAdult(onOpenAssessmentReport) }, enabled = hasAssessment,
                            modifier = Modifier.align(Alignment.End)) {
                            Text("Xem báo cáo", textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                        }
                    }
                }
            }
        }
    }
    if (focusSheet) FocusSheet(state.focus, suggestedFocus, onDismiss = { focusSheet = false }) { chosen ->
        requireAdult {
            val updated = state.copy(focus = chosen, stepProgress = 0, activeReviewIds = null, skippedTaskIndices = emptyList())
            onUpdateState(updated.copy(step = PathEngine.initialStepForSession(updated)))
            focusSheet = false
        }
    }
}

@Composable
internal fun AdultPathBar(title: String, backLabel: String, onBack: () -> Unit, showLock: Boolean = true) {
    val lock = LocalAdultLock.current
    AdultHeader(title, backLabel, onBack) {
        if (showLock && lock != null) AdultLockChip(lock)
    }
}

@Composable
internal fun AdultHeader(
    title: String,
    backLabel: String = "Quay lại",
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(Modifier.fillMaxWidth().background(Paper).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    AdultIconButton(Mark.BACK, backLabel, onBack)
                }
                Text(
                    title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge,
                    fontSize = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Ink
                )
                actions()
            }
        }
        HorizontalDivider(color = Line)
    }
}

@Composable
internal fun AdultIconButton(mark: Mark, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(ControlShape).background(Card).border(1.5.dp, Ink, ControlShape)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        LineIcon(mark, Modifier.size(20.dp), color = Ink)
    }
}

@Composable
private fun AdultLockChip(onLock: () -> Unit) {
    Row(
        Modifier.heightIn(min = 44.dp).clip(CircleShape).background(Color(0xFFEBEFDF))
            .clickable(role = Role.Button, onClick = onLock).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LineIcon(Mark.LOCK, Modifier.size(16.dp), color = Grn)
        Text("Khoá", color = Grn, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun <T> AdultSegments(
    options: List<Pair<T, String>>, current: T, modifier: Modifier = Modifier,
    enabled: Boolean = true, onSelect: (T) -> Unit
) {
    Row(modifier.fillMaxWidth().background(Soft, ControlShape).border(1.5.dp, Line, ControlShape)
        .selectableGroup().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEach { (value, label) ->
            val selected = current == value
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(ControlShape)
                    .selectable(selected, enabled = enabled, role = Role.RadioButton) { onSelect(value) }
                    .background(if (selected) Card else Color.Transparent)
                    .then(if (selected) Modifier.border(1.5.dp, Ink, ControlShape) else Modifier)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (enabled) Ink else Muted)
            }
        }
    }
}

@Composable
internal fun AdultPanel(
    modifier: Modifier = Modifier,
    color: Color = Card,
    outline: Color = Ink,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(color).border(1.5.dp, outline, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content
    )
}

@Composable
internal fun AdultFlatButton(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit
) {
    Surface(
        onClick = onClick, modifier = modifier.fillMaxWidth(), shape = ControlShape, enabled = enabled,
        color = Card, border = BorderStroke(1.5.dp, Ink)
    ) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) Ink else Muted)
        }
    }
}

@Composable
internal fun AdultPageBody(
    modifier: Modifier = Modifier,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
    spacing: androidx.compose.ui.unit.Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxWidth().background(Paper), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().adultScrollFade(scrollState)
                .verticalScroll(scrollState).padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing), content = content
        )
    }
}

internal fun Modifier.adultScrollFade(
    scrollState: androidx.compose.foundation.ScrollState,
    background: Color = Paper
): Modifier = bottomScrollFade(background) { scrollState.canScrollForward }

@Composable
internal fun AdultPageFooter(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Paper) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun SessionDetailScreen(
    session: GeneratedSession,
    pkg: PathPackage,
    results: List<AdultResult>,
    onBack: () -> Unit,
    onReplay: (() -> Unit)?
) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        AdultPathBar("Chi tiết buổi", "Về tiến độ", onBack)
        AdultPageBody(Modifier.weight(1f)) {
            AdultHeading("${session.displayLabel}, vần ${pkg.unit(session.unitId).rhyme}")
            val assessed = results.count { it.observation != Observation.SKIP }
            val practiced = results.count { it.practiceOnly }
            val activitySummary = if (practiced == 0) "$assessed bài đã đánh giá"
                else "$assessed bài đã đánh giá · $practiced hoạt động đã luyện"
            Text("Truyện ${pkg.story(session.storyId).title}. $activitySummary",
                style = MaterialTheme.typography.bodySmall, color = Muted)
            val groups = results.groupBy { it.step }
            val steps = listOf(SessionStep.REVIEW, SessionStep.FOCUS, SessionStep.STORY, SessionStep.FINISH)
            for (step in steps) {
                SessionResultGroup(step.label, groups[step].orEmpty())
            }
            groups[null]?.let { SessionResultGroup("Chưa rõ bước", it) }

        }
        AdultPageFooter {
            PrimaryButton("Cho con học lại buổi này", enabled = onReplay != null) { onReplay?.invoke() }
        }
    }
}

@Composable
private fun SessionResultGroup(title: String, rows: List<AdultResult>) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
    val shape = CardShape
    Column(Modifier.fillMaxWidth().clip(shape).background(Color(0xFFDDEEF6))
        .border(1.5.dp, Color(0xFFAFCEDC), shape)) {
        if (rows.isEmpty()) Text("Chưa ghi kết quả", Modifier.padding(10.dp), color = Muted)
        rows.forEachIndexed { index, result ->
            if (index > 0) HorizontalDivider(color = Color(0xFFAFCEDC))
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(result.title.replace('\u00b7', ','), style = MaterialTheme.typography.titleMedium, color = Ink)
                val sample = result.sample?.replace('\u00b7', ',')
                if (!sample.isNullOrBlank()) Text(sample, style = LearnText.copy(fontSize = 18.sp), color = Ink)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ObservationDot(result.observation)
                    Text(
                        if (result.practiceOnly) "Đã luyện" else result.observation.chartLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink
                    )
                }
            }
        }
    }
}

@Composable
private fun AdultTool(glyph: AdultGlyph, fill: Color, tint: Color, title: String, detail: String, onClick: () -> Unit) {
    InkCard(onClick = onClick) { AdultToolLabel(glyph, fill, tint, title, detail) }
}

@Composable
private fun AdultToolLabel(
    glyph: AdultGlyph, fill: Color, tint: Color, title: String, detail: String, onClick: (() -> Unit)? = null
) {
    val action = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Row(Modifier.fillMaxWidth().then(action).heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
            AdultSymbol(glyph, tint)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

private enum class AdultGlyph(val outline: String? = null) {
    GEAR("M10 3h4l.7 2.4 2 .9 2.2-.9 2 3.6-1.8 1.7v2.6l1.8 1.7-2 3.6-2.2-.9-2 .9L14 21h-4l-.7-2.4-2-.9-2.2.9-2-3.6 1.8-1.7v-2.6L3.1 9l2-3.6 2.2.9 2-.9z"),
    ASSIGN("M6 3h9l4 4v14H6zM12 9v7m-3-3h6"),
    HISTORY("M6 3h9l4 4v14H6zM9 10h7m-7 4h7m-7 4h4"),
    FOCUS,
    TEST("M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2M9 6V3h6v3zM9 14l2 2 5-5")
}

@Composable
private fun AdultSymbol(glyph: AdultGlyph, tint: Color) {
    val outline = remember(glyph) { glyph.outline?.let { PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(24.dp)) {
        val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        withTransform({ scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) }) {
            outline?.let { drawPath(it, tint, style = stroke) }
            val center = Offset(12f, 12f)
            when (glyph) {
                AdultGlyph.GEAR -> drawCircle(tint, 3f, center, style = stroke)
                AdultGlyph.FOCUS -> {
                    drawCircle(tint, 8f, center, style = stroke)
                    drawCircle(tint, 4f, center, style = stroke)
                    drawCircle(tint, 1f, center)
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun FocusSheet(
    current: FocusStrand, suggested: FocusStrand?, onDismiss: () -> Unit, onSave: (FocusStrand) -> Unit
) {
    var selected by rememberSaveable(current) { mutableStateOf(current) }
    BookBottomSheet(onDismissRequest = onDismiss, containerColor = Paper) { closeThen ->
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                AdultHeading("Đổi trọng tâm")
                AdultIconButton(Mark.CLOSE, "Đóng") { closeThen(onDismiss) }
            }
            AdultPageBody(Modifier.weight(1f, fill = false)) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusStrand.entries.forEach { option ->
                        val active = selected == option
                        AdultPanel(
                            Modifier.selectable(active, role = Role.RadioButton) { selected = option },
                            color = if (active) Color(0xFFFFF0DA) else Card,
                            outline = if (active) OrgDark else Line
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RadioButton(active, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Org))
                                Text(option.title, style = MaterialTheme.typography.titleMedium, color = Ink)
                            }
                            if (option == suggested) {
                                Text("Gợi ý từ bài đầu vào",
                                    Modifier.background(PinkBg, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall, color = OrgDark)
                            }
                            Text(option.reasonDefault, style = MaterialTheme.typography.bodySmall, color = Ink)
                        }
                    }
                }
                if (selected != current) {
                    Text("Buổi đang học sẽ bắt đầu lại từ bước Ôn. Tiến độ đã có được giữ.",
                        style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
            AdultPageFooter {
                PrimaryButton("Đổi trọng tâm", enabled = selected != current) { closeThen { onSave(selected) } }
            }
        }
    }
}

@Composable
private fun AdultHeading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = Ink)
}

@Preview(showBackground = true, name = "Adult Path Overview")
@Composable
private fun AdultPathScreenPreview() {
    PreviewScreen {
        val pkg = remember { previewPathPackage() }
        val state = remember { previewPathState() }
        val sessions = remember(pkg, state) { PathEngine.buildSessions(pkg, state) }
        AdultPathScreen(
            vm = remember { previewParentViewModel() },
            pkg = pkg,
            state = state,
            sessions = sessions,
            learnerName = PreviewLearner.name,
            requireAdult = { it() },
            onUpdateState = {},
            onOpenAssessmentReport = {},
            onBack = {},
            onSettings = {},
            onSwitchProfile = {},
            onLock = {},
            onAssign = { _, _ -> },
            onOpenPracticeHistory = {},
            onReplay = {},
            assignedCount = 2,
            onCheckAgain = {},
            hasAssessment = true,
            lastAssessmentLabel = "15/12/2026",
            suggestedFocus = FocusStrand.M1,
            onDetailVisibilityChanged = {}
        )
    }
}

