package vn.edu.uet.learning.ui.adult

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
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
    modifier: Modifier = Modifier,
    weeklyAdvice: (@Composable () -> Unit)? = null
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
        else "$prefix tự làm ${counts.yes}/$total bài. Chỗ còn vướng chủ yếu là ${topic.label.lowercase()}."
    }

    val content: @Composable () -> Unit = {
        InfoCard(color = Color(0xFFDDEEF6), outline = Color(0xFFAFCEDC)) {
            ProgressScopes(scope, onScope)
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
                    weekday?.let { if (it == 7) "CN" else "T${it + 1}" },
                    session.current
                )
            }, selected?.index, byChapter = scope == PathSummaryScope.CHAPTER, onSelect = onSelect)
            val unplaced = total - sessions.sumOf { it.yes + it.help + it.no }
            if (selected == null && unplaced > 0) {
                Text("$unplaced kết quả cũ chưa rõ buổi.", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            if (scope == PathSummaryScope.WEEK && selected == null) weeklyAdvice?.invoke()
            val relevantResults = remember(selected, selectedResults, results) {
                if (selected != null) selectedResults else results.values.flatten()
            }
            InfoCard(color = Color(0xFFFBE3DC), outline = Color(0xFFD7A89C)) {
                Text("Vì sao còn vướng", style = MaterialTheme.typography.titleMedium, color = Ink)
                if (errors.isEmpty()) {
                    Text(
                        if (selected != null && counts != null && counts.help + counts.no > 0)
                            "Chưa có ví dụ lỗi của buổi này." else "Chưa ghi nhận lỗi.",
                        style = MaterialTheme.typography.bodySmall, color = Muted
                    )
                }
                errors.forEachIndexed { index, error ->
                    val shape = RoundedCornerShape(11.dp)
                    val highlight = if (index == 0) Modifier.background(Color(0xFFF5C4B6), shape) else Modifier
                    Column(
                        Modifier.fillMaxWidth().then(highlight).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(error.topic.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Ink)
                            Text("${error.count} lần", style = MaterialTheme.typography.labelMedium, color = Ink)
                        }
                        error.examples.forEach { example ->
                            val statuses = relevantResults.asSequence()
                                .filter { it.topic == error.topic && it.sample == example && scope.includes(it.day) }
                                .map { it.observation }.filter { it == Observation.HELP || it == Observation.NO }.distinct().toList()
                            val markers = statuses.ifEmpty {
                                buildList {
                                    if (error.help > 0) add(Observation.HELP)
                                    if (error.no > 0) add(Observation.NO)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                markers.singleOrNull()?.let { ObservationDot(it, it.chartLabel) }
                                Text(example.replace('\u00b7', ','), style = LearnText.copy(fontSize = 18.sp), color = Ink)
                            }
                        }
                        if (index == 0 && onAssign != null) {
                            PrimaryButton("Giao bài luyện phần này") { onAssign(error.topic) }
                        }
                    }
                }
            }
            if (selected != null && onDetail != null) {
                val label = selected.label.replace('\u00b7', ',').substringBefore(',')
                SecondaryButton("Xem chi tiết $label", minHeight = 44.dp) {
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
private fun ProgressScopes(scope: PathSummaryScope, onScope: (PathSummaryScope) -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val options = listOf(
        PathSummaryScope.WEEK to "Tuần này", PathSummaryScope.CHAPTER to "Chặng 1",
        null to "Chặng 2", null to "Chặng 3"
    )
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFCBDFE9), ControlShape)
            .border(1.dp, Color(0xFFA3BFCE), ControlShape).selectableGroup().padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { (value, label) ->
            val selected = value == scope
            val action = if (value != null) Modifier.selectable(selected, role = Role.RadioButton) { onScope(value) }
                else Modifier.clearAndSetSemantics {
                    contentDescription = "$label, đang khoá"
                    disabled()
                }
            Row(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(shape).then(action)
                    .then(if (selected) Modifier.background(Card).border(1.dp, Color(0xFF4A626E), shape) else Modifier)
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    color = if (value == null) Muted else Ink)
                if (value == null) LineIcon(Mark.LOCK, Modifier.size(11.dp), color = Muted)
            }
        }
    }
}
