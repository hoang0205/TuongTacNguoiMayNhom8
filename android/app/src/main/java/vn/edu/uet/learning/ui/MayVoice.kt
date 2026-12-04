package vn.edu.uet.learning.ui

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.core.content.edit
import org.json.JSONObject

private const val DEFAULT_MAY_VOICE = "ngoc_linh"

internal val LocalMaySpeech = compositionLocalOf<(String, ((Boolean) -> Unit)?) -> Boolean> { { _, _ -> false } }

internal val LocalStopMaySpeech = compositionLocalOf<() -> Unit> { {} }

internal class MayVoice(context: Context, private val speech: ReadAloud) {
    private val assets = context.assets
    private val prefs = context.getSharedPreferences("may_voice", Context.MODE_PRIVATE)
    private val lines by lazy { readJson("voice/may_lines.json") }
    private val idsByText by lazy { lines.keys().asSequence().associateBy(lines::getString) }
    private val manifest by lazy { readJson("voice/$DEFAULT_MAY_VOICE/manifest.json") }

    fun enabled(profileId: String?) = prefs.getBoolean(profileId ?: "default", true)

    fun setEnabled(profileId: String, value: Boolean) {
        prefs.edit { putBoolean(profileId, value) }
        if (!value) speech.stopMay()
    }

    fun speakText(text: String, rate: Float, voice: String?, onPlayback: ((Boolean) -> Unit)? = null): Boolean {
        if (text.isBlank()) return false
        val clip = idsByText[text]?.let { clip(it, text) } ?: SpeechClip(text)
        return speech.playClips(
            listOf(clip), rate, voice, lesson = false, onPlayback = onPlayback,
            interruptLesson = onPlayback != null
        )
    }

    // Narration may alternate a Mây prompt, a lesson recording and a closing encouragement.
    fun narrate(segments: List<String>, rate: Float, voice: String?, mayEnabled: Boolean, lessonEnabled: Boolean): Boolean {
        var includesLesson = false
        val clips = segments.mapNotNull { text ->
            val id = idsByText[text]
            if (id != null) {
                if (mayEnabled) clip(id, text) else null
            } else if (lessonEnabled) {
                includesLesson = true
                speech.lessonClip(text, voice)
            } else null
        }
        return speech.playClips(clips, rate, voice, lesson = includesLesson)
    }

    private fun clip(id: String, text: String): SpeechClip {
        val path = "voice/$DEFAULT_MAY_VOICE/$id.ogg"
            .takeIf { manifest.optJSONObject(id)?.optString("text") == text }
        return SpeechClip(text, path)
    }

    private fun readJson(path: String): JSONObject = runCatching {
        assets.open(path).bufferedReader().use { JSONObject(it.readText()) }
    }.getOrElse { JSONObject() }
}
