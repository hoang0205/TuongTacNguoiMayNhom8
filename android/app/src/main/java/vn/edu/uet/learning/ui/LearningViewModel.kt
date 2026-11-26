package vn.edu.uet.learning.ui

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException
import vn.edu.uet.learning.data.*

private const val ADULT_UNLOCK_MS = 5 * 60 * 1000L

class LearningViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val gson = Gson()
    private var api: LearningApi? = null
    var loggedIn by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var profiles by mutableStateOf<List<LearnerProfile>>(emptyList()); private set
    var lessons by mutableStateOf<List<Lesson>>(emptyList()); private set
    var profile by mutableStateOf<LearnerProfile?>(null); private set
    var progress by mutableStateOf<Progress?>(null); private set
    var lesson by mutableStateOf<Lesson?>(null); private set
    var choices by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var result by mutableStateOf<SubmitResult?>(null); private set
    var paused by mutableStateOf(saved.get<Boolean>("paused") ?: false); private set
    var helped by mutableStateOf(saved.get<Boolean>("helped") ?: false); private set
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
    // Elapsed realtime ignores wall-clock changes; the saved deadline does not outlive a reboot.
    private var adultUnlockedUntil = saved.get<Long>("adultUnlockedUntil") ?: 0L
    // SavedStateHandle retains an unchanged request for safe retries across recreation.
    // Credentials are intentionally kept in memory; re-login restores the draft after process death.
    private var pending: SubmitRequest? = saved.get<String>("pending")?.let { gson.fromJson(it, SubmitRequest::class.java) }
    private val hasSavedDraft get() = saved.get<String>("draftLesson") != null
    val locked get() = pending != null || result != null
    val canSubmit get() = !busy && !paused && result == null && lesson != null && choices.size == lesson?.questions?.size

    fun login(baseUrl: String, username: String, password: String, onSuccess: () -> Unit = {}) = run {
        authenticate(baseUrl, username, password)
        onSuccess()
    }
    fun register(baseUrl: String, username: String, password: String, displayName: String, role: String, onSuccess: () -> Unit = {}) = run {
        ApiFactory.createPublic(baseUrl).register(RegisterRequest(username.trim(), password, displayName.trim().ifBlank { null }, role))
        authenticate(baseUrl, username.trim(), password)
        onSuccess()
    }
    private suspend fun authenticate(baseUrl: String, username: String, password: String) {
        val candidate = ApiFactory.create(baseUrl, username, password)
        val me = candidate.me()
        val loadedProfiles = candidate.profiles()
        val loadedLessons = candidate.lessons()
        val loadedClasses = if (me.role == "TEACHER") candidate.classes() else emptyList()
        api = candidate; account = me; profiles = loadedProfiles; lessons = loadedLessons; classes = loadedClasses; loggedIn = true
        profile = loadedProfiles.find { it.id == saved.get<String>("profileId") }
        if (profile == null && hasSavedDraft) clearDraft()
        lesson = loadedLessons.find { it.id == saved.get<String>("draftLesson") }
        choices = saved.get<String>("choices")?.let { json ->
            val obj = JSONObject(json)
            obj.keys().asSequence().associateWith { obj.getInt(it) }
        } ?: emptyMap()
        saved.get<String>("result")?.let { result = gson.fromJson(it, SubmitResult::class.java) }
        profile?.let { progress = candidate.progress(it.id); applySettings(candidate.settings(it.id)) }
    }
    fun selectProfile(p: LearnerProfile) = run {
        val loaded = api!!.progress(p.id)
        val loadedSettings = api!!.settings(p.id)
        clearDraft(); profile = p; saved["profileId"] = p.id; progress = loaded; applySettings(loadedSettings)
    }
    fun refresh() = run { profile?.let { progress = api!!.progress(it.id) } }
    fun refreshClasses() = run { classes = api!!.classes() }
    fun openClass(c: ClassSummary) = run {
        val loaded = api!!.classProfiles(c.id)
        val overview = try { api!!.classOverview(c.id) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        openedClass = c; classProfiles = loaded; classOverview = overview
    }
    fun closeClass() { if (!busy) { openedClass = null; classProfiles = emptyList(); classOverview = null; error = null } }
    fun openStudent(p: LearnerProfile) = run {
        val loaded = api!!.progress(p.id)
        student = p; studentProgress = loaded
    }
    fun refreshStudent() = run { student?.let { studentProgress = api!!.progress(it.id) } }
    fun closeStudent() { if (!busy) { student = null; studentProgress = null; error = null } }
    fun switchProfile() {
        if (busy) return
        clearDraft(); lockAdult(); saved.remove<String>("profileId"); profile = null; progress = null; settings = null; error = null
    }
    fun openLesson(item: Lesson) {
        if (busy || profile == null) return
        clearDraft(); lesson = item; saved["draftLesson"] = item.id
    }
    fun choose(question: String, index: Int) {
        if (locked || busy || paused) return
        choices = choices + (question to index); saved["choices"] = gson.toJson(choices)
    }
    fun selectPresentationMode(value: String) { if (!locked) { mode = value; saved["mode"] = value } }
    fun confirmAssistance(value: String) { if (!locked) { assistance = value; saved["assistance"] = value } }
    fun adultUnlocked() = SystemClock.elapsedRealtime() < adultUnlockedUntil
    fun unlockAdult() { adultUnlockedUntil = SystemClock.elapsedRealtime() + ADULT_UNLOCK_MS; saved["adultUnlockedUntil"] = adultUnlockedUntil }
    private fun lockAdult() { adultUnlockedUntil = 0L; saved.remove<Long>("adultUnlockedUntil") }
    fun openNewProfile() { if (!busy) { editing = null; editorOpen = true; error = null } }
    fun openEditProfile() { if (!busy && profile != null && settings != null) { editing = profile; editorOpen = true; error = null } }
    fun closeEditor() { if (!busy) { editorOpen = false; editing = null; error = null } }
    // One form for both: profile fields first, then settings only if they differ from what is stored.
    // onSaved gets the profile id once the server has stored it, for settings kept only on this device.
    fun saveProfile(input: ProfileInput, wanted: SettingsInput, onSaved: (String) -> Unit = {}) = run {
        val target = editing
        val stored = if (target == null) api!!.createProfile(input) else api!!.updateProfile(target.id, input)
        val current = if (target == null) api!!.settings(stored.id) else settings!!
        val changed = SettingsInput(TextSize.of(current).name, current.largeText, current.ttsEnabled, current.reduceMotion, current.goalSkill, current.goalLevel, current.version) != wanted.copy(version = current.version)
        val finalSettings = if (changed) api!!.saveSettings(stored.id, wanted.copy(version = current.version)) else current
        profiles = api!!.profiles()
        // The goal can change which lesson is suggested, so reload progress with the new settings.
        if (target != null) { profile = stored; applySettings(finalSettings); progress = api!!.progress(stored.id) }
        onSaved(stored.id)
        editorOpen = false; editing = null
    }
    fun archiveProfile(profileId: String) = run {
        api!!.archiveProfile(profileId)
        profiles = api!!.profiles()
        if (profile?.id == profileId) {
            clearDraft(); saved.remove<String>("profileId"); profile = null; progress = null; settings = null
        }
        editorOpen = false; editing = null
    }
    private fun applySettings(s: ProfileSettings) { settings = s; textSize = TextSize.of(s); saved["textSize"] = textSize.name }
    fun togglePause() { if (!busy) { paused = !paused; saved["paused"] = paused } }
    fun help() {
        if (!locked) { helped = true; saved["helped"] = true }
    }
    fun closeLesson() { if (!busy) clearDraft() }
    private fun clearDraft() {
        lesson = null; choices = emptyMap(); result = null; pending = null; paused = false; helped = false; assistance = "UNKNOWN"; mode = "TEXT"
        listOf("draftLesson", "choices", "result", "pending", "paused", "helped", "assistance", "mode").forEach { saved.remove<Any>(it) }
    }
    fun submit() = run {
        val current = lesson ?: return@run
        val currentProfile = profile ?: return@run
        val request = pending ?: SubmitRequest(UUID.randomUUID().toString(), current.id, mode, assistance,
            current.questions.map { Choice(it.id, it.version, choices.getValue(it.id)) }).also {
                pending = it; saved["pending"] = gson.toJson(it)
            }
        val response = api!!.submit(currentProfile.id, request)
        result = response; saved["result"] = gson.toJson(response)
        // Refresh is separate from the save acknowledgement. A failed refresh cannot unsave a result.
        try { progress = api!!.progress(currentProfile.id) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Bài đã lưu. Chưa tải được tiến độ mới; hãy bấm cập nhật." }
    }
    fun logout() {
        if (busy) return
        clearDraft(); lockAdult(); saved.remove<String>("profileId"); api = null; loggedIn = false
        profiles = emptyList(); lessons = emptyList(); profile = null; progress = null; error = null
        account = null; classes = emptyList(); openedClass = null; classProfiles = emptyList(); classOverview = null; student = null; studentProgress = null
        settings = null; editorOpen = false; editing = null
    }
    fun dismissError() { error = null }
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
