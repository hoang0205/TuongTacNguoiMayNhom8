package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.InfoCard
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun PathActivityCard(state: PathState) {
    val completions = state.completionsByDay.orEmpty()
    val today by produceState(PathEngine.currentEpochDay()) {
        while (true) {
            value = PathEngine.currentEpochDay()
            delay(60_000)
        }
    }
    val streak = remember(completions, today) { PathEngine.currentStreak(completions, today) }
    val record = remember(completions) { longestStreak(completions) }

    InfoCard(color = if (streak > 0) PinkBg else Card, outline = Line) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            StreakFlame(Modifier.size(54.dp), streak > 0)
            Column {
                Text("$streak ngày liền", color = if (streak > 0) OrgDark else Ink,
                    style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (streak == 0) "Học hôm nay để bắt đầu chuỗi" else "Kỷ lục $record ngày",
                    style = MaterialTheme.typography.bodySmall, color = Muted
                )
            }
        }
    }
    StudyCalendar(LocalDate.ofEpochDay(today), completions)
}

private fun longestStreak(completions: Map<Long, Int>): Int {
    var longest = 0
    var run = 0
    var previous: Long? = null
    for (day in completions.filterValues { it > 0 }.keys.sorted()) {
        run = if (previous == day - 1) run + 1 else 1
        longest = maxOf(longest, run)
        previous = day
    }
    return longest
}

@Composable
private fun StreakFlame(modifier: Modifier, active: Boolean) {
    Spacer(modifier.drawWithCache {
        val unit = size.minDimension / 48f
        val outline = Stroke(1.7f)
        val body = Path().apply {
            moveTo(26f, 3f)
            cubicTo(27f, 15f, 38f, 16f, 40f, 28f)
            cubicTo(43f, 38f, 34f, 45f, 24f, 45f)
            cubicTo(7f, 45f, 3f, 30f, 15f, 19f)
            cubicTo(15f, 24f, 17f, 26f, 19f, 26f)
            cubicTo(17f, 16f, 24f, 13f, 26f, 3f)
            close()
        }
        val inside = Path().apply {
            moveTo(25f, 22f)
            cubicTo(25f, 28f, 33f, 30f, 33f, 37f)
            cubicTo(33f, 45f, 15f, 45f, 16f, 35f)
            cubicTo(17f, 38f, 20f, 35f, 20f, 32f)
            cubicTo(20f, 27f, 24f, 25f, 25f, 22f)
            close()
        }
        onDrawBehind {
            scale(unit, unit, Offset.Zero) {
                drawPath(body, if (active) Org else Soft)
                drawPath(body, Ink, style = outline)
                drawPath(inside, if (active) Yel else Card)
            }
        }
    })
}

@Composable
private fun StudyCalendar(today: LocalDate, completions: Map<Long, Int>) {
    var monthView by rememberSaveable { mutableStateOf(false) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val days: List<LocalDate?> = remember(today, monthView, month) {
        if (monthView) {
            val leading = month.atDay(1).dayOfWeek.value - 1
            val cells = List<LocalDate?>(leading) { null } + (1..month.lengthOfMonth()).map(month::atDay)
            cells + List<LocalDate?>((7 - cells.size % 7) % 7) { null }
        } else {
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
            List(7) { monday.plusDays(it.toLong()) }
        }
    }

    BackHandler(enabled = monthView) { monthView = false }
    InfoCard(color = Card, outline = Line) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (monthView) "Lịch học" else "Tuần này", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = {
                if (!monthView) monthOffset = 0
                monthView = !monthView
            }) { Text(if (monthView) "Thu gọn" else "Xem cả tháng") }
        }
        if (monthView) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { monthOffset-- },
                    modifier = Modifier.semantics { contentDescription = "Tháng trước" }
                ) { Text("‹", style = MaterialTheme.typography.headlineSmall) }
                Text(
                    "Tháng ${month.monthValue}/${month.year}", Modifier.weight(1f),
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall
                )
                IconButton(
                    onClick = { monthOffset++ },
                    modifier = Modifier.semantics { contentDescription = "Tháng sau" }
                ) { Text("›", style = MaterialTheme.typography.headlineSmall) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach { label ->
                Text(label, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            }
        }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { date ->
                    if (date == null) Spacer(Modifier.weight(1f)) else {
                        val count = completions.getOrDefault(date.toEpochDay(), 0)
                        val todayCell = date == today
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.widthIn(max = 38.dp).fillMaxWidth().heightIn(min = 36.dp)
                                    .background(when {
                                        count > 1 -> Yel
                                        count == 1 -> GrnBg
                                        else -> Paper
                                    }, CircleShape)
                                    .then(if (todayCell) Modifier.border(2.dp, Org, CircleShape) else Modifier)
                                    .clearAndSetSemantics {
                                        val prefix = if (todayCell) "Hôm nay, " else ""
                                        contentDescription = "${prefix}ngày ${date.dayOfMonth} tháng ${date.monthValue}, $count buổi đã học"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!monthView && count > 0) {
                                    LineIcon(Mark.STAR, Modifier.size(17.dp), OrgDark)
                                } else Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
