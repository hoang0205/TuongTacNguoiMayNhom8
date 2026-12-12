package vn.edu.uet.learning.ui

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

internal const val ReadingPlanPreferences = "learning_reading_path"

internal fun assessmentToday(): String = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString()

private val AssessmentDateFormat = DateTimeFormatter.ofPattern("d/M/yyyy")

internal fun assessmentDateLabel(assessedOn: String?, prefix: String = "Lần gần nhất "): String {
    if (assessedOn.isNullOrBlank()) return "Chưa rõ ngày"
    return try {
        "$prefix${LocalDate.parse(assessedOn).format(AssessmentDateFormat)}"
    } catch (_: DateTimeParseException) {
        "Chưa rõ ngày"
    }
}

internal enum class Focus(val title: String, val description: String) {
    WORD("Đọc tiếng", "Ghép âm, vần và dấu thanh để đọc tiếng mới."),
    FLUENCY("Đọc trôi chảy", "Nghe mẫu, đọc theo từng cụm rồi tự đọc câu mới."),
    MEANING("Hiểu điều con đọc", "Học từ mới, nghe truyện và tìm câu giúp trả lời câu hỏi.")
}

internal enum class Skill(val title: String) {
    WORD("Đọc tiếng"), FLUENCY("Đọc trôi chảy"), VOCAB("Hiểu từ mới"),
    LISTEN("Nghe hiểu"), READ("Đọc hiểu")
}

internal enum class Observation(val label: String) {
    YES("Tự làm được"), HELP("Cần hỗ trợ"), NO("Chưa làm được"), SKIP("Chưa quan sát")
}

internal data class PathItem(
    val skill: Skill,
    val prompt: String,
    val passage: String? = null,
    val options: List<String>?,
    val answer: Int,
    val picture: String?
) {
    fun listeningSegments(readInstruction: String): List<String> = when (skill) {
        Skill.LISTEN -> listOfNotNull(passage, prompt) + options.orEmpty()
        Skill.VOCAB -> listOf(prompt) + options.orEmpty()
        Skill.READ -> listOf(readInstruction)
        else -> listOf(prompt)
    }
}

internal data class ReadingAssessments(
    val readInstruction: String,
    val placement: List<PathItem>,
    val followUp: List<PathItem>
)

internal data class ReadingPlan(
    val focus: Focus,
    val baseline: List<Observation> = emptyList(),
    val practice: Observation? = null,
    val practiceCount: Int = 0,
    val followUp: List<Observation> = emptyList(),
    val assessedOn: String? = null,
    val baselineOn: String? = null
) {
    fun baselineDate(): String? = baselineOn ?: assessedOn.takeIf { followUp.isEmpty() }
}

internal data class Evidence(val independent: Int, val observed: Int, val assisted: Int) {
    val needsHelp get() = observed == 2 && independent == 0
    val consistent get() = observed == 2 && independent == 2
}

internal fun scoreAssessmentChoice(selected: Int, answer: Int, supported: Boolean): Observation = when {
    selected != answer -> Observation.NO
    supported -> Observation.HELP
    else -> Observation.YES
}

internal fun evidence(results: List<Observation>, skill: Skill): Evidence {
    val observed = results.filterIndexed { index, _ -> index % Skill.entries.size == skill.ordinal }
        .filter { it != Observation.SKIP }
    return Evidence(observed.count { it == Observation.YES }, observed.size, observed.count { it == Observation.HELP })
}

internal fun suggestPath(results: List<Observation>): Pair<Focus?, String> {
    val word = evidence(results, Skill.WORD)
    val fluency = evidence(results, Skill.FLUENCY)
    return when {
        word.needsHelp -> Focus.WORD to "Cả hai mẫu cho thấy con cần thêm hỗ trợ khi tự đọc tiếng."
        !word.consistent -> null to "Cần thêm quan sát đọc tiếng để chọn điểm bắt đầu."
        fluency.needsHelp -> Focus.FLUENCY to "Con tự đọc được hai tiếng, nhưng còn vướng ở cả hai đoạn."
        !fluency.consistent -> null to "Cần thêm quan sát về cách đọc theo cụm."
        listOf(Skill.VOCAB, Skill.LISTEN).any { evidence(results, it).needsHelp } ->
            Focus.MEANING to "Cùng con giải thích nghĩa từ và nối ý trong câu trước khi luyện đọc đoạn."
        evidence(results, Skill.READ).observed == 2 ->
            Focus.MEANING to "Cùng con tìm câu chứa thông tin và thử một đoạn mới vừa sức."
        else -> null to "Cần thêm một đoạn tự đọc để quan sát đọc hiểu."
    }
}
