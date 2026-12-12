package vn.edu.uet.learning.ui.path

import org.junit.Assert.*
import org.junit.Test
import vn.edu.uet.learning.data.PathErrorType
import vn.edu.uet.learning.ui.Observation

class PathSyncTest {
    private fun result(day: Long = 100) =
        ItemResult("an.tone", Strand.M1, Observation.HELP, false, day, sessionIndex = 1, step = SessionStep.FOCUS)

    @Test
    fun mergeUnionsResultsByClientIdAndKeepsFurtherCursor() {
        val shared = result()
        val localOnly = result()
        val remoteOnly = result(101)
        val local = PathState(sessionIndex = 4, step = SessionStep.STORY, stepProgress = 2,
            done = listOf(0, 3), results = listOf(shared, localOnly))
        val remote = PathState(sessionIndex = 3, done = listOf(0, 1, 2), results = listOf(shared, remoteOnly))

        val merged = PathEngine.mergeState(local, remote, preferLocal = false)

        assertEquals(listOf(0, 1, 2, 3), merged.done)
        assertEquals(4, merged.sessionIndex)
        assertEquals(SessionStep.STORY, merged.step)
        assertEquals(2, merged.stepProgress)
        assertEquals(setOf(shared.clientId, localOnly.clientId, remoteOnly.clientId), merged.results.map { it.clientId }.toSet())
        assertEquals(3, merged.results.size)
    }

    @Test
    fun mergeMatchesOriginalAndInsertedSessionsByIdentity() {
        val local = PathState(sessionIndex = 3, done = listOf(0, 2), inserted = listOf(2))
        val remote = PathState(sessionIndex = 4, done = listOf(2, 3), inserted = listOf(4))

        val merged = PathEngine.mergeState(local, remote, preferLocal = true)

        assertEquals(listOf(2, 4), merged.inserted)
        assertEquals(listOf(0, 2, 3, 4), merged.done)
        assertEquals(5, merged.sessionIndex)
    }

    @Test
    fun infersErrorFromExerciseAndKeepsTheAttemptBeforeTheAnswer() {
        assertEquals(PathErrorType.TONE, PathEngine.inferErrorType(Observation.HELP, "THANH"))
        assertEquals(PathErrorType.ONSET, PathEngine.inferErrorType(Observation.NO, "âm đầu"))
        assertEquals(PathErrorType.RHYME, PathEngine.inferErrorType(Observation.NO, "final"))
        assertEquals(PathErrorType.SENTENCE, PathEngine.inferErrorType(Observation.NO, "sentence"))
        assertEquals(PathErrorType.STORY, PathEngine.inferErrorType(Observation.HELP, "story"))
        assertNull(PathEngine.inferErrorType(Observation.YES, "tone"))
        assertNull(PathEngine.inferErrorType(Observation.SKIP, "tone"))
        assertNull(PathEngine.inferErrorType(Observation.NO, "unknown"))

        val tagged = PathEngine.tagResult(result(), "tone", "bán", "bàn")
        assertEquals(PathErrorType.TONE, tagged.errorType)
        assertEquals("bàn → bán", tagged.example)
        assertEquals("bàn → bán", tagged.upload()?.example)
    }

    @Test
    fun oldResultsGetStableDistinctClientIdsAndKeepTheirSession() {
        val raw = """{"results":[
            {"itemId":"an.tone","strand":"M1","observation":"HELP","transfer":false,"day":100,"step":"FOCUS","sessionIndex":1},
            {"itemId":"an.tone","strand":"M1","observation":"HELP","transfer":false,"day":100,"step":"FOCUS","sessionIndex":1}
        ]}"""
        val first = checkNotNull(PathStore.decode(raw)).results
        val second = checkNotNull(PathStore.decode(raw)).results

        assertEquals(first, second)
        assertNotEquals(first[0].clientId, first[1].clientId)
        assertEquals(1, first[0].upload()?.sessionIndex)
        assertFalse(first[0].practiceOnly)
    }

    @Test
    fun keepsPracticeInSessionHistoryWithoutUploadingItAsAnAssessment() {
        val practice = result().copy(observation = Observation.SKIP, practiceOnly = true)
        val raw = com.google.gson.Gson().toJson(PathState(results = listOf(practice)))
        val restored = checkNotNull(PathStore.decode(raw)).results.single()

        assertTrue(restored.practiceOnly)
        assertNull(restored.upload())
        assertEquals(Observation.HELP.name, result().upload()?.observation)
    }
}
