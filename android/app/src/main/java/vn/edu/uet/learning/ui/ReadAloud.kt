package vn.edu.uet.learning.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.UtteranceProgressListener
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import org.json.JSONArray

internal data class VoiceChoice(val voice: String?, val rate: Float)
internal data class BundledVoice(val id: String, val name: String, val detail: String?)
internal val SPEECH_RATES = listOf(.75f to "Chậm", 1f to "Vừa", 1.25f to "Nhanh")
// Must match SAMPLE in scripts/create_audio.py, which records it for every voice.
internal const val VOICE_SAMPLE = "Chào em! Mình cùng đọc truyện nhé."

// Android's regex engine (ICU) already treats every Unicode space as \s, like Python; it rejects the
// UNICODE_CHARACTER_CLASS flag that desktop Java needs for the same result.
private val WHITESPACE = Regex("\\s+")

// Same as segment_key in scripts/create_audio.py: first 16 hex chars of SHA-1 over the NFC text with runs of
// whitespace collapsed and the ends trimmed.
internal fun segmentKey(text: String): String {
    val normal = Normalizer.normalize(text, Normalizer.Form.NFC).replace(WHITESPACE, " ").trim()
    return MessageDigest.getInstance("SHA-1").digest(normal.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
}

// Reads lesson text aloud with the voices made in advance by scripts/create_audio.py (VieNeu-TTS, in assets/audio).
// A reading is a list of segments (the story, or a question and its options), played one after another. If any
// segment has no file, for example after a lesson was edited, the whole reading uses the phone's Vietnamese voice
// instead, so one reading never switches voice halfway. Voice and speed are kept per profile on this device only.
internal class ReadAloud(context: Context) : TextToSpeech.OnInitListener {
    private val prefs = context.getSharedPreferences("read_aloud", Context.MODE_PRIVATE)
    private val assets = context.assets
    private val vietnamese = Locale.forLanguageTag("vi-VN")
    private val engine = TextToSpeech(context.applicationContext, this)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    val voices: List<BundledVoice> = runCatching {
        val list = JSONArray(assets.open("audio/voices.json").bufferedReader().use { it.readText() })
        List(list.length()) { i -> list.getJSONObject(i).let { BundledVoice(it.getString("id"), it.getString("name"), it.optString("detail").ifBlank { null }) } }
    }.getOrDefault(emptyList())
    private val files = voices.associate { v -> v.id to assets.list("audio/${v.id}").orEmpty().toSet() }
    private var player: MediaPlayer? = null
    private var phoneReady by mutableStateOf(false)
    val ready get() = voices.isNotEmpty() || phoneReady

    val followAvailable get() = phoneReady
    var activeWord by mutableStateOf<Int?>(null)
        private set
    var following by mutableStateOf(false)
        private set
    var followFailed by mutableStateOf(false)
        private set
    private val mainThread = Handler(Looper.getMainLooper())
    private var session = 0L

    // Each printed unit has its own utterance. Timing follows the engine even on voices
    // that do not report character boundaries. Whole-story narration stays continuous.
    fun follow(words: List<String>, start: Int, single: Boolean, rate: Float): Boolean {
        stop()
        if (!phoneReady || start !in words.indices) return false
        val run = session
        val last = if (single) start else words.lastIndex
        engine.setSpeechRate(rate)
        following = true
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            private fun update(id: String?, action: (Int) -> Unit) {
                if (id?.startsWith("$run/") != true) return
                val index = id.substringAfter('/').toIntOrNull() ?: return
                mainThread.post { if (session == run) action(index) }
            }
            override fun onStart(id: String?) = update(id) { activeWord = it }
            override fun onDone(id: String?) = update(id) {
                if (it == last) { activeWord = null; following = false }
            }
            @Deprecated("Android callback")
            override fun onError(id: String?) = update(id) { stop(); followFailed = true }
        })
        for (i in start..last) {
            if (engine.speak(words[i], TextToSpeech.QUEUE_ADD, null, "$run/$i") == TextToSpeech.ERROR) {
                stop()
                followFailed = true
                return false
            }
        }
        return true
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) phoneReady = engine.setLanguage(vietnamese) >= TextToSpeech.LANG_AVAILABLE
    }

    // A saved voice that is no longer bundled shows and plays as the first one.
    fun voiceFor(choice: VoiceChoice) = voices.find { it.id == choice.voice } ?: voices.firstOrNull()
    fun choice(profileId: String?) = VoiceChoice(profileId?.let { prefs.getString("voice:$it", null) }, profileId?.let { prefs.getFloat("rate:$it", 1f) } ?: 1f)
    fun save(profileId: String, choice: VoiceChoice) {
        prefs.edit { putString("voice:$profileId", choice.voice); putFloat("rate:$profileId", choice.rate) }
    }

    // False when neither a bundled file set nor the phone's voice can read it.
    fun speak(segments: List<String>, choice: VoiceChoice): Boolean {
        stop()
        val voice = voiceFor(choice)
        val paths = voice?.let { v -> segments.map { "${segmentKey(it)}.ogg" }.takeIf { names -> names.all { it in files[v.id].orEmpty() } }?.map { "audio/${v.id}/$it" } }
        if (paths != null) { play(paths, 0, choice.rate); return true }
        if (!phoneReady) return false
        engine.setLanguage(vietnamese)
        engine.setSpeechRate(choice.rate)
        engine.speak(segments.joinToString(". "), TextToSpeech.QUEUE_FLUSH, null, "lesson")
        return true
    }

    private fun play(paths: List<String>, index: Int, rate: Float) {
        if (index >= paths.size) return
        val next = MediaPlayer()
        try {
            assets.openFd(paths[index]).use { next.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            next.setAudioAttributes(attributes)
            next.setOnCompletionListener { done -> done.release(); if (player === done) { player = null; play(paths, index + 1, rate) } }
            next.prepare()
            player = next
            // A non-zero speed starts playback; the pitch stays the same.
            if (rate != 1f) next.playbackParams = PlaybackParams().setSpeed(rate) else next.start()
        } catch (e: Exception) { next.release(); player = null }
    }

    fun stop() {
        session++
        following = false
        followFailed = false
        activeWord = null
        player?.release(); player = null; engine.stop()
    }
    fun shutdown() { stop(); engine.shutdown() }
}
