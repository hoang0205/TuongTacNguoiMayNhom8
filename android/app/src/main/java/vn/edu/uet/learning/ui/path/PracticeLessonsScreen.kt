package vn.edu.uet.learning.ui.path

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.data.PracticeLessonUpdate
import vn.edu.uet.learning.data.PracticeLessonInput
import vn.edu.uet.learning.data.PracticeQuestionInput
import vn.edu.uet.learning.data.PracticeStatus
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.adult.PracticeTopic
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun PracticeLessonsScreen(
    vm: LearningViewModel,
    scope: String,
    onOpen: (Lesson) -> Unit,
    onBack: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    var refresh by remember(scope) { mutableIntStateOf(0) }
    var loading by remember(scope) { mutableStateOf(!isPreview) }
    var loadFailed by remember(scope) { mutableStateOf(false) }
    LaunchedEffect(vm, scope, refresh, isPreview) {
        if (isPreview) return@LaunchedEffect
        loadFailed = !vm.refreshAssignedPractice(scope)
        loading = false
    }

    BackHandler(onBack = onBack)
    val lessons = vm.assignedPracticeLessons.sortedByDescending { it.assignedAt }
    val scroll = rememberScrollState()
    Scaffold(containerColor = Paper, topBar = {
        TopBar(TopBarSpec("Bài luyện thêm", onBack, adult = false)) {
            IconButton(
                onClick = { loading = true; refresh++ },
                enabled = !loading && !vm.busy,
                modifier = Modifier.semantics { contentDescription = "Cập nhật bài được giao" }
            ) { LineIcon(Mark.REFRESH, color = Ink) }
        }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).adultScrollFade(scroll).verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 680.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (loading) Text("Đang tìm bài được giao…", color = Muted)
                if (loadFailed && !loading) {
                    InfoCard(color = Soft, outline = Line) {
                        Text("Chưa cập nhật được bài. Con có thể bấm nút cập nhật để thử lại.", color = Ink)
                    }
                }
                if (lessons.isEmpty() && !loading && !loadFailed) {
                    InfoCard {
                        Text(
                            if (vm.practiceLessons.any { it.status == PracticeStatus.DONE }) "Con đã làm xong các bài được giao."
                            else "Con chưa có bài luyện được giao.",
                            color = Ink
                        )
                    }
                }
                lessons.forEach { lesson ->
                    InkCard {
                        Text(
                            lesson.title.replace('\u00b7', ','),
                            Modifier.semantics { heading() },
                            style = LearnText.copy(fontSize = vm.textSize.prompt, lineHeight = vm.textSize.promptLine),
                            color = Ink
                        )
                        Text("Đọc đoạn văn · ${lesson.questions.size} câu hỏi", color = Muted)
                        PrimaryButton("Làm bài", Modifier.fillMaxWidth(), enabled = !vm.busy) { onOpen(lesson) }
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
    startWithAi: Boolean,
    onBack: () -> Unit,
    onCompose: (Lesson?, String?) -> Unit,
    onAssigned: () -> Unit
) {
    val profile = vm.profile ?: return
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
    var aiOpen by rememberSaveable(scope, topic) { mutableStateOf(startWithAi) }
    var aiReviewId by rememberSaveable(scope, topic) { mutableStateOf<String?>(null) }
    if (aiOpen) {
        AiPracticeScreen(
            vm, scope, topic, aiReviewId, requireAdult,
            onReview = { aiReviewId = it },
            onEdit = { onCompose(it, null) },
            onAssigned = onAssigned,
            onBack = {
                vm.dismissError()
                aiReviewId = null
                aiOpen = false
            }
        )
        return
    }
    val meowPack by produceState<List<MeowPracticeItem>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            try {
                MeowPracticePack.load(context)
            } catch (_: IOException) {
                emptyList()
            } catch (_: JsonParseException) {
                emptyList()
            }
        }
    }
    val meowById = remember(meowPack, profile.id) {
        meowPack.orEmpty().associateBy { it.lessonId(profile.id) }
    }
    val savedMeowLessons = remember(vm.practiceLessons, vm.practiceAuthoring) {
        (vm.practiceLessons + vm.practiceAuthoring).associateBy { it.id }
    }
    var showMeowPack by rememberSaveable(scope, topic) { mutableStateOf(false) }
    val choosingMeow = topic == null && showMeowPack
    var selectedMeowId by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    val selectedMeow = meowById[selectedMeowId]
    val savedMeow = savedMeowLessons[selectedMeowId]
    val canAssignMeow = selectedMeow != null && (savedMeow == null || savedMeow.status == PracticeStatus.DRAFT)

    var selectedId by rememberSaveable(scope, topic) { mutableStateOf<String?>(null) }
    val existing = authored.firstOrNull { it.id == selectedId && it.id !in meowById }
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
    val name = profile.name
    val close = {
        if (!vm.busy) {
            if (choosingMeow) {
                selectedMeowId = null
                showMeowPack = false
            } else {
                onBack()
            }
        }
    }
    BackHandler(onBack = close)
    val practiceScroll = rememberScrollState()
    val meowScroll = key(choosingMeow) { rememberScrollState() }
    Column(Modifier.fillMaxSize()) {
        AdultPathBar(
            if (choosingMeow) "Bộ Meow 12+" else "Giao bài luyện",
            if (choosingMeow) "Về danh sách bài luyện" else "Về khu vực người lớn",
            close
        )
        AdultPageBody(
            Modifier.weight(1f),
            scrollState = if (choosingMeow) meowScroll else practiceScroll
        ) {
            if (choosingMeow) {
                ErrorBanner(vm)
                MeowPracticeChoices(
                    meowPack == null, meowById, savedMeowLessons, selectedMeowId, !vm.busy
                ) { selectedMeowId = it }
            } else {
                MayBubble(
                    if (topic == null) "Mây gợi ý cho $name một bài đọc ngắn."
                    else "$name còn vướng ở ${topic.label.lowercase()}. Mây gợi ý bài này.",
                    spoken = if (topic == null) "Mây gợi ý cho con một bài đọc ngắn."
                    else "Mây gợi ý bài này để con luyện thêm."
                )
                ErrorBanner(vm)
                SecondaryButton("Soạn bài với Mây AI", enabled = !vm.busy) {
                    requireAdult { vm.dismissError(); aiReviewId = null; aiOpen = true }
                }
                if (topic == null) {
                    AdultFlatButton("Mở bộ Meow 12+", enabled = !vm.busy) { showMeowPack = true }
                }
                Text("Chọn bài", style = MaterialTheme.typography.titleMedium, color = Ink)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PracticeOption("${suggestion.title} (gợi ý)", suggestion.questions.first().options, suggestion.questions.size, existing == null, !vm.busy) {
                        selectedId = null
                    }
                    authored.filterNot { it.id in meowById }.forEach { lesson ->
                        val status = when {
                            lesson.aiGenerated -> "AI, " + lesson.status?.label.orEmpty().lowercase()
                            lesson.status == PracticeStatus.DRAFT -> "nháp"
                            else -> "bài đã soạn"
                        }
                        PracticeOption("${lesson.title.replace('\u00b7', ',')} ($status)", emptyList(), lesson.questions.size,
                            existing?.id == lesson.id, !vm.busy) {
                            selectedId = lesson.id
                        }
                    }
                }
                if (existing?.status == PracticeStatus.DRAFT && !existing.aiGenerated && existing.questions.all { it.correctIndex != null }) {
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
        }
        AdultPageFooter {
            val assignLabel = when {
                vm.busy -> "Đang giao…"
                choosingMeow -> "Giao cho $name"
                existing?.aiGenerated == true -> "Xem và duyệt bài"
                else -> "Giao cho con"
            }
            PrimaryButton(assignLabel, enabled = !vm.busy && (!choosingMeow || canAssignMeow)) {
                requireAdult {
                    if (vm.profile?.id != profile.id || vm.readingPathKey != scope) return@requireAdult
                    when {
                        choosingMeow && canAssignMeow -> {
                            if (savedMeow?.status == PracticeStatus.DRAFT) {
                                vm.assignPracticeLesson(savedMeow.id, onAssigned)
                            } else {
                                vm.createPracticeLesson(
                                    selectedMeow.practiceLesson,
                                    assign = true,
                                    reopenCompleted = false,
                                    onSaved = onAssigned
                                )
                            }
                        }
                        !choosingMeow && existing?.aiGenerated == true -> {
                            vm.dismissError()
                            aiReviewId = existing.id
                            aiOpen = true
                        }
                        !choosingMeow && existing != null -> vm.assignPracticeLesson(existing.id, onAssigned)
                        !choosingMeow -> {
                            prefs.edit().putString(suggestionKey, suggestionId).apply()
                            vm.createPracticeLesson(suggestion, assign = true, onSaved = onAssigned)
                        }
                    }
                }
            }
            if (!choosingMeow) {
                AdultFlatButton("Soạn bài mới", enabled = !vm.busy) { onCompose(null, null) }
            }
        }
    }
}

@Composable
private fun MeowPracticeChoices(
    loading: Boolean,
    items: Map<String, MeowPracticeItem>,
    savedLessons: Map<String, Lesson>,
    selectedId: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    when {
        loading -> Text("Đang tải bài đọc…", color = Muted)
        items.isEmpty() -> Text("Chưa mở được bộ Meow 12+.", color = Muted)
        else -> {
            Text("Chọn một bài để xem đoạn đọc trước khi giao.", color = Muted)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (id, item) ->
                    val input = item.practiceLesson
                    val saved = savedLessons[id]
                    val status = saved?.status
                    val selected = id == selectedId
                    val questionCount = saved?.questions?.size ?: input.questions.size
                    val focus = saved?.focusTag ?: input.focusTag
                    val statusLabel = if (status == null || status == PracticeStatus.DRAFT) "Chưa giao" else status.label
                    val detail = "${item.difficultyLabel} · $questionCount câu · $statusLabel"
                    PracticeOption(
                        title = saved?.title ?: input.title,
                        samples = emptyList(),
                        questions = questionCount,
                        selected = selected,
                        enabled = enabled,
                        detail = detail
                    ) { onSelect(id) }
                    if (selected) {
                        AdultPanel(color = Soft, outline = Line) {
                            Text("Xem trước đoạn đọc", style = MaterialTheme.typography.titleSmall, color = Ink)
                            focus?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = Muted)
                            }
                            Text(
                                saved?.content ?: input.passage,
                                style = LearnText.copy(fontSize = 17.sp, lineHeight = 26.sp),
                                color = Ink
                            )
                        }
                    }
                }
            }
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
    detail: String? = null,
    onSelect: () -> Unit
) {
    val shape = ControlShape
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Card)
            .border(if (selected) 2.dp else 1.dp, if (selected) Ink else Line, shape)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 44.dp).padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(selected, onClick = null, enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = Org))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
            if (samples.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    samples.forEach { sample ->
                        Surface(color = Card, shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Ink)) {
                            Text(sample.replace('\u00b7', ','), Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = LearnText.copy(fontSize = 20.sp), color = Ink)
                        }
                    }
                }
                Text("$questions câu", style = MaterialTheme.typography.bodySmall, color = Muted)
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
    editingDraftId: String?,
    localDraftKey: String?,
    requireAdult: ((() -> Unit) -> Unit),
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { practicePreferences(context) }
    val gson = remember { Gson() }
    val scope = vm.readingPathKey ?: return
    // A restored server draft must not be treated as a manual new lesson while authoring data reloads.
    if (editingDraftId != null && lesson == null) {
        LaunchedEffect(scope, editingDraftId) {
            vm.loadPracticeAuthoring()
            if (vm.practiceAuthoring.none { it.id == editingDraftId }) onClose()
        }
        PathLoading()
        return
    }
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
                    vm.createPracticeLesson(PracticeLessonInput(draft.requestId, title, passage, questions), assign, onSaved = finish)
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
            ComposerStep(1, "Tên bài") {
                LessonField("Tên bài", draft.title, 60, !vm.busy, hint = "Ví dụ: Bé đi chợ") { edit(draft.copy(title = it)) }
            }
            ComposerStep(2, "Đoạn đọc") {
                LessonField("Đoạn đọc", draft.passage, 600, !vm.busy, minLines = 4, hint = "Gõ đoạn văn ngắn 2–4 câu") {
                    edit(draft.copy(passage = it))
                }
            }
            ComposerStep(3, "Câu hỏi") {
                draft.questions.forEachIndexed { index, question ->
                    key(question.id) {
                        fun update(updated: DraftQuestion) {
                            edit(draft.copy(questions = draft.questions.map { if (it.id == question.id) updated else it }))
                        }
                        AdultPanel(outline = Line) {
                            Text("Câu hỏi ${index + 1}", style = MaterialTheme.typography.titleMedium, color = Ink)
                            LessonField("Câu hỏi", question.prompt, 240, !vm.busy, minLines = 2) { update(question.copy(prompt = it)) }
                            LessonField("Đáp án đúng", question.answer, 120, !vm.busy) { update(question.copy(answer = it)) }
                            LessonField("Đáp án nhiễu 1", question.distractor, 120, !vm.busy) { update(question.copy(distractor = it)) }
                            LessonField("Đáp án nhiễu 2 (tuỳ chọn)", question.secondDistractor, 120, !vm.busy) {
                                update(question.copy(secondDistractor = it))
                            }
                            if (question.duplicates) Text("Các đáp án cần khác nhau.", color = Danger)
                            if (draft.questions.size > 1) {
                                AdultFlatButton("Bỏ câu hỏi ${index + 1}", enabled = !vm.busy) {
                                    edit(draft.copy(questions = draft.questions.filterNot { it.id == question.id }))
                                }
                            }
                        }
                    }
                }
                if (draft.questions.size < 3) {
                    AdultFlatButton("Thêm câu hỏi", enabled = !vm.busy) {
                        edit(draft.copy(questions = draft.questions + DraftQuestion(answerPosition = draft.questions.size)))
                    }
                }
            }
            PracticePreview(draft)
        }
        if (!keyboardVisible) {
            AdultPageFooter {
                if (lesson?.aiGenerated == true) {
                    PrimaryButton(if (vm.busy) "Đang lưu…" else "Lưu để xem lại gợi ý", enabled = !vm.busy && canSave) { save(false) }
                } else {
                    PrimaryButton(if (vm.busy) "Đang lưu…" else "Lưu và giao cho con", enabled = !vm.busy && canSave) { save(true) }
                    AdultFlatButton("Lưu nháp", enabled = !vm.busy) { save(false) }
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
private fun ComposerStep(number: Int, title: String, content: @Composable ColumnScope.() -> Unit) {
    AdultPanel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(28.dp).background(Yel, CircleShape).border(1.dp, Ink, CircleShape),
                contentAlignment = Alignment.Center) {
                Text(number.toString(), style = MaterialTheme.typography.labelLarge, color = Ink)
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
        }
        content()
    }
}

@Composable
private fun PracticePreview(draft: PracticeDraft) {
    val readingStyle = LearnText.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize,
        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight)
    AdultPanel(color = Color(0xFFFFF6D6), outline = Line) {
        Text("Con sẽ thấy", style = MaterialTheme.typography.titleSmall, color = Ink)
        if (draft.title.isNotBlank()) Text(draft.title.replace('\u00b7', ','), style = readingStyle, color = Ink)
        if (draft.passage.isBlank()) {
            Text("Đoạn đọc sẽ hiện ở đây.", style = readingStyle, color = Muted)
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
    hint: String? = null,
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
    if (hint == null) Text(label, style = MaterialTheme.typography.labelMedium, color = Ink)
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(maxLength)) },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester)
            .onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        placeholder = { if (hint != null) Text(hint, color = Muted) },
        enabled = enabled,
        singleLine = minLines == 1,
        shape = ControlShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Card,
            unfocusedContainerColor = Card,
            unfocusedBorderColor = Ink,
            focusedBorderColor = Org
        ),
        minLines = minLines,
        maxLines = minLines + 3
    )
}

@Preview(showBackground = true, name = "Practice Lessons")
@Composable
private fun PracticeLessonsScreenPreview() {
    PreviewScreen {
        PracticeLessonsScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            onOpen = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, name = "Assign Practice")
@Composable
private fun AssignPracticeScreenPreview() {
    PreviewScreen {
        AssignPracticeScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            topic = PracticeTopic.WORD,
            requireAdult = { it() },
            startWithAi = false,
            onBack = {},
            onCompose = { _, _ -> },
            onAssigned = {}
        )
    }
}

@Preview(showBackground = true, name = "Practice Lesson Editor")
@Composable
private fun PracticeLessonEditorPreview() {
    PreviewScreen {
        PracticeLessonEditor(
            vm = remember { previewParentViewModel() },
            lesson = PreviewDraftLesson,
            editingDraftId = PreviewDraftLesson.id,
            localDraftKey = null,
            requireAdult = { it() },
            onClose = {},
            onSaved = {}
        )
    }
}
