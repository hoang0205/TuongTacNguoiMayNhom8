package vn.edu.uet.learning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.adult.PathProgressCard
import vn.edu.uet.learning.ui.adult.rememberAdultResults
import vn.edu.uet.learning.ui.adult.rememberPathSummary
import vn.edu.uet.learning.ui.path.PathEngine
import vn.edu.uet.learning.ui.path.rememberPathSnapshot
import vn.edu.uet.learning.ui.components.InfoCard
import vn.edu.uet.learning.ui.components.SecondaryButton
import kotlin.math.roundToInt

@Composable private fun StatCard(value:String,label:String,mark:Mark,color:Color,modifier:Modifier) {
    SoftCard(modifier,color) {
        LineIcon(mark,color=Ink)
        Text(value,style=MaterialTheme.typography.headlineMedium)
        Text(label,style=MaterialTheme.typography.bodySmall,color=Ink)
    }
}

@Composable internal fun TeacherProgressScreen(vm: LearningViewModel) {
    val student = vm.student ?: return
    var scope by rememberSaveable(student.id) { mutableStateOf(PathSummaryScope.WEEK) }
    var selection by rememberSaveable(student.id) { mutableStateOf<Int?>(null) }
    val snapshot = vm.profileStorageKey(student.id)?.let { rememberPathSnapshot(it) }
    val sessions = remember(snapshot) {
        snapshot?.let { PathEngine.buildSessions(it.pkg, it.state) }.orEmpty()
    }
    val results by rememberAdultResults(snapshot?.pkg, sessions, snapshot?.state?.results.orEmpty())
    val report by rememberPathSummary(vm, scope, snapshot?.state)
    PathProgressCard(
        name = student.name,
        report = report,
        scope = scope,
        selectedIndex = selection,
        onScope = { scope = it; selection = null },
        onSelect = { selection = if (selection == it) null else it },
        results = results
    )

    Text("Giáo viên xem tiến độ. Phụ huynh phụ trách làm bài và sửa hồ sơ.",
        style = MaterialTheme.typography.bodySmall, color = Muted)
    val progress = vm.studentProgress ?: return
    var expanded by rememberSaveable(student.id) { mutableStateOf(false) }
    SecondaryButton(if (expanded) "Thu gọn lịch sử bài đọc" else "Xem thêm lịch sử bài đọc") { expanded = !expanded }
    if (!expanded) return
    ReadingCharts(progress)
    RecentReadingReview(progress)
    SoftCard {
        Text("Kết quả theo kỹ năng", style = MaterialTheme.typography.titleLarge)
        Text(
            "Trong 14 ngày, chỉ tính câu trả lời đầu tiên của mỗi phiên bản câu hỏi khi con tự làm. Kết quả được tách theo mức bài và cách đọc.",
            style = MaterialTheme.typography.bodySmall, color = Muted
        )
        if (progress.metrics.isEmpty()) Text("Chưa có câu nào đủ điều kiện.", color = Muted)
        progress.metrics.forEach { metric ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        skillName(metric.skill) ?: metric.skillLabel,
                        Modifier.weight(1f), fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${metric.correctAnswers}/${metric.validAnswers}",
                        color = skillInk(metric.skill), fontWeight = FontWeight.Bold
                    )
                }
                val percent = (metric.accuracy.coerceIn(0.0, 1.0) * 100).roundToInt()
                LinearProgressIndicator(
                    progress = { percent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = skillInk(metric.skill), trackColor = skillColor(metric.skill),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Text(
                    "${levelLabel(metric.level)}, ${if (metric.mode == "AUDIO") "Nghe kèm văn bản" else "Tự đọc văn bản"}, $percent% đúng",
                    style = MaterialTheme.typography.bodySmall, color = Muted
                )
                if (metric.validAnswers < 3) {
                    Text("Cần quan sát thêm nhóm này.", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
    }
    InfoCard(color = Card, outline = Line) {
        Eyebrow("Bài đọc gợi ý")
        Text(progress.recommendation.title.replace('\u00b7', ','), style = MaterialTheme.typography.titleLarge)
        Text(progress.recommendation.reason.replace('\u00b7', ','), color = Ink)
    }
    SoftCard {
        Text("Lịch sử bài đọc", style = MaterialTheme.typography.titleMedium)
        progress.lessons?.let { Text("${it.size} bài khác nhau đã hoàn thành", color = Ink) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("${progress.completedActivities}", "lượt làm bài đã lưu", Mark.BOOK, Lilac, Modifier.weight(1f))
            StatCard("${progress.allAnswers}", "câu trả lời đã ghi nhận", Mark.CHART, Mint, Modifier.weight(1f))
        }
        Text(
            "${progress.assistedAnswers} câu có trợ giúp nội dung\n${progress.unknownAssistanceAnswers} câu chưa rõ mức trợ giúp",
            style = MaterialTheme.typography.bodyMedium, color = Ink
        )
        Text("Lịch sử tính tất cả lượt, kể cả khi làm lại.", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable private fun RecentReadingReview(progress: Progress) {
    val samples = progress.metrics.sumOf { it.validAnswers }
    val (title, detail, color) = when (progress.recommendation.type) {
        "REINFORCE" -> Triple(
            "Nên luyện thêm",
            "Có nhóm kỹ năng cần luyện thêm. Người lớn có thể đọc cùng con và hỏi lại chi tiết trong bài.",
            Peach
        )
        "ADVANCE" -> Triple(
            "Có thể thử bài mở rộng",
            "Một nhóm bài cơ bản có kết quả tốt. Có thể thử bài khó hơn khi con muốn và người lớn đồng ý.",
            Mint
        )
        "PRACTICE" -> Triple(
            "Tiếp tục luyện ở mức hiện tại",
            "Đã có kết quả ban đầu. Hãy tiếp tục quan sát khi con làm thêm bài cùng mức.",
            Lilac
        )
        else -> Triple(
            "Cần thêm dữ liệu",
            when {
                progress.allAnswers == 0 -> "Hãy bắt đầu bằng một bài vừa sức để có kết quả đầu tiên."
                samples == 0 -> "Hãy chọn một bài vừa sức để có thêm kết quả tự làm gần đây."
                else -> "Hãy quan sát thêm để có ít nhất 3 câu tự làm trong cùng nhóm."
            },
            Lilac
        )
    }
    SoftCard(color = color) {
        Eyebrow("Nhận xét bài đọc, 14 ngày")
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(detail, color = Ink)
        Text(
            "$samples câu tự làm đủ điều kiện, ${progress.metrics.size} nhóm kết quả",
            style = MaterialTheme.typography.bodyMedium, color = Muted
        )
        Text(
            "Nhận xét dựa trên bài trong kho và dùng để chọn bài luyện tiếp theo.",
            style = MaterialTheme.typography.bodySmall, color = Muted
        )
    }
}

@Preview(showBackground = true, name = "Teacher Student Progress")
@Composable
private fun TeacherProgressScreenPreview() {
    PreviewScreen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TeacherProgressScreen(
                vm = remember { previewTeacherViewModel(openedClass = PreviewClasses.first(), student = PreviewLearner) }
            )
        }
    }
}
