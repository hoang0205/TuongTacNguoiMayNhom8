package vn.edu.uet.learning.ui

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.core.content.edit
import org.json.JSONObject

private const val DEFAULT_MAY_VOICE = "ngoc_linh"

internal val LocalMaySpeech = compositionLocalOf<(String, ((Boolean) -> Unit)?) -> Boolean> { { _, _ -> false } }

internal class MayVoice(context: Context, private val speech: ReadAloud) {
    private val assets = context.assets
    private val prefs = context.getSharedPreferences("may_voice", Context.MODE_PRIVATE)
    private val lines by lazy { readJson("voice/may_lines.json") }
    private val idsByText by lazy { lines.keys().asSequence().associateBy(lines::getString) }
    private val folders by lazy {
        assets.list("voice").orEmpty().filter { it.matches(Regex("[a-z0-9_]+")) }.sorted()
    }
    private val manifests = mutableMapOf<String, JSONObject>()

    fun enabled(profileId: String?) = prefs.getBoolean(profileId ?: "default", true)

    fun setEnabled(profileId: String, value: Boolean) {
        prefs.edit { putBoolean(profileId, value) }
        if (!value) speech.stopMay()
    }

    fun speak(id: String, rate: Float, voice: String?, onPlayback: ((Boolean) -> Unit)? = null): Boolean {
        val text = lines.optString(id)
        return text.isNotBlank() && speech.playClips(listOf(clip(id, text, voice)), rate, voice, lesson = false, onPlayback = onPlayback)
    }

    fun speakText(text: String, rate: Float, voice: String?, onPlayback: ((Boolean) -> Unit)? = null): Boolean {
        if (text.isBlank()) return false
        val id = idsByText[text]
        return if (id != null) speak(id, rate, voice, onPlayback)
        else speech.playClips(listOf(SpeechClip(text)), rate, voice, lesson = false, onPlayback = onPlayback)
    }

    // Narration may alternate a Mây prompt, a lesson recording and a closing encouragement.
    fun narrate(segments: List<String>, rate: Float, voice: String?, mayEnabled: Boolean, lessonEnabled: Boolean): Boolean {
        var includesLesson = false
        val clips = segments.mapNotNull { text ->
            val id = idsByText[text]
            if (id != null) {
                if (mayEnabled) clip(id, text, voice) else null
            } else if (lessonEnabled) {
                includesLesson = true
                speech.lessonClip(text, voice)
            } else null
        }
        return speech.playClips(clips, rate, voice, lesson = includesLesson)
    }

    private fun clip(id: String, text: String, voice: String?): SpeechClip {
        val preferred = listOfNotNull(DEFAULT_MAY_VOICE, voice?.takeIf { it in folders }, RECORDED_VOICE)
        val folder = (preferred + folders).distinct().firstOrNull { slug ->
            manifests.getOrPut(slug) { readJson("voice/$slug/manifest.json") }
                .optJSONObject(id)?.optString("text") == text
        }
        return SpeechClip(text, folder?.let { "voice/$it/$id.ogg" })
    }

    private fun readJson(path: String): JSONObject = runCatching {
        assets.open(path).bufferedReader().use { JSONObject(it.readText()) }
    }.getOrElse { JSONObject() }
}
