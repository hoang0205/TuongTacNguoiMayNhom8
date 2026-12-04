package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.data.PathSummaryScope
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.adult.*
import vn.edu.uet.learning.ui.components.*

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
    onLock: () -> Unit,
    onAssign: (PracticeTopic?) -> Unit,
    onReplay: (GeneratedSession) -> Unit,
    assignedCount: Int,
    onCheckAgain: () -> Unit,
    hasAssessment: Boolean,
    lastAssessmentLabel: String?,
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
        TopBar(TopBarSpec("Người lớn", onBack = null, adult = true, subtitle = name.ifBlank { null })) {
            Box(
                Modifier.size(44.dp).clip(ControlShape).background(Card).border(2.dp, Ink, ControlShape)
                    .clickable(role = Role.Button) { requireAdult(onSettings) }
                    .semantics { contentDescription = "Cài đặt" },
                contentAlignment = Alignment.Center
            ) { AdultSymbol(AdultGlyph.GEAR, Ink) }
            Row(
                Modifier.heightIn(min = 44.dp).clip(CircleShape).background(GrnBg)
                    .border(1.dp, Grn, CircleShape).clickable(role = Role.Button, onClick = onLock)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LineIcon(Mark.LOCK, Modifier.size(18.dp), color = Grn)
                Text("Khoá", color = Ink, style = MaterialTheme.typography.labelLarge)
            }
        }
        Box(Modifier.fillMaxWidth().background(Paper), contentAlignment = Alignment.Center) {
            SegmentedControl(
                listOf(AdultSection.PROGRESS to "Tiến độ", AdultSection.ADJUST to "Điều chỉnh"),
                section, Modifier.widthIn(max = 680.dp).padding(horizontal = 16.dp, vertical = 10.dp)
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
                    onAssign = { topic -> requireAdult { onAssign(topic) } },
                    onDetail = { index -> sessions.firstOrNull { it.index == index }?.let { detailIndex = index } },
                    modifier = Modifier.weight(1f)
                )
            } else {
                AdultPageBody(Modifier.weight(1f)) {
                    AdultTool(AdultGlyph.ASSIGN, Color(0xFFEDDEF2), Color(0xFF493346), "Giao bài luyện",
                        if (assignedCount == 0) "Chưa giao bài nào" else "Đã giao $assignedCount bài") {
                        requireAdult { onAssign(null) }
                    }
                    AdultTool(AdultGlyph.FOCUS, Color(0xFFFFD9B5), Color(0xFF733A1F), "Đổi trọng tâm", "Đang luyện ${state.focus.title.lowercase()}") {
                        requireAdult { focusSheet = true }
                    }
                    InkCard {
                        AdultToolLabel(AdultGlyph.TEST, Color(0xFFD7ECF3), Color(0xFF285168), "Kiểm tra lại",
                            lastAssessmentLabel ?: "Chưa kiểm tra",
                            onClick = { requireAdult(onCheckAgain) }
                        )
                        TextButton(onClick = { requireAdult(onOpenAssessmentReport) }, enabled = hasAssessment) {
                            Text("Xem báo cáo", textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                        }
                    }
                }
            }
        }
    }
    if (focusSheet) FocusSheet(state.focus, onDismiss = { focusSheet = false }) { chosen ->
        requireAdult {
            val updated = state.copy(focus = chosen, stepProgress = 0, activeReviewIds = null)
            onUpdateState(updated.copy(step = PathEngine.initialStepForSession(updated)))
            focusSheet = false
        }
    }
}

@Composable
internal fun AdultPathBar(title: String, backLabel: String, onBack: () -> Unit, subtitle: String? = null) {
    TopBar(TopBarSpec(title, onBack, adult = true, subtitle = subtitle, backLabel = backLabel)) {}
}

@Composable
internal fun AdultPageBody(
    modifier: Modifier = Modifier,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    spacing: androidx.compose.ui.unit.Dp = 14.dp,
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
            Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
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
            Text(pkg.story(session.storyId).title, style = LearnText)
            InfoCard(color = Card, outline = Line) {
                val groups = results.groupBy { it.step }
                if (groups.isEmpty()) Text("Buổi này chưa có kết quả.", color = Muted)
                for (step in listOf(SessionStep.REVIEW, SessionStep.FOCUS, SessionStep.STORY, null)) {
                    val rows = groups[step].orEmpty()
                    if (rows.isEmpty()) continue
                    Text(
                        when (step) {
                            SessionStep.REVIEW -> "Ôn"
                            SessionStep.FOCUS -> "Học"
                            SessionStep.STORY -> "Đọc truyện"
                            else -> "Chưa rõ bước"
                        },
                        style = MaterialTheme.typography.titleMedium, color = Ink
                    )
                    rows.forEach { result ->
                        HorizontalDivider(color = Line)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(result.title, style = MaterialTheme.typography.bodyMedium)
                                result.sample?.let {
                                    Text(it, style = LearnText.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize))
                                }
                            }
                            ObservationDot(result.observation)
                            Text(result.observation.chartLabel, style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                    }
                }
            }
        }
        if (onReplay != null) AdultPageFooter { PrimaryButton("Cho con học lại buổi này", onClick = onReplay) }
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
        Box(Modifier.size(44.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
            AdultSymbol(glyph, tint)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Text("›", color = Muted)
    }
}

private enum class AdultGlyph(val outline: String? = null) {
    GEAR("M10 3h4l.7 2.4 2 .9 2.2-.9 2 3.6-1.8 1.7v2.6l1.8 1.7-2 3.6-2.2-.9-2 .9L14 21h-4l-.7-2.4-2-.9-2.2.9-2-3.6 1.8-1.7v-2.6L3.1 9l2-3.6 2.2.9 2-.9z"),
    ASSIGN("M6 3h9l4 4v14H6zM12 9v7m-3-3h6"),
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
private fun FocusSheet(current: FocusStrand, onDismiss: () -> Unit, onSave: (FocusStrand) -> Unit) {
    var selected by rememberSaveable(current) { mutableStateOf(current) }
    BookBottomSheet(onDismissRequest = onDismiss, containerColor = Paper) {
        Column(Modifier.fillMaxWidth()) {
            AdultPageBody(Modifier.weight(1f, fill = false)) {
                AdultHeading("Đổi trọng tâm")
                Column(Modifier.selectableGroup()) {
                    FocusStrand.entries.forEach { option ->
                        Row(Modifier.fillMaxWidth().selectable(selected == option, role = Role.RadioButton) { selected = option }
                            .heightIn(min = 48.dp).padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RadioButton(selected = selected == option, onClick = null)
                            Column {
                                Text(option.title, style = MaterialTheme.typography.titleSmall, color = Ink)
                                Text(option.reasonDefault, style = MaterialTheme.typography.bodySmall, color = Muted)
                            }
                        }
                    }
                }
                if (selected != current) {
                    MayBubble("Đổi trọng tâm sẽ bắt đầu lại buổi đang học và giữ kết quả đã ghi.")
                }
            }
            AdultPageFooter {
                PrimaryButton("Đổi trọng tâm", enabled = selected != current) { onSave(selected) }
            }
        }
    }
}

@Composable
private fun AdultHeading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = Ink)
}

