package vn.edu.uet.learning.ui.path

import android.content.Context
import com.google.gson.Gson
import java.util.UUID
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import vn.edu.uet.learning.data.PathErrorType
import vn.edu.uet.learning.data.PathResultInput
import vn.edu.uet.learning.ui.Focus
import vn.edu.uet.learning.ui.Observation
import vn.edu.uet.learning.ui.ReadingPlan

internal enum class Strand(val title: String) {
    M1("Đọc tiếng"),
    M2("Đọc trôi chảy"),
    M3("Hiểu từ mới"),
    M4("Nghe hiểu"),
    M5("Đọc hiểu")
}

internal enum class FocusStrand(val title: String, val reasonDefault: String) {
    M1("Đọc tiếng", "Ghép âm, vần và dấu thanh để đọc tiếng mới."),
    M2("Đọc trôi chảy", "Nghe mẫu, đọc theo từng cụm rồi tự đọc câu mới."),
    M3M4("Học từ và nghe truyện", "Làm quen với từ mới, nghe truyện rồi kể lại cùng người lớn."),
    M5("Đọc hiểu", "Đọc truyện và tìm câu giúp trả lời câu hỏi.")
}

internal enum class StoryMode { LISTEN, READ }

internal enum class SessionStep(val label: String) {
    REVIEW("Ôn"),
    FOCUS("Học"),
    STORY("Đọc"),
    FINISH("Xong")
}

internal data class PathState(
    val focus: FocusStrand = FocusStrand.M1,
    val sessionIndex: Int = 0,
    val step: SessionStep = SessionStep.REVIEW,
    val stepProgress: Int = 0,
    val inserted: List<Int> = emptyList(),
    val done: List<Int> = emptyList(),
    val results: List<ItemResult> = emptyList(),
    val reviewQueue: List<ReviewItem> = emptyList(),
    val strandLevel: Map<Strand, Int> = Strand.entries.associateWith { 1 },
    val shortenSession: Boolean = false,
    val activeReviewIds: List<String>? = null,
    val completionsByDay: Map<Long, Int>? = null,
    val skippedTaskIndices: List<Int> = emptyList()
) {
    val stars: Int
        get() = done.distinct().size * 3
}

internal fun PathState.canSkipSessionTask(index: Int, taskCount: Int): Boolean =
    index in 0 until taskCount &&
        (index < taskCount - 1 || (0 until index).any { it !in skippedTaskIndices })

internal data class ItemResult(
    val itemId: String,
    val strand: Strand,
    val observation: Observation,
    val transfer: Boolean,
    val day: Long,
    val fluencyScore: Int = 0,
    val sessionIndex: Int? = null,
    val step: SessionStep? = null,
    val sessionBaseNumber: Int? = null,
    val sessionInserted: Boolean? = null,
    val clientId: String = UUID.randomUUID().toString(),
    val errorType: PathErrorType? = null,
    val example: String? = null,
    // Practice visits are shown in session details and excluded from assessed results.
    val practiceOnly: Boolean = false
) {
    fun upload(): PathResultInput? {
        val index = sessionIndex ?: return null
        val recordedStep = step ?: return null
        if (practiceOnly || observation == Observation.SKIP || recordedStep == SessionStep.FINISH) return null
        return PathResultInput(clientId, itemId, index, recordedStep.name, strand.name, observation.name,
            transfer, day, errorType, example?.take(160), fluencyScore,
            sessionBaseNumber.takeIf { sessionInserted != null }, sessionInserted.takeIf { sessionBaseNumber != null })
    }
}

internal data class ReviewItem(
    val itemId: String,
    val dueDay: Long,
    val round: Int
)

internal fun focusToStrand(focus: Focus?): FocusStrand = when (focus) {
    Focus.WORD -> FocusStrand.M1
    Focus.FLUENCY -> FocusStrand.M2
    Focus.MEANING -> FocusStrand.M3M4
    null -> FocusStrand.M1
}

internal object PathStore {
    private const val PREF_NAME = "learning_path_state"
    private const val PLACEMENT_PREF_NAME = "learning_reading_path"
    private val gson = Gson()

    fun hasPlacement(context: Context, scope: String): Boolean {
        val prefs = context.getSharedPreferences(PLACEMENT_PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(scope, null) ?: return false
        val plan = runCatching { gson.fromJson(raw, ReadingPlan::class.java) }.getOrNull()
        return plan != null
    }

    fun placementFocus(context: Context, scope: String): FocusStrand? {
        val prefs = context.getSharedPreferences(PLACEMENT_PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(scope, null) ?: return null
        val plan = runCatching { gson.fromJson(raw, ReadingPlan::class.java) }.getOrNull() ?: return null
        return focusToStrand(plan.focus)
    }

    internal data class SavedPath(
        val revision: String? = null,
        val updatedAt: String? = null,
        val serverVersion: Int? = null,
        val dirty: Boolean = false,
        val results: List<PathResultInput> = emptyList(),
        val resetId: String? = null
    ) {
        fun pendingReset(id: String, time: String): SavedPath = copy(
            revision = id,
            updatedAt = time,
            dirty = true,
            results = emptyList(),
            resetId = id
        )

        fun completeReset(id: String): SavedPath =
            if (resetId == id) copy(serverVersion = null, resetId = null) else this
    }

    private val localWrites = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val writes = localWrites.asSharedFlow()
    private val remoteWrites = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val remoteChanges = remoteWrites.asSharedFlow()

    private fun preferences(context: Context) = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private fun metadataKey(scope: String) = "$scope/sync"

    fun decode(raw: String): PathState? = runCatching {
        // Populate Kotlin defaults for fields omitted by older snapshots.
        val json = com.google.gson.JsonParser.parseString(raw).asJsonObject
        val defaults = gson.toJsonTree(PathState()).asJsonObject
        defaults.entrySet().forEach { (key, value) ->
            if (!json.has(key) || json.get(key).isJsonNull) json.add(key, value)
        }
        val occurrences = mutableMapOf<String, Int>()
        json.getAsJsonArray("results").forEach { element ->
            val result = element.asJsonObject
            if (!result.has("clientId") || result.get("clientId").isJsonNull) {
                result.remove("clientId")
                val identity = gson.toJson(result)
                val occurrence = occurrences.getOrDefault(identity, 0)
                occurrences[identity] = occurrence + 1
                val legacyId = UUID.nameUUIDFromBytes("$identity#$occurrence".toByteArray(Charsets.UTF_8))
                result.addProperty("clientId", legacyId.toString())
            }
        }
        val loaded = gson.fromJson(json, PathState::class.java)
        loaded.copy(strandLevel = Strand.entries.associateWith { loaded.strandLevel[it] ?: 1 })
    }.getOrNull()

    fun encode(state: PathState): String = gson.toJson(state)

    fun load(context: Context, scope: String): PathState =
        preferences(context).getString(scope, null)?.let(::decode)
            ?: PathState(focus = placementFocus(context, scope) ?: FocusStrand.M1)

    @Synchronized
    fun readForSync(context: Context, scope: String): Pair<PathState?, SavedPath> {
        val prefs = preferences(context)
        val state = prefs.getString(scope, null)?.let(::decode)
        val metadata = prefs.getString(metadataKey(scope), null)?.let {
            runCatching { gson.fromJson(it, SavedPath::class.java) }.getOrNull()
        } ?: SavedPath(dirty = state != null, results = state?.results.orEmpty().mapNotNull(ItemResult::upload))
        return state to metadata
    }

    @Synchronized
    fun save(
        context: Context,
        scope: String,
        next: PathState,
        from: PathState? = null,
        fromSession: Boolean = false,
        completed: Boolean = false
    ): PathState {
        val (previous, metadata) = readForSync(context, scope)
        val state = if (from != null && previous != null && previous != from) {
            if (fromSession) PathEngine.mergeSessionUpdate(from, next, previous, completed)
            else PathEngine.mergeState(next, previous, preferLocal = true)
        } else next
        if (previous == state) return state
        val previousById = previous?.results.orEmpty().associateBy { it.clientId }
        val fresh = state.results.filter { it.clientId !in previousById }
        val described = if (fresh.isEmpty()) emptyMap() else {
            val pkg = PathContentLoader.load(context)
            fresh.associate { it.clientId to PathEngine.describeResult(pkg, it) }
        }
        val savedState = state.copy(results = state.results.map { result ->
            described[result.clientId] ?: if (result.errorType != null) result else previousById[result.clientId] ?: result
        })
        val uploads = described.values.mapNotNull(ItemResult::upload)
        store(context, scope, savedState, metadata.copy(
            revision = UUID.randomUUID().toString(),
            updatedAt = java.time.Instant.now().toString(),
            dirty = true,
            results = (metadata.results + uploads).distinctBy { it.clientId }
        ))
        localWrites.tryEmit(Unit)
        return savedState
    }

    @Synchronized
    fun applySync(
        context: Context, scope: String, expected: SavedPath, state: PathState?, next: SavedPath
    ): Boolean {
        val (previous, current) = readForSync(context, scope)
        if (current != expected) return false
        val changedState = state?.takeUnless { it == previous }
        store(context, scope, changedState, next)
        if (changedState != null) remoteWrites.tryEmit(scope)
        return true
    }

    private fun store(context: Context, scope: String, state: PathState?, metadata: SavedPath) {
        val edit = preferences(context).edit().putString(metadataKey(scope), gson.toJson(metadata))
        if (state != null) edit.putString(scope, encode(state))
        edit.apply()
    }

    @Synchronized
    fun clear(context: Context, scope: String): PathState {
        val initialFocus = placementFocus(context, scope) ?: FocusStrand.M1
        val (previous, metadata) = readForSync(context, scope)
        val fresh = PathState(focus = initialFocus, shortenSession = previous?.shortenSession ?: false)
        val reset = fresh.copy(step = PathEngine.initialStepForSession(fresh))
        val id = UUID.randomUUID().toString()
        store(context, scope, reset, metadata.pendingReset(id, java.time.Instant.now().toString()))
        localWrites.tryEmit(Unit)
        return reset
    }
}
