package vn.edu.uet.learning.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import vn.edu.uet.learning.data.Account
import vn.edu.uet.learning.data.ClassSummary
import vn.edu.uet.learning.data.LearnerProfile
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.data.PracticeStatus
import vn.edu.uet.learning.data.Question
import vn.edu.uet.learning.ui.components.DecorationMotionSetting
import vn.edu.uet.learning.ui.games.PronunciationMode
import vn.edu.uet.learning.ui.games.PronunciationSample
import vn.edu.uet.learning.ui.path.PathContentLoader
import vn.edu.uet.learning.ui.path.PathSnapshot
import vn.edu.uet.learning.ui.path.PathState
import vn.edu.uet.learning.ui.path.SessionStep

@Composable
internal fun PreviewScreen(content: @Composable () -> Unit) {
    LearningTheme {
        DecorationMotionSetting(enabled = false) {
            Surface(Modifier.fillMaxSize(), color = Paper, contentColor = Ink, content = content)
        }
    }
}

internal const val PreviewScope = "preview"
internal val PreviewParentAccount = Account("parent", "PARENT", "Phụ huynh")
internal val PreviewLearner = LearnerProfile(
    id = "preview-learner", name = "An", description = "", simulated = false,
    avatar = "MINT", ageGroup = "6-7", owner = PreviewParentAccount.username
)
internal val PreviewClasses = listOf(ClassSummary(1L, "Lớp 1A", 1L))

internal val PreviewLesson = Lesson(
    id = "preview-reading", title = "An ra vườn", skill = "WORD", skillLabel = "Đọc tiếng",
    level = "1", content = "An ra vườn cùng bà. Hai bà cháu hái cam.",
    questions = listOf(
        Question(
            "where", 1, "An đi đâu?", listOf("Ra vườn", "Đến trường", "Đi chợ"), correctIndex = 0,
            hints = listOf("Đọc câu đầu.", "Tìm từ chỉ nơi chốn.", "An ra vườn cùng bà.")
        ),
        Question(
            "fruit", 1, "Hai bà cháu hái quả gì?", listOf("Ổi", "Cam", "Xoài"), correctIndex = 1,
            hints = listOf("Đọc câu cuối.", "Tìm từ sau tiếng hái.", "Hai bà cháu hái cam.")
        )
    ),
    status = PracticeStatus.ASSIGNED, focusTag = "WORD", assignedAt = "2026-12-15T08:00:00Z"
)
internal val PreviewDoneLesson = PreviewLesson.copy(id = "preview-done", status = PracticeStatus.DONE)
internal val PreviewDraftLesson = PreviewLesson.copy(
    id = "preview-draft", status = PracticeStatus.DRAFT, assignedAt = null, aiGenerated = true
)

internal fun previewLoggedOutViewModel() = LearningViewModel(SavedStateHandle())

internal fun previewParentViewModel(
    selectedProfile: LearnerProfile? = PreviewLearner,
    editing: LearnerProfile? = null,
    lesson: Lesson? = null
) = LearningViewModel(SavedStateHandle()).apply {
    applyPreviewState(
        account = PreviewParentAccount, profiles = listOf(PreviewLearner), profile = selectedProfile,
        editing = editing, lesson = lesson, practiceLessons = listOf(PreviewLesson, PreviewDoneLesson),
        practiceAuthoring = listOf(PreviewDraftLesson)
    )
}

internal fun previewTeacherViewModel(
    openedClass: ClassSummary? = null,
    student: LearnerProfile? = null
) = LearningViewModel(SavedStateHandle()).apply {
    applyPreviewState(
        account = Account("teacher", "TEACHER", "Cô Mai"), classes = PreviewClasses,
        openedClass = openedClass, classProfiles = listOf(PreviewLearner), student = student
    )
}

internal fun previewPathState() = PathState(step = SessionStep.FOCUS)

@Composable
internal fun previewPathSnapshot(): PathSnapshot {
    val context = LocalContext.current
    return remember(context) {
        PathSnapshot(PathContentLoader.load(context), previewPathState(), hasPlacement = true)
    }
}

internal fun previewPronunciationSamples(): List<PronunciationSample> =
    listOf("lá", "lúa", "nón", "nắng", "lửa", "núi", "lớp", "nước", "lưới", "nụ").map { word ->
        PronunciationSample(
            id = "preview-$word", text = word, targetGroup = "L/N", difficulty = 1,
            syllableCount = 1, sampleType = PronunciationMode.WORD.sampleType, labelStatus = "unvalidated"
        )
    }
