package vn.edu.uet.learning.data

/** The advice concerns the server's rolling seven days, independently of chapter progress. */
data class AiAdvice(
    val topic: PathErrorType?,
    val focusTag: String?,
    val message: String,
    val reason: String,
    val source: String,
    val yes: Long,
    val help: Long,
    val no: Long,
    val examples: List<String>
)

data class AiDraftRequest(val requestId: String, val topic: PathErrorType, val questionCount: Int)
