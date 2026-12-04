package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import java.util.UUID
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.data.LessonResult
import vn.edu.uet.learning.data.PracticeLessonUpdate
import vn.edu.uet.learning.data.PracticeLessonInput
import vn.edu.uet.learning.data.PracticeQuestionInput
import vn.edu.uet.learning.data.PracticeStatus
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.adult.PracticeTopic
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun PracticeLessonsScreen(
    lessons: List<Lesson>,
    results: List<LessonResult>,
    onOpen: (Lesson) -> Unit,
    onBack: () -> Unit,
    scope: String
) {
    BackHandler(onBack = onBack)
    val orderedLessons = lessons.sortedWith(
        compareByDescending<Lesson> { it.status == PracticeStatus.ASSIGNED }.thenByDescending { it.assignedAt }
    )
    val resultsByLesson = remember(results) { results.associateBy { it.lessonId } }
    val scroll = rememberScrollState()
    Scaffold(containerColor = Paper, topBar = {
        TopBar(TopBarSpec("Bài luyện thêm", onBack, adult = false)) {}
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).adultScrollFade(scroll).verticalScroll(scroll).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 680.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (orderedLessons.isEmpty()) InfoCard { Text("Con chưa có bài luyện thêm.", color = Muted) }
                orderedLessons.forEach { lesson ->
                    val detail = resultsByLesson[lesson.id]?.let { "Lần gần nhất: ${it.correct}/${it.total} câu đúng" }
                        ?: "Chưa làm"
                    InkCard(onClick = { onOpen(lesson) }) {
                        Text(lesson.title.replace('\u00b7', ','), style = LearnText)
                        Text(lesson.status?.let { "${it.label}, ${detail.replaceFirstChar(Char::lowercaseChar)}" } ?: detail,
                        style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }
    }
}

private fun practicePreferences(context: android.content.Context) =
    context.getSharedPreferences("adult_practice", android.content.Context.MODE_PRIVATE)

@Composable
internal fun AssignPracticeScreen(
    vm: LearningViewModel,
    scope: String,
    topic: PracticeTopic?,
    requireAdult: ((() -> Unit) -> Unit),
    onBack: () -> Unit,
    onCompose: (Lesson?, String?) -> Unit,
    onAssigned: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { practicePreferences(context) }
    val suggestedTopic = topic ?: PracticeTopic.WORD
    val suggestionKey = "$scope/suggestion-v2/${suggestedTopic.name}"
    val suggestionId = rememberSaveable(suggestionKey) {
        prefs.getString(suggestionKey, null) ?: UUID.randomUUID().toString()
    }
    val suggestion = remember(suggestedTopic, suggestionId) {
        suggestedPractice(suggestedTopic, suggestionId).copy(focusTag = suggestedTopic.name)
    }
    LaunchedEffect(vm, scope) { vm.loadPracticeAuthoring() }
    val authored = vm.practiceAuthoring.ifEmpty { vm.practiceLessons }
    var selectedId by rememberSaveable(scope, topic) { mutableStateOf<String?>(null) }
    val existing = authored.firstOrNull { it.id == selectedId }
    val gson = remember { Gson() }
    val draftPrefix = "$scope/draft"
    fun readLocalDrafts(): List<Pair<String, String>> = prefs.all.mapNotNull { (key, raw) ->
        if ((key == draftPrefix || key.startsWith("$draftPrefix/new/")) && raw is String) {
            readPracticeDraft(gson, raw)?.let { key to it.title.ifBlank { "Bài chưa có tên" } }
        } else null
    }.sortedBy { it.second }
    var localDrafts by remember(scope) { mutableStateOf(readLocalDrafts()) }
    DisposableEffect(scope) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == draftPrefix || key?.startsWith("$draftPrefix/new/") == true) localDrafts = readLocalDrafts()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val name = vm.profile?.name ?: "con"
    val close = { if (!vm.busy) onBack() }
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize()) {
        AdultPathBar("Giao bài luyện", "Về khu vực người lớn", close)
        AdultPageBody(Modifier.weight(1f)) {
            MayBubble(
                if (topic == null) "Mây gợi ý cho $name một bài đọc ngắn."
                else "$name còn vướng ở ${topic.label.lowercase()}, Mây gợi ý bài này.",
                spoken = if (topic == null) "Mây gợi ý cho con một bài đọc ngắn."
                else "Mây gợi ý bài này để con luyện thêm."
            )
            ErrorBanner(vm)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PracticeOption(suggestion.title, suggestion.questions.first().options, suggestion.questions.size, existing == null, !vm.busy) {
                    selectedId = null
                }
                authored.forEach { lesson ->
                    val sample = lesson.content.trim().split(Regex("\\s+"), limit = 7).take(6).joinToString(" ")
                    PracticeOption(lesson.title.replace('\u00b7', ','), listOf(sample.replace('\u00b7', ',')), lesson.questions.size, existing?.id == lesson.id, !vm.busy, status = lesson.status) {
                        selectedId = lesson.id
                    }
                }
            }
            if (existing?.status == PracticeStatus.DRAFT && existing.questions.all { it.correctIndex != null }) {
                SecondaryButton("Sửa bản nháp", enabled = !vm.busy) { onCompose(existing, null) }
            }
            if (localDrafts.isNotEmpty()) {
                Text("Nháp trên thiết bị", style = MaterialTheme.typography.titleMedium)
                localDrafts.forEach { (key, title) ->
                    SettingRow(title.replace('\u00b7', ','), enabled = !vm.busy,
                        onClick = { onCompose(null, key) }) { Text("Sửa ›") }
                }
            }
        }
        AdultPageFooter {
            PrimaryButton(if (vm.busy) "Đang giao…" else "Giao cho con", enabled = !vm.busy) {
                requireAdult {
                    if (existing != null) {
                        vm.assignPracticeLesson(existing.id, onAssigned)
                    } else {
                        prefs.edit().putString(suggestionKey, suggestionId).apply()
                        vm.createPracticeLesson(suggestion, assign = true, onSaved = onAssigned)
                    }
                }
            }
            SecondaryButton("Soạn bài mới", enabled = !vm.busy) { onCompose(null, null) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeOption(
    title: String,
    samples: List<String>,
    questions: Int,
    selected: Boolean,
    enabled: Boolean,
    status: PracticeStatus? = null,
    onSelect: () -> Unit
) {
    InkCard(color = if (selected) GrnBg else Card, modifier = Modifier.selectable(
        selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect
    )) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RadioButton(selected, onClick = null, enabled = enabled)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
                Text(status?.let { "$questions câu, ${it.label.lowercase()}" } ?: "$questions câu", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            samples.forEach { sample ->
                Surface(color = Paper, shape = ControlShape) {
                    Text(sample, Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = LearnText.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize))
                }
            }
        }
    }
}

private fun suggestedPractice(topic: PracticeTopic, requestId: String): PracticeLessonInput =
    when (topic) {
        PracticeTopic.TONE -> PracticeLessonInput(requestId, "Luyện dấu thanh", "Lan đặt chiếc bát lên bàn.",
            "Tiếng nào có dấu sắc và xuất hiện trong câu?", listOf("bạt", "bát", "bàn"), 1)
        PracticeTopic.ONSET -> PracticeLessonInput(requestId, "Luyện âm đầu", "Mẹ mua cam cho Lam.",
            "Tiếng nào trong câu bắt đầu bằng âm c?", listOf("cam", "Lam", "mua"), 0)
        PracticeTopic.RHYME -> PracticeLessonInput(requestId, "Luyện vần an", "Lan đi học cùng bạn.",
            "Tên bạn nhỏ trong câu là gì?", listOf("Lam", "Nam", "Lan"), 2)
        PracticeTopic.WORD -> PracticeLessonInput(requestId, "Luyện đọc tiếng", "Nam ôm mèo. Mèo ngủ trong lòng Nam.",
            "Nam làm gì với mèo?", listOf("ôm", "gọi", "tắm"), 0)
        PracticeTopic.SENTENCE -> PracticeLessonInput(requestId, "Luyện đọc câu", "Trời vừa tạnh mưa. Lan mang ô về nhà.",
            "Lan mang gì về nhà?", listOf("cặp", "ô", "mũ"), 1)
        PracticeTopic.VOCABULARY -> PracticeLessonInput(requestId, "Luyện hiểu từ", "Trời tạnh mưa. Lan cất ô vào góc nhà.",
            "Tạnh mưa có nghĩa là gì?", listOf("Mưa nặng hạt.", "Trời bắt đầu mưa.", "Mưa đã ngừng."), 2)
        PracticeTopic.LISTEN -> PracticeLessonInput(requestId, "Luyện nghe hiểu", "Sáng nay trời lạnh. Bà lấy áo ấm cho Nam.",
            "Bà lấy gì cho Nam?", listOf("Áo ấm", "Đôi ủng", "Chiếc ô"), 0)
        PracticeTopic.COMPREHENSION -> PracticeLessonInput(requestId, "Luyện đọc hiểu", "Hôm qua Nam quên tưới cây. Hôm nay đất khô nên Nam xách nước ra vườn.",
            "Vì sao Nam xách nước ra vườn?", listOf("Để rửa tay.", "Để tưới cây.", "Để tắm cho chó."), 1)
    }

private data class DraftQuestion(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String = "",
    val answer: String = "",
    val distractor: String = "",
    val secondDistractor: String = "",
    val answerPosition: Int = 0
) {
    val duplicates: Boolean
        get() {
            val filled = listOf(answer, distractor, secondDistractor).map(String::trim).filter(String::isNotEmpty)
            return filled.size != filled.distinct().size
        }

    fun toInput(): PracticeQuestionInput {
        val options = mutableListOf(distractor.trim())
        if (secondDistractor.isNotBlank()) options.add(secondDistractor.trim())
        val index = answerPosition.coerceIn(0, options.size)
        options.add(index, answer.trim())
        return PracticeQuestionInput(prompt.trim(), options, index)
    }
}

private data class PracticeDraft(
    val requestId: String = UUID.randomUUID().toString(),
    val title: String = "",
    val passage: String = "",
    val questions: List<DraftQuestion> = listOf(DraftQuestion())
)

private fun draftQuestion(prompt: String, options: List<String>, correctIndex: Int): DraftQuestion {
    val index = correctIndex.takeIf { it in options.indices } ?: 0
    val distractors = options.filterIndexed { i, _ -> i != index }
    return DraftQuestion(
        prompt = prompt,
        answer = options.getOrNull(index).orEmpty(),
        distractor = distractors.getOrNull(0).orEmpty(),
        secondDistractor = distractors.getOrNull(1).orEmpty(),
        answerPosition = index
    )
}

private fun readPracticeDraft(gson: Gson, raw: String): PracticeDraft? = runCatching {
    val json = com.google.gson.JsonParser.parseString(raw).asJsonObject
    if (json.has("questions")) gson.fromJson(json, PracticeDraft::class.java)
    else {
        val options = json.getAsJsonArray("options").map { it.asString }
        PracticeDraft(
            json["requestId"].asString, json["title"].asString, json["passage"].asString,
            listOf(draftQuestion(json["question"].asString, options, json["correct"].asInt))
        )
    }
}.getOrNull()

@Composable
internal fun PracticeLessonEditor(
    vm: LearningViewModel,
    lesson: Lesson?,
    localDraftKey: String?,
    requireAdult: ((() -> Unit) -> Unit),
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { practicePreferences(context) }
    val gson = remember { Gson() }
    val scope = vm.readingPathKey ?: return
    val draftKey = rememberSaveable(scope, lesson?.id, localDraftKey) {
        localDraftKey ?: lesson?.let { "$scope/draft/${it.id}" } ?: "$scope/draft/new/${UUID.randomUUID()}"
    }
    var draftJson by rememberSaveable(draftKey) {
        val local = prefs.getString(draftKey, null)?.let { readPracticeDraft(gson, it) }
        val initial = local ?: lesson?.let {
            PracticeDraft(
                title = it.title, passage = it.content, questions = it.questions.map { question ->
                    draftQuestion(question.prompt, question.options, question.correctIndex ?: 0)
                }
            )
        } ?: PracticeDraft()
        mutableStateOf(gson.toJson(initial))
    }
    var savedDraftJson by rememberSaveable(draftKey) { mutableStateOf(draftJson) }
    var confirmDiscard by rememberSaveable(draftKey) { mutableStateOf(false) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val draft = remember(draftJson) { gson.fromJson(draftJson, PracticeDraft::class.java) }
    val savedDraft = remember(savedDraftJson) { gson.fromJson(savedDraftJson, PracticeDraft::class.java) }
    val hasUnsavedChanges = draft.copy(requestId = savedDraft.requestId) != savedDraft
    val canSave = draft.title.isNotBlank() && draft.passage.isNotBlank() &&
        draft.questions.size in 1..3 && draft.questions.all {
            it.prompt.isNotBlank() && it.answer.isNotBlank() && it.distractor.isNotBlank() && !it.duplicates
        }

    fun edit(updated: PracticeDraft) {
        draftJson = gson.toJson(updated.copy(requestId = UUID.randomUUID().toString()))
        vm.dismissError()
    }

    fun save(assign: Boolean) {
        requireAdult {
            // The server accepts complete questions only. Keep the form for offline editing and safe retries.
            prefs.edit().putString(draftKey, draftJson).apply()
            savedDraftJson = draftJson
            if (!canSave) {
                onClose()
            } else {
                val questions = draft.questions.map(DraftQuestion::toInput)
                val title = draft.title.trim()
                val passage = draft.passage.trim()
                val finish = {
                    prefs.edit().remove(draftKey).apply()
                    if (assign) onSaved() else onClose()
                }
                if (lesson == null) {
                    vm.createPracticeLesson(PracticeLessonInput(draft.requestId, title, passage, questions), assign, finish)
                } else {
                    vm.updatePracticeLesson(
                        lesson.id,
                        PracticeLessonUpdate(title, passage, questions, if (assign) PracticeStatus.ASSIGNED else PracticeStatus.DRAFT),
                        finish
                    )
                }
            }
        }
    }

    val close = {
        if (!vm.busy) {
            if (hasUnsavedChanges) confirmDiscard = true else onClose()
        }
    }
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize().imePadding()) {
        AdultPathBar("Soạn bài", "Về giao bài luyện", close)
        AdultPageBody(
            Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), spacing = 8.dp
        ) {
            ErrorBanner(vm)
            Text("1. Tên bài", style = MaterialTheme.typography.titleMedium, color = Ink)
            LessonField("Tên bài", draft.title, 60, !vm.busy) { edit(draft.copy(title = it)) }
            Text("2. Đoạn đọc", style = MaterialTheme.typography.titleMedium, color = Ink)
            LessonField("Đoạn đọc", draft.passage, 600, !vm.busy, minLines = 2) { edit(draft.copy(passage = it)) }
            Text("3. Câu hỏi", style = MaterialTheme.typography.titleMedium, color = Ink)
            draft.questions.forEachIndexed { index, question ->
                key(question.id) {
                    fun update(updated: DraftQuestion) {
                        edit(draft.copy(questions = draft.questions.map { if (it.id == question.id) updated else it }))
                    }
                    InkCard {
                        Text("Câu ${index + 1}", style = MaterialTheme.typography.titleMedium)
                        LessonField("Câu hỏi", question.prompt, 240, !vm.busy, minLines = 2) { update(question.copy(prompt = it)) }
                        LessonField("Đáp án đúng", question.answer, 120, !vm.busy) { update(question.copy(answer = it)) }
                        LessonField("Đáp án nhiễu 1", question.distractor, 120, !vm.busy) { update(question.copy(distractor = it)) }
                        LessonField("Đáp án nhiễu 2 (tuỳ chọn)", question.secondDistractor, 120, !vm.busy) {
                            update(question.copy(secondDistractor = it))
                        }
                        if (question.duplicates) Text("Các đáp án cần khác nhau.", color = Danger)
                        if (draft.questions.size > 1) {
                            SecondaryButton("Bỏ câu hỏi ${index + 1}", enabled = !vm.busy) {
                                edit(draft.copy(questions = draft.questions.filterNot { it.id == question.id }))
                            }
                        }
                    }
                }
            }
            if (draft.questions.size < 3) {
                SecondaryButton("Thêm câu hỏi", enabled = !vm.busy) {
                    edit(draft.copy(questions = draft.questions + DraftQuestion(answerPosition = draft.questions.size)))
                }
            }
            PracticePreview(draft)
        }
        if (!keyboardVisible) {
            AdultPageFooter {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrimaryButton(if (vm.busy) "Đang lưu…" else "Lưu và giao", Modifier.weight(1f),
                        enabled = !vm.busy && canSave) { save(true) }
                    SecondaryButton("Lưu nháp", Modifier.widthIn(min = 104.dp, max = 116.dp),
                        enabled = !vm.busy, minHeight = 44.dp) { save(false) }
                }
            }
        }
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Bỏ bài đang soạn?", color = Ink) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onClose()
                }) { Text("Bỏ bài", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Soạn tiếp") }
            },
            containerColor = Card
        )
    }
}

@Composable
private fun PracticePreview(draft: PracticeDraft) {
    val readingStyle = LearnText.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize,
        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight)
    InfoCard(color = Sky, outline = Line) {
        Text("Con sẽ thấy", style = MaterialTheme.typography.titleSmall, color = Ink)
        if (draft.title.isNotBlank()) Text(draft.title.replace('\u00b7', ','), style = readingStyle, color = Ink)
        if (draft.passage.isBlank()) {
            Text("Ví dụ", style = MaterialTheme.typography.labelMedium, color = Muted)
            Text("Lan mang ô đến trường.", style = readingStyle, color = Muted, fontStyle = FontStyle.Italic)
        } else {
            Text(draft.passage.replace('\u00b7', ','), style = readingStyle, color = Ink)
        }
        draft.questions.filter { it.prompt.isNotBlank() }.forEach { question ->
            Text(question.prompt.replace('\u00b7', ','), style = readingStyle, color = Ink)
            question.toInput().options.filter(String::isNotBlank).forEach {
                Text(it.replace('\u00b7', ','), style = readingStyle, color = Ink)
            }
        }
    }
}

@Composable
private fun LessonField(
    label: String,
    value: String,
    maxLength: Int,
    enabled: Boolean,
    minLines: Int = 1,
    onChange: (String) -> Unit
) {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(focused, keyboardVisible) {
        if (focused && keyboardVisible) {
            withFrameNanos { }
            requester.bringIntoView()
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(maxLength)) },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester)
            .onFocusChanged { focused = it.isFocused },
        label = { Text(label) },
        enabled = enabled,
        singleLine = minLines == 1,
        shape = ControlShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        ),
        minLines = minLines,
        maxLines = minLines + 3
    )
}
