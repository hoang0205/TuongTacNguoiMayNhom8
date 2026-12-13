package vn.edu.uet.learning.ui.path

import android.content.Context
import com.google.gson.Gson
import java.io.Reader
import java.util.UUID
import vn.edu.uet.learning.data.PracticeLessonInput

internal data class MeowPracticeItem(
    val difficulty: Int,
    val practiceLesson: PracticeLessonInput
) {
    val difficultyLabel get() = if (difficulty == 1) "Làm quen" else "Nâng cao"

    // Matches the practice service's ID for the same profile and request.
    fun lessonId(profileId: String): String {
        val key = "$profileId/${practiceLesson.requestId}"
        return "practice-${UUID.nameUUIDFromBytes(key.toByteArray(Charsets.UTF_8))}"
    }
}

internal object MeowPracticePack {
    const val assetPath = "path/meow-12-plus.json"

    private data class Pack(val lessons: List<MeowPracticeItem>)

    fun load(context: Context): List<MeowPracticeItem> =
        context.assets.open(assetPath).bufferedReader().use(::parse)

    fun parse(reader: Reader): List<MeowPracticeItem> =
        Gson().fromJson(reader, Pack::class.java).lessons
}
