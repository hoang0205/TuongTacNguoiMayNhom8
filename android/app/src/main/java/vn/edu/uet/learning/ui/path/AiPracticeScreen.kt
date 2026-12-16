package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.UUID
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.adult.PracticeTopic
import vn.edu.uet.learning.ui.adult.practiceTopic
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun WeeklyAdvicePanel(
    vm: LearningViewModel,
    requireAdult: ((() -> Unit) -> Unit),
    onChoose: (PracticeTopic?) -> Unit
) {
    val scope = vm.readingPathKey ?: return
    var expanded by rememberSaveable(scope) { mutableStateOf(false) }
    var retry by remember(scope) { mutableIntStateOf(0) }
    if (!expanded) {
        SecondaryButton("Mây AI gợi ý gì cho tuần này?", enabled = !vm.busy) {
            requireAdult { expanded = true }
        }
        return
    }
    var loading by remember(scope, retry, vm.pathSummaryRevision) { mutableStateOf(true) }
    var advice by remember(scope, retry, vm.pathSummaryRevision) { mutableStateOf<AiAdvice?>(null) }
    LaunchedEffect(scope, retry, vm.pathSummaryRevision) {
        advice = vm.loadWeeklyAdvice(scope)
        loading = false
    }
    AdultPanel(outline = Line) {
        Text("Gợi ý từ 7 ngày gần nhất", Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium, color = Ink)
        val result = advice
        when {
            loading -> Text("Đang xem dữ liệu đã đồng bộ…", color = Muted)
            result == null -> {
                Text("Chưa lấy được nhận xét. Ba mẹ vẫn có thể xem tiến độ và tự chọn bài.", color = Ink)
                SecondaryButton("Thử lại") { retry++ }
            }
            else -> {
                Text(result.message, color = Ink)
                Text(result.reason, color = Ink, style = MaterialTheme.typography.bodyMedium)
                if (result.examples.isNotEmpty()) {
                    Text("Ví dụ đã ghi nhận: " + result.examples.joinToString(", "), color = Ink)
                }
                Text(result.source, style = MaterialTheme.typography.bodySmall, color = Muted)
                val suggested = result.topic?.practiceTopic
                PrimaryButton(suggested?.let { "Soạn bài luyện ${it.label.lowercase()}" } ?: "Tự chọn nội dung luyện") {
                    requireAdult { if (vm.readingPathKey == scope) onChoose(suggested) }
                }
            }
        }
        TextButton(onClick = { expanded = false }, modifier = Modifier.align(Alignment.End)) { Text("Thu gọn") }
    }
}

// Never approve a partial/non-authoring view, or combine answers and hints from different versions.
internal fun Lesson.reviewVersion(): Int? {
    val version = questions.firstOrNull()?.version ?: return null
    if (!aiGenerated || version < 1 || questions.size !in 1..3) return null
    return version.takeIf {
        questions.all { question ->
            question.version == version && question.correctIndex in question.options.indices &&
                question.hints.orEmpty().let { hints -> hints.size == 3 && hints.none(String::isBlank) }
        }
    }
}

@Composable
internal fun AiPracticeScreen(
    vm: LearningViewModel,
    scope: String,
    initialTopic: PracticeTopic?,
    reviewId: String?,
    requireAdult: ((() -> Unit) -> Unit),
    onReview: (String?) -> Unit,
    onEdit: (Lesson) -> Unit,
    onAssigned: () -> Unit,
    onBack: () -> Unit
) {
    val name = vm.profile?.name ?: return
    val close = { if (!vm.busy) onBack() }
    BackHandler(onBack = close)
    val reviewing = reviewId != null
    val lesson = vm.practiceAuthoring.firstOrNull { it.id == reviewId }
    val version = lesson?.reviewVersion()
    val suggested = PathErrorType.entries.firstOrNull { it.practiceTopic == initialTopic }
    var topic by rememberSaveable(scope, initialTopic) { mutableStateOf(suggested ?: PathErrorType.STORY) }
    var count by rememberSaveable(scope) { mutableIntStateOf(2) }
    var requestId by rememberSaveable(scope, topic, count) { mutableStateOf(UUID.randomUUID().toString()) }
    // SavedState may be restored against a newer lesson. Bind approval to the exact revision.
    val reviewKey = if (version != null) "$scope/$reviewId/$version" else null
    var approvedKey by rememberSaveable(scope, reviewId) { mutableStateOf<String?>(null) }
    val approved = reviewKey != null && approvedKey == reviewKey
    var refresh by remember { mutableIntStateOf(0) }
    if (refresh > 0) LaunchedEffect(refresh) { vm.loadPracticeAuthoring() }
    Column(Modifier.fillMaxSize()) {
        AdultPathBar(if (reviewing) "Duyệt bài cho $name" else "Soạn với Mây AI", "Về danh sách bài", close)
        key(reviewId, version) {
            AdultPageBody(Modifier.weight(1f)) {
                if (!reviewing) {
                    Text("Bài đọc cho $name", style = MaterialTheme.typography.titleLarge, color = Ink)
                    Text("Chọn nội dung để Mây soạn nháp. Con chỉ thấy bài sau khi ba mẹ xem và giao.", color = Muted)
                    AdultPanel(outline = Line) {
                        Text("Nội dung cần luyện", Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium, color = Ink)
                        Column(Modifier.selectableGroup()) {
                            PathErrorType.entries.forEach { option ->
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        .selectable(topic == option, enabled = !vm.busy, role = Role.RadioButton) {
                                            vm.dismissError()
                                            topic = option
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(topic == option, onClick = null, enabled = !vm.busy)
                                    Text(option.practiceTopic.label, color = Ink)
                                }
                            }
                        }
                    }
                    Text("Số câu hỏi", style = MaterialTheme.typography.titleMedium, color = Ink)
                    AdultSegments((1..3).map { it to "$it câu" }, count, enabled = !vm.busy) {
                        vm.dismissError()
                        count = it
                    }
                } else if (lesson == null || version == null) {
                    Text("Chưa tải đủ đáp án và gợi ý cho bản này. Hãy tải lại để kiểm tra trước khi giao.", color = Ink)
                    SecondaryButton("Tải lại bản để duyệt", enabled = !vm.busy) { refresh++ }
                } else {
                    ReviewLessonContent(lesson)
                    if (lesson.status == PracticeStatus.DRAFT) {
                        SecondaryButton("Sửa bản nháp", enabled = !vm.busy) {
                            requireAdult {
                                approvedKey = null
                                if (vm.readingPathKey == scope) onEdit(lesson)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .toggleable(approved, enabled = !vm.busy, role = Role.Checkbox) { approvedKey = if (it) reviewKey else null },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(approved, onCheckedChange = null, enabled = !vm.busy)
                        Text("Tôi đã kiểm tra đoạn đọc, đáp án và từng gợi ý cho con.", color = Ink)
                    }
                }
            }
        }
        AdultPageFooter {
            ErrorBanner(vm)
            if (!reviewing) {
                PrimaryButton(if (vm.busy) "Đang tạo nháp…" else "Tạo bản nháp", enabled = !vm.busy) {
                    requireAdult {
                        vm.generatePracticeDraft(scope, AiDraftRequest(requestId, topic, count)) {
                            requestId = UUID.randomUUID().toString()
                            onReview(it)
                        }
                    }
                }
            } else if (lesson != null && version != null) {
                PrimaryButton(if (vm.busy) "Đang giao…" else "Giao cho $name", enabled = approved && !vm.busy) {
                    requireAdult {
                        if (vm.readingPathKey == scope) vm.assignWithReview(lesson.id, version, onAssigned)
                    }
                }
                if (vm.error != null) SecondaryButton("Cập nhật bản để duyệt") {
                    approvedKey = null
                    vm.dismissError()
                    refresh++
                }
            }
            if (reviewing) AdultFlatButton("Về danh sách bài", enabled = !vm.busy, onClick = close)
        }
    }
}

@Composable
private fun ReviewLessonContent(lesson: Lesson) {
    AdultPanel(outline = Line) {
        Text(lesson.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = Ink)
        Text(lesson.content, color = Ink)
    }
    lesson.questions.forEachIndexed { index, q ->
        AdultPanel(outline = Line) {
            Text("Câu ${index + 1}. ${q.prompt}", Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium, color = Ink)
            q.options.forEachIndexed { option, value ->
                val correct = q.correctIndex == option
                Text("${'A' + option}. $value" + if (correct) " (đáp án đúng)" else "",
                    color = Ink, style = if (correct) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider(color = Line)
            Text("Khi con cần giúp", style = MaterialTheme.typography.titleSmall, color = Ink)
            q.hints.orEmpty().forEachIndexed { level, hint ->
                Text("${level + 1}. $hint", color = Ink, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Preview(showBackground = true, name = "AI Practice Compose")
@Composable
private fun AiPracticeComposePreview() {
    PreviewScreen {
        AiPracticeScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            initialTopic = PracticeTopic.WORD,
            reviewId = null,
            requireAdult = { it() },
            onReview = {},
            onEdit = {},
            onAssigned = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, name = "AI Practice Review")
@Composable
private fun AiPracticeReviewPreview() {
    PreviewScreen {
        AiPracticeScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            initialTopic = null,
            reviewId = PreviewDraftLesson.id,
            requireAdult = { it() },
            onReview = {},
            onEdit = {},
            onAssigned = {},
            onBack = {}
        )
    }
}
