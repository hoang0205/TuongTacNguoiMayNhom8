package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlinx.coroutines.CancellationException
import vn.edu.uet.learning.data.LessonResult
import vn.edu.uet.learning.data.PracticeHistoryEntry
import vn.edu.uet.learning.data.PracticeStatus
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.InkCard
import vn.edu.uet.learning.ui.components.SecondaryButton

private val AssignedDate = DateTimeFormatter.ofPattern("d/M/yyyy")
    .withZone(ZoneId.of("Asia/Ho_Chi_Minh"))

@Composable
internal fun PracticeHistoryScreen(
    vm: LearningViewModel,
    scope: String,
    name: String,
    onBack: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    var entries by remember(scope) {
        mutableStateOf<List<PracticeHistoryEntry>?>(
            if (isPreview) listOf(
                PracticeHistoryEntry(PreviewLesson, null),
                PracticeHistoryEntry(PreviewDoneLesson, LessonResult(PreviewDoneLesson.id, 2, 2, 1))
            ) else null
        )
    }
    var loading by remember(scope) { mutableStateOf(!isPreview) }
    var failed by remember(scope) { mutableStateOf(false) }
    var refresh by remember(scope) { mutableIntStateOf(0) }

    LaunchedEffect(vm, scope, refresh, isPreview) {
        if (isPreview) return@LaunchedEffect
        try {
            val updated = vm.loadPracticeHistory(scope)
            if (updated != null) entries = updated
            failed = updated == null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    val history = entries
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        AdultPathBar("Lịch sử bài đã giao", "Về khu vực người lớn", onBack)
        AdultPageBody(Modifier.weight(1f)) {
            Text("Bài luyện của $name", style = MaterialTheme.typography.titleMedium, color = Ink)
            if (failed) {
                AdultPanel(color = Soft, outline = Line) {
                    Text(
                        if (history == null) "Chưa tải được lịch sử. Hãy thử cập nhật."
                        else "Chưa tải được dữ liệu mới. Đang hiển thị lần cập nhật trước.",
                        color = Ink
                    )
                }
            }
            when {
                history == null && loading -> Text("Đang tải lịch sử…", color = Muted)
                history.isNullOrEmpty() && !failed -> InkCard {
                    Text("Chưa có bài luyện được giao cho $name.", color = Muted)
                }
                !history.isNullOrEmpty() -> {
                    val (waiting, done) = history.partition { it.lesson.status == PracticeStatus.ASSIGNED }
                    if (waiting.isNotEmpty()) PracticeHistorySection("Đang chờ làm", waiting)
                    if (done.isNotEmpty()) PracticeHistorySection("Đã hoàn thành", done)
                }
            }
        }
        AdultPageFooter {
            SecondaryButton(if (loading) "Đang cập nhật…" else "Cập nhật", enabled = !loading) {
                loading = true
                failed = false
                refresh++
            }
        }
    }
}

@Composable
private fun PracticeHistorySection(title: String, entries: List<PracticeHistoryEntry>) {
    Text(
        "$title (${entries.size})",
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = Ink
    )
    entries.forEach { (lesson, result) ->
        InkCard {
            Text(lesson.title.replace('\u00b7', ','), style = MaterialTheme.typography.titleMedium, color = Ink)
            val status = when {
                lesson.status == PracticeStatus.DONE -> "Đã hoàn thành"
                result != null -> "Chờ làm lại"
                else -> "Chưa làm"
            }
            val date = lesson.assignedAt?.let {
                try {
                    AssignedDate.format(Instant.parse(it))
                } catch (_: DateTimeParseException) {
                    null
                }
            }
            val detail = if (date != null) "$status · Giao ngày $date" else status
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
            if (result != null) {
                Text(
                    "Lần gần nhất đúng ${result.correct}/${result.total} câu",
                    style = MaterialTheme.typography.titleSmall,
                    color = OrgDark
                )
                Text("${result.attempts} lần nộp", style = MaterialTheme.typography.bodySmall, color = Muted)
            } else if (lesson.status == PracticeStatus.DONE) {
                Text("Chưa có điểm đã lưu", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Preview(showBackground = true, name = "Practice History")
@Composable
private fun PracticeHistoryScreenPreview() {
    PreviewScreen {
        PracticeHistoryScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            name = PreviewLearner.name,
            onBack = {}
        )
    }
}
