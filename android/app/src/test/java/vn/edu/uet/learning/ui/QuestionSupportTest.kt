package vn.edu.uet.learning.ui

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.uet.learning.data.Choice
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.data.PracticeStatus
import vn.edu.uet.learning.data.Question
import vn.edu.uet.learning.data.SubmitRequest

class QuestionSupportTest {
    private val hints = listOf("Tìm tên bạn.", "Đọc lại câu đầu.", "Tìm xem ai đưa ô.")
    private val one = Question("a", 1, "Ai đưa ô cho Lan?", listOf("Nam", "Mai"), hints = hints)
    private val two = Question("b", 2, "Lan có gì?", listOf("Bút", "Ô"), hints = hints)
    private val lesson = Lesson(
        "practice-1", "Chiếc ô", "DETAIL", "Tìm thông tin", "BASIC", "Mai đưa ô cho Lan.",
        listOf(one, two), status = PracticeStatus.ASSIGNED, aiGenerated = true
    )
    private val gson = Gson()

    @Test fun unassignedOrMalformedContentDoesNotExposeHints() {
        assertEquals(hints, lesson.approvedHints(one))
        assertTrue(lesson.copy(status = PracticeStatus.DRAFT).approvedHints(one).isEmpty())
        assertTrue(lesson.copy(aiGenerated = false).approvedHints(one).isEmpty())
        assertTrue(lesson.approvedHints(one.copy(hints = null)).isEmpty())
        assertTrue(lesson.approvedHints(one.copy(hints = hints.take(2))).isEmpty())
        assertTrue(lesson.approvedHints(one.copy(hints = hints + "Gợi ý thừa")).isEmpty())
        assertTrue(lesson.approvedHints(one.copy(hints = listOf("Một", " ", "Ba"))).isEmpty())
    }

    @Test fun hintsAdvanceOneLevelAtATimeAndStopAtTheLast() {
        var state = QuestionSupport(1)
        assertEquals(0, state.revealNext(emptyList()).hintLevel)
        for (expected in listOf(1, 2, 3, 3)) {
            state = state.revealNext(hints)
            assertEquals(expected, state.hintLevel)
        }
    }

    @Test fun firstSelectionAndHintHistorySurviveRecreationAndEdits() {
        var state = LessonSupport()
        state = state.update(one, state[one].revealNext(hints).choose(0))
        state = gson.fromJson(gson.toJson(state), LessonSupport::class.java)
        state = state.update(two, state[two].choose(1))
        state = state.update(one, state[one].choose(1).revealNext(hints))
        val answers = state.answers(lesson, mapOf("a" to 1, "b" to 1))
        assertEquals(listOf(Choice("a", 1, 1, 2, 0), Choice("b", 2, 1, 0, 1)), answers)
        val request = SubmitRequest("req", lesson.id, "TEXT", "NONE", answers)
        assertEquals(request, gson.fromJson(gson.toJson(request), SubmitRequest::class.java))
    }

    @Test fun newVersionDoesNotReusePriorEvidence() {
        val state = LessonSupport().update(one, QuestionSupport(1, 1, 2))
        assertEquals(QuestionSupport(2), state[one.copy(version = 2)])
        assertEquals(QuestionSupport(2), state[two])
    }

    @Test fun legacyAnswersOmitNewFieldsAndRemainReadable() {
        val answers = LessonSupport().answers(lesson.copy(aiGenerated = false), mapOf("a" to 0, "b" to 1))
        val json = gson.toJson(answers)
        assertFalse(json.contains("firstSelectedIndex"))
        assertFalse(json.contains("hintLevel"))
        assertEquals(answers, gson.fromJson(json, Array<Choice>::class.java).toList())
    }
}
