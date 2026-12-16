package vn.edu.uet.learning.ui.overview

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.*
import androidx.compose.ui.tooling.preview.Preview
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.path.*

@Composable
internal fun OverviewScreen(
    scope: String,
    learnerName: String,
    onPath: () -> Unit,
    onStartSession: () -> Unit,
    onReadTogether: () -> Unit,
    assignedPracticeCount: Int,
    onPractice: () -> Unit,
    showStatus: Boolean,
    status: @Composable ColumnScope.() -> Unit
) {
    val snapshot = rememberPathSnapshot(scope)
    // Wait for the full list before measuring with a restored scroll position.
    val list = if (snapshot == null) remember { LazyListState() } else rememberLazyListState()
    val sessions = remember(snapshot) {
        snapshot?.let { PathEngine.buildSessions(it.pkg, it.state) }.orEmpty()
    }
    val current = snapshot?.state?.nextSession(sessions)
    val entrance = remember { Animatable(0f) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "garden") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    val rhyme = current?.let { snapshot?.pkg?.unit(it.unitId)?.rhyme }
                    OverviewBanner(learnerName, rhyme, entrance)
                    if (snapshot != null) {
                        val ready = snapshot.state.canStudy(snapshot.hasPlacement)
                        Column(OverviewContent.padding(top = OverviewBannerHeight - 16.dp)) {
                            TodayCard(
                                session = current.takeIf { ready },
                                rhyme = rhyme,
                                story = current?.takeIf { ready }?.let { snapshot.pkg.story(it.storyId) },
                                ready = ready,
                                onAction = if (ready && current != null) onStartSession else onPath
                            )
                        }
                    }
                }
            }
            item(key = "assigned-practice") {
                InkCard(OverviewContent, onClick = onPractice) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LineIcon(Mark.BOOK, Modifier.size(24.dp), OrgDark)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryTitle("Bài luyện thêm")
                            Text(
                                if (assignedPracticeCount > 0) "$assignedPracticeCount bài đang chờ con"
                                else "Xem bài người lớn giao",
                                color = Muted, style = MaterialTheme.typography.bodySmall
                            )
                        }
                        LineIcon(Mark.ARROW, Modifier.size(20.dp), Ink)
                    }
                }
            }
            item(key = "family-reading") {
                InkCard(OverviewContent, onClick = onReadTogether) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LineIcon(Mark.BOOK, Modifier.size(24.dp), OrgDark)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryTitle("Đọc cùng con")
                            Text("Ba bài đọc để con và bố mẹ cùng trò chuyện.", color = Muted,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        LineIcon(Mark.ARROW, Modifier.size(20.dp), Ink)
                    }
                }
            }
            if (showStatus) item(key = "status") { Column(OverviewContent, content = status) }
            if (snapshot != null) overviewProgress(snapshot, sessions, current)
        }
        if (snapshot == null) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(8.dp).background(Org, CircleShape)
                    .semantics {
                        contentDescription = "Đang tải tiến độ"
                        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    }
            )
        }
    }
}

private val OverviewContent = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 13.dp)
private val SummaryShape = RoundedCornerShape(14.dp)
private val PendingTile = Color(0xFFF0E7D9)
private val StudyGreen = Color(0xFFDCEFDC)
private val StudyInk = Color(0xFF28523A)
private val DayShape = RoundedCornerShape(7.dp)
private val WeekLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
private fun Modifier.summarySurface(color: Color = Card) =
    background(color, SummaryShape).border(1.5.dp, Ink, SummaryShape)

@Composable
private fun SummaryTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier, color = Ink,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold
        )
    )
}

@Composable
private fun TodayCard(
    session: GeneratedSession?,
    rhyme: String?,
    story: PathStory?,
    ready: Boolean,
    onAction: () -> Unit
) {
    Column(Modifier.fillMaxWidth().summarySurface(Yel).padding(horizontal = 12.dp, vertical = 10.dp)) {
        SummaryTitle("Hôm nay")
        when {
            !ready -> MayBubble("Mời người lớn cùng con làm bài đầu vào nhé!", showMay = false)
            session == null -> MayBubble("Con đã học xong chặng này rồi!", showMay = false)
            else -> {
                val rhymeStyle = LearnText.copy(fontSize = 19.sp).toSpanStyle()
                Text(
                    buildAnnotatedString {
                        append("${session.displayLabel}, vần ")
                        withStyle(rhymeStyle) { append(rhyme.orEmpty()) }
                    },
                    Modifier.padding(top = 4.dp, bottom = 6.dp),
                    color = Ink,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold
                    )
                )
                story?.let {
                    Text(
                        "Truyện ${it.title}", Modifier.padding(bottom = 6.dp),
                        color = Ink, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp)
                    )
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(top = if (session == null) 8.dp else 0.dp)
                .bookClickable(onClick = onAction).padding(bottom = 4.dp)
        ) {
            Box(Modifier.matchParentSize().offset(y = 4.dp).background(OrgDark, ControlShape))
            Box(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).background(Org, ControlShape)
                    .border(2.5.dp, Ink, ControlShape).padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (session != null) "Học tiếp" else "Mở lộ trình",
                    color = Color.White, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold
                    )
                )
            }
        }
    }
}

private fun LazyListScope.overviewProgress(
    snapshot: PathSnapshot,
    sessions: List<GeneratedSession>,
    current: GeneratedSession?
) {
    val (pkg, state, hasPlacement) = snapshot
    val ready = state.canStudy(hasPlacement)
    val completed = sessions.count { it.index in state.done }
    val baseSessions = sessions.filterNot { it.isInserted }
    val baseDone = baseSessions.count { it.index in state.done }
    val earned = baseSessions.groupBy { it.unitId }.filterValues { group -> group.all { it.index in state.done } }.keys
    val stars = state.stars
    val independent = state.results.count { it.observation == Observation.YES && it.transfer }
    val units = baseSessions.map { it.unitId }.distinct()

    item(key = "activity") {
        RevealBookCard(OverviewContent, order = 1) {
            val today by produceState(LocalDate.now()) {
                while (true) {
                    value = LocalDate.now()
                    delay(60_000)
                }
            }
            val completions = state.completionsByDay.orEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                StreakCard(today, completions)
                StudyCalendar(today, completions)
            }
        }
    }
    item(key = "numbers") {
        RevealBookCard(OverviewContent, order = 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OverviewNumber(completed, "buổi đã xong", Modifier.weight(1f), R.drawable.st_cup_nho)
                OverviewNumber(stars, "sao", Modifier.weight(1f), R.drawable.st_ngoi_sao)
                OverviewNumber(independent, "tiếng tự đọc", Modifier.weight(1f))
            }
        }
    }
    item(key = "chapter") {
        RevealBookCard(OverviewContent, order = 0) {
            Column(Modifier.fillMaxWidth().summarySurface().padding(horizontal = 11.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SummaryTitle("Chặng 1", Modifier.weight(1f))
                    Text(
                        "$baseDone/${baseSessions.size} buổi", color = Muted,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    units.forEach { id ->
                        val rhyme = pkg.unit(id).rhyme
                        val learned = id in earned
                        val active = ready && id == current?.unitId
                        val status = when {
                            learned -> "Đã xong"
                            active -> "Đang học"
                            else -> "Chưa học"
                        }
                        val fill = when {
                            learned -> GrnBg
                            active -> Color(0xFFFFE185)
                            else -> PendingTile
                        }
                        Text(
                            rhyme,
                            Modifier.weight(1f).background(fill, RoundedCornerShape(9.dp))
                                .padding(vertical = 4.dp)
                                .clearAndSetSemantics { contentDescription = "Vần $rhyme, $status" },
                            color = if (learned || active) Ink else Muted,
                            textAlign = TextAlign.Center,
                            style = LearnText.copy(fontSize = 19.sp, lineHeight = 25.sp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { baseDone.toFloat() / baseSessions.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = Grn,
                    trackColor = Soft,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
        }
    }
    item(key = "stickers") {
        RevealBookCard(OverviewContent, order = 1) {
            Column(Modifier.fillMaxWidth().summarySurface().padding(horizontal = 11.dp, vertical = 10.dp)) {
                SummaryTitle("Nhãn dán")
                Row(
                    Modifier.fillMaxWidth().padding(top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    units.forEach { id ->
                        val rhyme = pkg.unit(id).rhyme
                        val received = id in earned
                        val label = if (received) "đã nhận" else "chưa nhận"
                        Column(
                            Modifier.weight(1f)
                                .background(
                                    if (received) Color(0xFFFFF0C3) else PendingTile.copy(alpha = .55f),
                                    RoundedCornerShape(9.dp)
                                )
                                .padding(vertical = 4.dp)
                                .clearAndSetSemantics { contentDescription = "Nhãn vần $rhyme, $label" },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StorybookSticker(R.drawable.st_nhan_dan_tron, Modifier.size(42.dp),
                                alpha = if (received) 1f else .45f)
                            Text(
                                rhyme, color = if (received) Ink else Muted.copy(alpha = .55f),
                                style = LearnText.copy(fontSize = 19.sp, lineHeight = 25.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakCard(today: LocalDate, completions: Map<Long, Int>) {
    val streak = remember(completions, today) { PathEngine.currentStreak(completions, today.toEpochDay()) }
    val record = remember(completions) {
        var longest = 0
        var run = 0
        var previous: Long? = null
        for (day in completions.filterValues { it > 0 }.keys.sorted()) {
            run = if (previous == day - 1) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        longest
    }
    Column(Modifier.fillMaxWidth().summarySurface(Color(0xFFFFF0CF)).padding(horizontal = 11.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionViewport(Modifier.size(56.dp)) {
                val time = rememberStickerTime(rememberDecorationMotion())
                StorybookSticker(R.drawable.st_ngon_lua, Modifier.matchParentSize().graphicsLayer {
                    moveSticker(StickerMotion.FLAME, time?.value)
                })
            }
            Text(
                buildAnnotatedString {
                    withStyle(MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 40.sp, fontWeight = FontWeight.ExtraBold
                    ).toSpanStyle()) { append(streak.toString()) }
                    append(" ngày liền")
                },
                Modifier.weight(1f), color = Ink,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold
                )
            )
        }
        val recordText = if (record > streak) {
            "Kỷ lục $record. Học thêm ${record - streak + 1} ngày để phá kỷ lục"
        } else {
            "Kỷ lục $record"
        }
        Text(
            recordText, Modifier.padding(horizontal = 3.dp), color = Muted,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp)
        )
    }
}

@Composable
private fun StudyCalendar(today: LocalDate, completions: Map<Long, Int>) {
    var monthView by rememberSaveable { mutableStateOf(false) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val days = remember(today, monthView, month) {
        if (monthView) {
            val leading = month.atDay(1).dayOfWeek.value - 1
            List<LocalDate?>(leading) { null } + (1..month.lengthOfMonth()).map(month::atDay)
        } else {
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
            List(7) { monday.plusDays(it.toLong()) }
        }.chunked(7)
    }

    BackHandler(enabled = monthView) { monthView = false }
    Column(Modifier.fillMaxWidth().summarySurface().padding(horizontal = 11.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SummaryTitle(if (monthView) "Lịch học" else "Tuần này", Modifier.weight(1f))
            Box(
                Modifier.heightIn(min = 56.dp).clickable(role = Role.Button) {
                    if (!monthView) monthOffset = 0
                    monthView = !monthView
                },
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    if (monthView) "Thu gọn" else "Xem cả tháng",
                    color = Color(0xFF8B371D), textDecoration = TextDecoration.Underline,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
        if (monthView) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MonthArrow("‹", "Tháng trước") { monthOffset-- }
                Text(
                    "Tháng ${month.monthValue}/${month.year}", Modifier.weight(1f), color = Ink,
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold
                    )
                )
                MonthArrow("›", "Tháng sau") { monthOffset++ }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                WeekLabels.forEach { label ->
                    Text(
                        label, Modifier.weight(1f).padding(vertical = 3.dp), textAlign = TextAlign.Center,
                        color = Muted, style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
            days.forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(7) { index ->
                        val day = week.getOrNull(index)
                        val cell = Modifier.weight(1f)
                        if (day == null) Spacer(cell)
                        else CalendarDay(day, day == today, completions.getOrDefault(day.toEpochDay(), 0), monthView, cell)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(symbol: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(56.dp).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(
            symbol, color = Ink,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 25.sp, fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

@Composable
private fun CalendarDay(day: LocalDate, isToday: Boolean, count: Int, monthView: Boolean, modifier: Modifier) {
    val fill = when {
        count > 1 -> Grn
        count == 1 -> StudyGreen
        else -> Card
    }
    val foreground = when {
        count > 1 -> Color.White
        count == 1 -> StudyInk
        else -> Ink
    }
    Box(
        modifier.heightIn(min = 28.dp).background(fill, DayShape)
            .border(if (isToday) 2.dp else 1.dp, if (isToday) Org else Color(0xFFD5BEA3), DayShape)
            .clearAndSetSemantics {
                val prefix = if (isToday) "Hôm nay, " else ""
                val study = if (count > 0) "đã học $count buổi" else "chưa học"
                contentDescription = "${prefix}ngày ${day.dayOfMonth} tháng ${day.monthValue}, $study"
            },
        contentAlignment = Alignment.Center
    ) {
        if (!monthView && count > 0) {
            PathStar(Modifier.size(20.dp))
        } else {
            Text(
                day.dayOfMonth.toString(), color = foreground,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun OverviewNumber(total: Int, label: String, modifier: Modifier, @DrawableRes icon: Int? = null) {
    val motion = rememberMotionEnabled()
    var shown by rememberSaveable { mutableStateOf(!motion) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(motion) {
        if (motion && !shown) progress.animateTo(1f, Motion.tweenSpec(600))
        else progress.snapTo(1f)
        shown = true
    }
    Column(
        modifier.summarySurface().padding(horizontal = 4.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = "$total $label" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) StorybookSticker(icon, Modifier.size(44.dp))
        else Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            LineIcon(Mark.BOOK, Modifier.size(32.dp), Ink)
        }
        Text(
            (total * progress.value).roundToInt().toString(), color = Ink,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold
            )
        )
        Text(
            label, color = Muted, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold
            )
        )
    }
}

@Preview(showBackground = true, name = "Overview Screen")
@Composable
private fun OverviewScreenPreview() {
    PreviewScreen {
        OverviewScreen(
            scope = PreviewScope,
            learnerName = PreviewLearner.name,
            onPath = {},
            onStartSession = {},
            onReadTogether = {},
            assignedPracticeCount = 2,
            onPractice = {},
            showStatus = false,
            status = {}
        )
    }
}
