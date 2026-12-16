package vn.edu.uet.learning.ui

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import retrofit2.HttpException
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.adult.localPathSummary
import vn.edu.uet.learning.ui.path.OpenPathSession
import vn.edu.uet.learning.ui.path.PathContentLoader
import vn.edu.uet.learning.ui.path.PathStore

class LearningViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val gson = Gson()
    private var api: LearningApi? = null
    private var appContext: Context? = null
    private val readingFontChoices = mutableStateMapOf<String, Boolean>()
    private var pathWorker: Job? = null
    private var drawnPathScope: String? = null
    private val pathDownloadAttempt = MutableStateFlow<String?>(null)
    internal var openPathSession by mutableStateOf<OpenPathSession?>(null)
    private val syncSignal = Channel<Unit>(Channel.CONFLATED)
    private var pathServer: String? = null
    internal val readingPathKey: String?
        get() = profile?.id?.let(::profileStorageKey)

    private val readingFontPrefs
        get() = appContext?.getSharedPreferences("reading_font", Context.MODE_PRIVATE)

    internal val openDyslexic: Boolean
        get() {
            val key = readingPathKey ?: return false
            return readingFontChoices[key] ?: readingFontPrefs?.getBoolean(key, false) ?: false
        }

    internal fun setOpenDyslexic(enabled: Boolean) {
        val key = readingPathKey ?: return
        val prefs = readingFontPrefs ?: return
        readingFontChoices[key] = enabled
        prefs.edit().putBoolean(key, enabled).apply()
    }

    internal fun profileStorageKey(profileId: String): String? {
        val server = pathServer ?: return null
        val username = account?.username ?: return null
        return gson.toJson(listOf(server, username, profileId))
    }
    var loggedIn by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var profiles by mutableStateOf<List<LearnerProfile>>(emptyList()); private set
    var lessons by mutableStateOf<List<Lesson>>(emptyList()); private set
    internal var practiceLessons by mutableStateOf<List<Lesson>>(emptyList()); private set
    internal var practiceAuthoring by mutableStateOf<List<Lesson>>(emptyList()); private set
    internal val assignedPracticeLessons get() = practiceLessons.filter { it.status == PracticeStatus.ASSIGNED }
    internal val canResetProgress get() = account?.username?.let { it == profile?.owner } == true
    internal var pathSummaryRevision by mutableIntStateOf(0); private set
    var profile by mutableStateOf<LearnerProfile?>(null); private set
    var progress by mutableStateOf<Progress?>(null); private set
    var lesson by mutableStateOf<Lesson?>(null); private set
    var choices by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var result by mutableStateOf<SubmitResult?>(null); private set
    var paused by mutableStateOf(saved.get<Boolean>("paused") ?: false); private set
    internal var lessonSupport by mutableStateOf(
        saved.get<String>("lessonSupport")?.let { gson.fromJson(it, LessonSupport::class.java) } ?: LessonSupport()
    ); private set
    var mode by mutableStateOf(saved.get<String>("mode") ?: "TEXT"); private set
    var assistance by mutableStateOf(saved.get<String>("assistance") ?: "UNKNOWN"); private set
    internal var textSize by mutableStateOf(TextSize.of(saved.get<String>("textSize"))); private set
    var account by mutableStateOf<Account?>(null); private set
    // Teacher view: classes taught, the open class and a read-only student progress.
    var classes by mutableStateOf<List<ClassSummary>>(emptyList()); private set
    var openedClass by mutableStateOf<ClassSummary?>(null); private set
    var classProfiles by mutableStateOf<List<LearnerProfile>>(emptyList()); private set
    var classOverview by mutableStateOf<ClassOverview?>(null); private set
    var student by mutableStateOf<LearnerProfile?>(null); private set
    var studentProgress by mutableStateOf<Progress?>(null); private set
    val isTeacher get() = account?.role == "TEACHER"
    // Settings of the selected profile, and the create/edit form (editing == null means a new profile).
    var settings by mutableStateOf<ProfileSettings?>(null); private set
    var editorOpen by mutableStateOf(false); private set
    var editing by mutableStateOf<LearnerProfile?>(null); private set
    val ttsEnabled get() = settings?.ttsEnabled ?: true
    val reduceMotion get() = settings?.reduceMotion ?: false
    internal val adultUnlockDuration get() = settings?.adultUnlockMinutes?.takeIf { it in listOf(5, 10, 30) } ?: 10
    internal val shortenedPathSession get() = settings?.sessionLength?.let { it == "SHORT" }
    internal val readingVoice get() = settings?.voice
    internal val readingRate get() = when (settings?.readingSpeed) {
        "SLOW" -> .75f
        "FAST" -> 1.25f
        "NORMAL" -> 1f
        else -> null
    }
    // Elapsed realtime ignores wall-clock changes. Reopening after process death requires the gate.
    internal var adultUnlockedUntil by mutableLongStateOf(0L)
        private set
    var archivedProfiles by mutableStateOf<List<LearnerProfile>>(emptyList()); private set
    // SavedStateHandle retains an unchanged request for safe retries across recreation.
    // Credentials are intentionally kept in memory; re-login restores the draft after process death.
    private var pending: SubmitRequest? = saved.get<String>("pending")?.let { gson.fromJson(it, SubmitRequest::class.java) }
    private val hasSavedDraft get() = saved.get<String>("draftLesson") != null
    val locked get() = pending != null || result != null
    val canSubmit get() = !busy && !paused && result == null && lesson != null && choices.size == lesson?.questions?.size

    internal fun attachPathStorage(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        viewModelScope.launch { PathStore.writes.collect { syncSignal.trySend(Unit) } }
    }

    internal fun startPathSync(scope: String) {
        if (scope != readingPathKey || isTeacher) return
        val context = appContext ?: return
        val client = api ?: return
        if (drawnPathScope != scope) pathDownloadAttempt.value = null
        drawnPathScope = scope
        if (pathWorker?.isActive == true) {
            syncSignal.trySend(Unit)
            return
        }
        pathWorker = viewModelScope.launch {
            val pkg = withContext(Dispatchers.IO) { PathContentLoader.load(context) }
            val sync = PathSync(context, client, pkg)
            var downloaded: String? = null
            var lastSelected: String? = null
            while (true) {
                val current = profile?.id
                val scopes = profiles.mapNotNull { learner ->
                    profileStorageKey(learner.id)?.let { learner.id to it }
                }.sortedByDescending { (id, _) -> id == current }
                if (current != lastSelected) {
                    downloaded = null
                    lastSelected = current
                }
                for ((id, storageKey) in scopes) {
                    if (id == current && storageKey != drawnPathScope) continue
                    val resetApplied = withContext(Dispatchers.IO) {
                        optionalRequest { sync.flushReset(id, storageKey) } == true
                    }
                    val resetStillPending = withContext(Dispatchers.IO) {
                        PathStore.readForSync(context, storageKey).second.resetId != null
                    }
                    if (resetStillPending) continue
                    if (resetApplied && readingPathKey == storageKey && api === client) {
                        clearPracticeAfterProgressReset(storageKey)
                        val freshProgress = optionalRequest { client.progress(id) }
                        if (readingPathKey == storageKey && api === client && !isProgressResetPending(storageKey)) {
                            progress = freshProgress
                            pathSummaryRevision++
                        }
                    }
                    val downloadNeeded = id == current && (downloaded != id || pathDownloadAttempt.value != storageKey)
                    if (downloadNeeded && pathDownloadAttempt.value == storageKey) pathDownloadAttempt.value = null
                    val downloadedNow = downloadNeeded && withContext(Dispatchers.IO) {
                        optionalRequest { sync.download(id, storageKey); true } == true
                    }
                    if (downloadNeeded && readingPathKey == storageKey && drawnPathScope == storageKey) {
                        pathDownloadAttempt.value = storageKey
                    }
                    if (downloadedNow) downloaded = id
                    val uploadedNow = withContext(Dispatchers.IO) {
                        val sentState = optionalRequest { sync.uploadState(id, storageKey) } == true
                        val sentResults = optionalRequest { sync.uploadResults(id, storageKey) } == true
                        sentState || sentResults
                    }
                    if ((downloadedNow || uploadedNow) && profile?.id == id) pathSummaryRevision++
                }
                // Retry persisted work even if no local changes arrive after connectivity returns.
                withTimeoutOrNull(15_000L) { syncSignal.receive() }
            }
        }
    }

    internal suspend fun awaitInitialPathDownload(scope: String) {
        if (scope != readingPathKey || api == null || appContext == null || isTeacher) return
        if (pathDownloadAttempt.value == scope) return
        startPathSync(scope)
        withTimeoutOrNull(1_500L) { pathDownloadAttempt.first { it == scope } }
    }

    private fun clearPathSelection() {
        drawnPathScope = null
        pathDownloadAttempt.value = null
        openPathSession = null
        syncSignal.trySend(Unit)
    }

    internal suspend fun loadPathSummary(
        scope: PathSummaryScope,
        onLocal: (PathSummary) -> Unit
    ): PathSummary? {
        val target = if (isTeacher) student else profile
        val client = api
        val context = appContext
        val storageKey = target?.id?.let(::profileStorageKey)
        if (target == null || client == null) return null
        val local = withContext(Dispatchers.IO) {
            if (context == null || storageKey == null) return@withContext null
            val (state, metadata) = PathStore.readForSync(context, storageKey)
            state?.let { localPathSummary(PathContentLoader.load(context), it, scope) to metadata }
        }
        local?.first?.let(onLocal)
        val server = optionalRequest { client.pathSummary(target.id, scope, chapter = 1.takeIf { scope == PathSummaryScope.CHAPTER }) }
        return if (server == null || local?.second?.results.orEmpty().isNotEmpty()) local?.first else server
    }

    private suspend fun <T> optionalRequest(block: suspend () -> T): T? = try {
        block()
    } catch (_: IOException) {
        null
    } catch (_: HttpException) {
        null
    }

    fun login(baseUrl: String, username: String, password: String, onSuccess: () -> Unit = {}) =
        login(baseUrl, username, password, preview = false, onSuccess = onSuccess)

    fun register(
        baseUrl: String, username: String, password: String, displayName: String, role: String,
        onSuccess: () -> Unit = {}
    ) = run {
        val cleanUser = username.trim()
        ApiFactory.createPublic(baseUrl).register(
            RegisterRequest(cleanUser, password, displayName.trim().ifBlank { null }, role)
        )
        authenticate(baseUrl, cleanUser, password, preview = false, onSuccess = onSuccess)
    }

    internal fun tryDemo(baseUrl: String) = login(baseUrl, "parent", "demo12345", preview = true)

    private fun login(
        baseUrl: String, username: String, password: String, preview: Boolean, onSuccess: () -> Unit = {}
    ) = run {
        authenticate(baseUrl, username, password, preview, onSuccess)
    }

    private suspend fun authenticate(
        baseUrl: String, username: String, password: String, preview: Boolean, onSuccess: () -> Unit
    ) {
        val candidate = ApiFactory.create(baseUrl, username, password)
        val me = try {
            candidate.me()
        } catch (error: HttpException) {
            if (preview && error.code() in setOf(401, 403, 404)) {
                this.error = "Máy chủ này chưa có hồ sơ mẫu để xem thử."
                return
            }
            if (error.code() != 401) throw error
            this.error = "Tên đăng nhập hoặc mật khẩu chưa đúng. Kiểm tra lại chữ hoa, chữ thường rồi thử lại."
            return
        }
        val loadedProfiles = candidate.profiles()
        val demoProfile = if (preview) {
            loadedProfiles.firstOrNull { it.simulated && it.id == "practice" }
                ?: loadedProfiles.firstOrNull { it.simulated }
        } else null
        if (preview && (demoProfile == null || me.role != "PARENT")) {
            error = "Máy chủ này chưa có hồ sơ mẫu để xem thử."
            return
        }
        val loadedLessons = candidate.lessons()
        val loadedClasses = if (me.role == "TEACHER") candidate.classes() else emptyList()
        val server = baseUrl.trim().trimEnd('/')
        val restoreKey = gson.toJson(listOf(server, me.username))
        val savedProfile = loadedProfiles.find {
            restoreKey == saved.get<String>("profileAccount") && it.id == saved.get<String>("profileId")
        }
        val restoredProfile = demoProfile ?: savedProfile
        val loadedPractice = restoredProfile?.let { optionalRequest { candidate.practiceLessons(it.id) } }.orEmpty()
        val loadedProgress = restoredProfile?.let { optionalRequest { candidate.progress(it.id) } }
        val loadedSettings = restoredProfile?.let { optionalRequest { candidate.settings(it.id) } }
        if (demoProfile != null && demoProfile.id != savedProfile?.id) {
            clearDraft()
            textSize = TextSize.MEDIUM
            saved["textSize"] = textSize.name
            saved["profileId"] = demoProfile.id
        }
        pathServer = server
        saved["profileAccount"] = restoreKey
        api = candidate; account = me; profiles = loadedProfiles; lessons = loadedLessons; classes = loadedClasses
        profile = restoredProfile
        val resetPending = isProgressResetPending()
        practiceLessons = if (resetPending) emptyList() else loadedPractice
        lesson = (loadedLessons + practiceLessons).find { it.id == saved.get<String>("draftLesson") }
        if (lesson == null && hasSavedDraft) clearDraft()
        // Do not reuse answers or hints when the parent has edited and reassigned the draft.
        if (!locked && saved.get<String>("result") == null && lesson?.aiGenerated == true &&
            lessonSupport.items.any { (id, state) ->
                lesson?.questions?.none { it.id == id && it.version == state.version } == true
            }) {
            clearDraft()
            error = "Bài luyện đã thay đổi. Con mở lại bài mới nhé."
        }
        choices = saved.get<String>("choices")?.let { json ->
            val obj = JSONObject(json)
            obj.keys().asSequence().associateWith { obj.getInt(it) }
        } ?: emptyMap()
        saved.get<String>("result")?.let { result = gson.fromJson(it, SubmitResult::class.java) }
        progress = loadedProgress.takeUnless { resetPending }
        loadedSettings?.let(::applySettings)
        loggedIn = true
        onSuccess()
    }

    fun selectProfile(p: LearnerProfile, onSelected: () -> Unit = {}) = run {
        val client = api ?: return@run
        clearDraft()
        lockAdult()
        if (profile?.id != p.id) clearPathSelection()
        profile = p
        saved["profileId"] = p.id
        progress = null
        settings = null
        textSize = TextSize.MEDIUM
        saved["textSize"] = textSize.name
        practiceLessons = emptyList()
        practiceAuthoring = emptyList()
        onSelected()
        // Progress and settings can refresh independently of the locally saved learning path.
        optionalRequest { client.settings(p.id) }?.let(::applySettings)
        if (!isProgressResetPending()) progress = optionalRequest { client.progress(p.id) }
        readingPathKey?.let { refreshAssignedPractice(it) }
    }

    private var practiceRevision = 0

    private fun isProgressResetPending(scope: String? = readingPathKey): Boolean {
        val context = appContext ?: return false
        return scope != null && PathStore.readForSync(context, scope).second.resetId != null
    }

    internal fun clearPracticeAfterProgressReset(scope: String) {
        if (scope != readingPathKey) return
        practiceRevision++
        practiceLessons = emptyList()
        practiceAuthoring = practiceAuthoring.map {
            it.copy(status = PracticeStatus.DRAFT, assignedAt = null)
        }
        if (lesson?.status != null) clearDraft()
        progress = null
    }

    private fun canAuthorPractice(): Boolean {
        if (!adultUnlocked() || account?.role != "PARENT") {
            error = "Hãy mở lại mục Người lớn để tiếp tục."
            return false
        }
        if (isProgressResetPending()) {
            error = "Đang đồng bộ việc xoá tiến độ. Hãy thử lại sau khi kết nối máy chủ."
            return false
        }
        return true
    }

    internal suspend fun loadPracticeAuthoring() {
        val selected = profile ?: return
        val client = api ?: return
        if (!adultUnlocked() || account?.role != "PARENT" || isProgressResetPending()) return
        val revision = practiceRevision
        val loaded = optionalRequest { client.practiceLessons(selected.id, authoring = true) } ?: return
        if (profile?.id == selected.id && api === client && adultUnlocked() && revision == practiceRevision) {
            practiceAuthoring = loaded
        }
    }

    internal suspend fun refreshAssignedPractice(scope: String): Boolean {
        val profileId = profile?.id ?: return false
        val client = api ?: return false
        if (readingPathKey != scope) return false
        if (isProgressResetPending(scope)) return true
        val revision = practiceRevision
        val loaded = optionalRequest { client.practiceLessons(profileId) } ?: return false
        if (readingPathKey != scope || api !== client) return false
        if (revision == practiceRevision && !isProgressResetPending(scope)) practiceLessons = loaded
        return true
    }

    internal suspend fun loadPracticeHistory(scope: String): List<PracticeHistoryEntry>? {
        val profileId = profile?.id ?: return null
        val client = api ?: return null
        if (readingPathKey != scope || !adultUnlocked() || account?.role != "PARENT") return null

        if (isProgressResetPending(scope)) return emptyList()
        val revision = practiceRevision
        val results = client.progress(profileId).lessons.orEmpty().associateBy { it.lessonId }
        val history = client.practiceLessons(profileId)
        if (readingPathKey != scope || api !== client || !adultUnlocked()) return null
        if (revision != practiceRevision || isProgressResetPending(scope)) return emptyList()
        return history.filter { it.status == PracticeStatus.ASSIGNED || it.status == PracticeStatus.DONE }
            .sortedByDescending { it.assignedAt }
            .map { PracticeHistoryEntry(it, results[it.id]) }
    }

    private fun applyPracticeLesson(item: Lesson, submitted: List<PracticeQuestionInput>? = null) {
        practiceRevision++
        val authoringItem = practiceAuthoring.firstOrNull { it.id == item.id }
        val questions = item.questions.mapIndexed { index, question ->
            val stored = authoringItem?.questions?.firstOrNull { it.id == question.id && it.version == question.version }
            question.copy(correctIndex = question.correctIndex ?: submitted?.getOrNull(index)?.correctIndex ?: stored?.correctIndex)
        }
        practiceAuthoring = listOf(item.copy(questions = questions)) + practiceAuthoring.filterNot { it.id == item.id }
        practiceLessons = practiceLessons.filterNot { it.id == item.id }
        if (item.status != PracticeStatus.DRAFT) {
            practiceLessons = listOf(item.copy(questions = item.questions.map { it.copy(correctIndex = null) })) + practiceLessons
        }
    }

    internal fun createPracticeLesson(
        input: PracticeLessonInput,
        assign: Boolean = false,
        reopenCompleted: Boolean = true,
        onSaved: () -> Unit
    ) = run {
        val selected = profile ?: return@run
        if (!canAuthorPractice()) return@run
        val request = if (assign) input.copy(status = PracticeStatus.ASSIGNED) else input
        val created = api!!.createPracticeLesson(selected.id, request)
        applyPracticeLesson(created, input.questions)
        if (assign && created.status != PracticeStatus.ASSIGNED) {
            if (!reopenCompleted && created.status == PracticeStatus.DONE) return@run
            applyPracticeLesson(api!!.assignPracticeLesson(selected.id, created.id))
        }
        onSaved()
    }

    internal suspend fun loadWeeklyAdvice(scope: String): AiAdvice? {
        val selected = profile ?: return null
        val client = api ?: return null
        if (scope != readingPathKey || !canAuthorPractice()) return null
        val advice = try {
            optionalRequest { client.weeklyAdvice(selected.id) }
        } catch (_: com.google.gson.JsonParseException) {
            null
        }
        return advice?.takeIf {
            scope == readingPathKey && api === client && adultUnlocked() && !isProgressResetPending(scope)
        }
    }

    internal fun generatePracticeDraft(scope: String, input: AiDraftRequest, onSaved: (String) -> Unit) = run {
        val selected = profile ?: return@run
        val client = api ?: return@run
        if (scope != readingPathKey || !canAuthorPractice()) return@run
        val created = client.generatePracticeDraft(selected.id, input)
        if (scope != readingPathKey || api !== client || !adultUnlocked() || isProgressResetPending(scope)) return@run
        if (!created.aiGenerated || created.status != PracticeStatus.DRAFT) {
            error = "Không thể mở nháp. Hãy cập nhật danh sách bài trước khi thử lại."
            return@run
        }
        applyPracticeLesson(created)
        onSaved(created.id)
    }

    internal fun assignPracticeLesson(lessonId: String, onAssigned: () -> Unit) =
        assignWithReview(lessonId, null, onAssigned)

    internal fun assignWithReview(lessonId: String, reviewedVersion: Int?, onAssigned: () -> Unit) = run {
        val selected = profile ?: return@run
        val client = api ?: return@run
        if (!canAuthorPractice()) return@run
        val assigned = client.assignPracticeLesson(selected.id, lessonId, reviewedVersion)
        if (profile?.id != selected.id || api !== client || isProgressResetPending()) return@run
        applyPracticeLesson(assigned)
        if (adultUnlocked()) onAssigned()
    }

    internal fun updatePracticeLesson(lessonId: String, input: PracticeLessonUpdate, onSaved: () -> Unit) = run {
        val selected = profile ?: return@run
        if (!canAuthorPractice()) return@run
        val client = api ?: return@run
        val updated = client.updatePracticeLesson(selected.id, lessonId, input)
        if (profile?.id != selected.id || api !== client || isProgressResetPending()) return@run
        applyPracticeLesson(updated, input.questions)
        if (adultUnlocked()) onSaved()
    }

    fun refresh() = run {
        profile?.let {
            optionalRequest { api!!.settings(it.id) }?.let(::applySettings)
            if (!isProgressResetPending()) {
                progress = api!!.progress(it.id)
                readingPathKey?.let { scope -> refreshAssignedPractice(scope) }
            }
        }
    }
    fun refreshClasses() = run { classes = api!!.classes() }
    fun openClass(c: ClassSummary) = run {
        val loaded = api!!.classProfiles(c.id)
        val overview = try { api!!.classOverview(c.id) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        openedClass = c; classProfiles = loaded; classOverview = overview
    }
    fun closeClass() { if (!busy) { openedClass = null; classProfiles = emptyList(); classOverview = null; error = null } }
    fun openStudent(p: LearnerProfile) = run {
        student = p
        studentProgress = null
        loadStudentData(p)
    }

    private suspend fun loadStudentData(learner: LearnerProfile) {
        val client = api ?: return
        val context = appContext
        val key = profileStorageKey(learner.id)
        studentProgress = optionalRequest { client.progress(learner.id) } ?: studentProgress
        if (context != null && key != null) withContext(Dispatchers.IO) {
            optionalRequest {
                val pkg = PathContentLoader.load(context)
                PathSync(context, client, pkg).download(learner.id, key)
            }
        }
        pathSummaryRevision++
    }
    fun refreshStudent() = run {
        student?.let { loadStudentData(it) }
    }
    fun closeStudent() { if (!busy) { student = null; studentProgress = null; error = null } }
    fun switchProfile() {
        if (busy) return
        clearPathSelection()
        clearDraft(); lockAdult(); saved.remove<String>("profileId"); profile = null; practiceLessons = emptyList(); practiceAuthoring = emptyList(); progress = null; settings = null; error = null
    }
    fun openLesson(item: Lesson) {
        if (busy || profile == null) return
        clearDraft(); lesson = item; saved["draftLesson"] = item.id
    }
    fun choose(question: String, index: Int) {
        if (locked || busy || paused) return
        val current = lesson ?: return
        val item = current.questions.find { it.id == question } ?: return
        if (index !in item.options.indices) return
        if (current.aiGenerated) recordSupport(item, lessonSupport[item].choose(index))
        choices = choices + (question to index); saved["choices"] = gson.toJson(choices)
    }
    fun selectPresentationMode(value: String) { if (!locked) { mode = value; saved["mode"] = value } }
    fun confirmAssistance(value: String) { if (!locked) { assistance = value; saved["assistance"] = value } }
    fun adultUnlocked() = SystemClock.elapsedRealtime() < adultUnlockedUntil
    internal fun unlockAdult(context: Context) {
        attachPathStorage(context)
        adultUnlockedUntil = SystemClock.elapsedRealtime() + adultUnlockDuration * 60_000L
    }
    internal fun lockAdult() { adultUnlockedUntil = 0L }
    fun openNewProfile() { if (!busy) { editing = null; editorOpen = true; error = null } }
    fun openEditProfile() { if (!busy && profile != null && settings != null) { editing = profile; editorOpen = true; error = null } }
    fun closeEditor() { if (!busy) { editorOpen = false; editing = null; error = null } }
    // One form for both: profile fields first, then settings only if they differ from what is stored.
    // onSaved gets the profile id once the server has stored it, for settings kept only on this device.
    fun saveProfile(input: ProfileInput, wanted: SettingsInput, onSaved: (String) -> Unit = {}) = run {
        val target = editing
        val stored = if (target == null) api!!.createProfile(input) else api!!.updateProfile(target.id, input)
        val current = if (target == null) api!!.settings(stored.id) else settings!!
        val finalSettings = saveSettingsWithRetry(stored.id, current, wanted, includeGoal = true)
        profiles = api!!.profiles()
        // The goal can change which lesson is suggested, so reload progress with the new settings.
        if (target != null) { profile = stored; applySettings(finalSettings); progress = api!!.progress(stored.id) }
        onSaved(stored.id)
        editorOpen = false; editing = null
    }
    fun archiveProfile(profileId: String) = run {
        api!!.archiveProfile(profileId)
        profiles = api!!.profiles()
        archivedProfiles = optionalRequest { api!!.archivedProfiles() }.orEmpty()
        if (profile?.id == profileId) {
            clearPathSelection()
            clearDraft(); lockAdult(); saved.remove<String>("profileId"); profile = null; practiceLessons = emptyList(); practiceAuthoring = emptyList(); progress = null; settings = null
        }
        editorOpen = false; editing = null
    }
    fun loadArchivedProfiles() = run {
        val client = api ?: return@run
        if (account?.role != "PARENT") return@run
        archivedProfiles = optionalRequest { client.archivedProfiles() }.orEmpty()
    }
    fun restoreProfile(profileId: String) = run {
        api!!.restoreProfile(profileId)
        profiles = api!!.profiles()
        archivedProfiles = optionalRequest { api!!.archivedProfiles() }.orEmpty()
    }
    fun purgeProfile(profileId: String, onDone: () -> Unit = {}) = run {
        api!!.purgeProfile(profileId)
        archivedProfiles = optionalRequest { api!!.archivedProfiles() }.orEmpty()
        onDone()
    }
    internal fun renameDisplayName(displayName: String, onSuccess: () -> Unit = {}) = run {
        val updated = api!!.renameMe(RenameInput(displayName.trim()))
        account = updated
        onSuccess()
    }
    internal fun resetSettingsToDefaults(onDone: () -> Unit = {}) = run {
        val selected = profile ?: return@run
        val current = settings ?: return@run
        if (!adultUnlocked() || account?.role != "PARENT") {
            error = "Hãy mở lại mục Người lớn để tiếp tục."
            return@run
        }
        val reset = try {
            api!!.resetSettings(selected.id, ResetSettingsInput(current.version))
        } catch (err: HttpException) {
            if (err.code() != 409) throw err
            val latest = api!!.settings(selected.id)
            api!!.resetSettings(selected.id, ResetSettingsInput(latest.version))
        }
        applySettings(reset)
        onDone()
    }
    internal fun changePassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit) = run {
        val client = api ?: return@run
        val server = pathServer ?: return@run
        val user = account?.username ?: return@run
        client.changePassword(PasswordChangeInput(currentPassword, newPassword))
        api = ApiFactory.create(server, user, newPassword)
        onSuccess()
    }
    internal fun saveReadingSettings(input: SettingsInput, onSaved: () -> Unit) = run {
        val selected = profile ?: return@run
        val current = settings ?: return@run
        if (!adultUnlocked() || account?.role != "PARENT") {
            error = "Hãy mở lại mục Người lớn để tiếp tục."
            return@run
        }
        applySettings(saveSettingsWithRetry(selected.id, current, input))
        onSaved()
    }

    private suspend fun saveSettingsWithRetry(
        id: String, original: ProfileSettings, wanted: SettingsInput, includeGoal: Boolean = false
    ): ProfileSettings {
        val client = api ?: return original
        fun patched(current: ProfileSettings) = wanted.copy(
            textSize = if (wanted.textSize != TextSize.of(original).name) wanted.textSize else TextSize.of(current).name,
            largeText = if (wanted.textSize != TextSize.of(original).name) wanted.largeText else current.largeText,
            ttsEnabled = if (wanted.ttsEnabled != original.ttsEnabled) wanted.ttsEnabled else current.ttsEnabled,
            reduceMotion = wanted.reduceMotion?.takeUnless { it == original.reduceMotion },
            goalSkill = if (includeGoal && wanted.goalSkill != original.goalSkill) wanted.goalSkill else current.goalSkill,
            goalLevel = if (includeGoal && wanted.goalLevel != original.goalLevel) wanted.goalLevel else current.goalLevel,
            version = current.version,
            readingSpeed = wanted.readingSpeed?.takeUnless { it == original.readingSpeed },
            voice = wanted.voice?.takeUnless { it == original.voice },
            resetVoice = wanted.resetVoice && original.voice != null,
            sessionLength = wanted.sessionLength?.takeUnless { it == original.sessionLength },
            adultUnlockMinutes = wanted.adultUnlockMinutes?.takeUnless { it == original.adultUnlockMinutes }
        )
        val input = patched(original)
        if (input.textSize == TextSize.of(original).name && input.largeText == original.largeText &&
            input.ttsEnabled == original.ttsEnabled && input.reduceMotion == null &&
            input.goalSkill == original.goalSkill && input.goalLevel == original.goalLevel &&
            input.readingSpeed == null && input.sessionLength == null &&
            input.adultUnlockMinutes == null && input.voice == null && !input.resetVoice
        ) return original
        return try {
            client.saveSettings(id, wanted.copy(goalSkill = input.goalSkill, goalLevel = input.goalLevel, version = original.version))
        } catch (error: HttpException) {
            if (error.code() != 409) throw error
            val current = client.settings(id)
            if (profile?.id == id) applySettings(current)
            client.saveSettings(id, patched(current))
        }
    }
    private fun applySettings(s: ProfileSettings) { settings = s; textSize = TextSize.of(s); saved["textSize"] = textSize.name }
    fun togglePause() { if (!busy) { paused = !paused; saved["paused"] = paused } }
    private fun recordSupport(question: Question, support: QuestionSupport) {
        lessonSupport = lessonSupport.update(question, support)
        saved["lessonSupport"] = gson.toJson(lessonSupport)
    }
    internal fun revealHint(question: Question) {
        if (locked || busy || paused) return
        val current = lesson ?: return
        if (question !in current.questions) return
        recordSupport(question, lessonSupport[question].revealNext(current.approvedHints(question)))
    }
    fun closeLesson() { if (!busy) clearDraft() }
    private fun clearDraft() {
        lesson = null; choices = emptyMap(); result = null; pending = null; paused = false; lessonSupport = LessonSupport(); assistance = "UNKNOWN"; mode = "TEXT"
        listOf("draftLesson", "choices", "result", "pending", "paused", "lessonSupport", "assistance", "mode").forEach { saved.remove<Any>(it) }
    }
    fun submit() = run {
        val current = lesson ?: return@run
        val currentProfile = profile ?: return@run
        val request = pending ?: SubmitRequest(UUID.randomUUID().toString(), current.id, mode, assistance,
            lessonSupport.answers(current, choices)).also {
                pending = it; saved["pending"] = gson.toJson(it)
            }
        val response = api!!.submit(currentProfile.id, request)
        result = response; saved["result"] = gson.toJson(response)
        if (response.saved && current.status == PracticeStatus.ASSIGNED) {
            applyPracticeLesson(current.copy(status = PracticeStatus.DONE))
        }
        // Refresh is separate from the save acknowledgement. A failed refresh cannot unsave a result.
        try { progress = api!!.progress(currentProfile.id) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Bài đã lưu. Chưa tải được tiến độ mới; hãy bấm cập nhật." }
    }
    fun logout() {
        if (busy) return
        pathWorker?.cancel()
        clearPathSelection()
        clearDraft(); lockAdult(); saved.remove<String>("profileId"); saved.remove<String>("profileAccount")
        api = null; loggedIn = false
        profiles = emptyList(); archivedProfiles = emptyList(); lessons = emptyList(); practiceLessons = emptyList(); practiceAuthoring = emptyList(); profile = null; progress = null; error = null
        account = null; classes = emptyList(); openedClass = null; classProfiles = emptyList(); classOverview = null; student = null; studentProgress = null
        pathServer = null; settings = null; editorOpen = false; editing = null
    }
    fun dismissError() { error = null }

    internal fun applyPreviewState(
        loggedIn: Boolean = true,
        account: Account? = null,
        profiles: List<LearnerProfile> = emptyList(),
        profile: LearnerProfile? = null,
        settings: ProfileSettings? = null,
        lesson: Lesson? = null,
        progress: Progress? = null,
        practiceLessons: List<Lesson> = emptyList(),
        practiceAuthoring: List<Lesson> = emptyList(),
        classes: List<ClassSummary> = emptyList(),
        openedClass: ClassSummary? = null,
        classProfiles: List<LearnerProfile> = emptyList(),
        classOverview: ClassOverview? = null,
        student: LearnerProfile? = null,
        studentProgress: Progress? = null,
        editing: LearnerProfile? = null,
        pathServer: String? = "http://preview.local/api/"
    ) {
        this.loggedIn = loggedIn
        this.account = account
        this.profiles = profiles
        this.profile = profile
        this.settings = settings
        this.lesson = lesson
        this.progress = progress
        this.practiceLessons = practiceLessons
        this.practiceAuthoring = practiceAuthoring
        this.classes = classes
        this.openedClass = openedClass
        this.classProfiles = classProfiles
        this.classOverview = classOverview
        this.student = student
        this.studentProgress = studentProgress
        this.editing = editing
        this.pathServer = pathServer
    }
    private fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true; error = null
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = messageOf(e) }
            finally { busy = false }
        }
    }
    private fun messageOf(e: Exception) = when (e) {
        is HttpException -> try {
            JSONObject(e.response()?.errorBody()?.string() ?: "{}").optString("message").ifBlank { "Máy chủ trả lỗi ${e.code()}." }
        } catch (_: Exception) { "Máy chủ trả lỗi ${e.code()}." }
        else -> "Chưa kết nối được máy chủ. Kiểm tra địa chỉ, mạng và thử lại."
    }
}
