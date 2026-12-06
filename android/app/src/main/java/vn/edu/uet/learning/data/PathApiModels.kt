package vn.edu.uet.learning.data

data class PathStateSnapshot(val stateJson: String, val contentVersion: String, val updatedAt: String, val version: Int)
data class PathStateInput(val stateJson: String, val contentVersion: String, val version: Int?)
data class PathStateConflict(val current: PathStateSnapshot?)

enum class PathErrorType { TONE, ONSET, RHYME, SENTENCE, STORY }
enum class PathSummaryScope { WEEK, CHAPTER }

data class PathResultInput(
    val clientId: String, val itemId: String, val sessionIndex: Int, val step: String,
    val strand: String, val observation: String, val transfer: Boolean, val day: Long,
    val errorType: PathErrorType?, val example: String?, val fluencyScore: Int,
    val sessionBaseNumber: Int?, val sessionInserted: Boolean?
)
data class PathResultsReceipt(val inserted: Int)

data class PathCounts(val yes: Int, val help: Int, val no: Int)
data class PathSummarySession(
    val index: Int, val label: String, val day: Long, val yes: Int, val help: Int, val no: Int, val current: Boolean
) {
    val counts get() = PathCounts(yes, help, no)
}
data class PathErrorCounts(val help: Int, val no: Int)
data class PathSummaryError(
    val type: PathErrorType, val count: Int, val examples: List<String>, val observations: PathErrorCounts
)
data class PathSummary(
    val scope: PathSummaryScope, val total: PathCounts, val sessions: List<PathSummarySession>,
    val errors: List<PathSummaryError>, val untouchedTypes: List<PathErrorType>
)
