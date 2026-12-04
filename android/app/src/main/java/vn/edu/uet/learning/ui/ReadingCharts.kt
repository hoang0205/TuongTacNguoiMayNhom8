package vn.edu.uet.learning.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
        Observation.HELP -> Color(0xFFC28A24)
        Observation.NO -> Color(0xFF776F69)
        Observation.SKIP -> Line
    }

@Composable
internal fun ObservationDot(observation: Observation, label: String? = null) {
    Box(Modifier.size(11.dp).background(observation.chartColor, CircleShape)
        .clearAndSetSemantics { if (label != null) contentDescription = label })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ObservationLegend(includeSkipped: Boolean = false) {
    val observations = if (includeSkipped) ReportObservations + Observation.SKIP else ReportObservations
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        observations.forEach { observation ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ObservationDot(observation)
                Text(observation.chartLabel, style = MaterialTheme.typography.labelSmall, color = Muted)
            }
        }
    }
}

internal data class SessionChartColumn(
    val sessionIndex: Int,
    val label: String,
    val shortLabel: String,
    val counts: vn.edu.uet.learning.data.PathCounts,
    val weekday: String? = null
)

@Composable
internal fun SessionResultsChart(columns: List<SessionChartColumn>, selected: Int?, onSelect: (Int) -> Unit) {
    Text("Kết quả theo buổi", style = MaterialTheme.typography.titleMedium, color = Ink)
    if (columns.isEmpty()) {
        Text("Chưa có kết quả theo buổi trong phạm vi này.", color = Muted)
        return
    }
    val maxTotal = columns.maxOf { column -> column.counts.yes + column.counts.help + column.counts.no }.coerceAtLeast(1)
    val chartModifier = Modifier.fillMaxWidth()
    val centered = columns.size == 1
    Row(
        (if (centered) chartModifier else chartModifier.horizontalScroll(rememberScrollState())).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start)
    ) {
        columns.forEach { column ->
            val counts = with(column.counts) { listOf(yes, help, no) }
            val total = counts.sum()
            val label = listOfNotNull(column.label, column.weekday).joinToString(", ")
            val description = if (total == 0) "$label, chưa có kết quả"
                else label + ReportObservations.zip(counts).joinToString(prefix = ", ") { (observation, count) ->
                    "${observation.chartLabel} $count"
                }
            Column(
                Modifier.width(if (column.weekday == null) 44.dp else 58.dp).clip(ControlShape)
                    .background(if (selected == column.sessionIndex) Card else Color.Transparent)
                    .selectable(selected == column.sessionIndex, enabled = total > 0, role = Role.RadioButton) {
                        onSelect(column.sessionIndex)
                    }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    Modifier.height(100.dp).clearAndSetSemantics { contentDescription = description },
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (total == 0) Box(Modifier.width(22.dp).height(4.dp).background(Line, CircleShape))
                    else Column(
                        Modifier.width(22.dp).height((100f * total / maxTotal).dp).clip(RoundedCornerShape(5.dp))
                    ) {
                        ReportObservations.zip(counts).asReversed().forEach { (observation, count) ->
                            if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxWidth().background(observation.chartColor))
                        }
                    }
                }
                Text(column.shortLabel, Modifier.padding(top = 4.dp).clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelSmall, color = Ink)
                column.weekday?.let {
                    Text(it, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
        }
    }
    ObservationLegend()
}
