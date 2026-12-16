package vn.edu.uet.learning.ui.path

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import vn.edu.uet.learning.data.*
import vn.edu.uet.learning.ui.adult.PracticeTopic
import vn.edu.uet.learning.ui.adult.practiceTopic

class AiDraftReviewTest {
    private val question = Question(
        "q1", 2, "Ai tưới cây?", listOf("Nam", "Lan"), 1,
        listOf("Tìm tên bạn.", "Đọc câu đầu.", "Tìm tên trước chữ tưới.")
    )
    private val draft = Lesson(
        "id", "Buổi sáng", "DETAIL", "Tìm thông tin", "BASIC", "Lan tưới cây.",
        listOf(question), status = PracticeStatus.DRAFT, aiGenerated = true
    )

    @Test fun approvalIsBoundToTheCompleteAuthoringVersion() {
        assertEquals(2, draft.reviewVersion())
        assertNull(draft.copy(aiGenerated = false).reviewVersion())
        assertNull(draft.copy(questions = emptyList()).reviewVersion())
        assertNull(draft.copy(questions = listOf(question, question.copy(id = "q2", version = 1))).reviewVersion())
    }

    @Test fun hiddenOrInvalidAnswersAndMissingHintsCannotBeApproved() {
        for (invalid in listOf(
            question.copy(correctIndex = null), question.copy(correctIndex = 2),
            question.copy(hints = null), question.copy(hints = listOf("1", "2", " ")),
            question.copy(hints = listOf("1", "2"))
        )) assertNull(draft.copy(questions = listOf(invalid)).reviewVersion())
    }

    @Test fun oldServerAndChildViewsStayUnreviewable() {
        val gson = Gson()
        val old = gson.toJsonTree(draft).asJsonObject.apply { remove("aiGenerated") }
        assertNull(gson.fromJson(old, Lesson::class.java).reviewVersion())
        assertNull(draft.copy(questions = listOf(question.copy(correctIndex = null)),
            status = PracticeStatus.ASSIGNED).reviewVersion())
    }

    @Test fun recommendationTopicMapsBackToTheSameGenerationTopic() {
        assertEquals(PracticeTopic.COMPREHENSION, PathErrorType.STORY.practiceTopic)
        PathErrorType.entries.forEach { code ->
            assertEquals(code, PathErrorType.entries.single { it.practiceTopic == code.practiceTopic })
        }
    }
}
