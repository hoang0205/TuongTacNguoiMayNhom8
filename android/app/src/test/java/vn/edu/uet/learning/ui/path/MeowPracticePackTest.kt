package vn.edu.uet.learning.ui.path

import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.uet.learning.data.PracticeStatus

class MeowPracticePackTest {
    private val pack by lazy {
        val path = "src/main/assets/${MeowPracticePack.assetPath}"
        val file = listOf(File(path), File("app/$path"), File("android/app/$path"))
            .first { it.isFile }
        file.bufferedReader().use(MeowPracticePack::parse)
    }

    @Test
    fun packagedLessonsMeetPracticeApiLimits() {
        assertEquals(mapOf(1 to 3, 2 to 3), pack.groupingBy { it.difficulty }.eachCount())
        assertEquals(6, pack.map { UUID.fromString(it.practiceLesson.requestId) }.toSet().size)
        for (item in pack) {
            val lesson = item.practiceLesson
            assertEquals(PracticeStatus.DRAFT, lesson.status)
            assertTrue(lesson.title.trim().length in 1..60)
            assertTrue(lesson.passage.trim().length in 1..600)
            assertTrue(lesson.passage.contains("\n\n"))
            assertTrue(lesson.focusTag.orEmpty().trim().length in 1..40)
            assertEquals(3, lesson.questions.size)
            for (question in lesson.questions) {
                assertTrue(question.prompt.trim().length in 1..240)
                assertEquals(3, question.options.size)
                assertTrue(question.options.all { it.trim().length in 1..120 })
                assertEquals(3, question.options.map { it.trim() }.toSet().size)
                assertTrue(question.correctIndex in question.options.indices)
            }
        }
    }

    @Test
    fun bundledRequestsMatchServerIdsAndStaySeparateAcrossProfiles() {
        val item = pack.first()
        assertEquals("Bản đồ hành lang", item.practiceLesson.title)
        assertEquals("practice-1867a259-7df9-3ea8-8c90-12f1e2d6da23", item.lessonId("profile-meow"))
        assertNotEquals(item.lessonId("profile-meow"), item.lessonId("another-profile"))
        assertEquals(6, pack.map { it.lessonId("profile-meow") }.toSet().size)
    }
}
