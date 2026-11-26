package vn.edu.uet.learning.data

data class Account(val username: String, val role: String, val displayName: String?)
data class RegisterRequest(val username: String, val password: String, val displayName: String?, val role: String)
data class ClassSummary(val id: Long, val name: String, val profileCount: Long)
data class LearnerProfile(val id: String, val name: String, val description: String, val simulated: Boolean,
    val avatar: String?, val ageGroup: String?)
data class ProfileInput(val name: String, val avatar: String?, val ageGroup: String?)
// textSize is SMALL, MEDIUM or LARGE (null from a server without it); largeText mirrors LARGE for older servers and apps.
data class ProfileSettings(val textSize: String?, val largeText: Boolean, val ttsEnabled: Boolean, val reduceMotion: Boolean = false, val goalSkill: String?, val goalLevel: String?, val version: Int)
data class SettingsInput(val textSize: String, val largeText: Boolean, val ttsEnabled: Boolean, val reduceMotion: Boolean, val goalSkill: String?, val goalLevel: String?, val version: Int)
data class Question(val id: String, val version: Int, val prompt: String, val options: List<String>)
data class Lesson(val id: String, val title: String, val skill: String, val skillLabel: String,
    val level: String, val content: String, val questions: List<Question>, val source: String? = null)
data class Choice(val questionId: String, val version: Int, val selectedIndex: Int)
data class SubmitRequest(val requestId: String, val lessonId: String, val mode: String,
    val assistance: String, val answers: List<Choice>)
data class Feedback(val questionId: String, val correct: Boolean, val correctIndex: Int, val explanation: String)
data class SubmitResult(val submissionId: Long, val requestId: String, val correct: Int,
    val total: Int, val saved: Boolean, val feedback: List<Feedback>)
data class Metric(val skill: String, val skillLabel: String, val level: String, val mode: String,
    val validAnswers: Int, val correctAnswers: Int, val accuracy: Double)
data class Recommendation(val type: String, val lessonId: String, val title: String,
    val childMessage: String, val reason: String, val needsAdultConfirmation: Boolean)
data class Progress(val completedActivities: Long, val allAnswers: Int, val assistedAnswers: Int,
    val unknownAssistanceAnswers: Int, val metrics: List<Metric>, val recommendation: Recommendation,
    val lessons: List<LessonResult>? = null, val recentSubmissions: List<RecentSubmission>? = null)
data class LessonResult(val lessonId: String, val correct: Int, val total: Int, val attempts: Int)
data class RecentSubmission(val submissionId: Long, val lessonId: String, val lessonTitle: String, val skill: String,
    val level: String, val mode: String, val assistance: String, val correct: Int, val total: Int, val createdAt: String)
data class ClassSkillStat(val skill: String, val skillLabel: String, val validAnswers: Int, val correctAnswers: Int, val accuracy: Double)
data class StudentAlert(val profileId: String, val name: String, val reason: String)
data class HardQuestion(val questionId: String, val lessonTitle: String, val prompt: String, val attempts: Int, val wrongCount: Int)
data class ClassOverview(val classId: Long, val className: String, val studentCount: Int, val activeStudents: Int,
    val totalActivities: Long, val skills: List<ClassSkillStat>, val needsSupport: List<StudentAlert>,
    val hardestQuestions: List<HardQuestion>)
