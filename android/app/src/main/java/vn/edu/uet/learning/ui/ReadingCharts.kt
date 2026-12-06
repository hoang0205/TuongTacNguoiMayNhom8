package vn.edu.uet.learning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import vn.edu.uet.learning.data.DailyCompletion
import vn.edu.uet.learning.data.Progress

private val DayLabel = DateTimeFormatter.ofPattern("d/M")
private val CorrectBar = Color(0xFF35765F)
private val IncorrectBar = Color(0xFFAB632C)

@Composable
internal fun ReadingCharts(progress: Progress) {
    val charts = progress.charts
    if (charts != null) {
        CompletionChart(charts.completions)
        AnswerChart(charts.correctAnswers, charts.incorrectAnswers, "Tính tất cả câu đã lưu, kể cả các lượt làm lại và có trợ giúp.")
    } else {
        val correct = progress.metrics.sumOf { it.correctAnswers }
        val total = progress.metrics.sumOf { it.validAnswers }
        AnswerChart(correct, total - correct, "Tính các câu tự làm đủ điều kiện trong 14 ngày.")
    }
}

@Composable
private fun CompletionChart(days: List<DailyCompletion>) {
    if (days.isEmpty()) return

    val start = LocalDate.parse(days.first().date)
    val end = LocalDate.parse(days.last().date)
    val total = days.sumOf { it.completedActivities }
    SoftCard {
        Text("Lượt hoàn thành theo ngày", style = MaterialTheme.typography.titleLarge)
        Text(
            "${start.format(DayLabel)} – ${end.format(DayLabel)}, $total lượt làm bài",
            style = MaterialTheme.typography.bodyMedium, color = Muted
        )
        if (total == 0L) {
            Text("Chưa có bài hoàn thành trong 7 ngày này.", color = Muted)
        } else {
            val maximum = days.maxOf { it.completedActivities }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                days.forEach { day ->
                    val date = LocalDate.parse(day.date)
                    val count = day.completedActivities
                    Column(
                        modifier = Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = "Ngày ${date.dayOfMonth} tháng ${date.monthValue}, $count lượt hoàn thành"
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.height(76.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                            if (count > 0) {
                                val height = (76.dp * (count.toFloat() / maximum)).coerceAtLeast(3.dp)
                                Box(
                                    Modifier.fillMaxWidth(.66f).height(height)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(Purple)
                                )
                            }
                        }
                        Text(
                            "$count", fontWeight = FontWeight.SemiBold, color = Ink,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text("${date.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = Muted)
                    }
                }
            }
        }
        Text("Theo ngày ở Việt Nam. Mỗi lần làm lại được tính là một lượt.", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
private fun AnswerChart(correct: Int, incorrect: Int, coverage: String) {
    val total = correct.toLong() + incorrect
    SoftCard {
        Text("Câu đúng và sai", style = MaterialTheme.typography.titleLarge)
        Text(coverage, style = MaterialTheme.typography.bodySmall, color = Muted)
        if (total == 0L) {
            Text("Chưa có câu trả lời để vẽ biểu đồ.", color = Muted)
        } else {
            val percent = (100.0 * correct / total).roundToInt()
            Text("$percent% đúng", style = MaterialTheme.typography.titleMedium, color = Ink)
            Row(
                Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))
                    .clearAndSetSemantics {}
            ) {
                if (correct > 0) Box(Modifier.weight(correct.toFloat()).fillMaxHeight().background(CorrectBar))
                if (incorrect > 0) Box(Modifier.weight(incorrect.toFloat()).fillMaxHeight().background(IncorrectBar))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("$correct câu đúng", Modifier.weight(1f), color = CorrectBar, fontWeight = FontWeight.SemiBold)
                Text("$incorrect câu sai", Modifier.weight(1f), color = IncorrectBar, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

internal val ReportObservations = listOf(Observation.YES, Observation.HELP, Observation.NO)
internal val Observation.chartLabel: String
    get() = when (this) {
        Observation.YES -> "Tự làm"
        Observation.HELP -> "Cần giúp"
        Observation.NO -> "Chưa làm được"
        Observation.SKIP -> "Chưa quan sát"
    }

private val Observation.chartColor: Color
    get() = when (this) {
        Observation.YES -> Grn
        Observation.HELP -> Color(0xFFF0C25A)
        Observation.NO -> Color(0xFFA7A4A0)
        Observation.SKIP -> Color.Transparent
    }

@Composable
internal fun ObservationDot(observation: Observation, label: String? = null) {
    Box(Modifier.size(11.dp).background(observation.chartColor, CircleShape).border(1.dp, Ink.copy(alpha = .32f), CircleShape)
        .clearAndSetSemantics { if (label != null) contentDescription = label })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ObservationLegend(includeSkipped: Boolean = false, fullLabels: Boolean = false, squares: Boolean = false) {
    val observations = if (includeSkipped) ReportObservations + Observation.SKIP else ReportObservations
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        observations.forEach { observation ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (squares) {
                    val shape = RoundedCornerShape(3.dp)
                    Box(Modifier.size(10.dp).background(observation.stackColor, shape).border(1.dp, Ink.copy(alpha = .3f), shape))
                } else ObservationDot(observation)
                Text(if (fullLabels) observation.label else observation.chartLabel,
                    style = MaterialTheme.typography.labelSmall, color = Ink)
            }
        }
    }
}

private val Observation.stackColor: Color
    get() = if (this == Observation.YES) Color(0xFF5F9A69) else chartColor

internal data class SessionChartColumn(
    val sessionIndex: Int,
    val label: String,
    val shortLabel: String,
    val counts: vn.edu.uet.learning.data.PathCounts,
    val weekday: String? = null,
    val current: Boolean = false
)

@Composable
internal fun SessionResultsChart(
    columns: List<SessionChartColumn>, selected: Int?, byChapter: Boolean, onSelect: (Int) -> Unit
) {
    Text("Kết quả theo buổi", style = MaterialTheme.typography.titleMedium, color = Ink)
    if (columns.isEmpty()) {
        Text("Chưa có buổi trong phạm vi này.", color = Muted)
        return
    }
    val maxTotal = columns.maxOf { it.counts.yes + it.counts.help + it.counts.no }.coerceAtLeast(1)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = if (byChapter) 2.dp else 4.dp
        val axisWidth = if (byChapter) 24.dp else 0.dp
        val count = columns.size.coerceAtMost(if (byChapter) 8 else 7)
        val cellWidth = ((maxWidth - axisWidth - gap * (count - 1)) / count)
            .coerceAtLeast(if (byChapter) 44.dp else 46.dp)
        val trackHeight = if (byChapter) 108.dp else 118.dp
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Top
        ) {
            if (byChapter) {
                Text("Buổi", Modifier.width(axisWidth).padding(top = trackHeight + 12.dp),
                    style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            columns.forEach { column ->
                val counts = with(column.counts) { listOf(yes, help, no) }
                val total = counts.sum()
                val inProgress = column.current && total > 0
                val label = listOfNotNull(column.label, column.weekday, "Đang học".takeIf { inProgress }).joinToString(", ")
                val description = if (total == 0) "$label, chưa có kết quả"
                    else label + ReportObservations.zip(counts).joinToString(prefix = ", ") { (observation, count) ->
                        "${observation.chartLabel} $count"
                    }
                val active = selected == column.sessionIndex
                val shape = RoundedCornerShape(9.dp)
                Column(
                    Modifier.width(cellWidth).clip(shape)
                        .selectable(active, enabled = total > 0, role = Role.RadioButton) { onSelect(column.sessionIndex) }
                        .then(if (active) Modifier.background(Color(0xFFF5FBFE)).border(2.dp, Ink, shape) else Modifier)
                        .padding(horizontal = 2.dp, vertical = 5.dp).semantics { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val width = if (byChapter) 23.dp else 38.dp
                    val height = trackHeight * (total.toFloat() / maxTotal)
                    Box(Modifier.width(width).height(trackHeight), contentAlignment = Alignment.BottomCenter) {
                        if (total == 0) {
                            Spacer(Modifier.matchParentSize().drawBehind {
                                drawRoundRect(Color(0xFF7893A2), cornerRadius = CornerRadius(6.dp.toPx()),
                                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
                            })
                        } else {
                            Column(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(6.dp, 6.dp, 2.dp, 2.dp))) {
                                ReportObservations.zip(counts).asReversed().forEach { (observation, count) ->
                                    if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxWidth().background(observation.stackColor))
                                }
                            }
                            if (byChapter && inProgress) {
                                Spacer(Modifier.align(Alignment.BottomCenter).offset(y = -height - 3.dp)
                                    .size(7.dp).background(Org, CircleShape))
                            }
                        }
                    }
                    Text(column.shortLabel, Modifier.padding(top = 4.dp).clearAndSetSemantics {}, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Ink)
                    column.weekday?.let { Text(it, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall, color = Muted) }
                    if (inProgress && !byChapter) {
                        Text("Đang học", Modifier.clearAndSetSemantics {}, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = Muted)
                    }
                }
            }
        }
    }
    ObservationLegend(squares = true)
}
