package vn.edu.uet.learning.ui.adult

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.LearningViewModel
import vn.edu.uet.learning.ui.Observation
import vn.edu.uet.learning.ui.path.*

internal enum class PracticeTopic(val label: String) {
    TONE("Dấu thanh"),
    ONSET("Âm đầu"),
    RHYME("Vần"),
    WORD("Đọc tiếng"),
    SENTENCE("Đọc câu"),
    VOCABULARY("Hiểu từ"),
    LISTEN("Nghe hiểu"),
    COMPREHENSION("Đọc hiểu")
}

internal data class AdultResult(
    val observation: Observation,
    val day: Long,
    val step: SessionStep?,
    val title: String,
    val sample: String?,
    val topic: PracticeTopic,
    val practiceOnly: Boolean = false
)

private data class ExerciseInfo(
    val id: String,
    val title: String,
    val sample: String?,
    val topic: PracticeTopic
)

private fun SessionTask.exerciseInfo(): ExerciseInfo? = when (this) {
    is SessionTask.Count -> ExerciseInfo(item.id, "Đếm tiếng", item.sentence, PracticeTopic.SENTENCE)
    is SessionTask.BoxItem -> ExerciseInfo(item.id, "Tách âm, vần và thanh", item.word, PracticeTopic.WORD)
    is SessionTask.ReadCheck -> ExerciseInfo(id, title, text, if (singleWord) PracticeTopic.WORD else PracticeTopic.SENTENCE)
    is SessionTask.ListenPick -> ExerciseInfo(item.id, "Nghe và chọn tiếng", item.options.getOrNull(item.answer),
        when (item.kind.lowercase()) {
            "thanh", "tone" -> PracticeTopic.TONE
            "âm", "âm đầu", "onset" -> PracticeTopic.ONSET
            "vần", "rhyme", "final" -> PracticeTopic.RHYME
            else -> PracticeTopic.WORD
        })
    is SessionTask.ChangeChain -> ExerciseInfo(item.id, "Đổi một phần", item.steps.joinToString(" → "), PracticeTopic.WORD)
    is SessionTask.GridBuild -> ExerciseInfo(item.id, "Ghép tiếng", item.real.firstOrNull(), PracticeTopic.RHYME)
    is SessionTask.FluencyEcho -> ExerciseInfo(
        if (fluencyPass >= 2) "${fluency.id}.fresh" else fluency.id,
        "Đọc theo cụm", if (fluencyPass >= 2) fluency.fresh else fluency.chunks.firstOrNull(), PracticeTopic.SENTENCE
    )
    is SessionTask.KeyWordCards -> ExerciseInfo("${story.id}.kw", "Học từ mới", story.keyWords.firstOrNull()?.word, PracticeTopic.VOCABULARY)
    is SessionTask.PictureMatch -> ExerciseInfo("${story.id}.pic", "Nối từ với tranh", story.pictures.firstOrNull()?.word, PracticeTopic.VOCABULARY)
    is SessionTask.StoryQuestionTask -> ExerciseInfo(question.id, "Trả lời câu hỏi", question.prompt, PracticeTopic.COMPREHENSION)
    else -> null
}

private data class ExercisePlacement(val sessionIndex: Int, val step: SessionStep, val info: ExerciseInfo)

internal fun adultResultsBySession(
    pkg: PathPackage,
    sessions: List<GeneratedSession>,
    results: List<ItemResult>
): Map<Int?, List<AdultResult>> {
    val exercises = sessions.flatMap { session ->
        FocusStrand.entries.flatMap { focus ->
            buildSessionTasks(pkg, PathState(focus = focus, activeReviewIds = emptyList()), session).mapNotNull { task ->
                task.exerciseInfo()?.let { ExercisePlacement(session.index, task.step, it) }
            }
        }.distinct()
    }.groupBy { it.info.id }
    val sessionsByIdentity = sessions.associateBy { it.baseNumber to it.isInserted }
    fun locateResult(result: ItemResult): Int? {
        val baseNumber = result.sessionBaseNumber
        val inserted = result.sessionInserted
        return if (baseNumber != null && inserted != null) sessionsByIdentity[baseNumber to inserted]?.index
            else result.sessionIndex?.let(sessions::getOrNull)?.index
    }

    return results.map { raw ->
        val result = PathEngine.describeResult(pkg, raw)
        val candidates = exercises[result.itemId].orEmpty()
        val sessionIndex = locateResult(result)
            ?: candidates.map { it.sessionIndex }.distinct().singleOrNull()
        val matchingSession = candidates.filter { it.sessionIndex == sessionIndex }
        val step = result.step ?: matchingSession.map { it.step }.distinct().singleOrNull()
        val info = matchingSession.firstOrNull { it.step == step }?.info ?: candidates.firstOrNull()?.info
        val topic = result.errorType?.practiceTopic ?: when (result.strand) {
            Strand.M1 -> info?.topic ?: PracticeTopic.WORD
            Strand.M2 -> PracticeTopic.SENTENCE
            Strand.M3 -> PracticeTopic.VOCABULARY
            Strand.M4 -> PracticeTopic.LISTEN
            Strand.M5 -> PracticeTopic.COMPREHENSION
        }
        sessionIndex to AdultResult(result.observation, result.day, step, info?.title ?: result.strand.title,
            (result.example ?: info?.sample)?.replace('\u00b7', ','), topic, result.practiceOnly)
    }.groupBy({ it.first }, { it.second })
}


internal val PathErrorType.practiceTopic: PracticeTopic
    get() = when (this) {
        PathErrorType.TONE -> PracticeTopic.TONE
        PathErrorType.ONSET -> PracticeTopic.ONSET
        PathErrorType.RHYME -> PracticeTopic.RHYME
        PathErrorType.SENTENCE -> PracticeTopic.SENTENCE
        PathErrorType.STORY -> PracticeTopic.COMPREHENSION
    }

internal fun localPathSummary(pkg: PathPackage, state: PathState, scope: PathSummaryScope): PathSummary {
    val sessions = PathEngine.buildSessions(pkg, state)
    val identities = sessions.associateBy { it.baseNumber to it.isInserted }
    val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toEpochDay()
    val results = state.results.filter { result ->
        result.observation != Observation.SKIP && (scope == PathSummaryScope.CHAPTER || result.day in (today - 6)..today)
    }.sortedBy { it.day }.map { PathEngine.describeResult(pkg, it) }

    fun counts(items: List<ItemResult>) = PathCounts(
        items.count { it.observation == Observation.YES },
        items.count { it.observation == Observation.HELP },
        items.count { it.observation == Observation.NO }
    )

    val bySession = results.groupBy { result ->
        val identity = result.sessionBaseNumber to result.sessionInserted
        identities[identity]?.index ?: result.sessionIndex
    }
    val sessionRows = sessions.mapNotNull { session ->
        val items = bySession[session.index].orEmpty()
        if (items.isEmpty()) return@mapNotNull null
        val total = counts(items)
        PathSummarySession(session.index, session.displayLabel, items.last().day,
            total.yes, total.help, total.no, session.index == state.sessionIndex)
    }
    val errors = results.filter { it.observation != Observation.YES }.groupBy { it.errorType }
    val errorRows = PathErrorType.entries.mapNotNull { type ->
        val items = errors[type].orEmpty()
        if (items.isEmpty()) return@mapNotNull null
        val total = counts(items)
        PathSummaryError(type, items.size, items.mapNotNull { it.example }.distinct().take(3),
            PathErrorCounts(total.help, total.no))
    }.sortedByDescending { it.count }
    return PathSummary(scope, counts(results), sessionRows, errorRows, PathErrorType.entries.filter { it !in errors })
}

@Composable
internal fun rememberAdultResults(
    pkg: PathPackage?, sessions: List<GeneratedSession>, results: List<ItemResult>
): State<Map<Int?, List<AdultResult>>> = produceState(emptyMap(), pkg, sessions, results) {
    value = if (pkg == null || results.isEmpty()) emptyMap() else withContext(Dispatchers.Default) {
        adultResultsBySession(pkg, sessions, results)
    }
}

internal fun PathSummaryScope.includes(day: Long): Boolean {
    if (this == PathSummaryScope.CHAPTER) return true
    val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toEpochDay()
    return day in (today - 6)..today
}

internal data class PathSummaryState(val summary: PathSummary? = null, val loading: Boolean = true)

@Composable
internal fun rememberPathSummary(
    vm: LearningViewModel, scope: PathSummaryScope, localState: PathState? = null
): State<PathSummaryState> {
    val profileId = if (vm.isTeacher) vm.student?.id else vm.profile?.id
    return androidx.compose.runtime.key(vm, profileId, scope) {
        produceState(PathSummaryState(), vm.pathSummaryRevision, localState) {
            value = value.copy(loading = true)
            val result = vm.loadPathSummary(scope) { fallback ->
                if (value.summary == null) value = value.copy(summary = fallback)
            }
            value = PathSummaryState(result ?: value.summary, loading = false)
        }
    }
}
