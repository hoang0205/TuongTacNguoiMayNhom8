package vn.edu.uet.learning.ui.adult

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import vn.edu.uet.learning.data.PathSummaryScope
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.path.AdultPageBody

private data class ProgressError(
    val topic: PracticeTopic,
    val count: Int,
    val examples: List<String>,
    val help: Int,
    val no: Int
)

@Composable
internal fun PathProgressCard(
    name: String,
    report: PathSummaryState,
    scope: PathSummaryScope,
    selectedIndex: Int?,
    onScope: (PathSummaryScope) -> Unit,
    onSelect: (Int) -> Unit,
    results: Map<Int?, List<AdultResult>> = emptyMap(),
    onAssign: ((PracticeTopic) -> Unit)? = null,
    onDetail: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val summary = report.summary
    val sessions = summary?.sessions.orEmpty()
    val selected = sessions.firstOrNull { it.index == selectedIndex }
    val selectedResults = remember(selected, results, scope) {
        results[selected?.index].orEmpty().filter { it.observation != Observation.SKIP && scope.includes(it.day) }
    }
    val counts = selected?.counts ?: summary?.total
    val errors = remember(selected, selectedResults, summary) {
        if (selected == null) {
            summary?.errors.orEmpty().map {
                ProgressError(it.type.practiceTopic, it.count, it.examples, it.observations.help, it.observations.no)
            }
        } else {
            selectedResults.filter { it.observation == Observation.HELP || it.observation == Observation.NO }
                .groupBy { it.topic }
                .map { (topic, items) ->
                    ProgressError(topic, items.size, items.mapNotNull { it.sample }.distinct().take(3),
                        items.count { it.observation == Observation.HELP }, items.count { it.observation == Observation.NO })
                }
        }.sortedByDescending { it.count }
    }
    val total = if (counts == null) 0 else counts.yes + counts.help + counts.no
    val topic = errors.firstOrNull()?.topic
    val note = if (total == 0 || counts == null) "Mây sẽ ghi nhận khi con học." else {
        val prefix = selected?.let { "Ở ${it.label.replace('\u00b7', ',').lowercase()}, $name" } ?: name
        if (topic == null) "$prefix tự làm ${counts.yes}/$total bài."
        else "$prefix tự làm ${counts.yes}/$total bài, còn vướng nhiều nhất ở ${topic.label.lowercase()}."
    }

    val content: @Composable () -> Unit = {
        InfoCard(color = Color(0xFFDDEEF6), outline = Color(0xFFAFCEDC)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                SegmentedControl(
                    listOf(PathSummaryScope.WEEK to "Tuần này", PathSummaryScope.CHAPTER to "Chặng 1"),
                    scope, Modifier.weight(1.22f), onSelect = onScope
                )
                LockedChapter(2, Modifier.weight(.55f))
                LockedChapter(3, Modifier.weight(.55f))
            }
            if (report.loading) {
                Text("Đang tải tiến độ…", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            if (summary == null) {
                if (!report.loading) Text("Chưa tải được tiến độ.", color = Muted)
                return@InfoCard
            }
            MayBubble(
                note,
                spoken = when {
                    total == 0 -> "Mây sẽ ghi nhận khi con học."
                    topic == null -> "Mây đã ghi lại những bài con tự làm được."
                    else -> "Mây đã ghi lại những bài con tự làm được và phần con cần luyện thêm."
                }
            )
            SessionResultsChart(sessions.map { session ->
                val label = session.label.replace('\u00b7', ',')
                val week = scope == PathSummaryScope.WEEK
                val weekday = if (week) LocalDate.ofEpochDay(session.day).dayOfWeek.value else null
                SessionChartColumn(
                    session.index, label,
                    if (week) label.substringBefore(',') else label.removePrefix("Buổi ").substringBefore(','),
                    session.counts,
                    weekday?.let { if (it == 7) "CN" else "T${it + 1}" }
                )
            }, selected?.index, onSelect)
            val unplaced = total - sessions.sumOf { it.yes + it.help + it.no }
            if (selected == null && unplaced > 0) {
                Text("$unplaced kết quả cũ chưa rõ buổi.", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            HorizontalDivider(color = Color(0xFFAFCEDC))
            Text("Vì sao còn vướng", style = MaterialTheme.typography.titleMedium)
            if (errors.isEmpty()) {
                Text(
                    if (selected != null && counts != null && counts.help + counts.no > 0)
                        "Chưa có ví dụ lỗi của buổi này." else "Chưa ghi nhận bài cần giúp.",
                    color = Muted
                )
            }
            errors.forEachIndexed { index, error ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (error.help > 0) ObservationDot(Observation.HELP, Observation.HELP.chartLabel)
                        if (error.no > 0) ObservationDot(Observation.NO, Observation.NO.chartLabel)
                        Text(error.topic.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text("${error.count} lần", style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    error.examples.forEach {
                        Text(it.replace('\u00b7', ','), style = LearnText.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize))
                    }
                    if (index == 0 && onAssign != null) {
                        PrimaryButton("Giao bài luyện phần này") { onAssign(error.topic) }
                    }
                }
            }
            if (selected != null && onDetail != null) {
                val label = selected.label.replace('\u00b7', ',').substringBefore(',')
                SecondaryButton("Xem chi tiết ${label.replaceFirstChar(Char::lowercaseChar)}", minHeight = 44.dp) {
                    onDetail(selected.index)
                }
            }
        }
    }
    if (onAssign == null && onDetail == null) {
        content()
    } else {
        AdultPageBody(modifier, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            content()
        }
    }
}

@Composable
private fun LockedChapter(chapter: Int, modifier: Modifier) {
    val label = "Chặng $chapter"
    Surface(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = "$label, đang khoá"
            disabled()
        },
        color = Card,
        shape = ControlShape,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(
            Modifier.heightIn(min = 44.dp).padding(horizontal = 2.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LineIcon(Mark.LOCK, Modifier.size(13.dp), color = Muted)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}
