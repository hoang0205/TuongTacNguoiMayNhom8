package vn.edu.uet.learning.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Handler
import android.os.Looper
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

internal const val RECORDED_VOICE = "quynh_anh"
internal val SPEECH_RATES = listOf(.75f to "Chậm", 1f to "Vừa", 1.25f to "Nhanh")
private const val PATH_AUDIO = "path/audio/$RECORDED_VOICE"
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

// Uses the offline recordings when every segment is available, or the device voice for the whole reading.
internal data class SpeechClip(val text: String, val asset: String? = null)

internal class ReadAloud(context: Context, preview: Boolean = false) : TextToSpeech.OnInitListener {
    private val prefs = context.getSharedPreferences("read_aloud", Context.MODE_PRIVATE)
    private val assets = context.assets
    private val vietnamese = Locale.forLanguageTag("vi-VN")
    private val engine: TextToSpeech? = if (preview) null else TextToSpeech(context.applicationContext, this)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val pathFiles by lazy { assets.list(PATH_AUDIO).orEmpty().toSet() }
    private var player: MediaPlayer? = null
    private val main = Handler(Looper.getMainLooper())
    private var utterance = 0L
    private var pendingUtterance: String? = null
    private var onUtteranceDone: ((Boolean) -> Unit)? = null
    private var reading = false
    private var queuedMay: (() -> Unit)? = null
    private var onFinished: (() -> Unit)? = null
    private var onCompletion: ((Boolean) -> Unit)? = null
    private var phoneReady by mutableStateOf(false)
    val voiceOptions: List<Pair<String?, String>>
        get() = listOf(null to "Tiếng Việt mặc định", RECORDED_VOICE to "Quỳnh Anh") +
            if (phoneReady) engine?.voices.orEmpty().filter {
                it.locale.language == vietnamese.language && it.name.length <= 80 && it.name != RECORDED_VOICE
            }.sortedBy { it.name }.map { it.name to it.name } else emptyList()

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
        val tts = engine ?: return false
        if (!phoneReady || start !in words.indices) return false
        val run = session
        val last = if (single) start else words.lastIndex
        tts.setSpeechRate(rate)
        following = true
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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
            if (tts.speak(words[i], TextToSpeech.QUEUE_ADD, null, "$run/$i") == TextToSpeech.ERROR) {
                stop()
                followFailed = true
                return false
            }
        }
        return true
    }

    override fun onInit(status: Int) {
        val tts = engine ?: return
        if (status != TextToSpeech.SUCCESS) return
        phoneReady = tts.setLanguage(vietnamese) >= TextToSpeech.LANG_AVAILABLE
        tts.setAudioAttributes(attributes)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = complete(utteranceId, true)
            @Deprecated("Deprecated by Android")
            override fun onError(utteranceId: String?) = complete(utteranceId, false)
            override fun onError(utteranceId: String?, errorCode: Int) = complete(utteranceId, false)

            private fun complete(id: String?, completed: Boolean) {
                main.post {
                    if (id != null && id == pendingUtterance) {
                        pendingUtterance = null
                        val done = onUtteranceDone
                        onUtteranceDone = null
                        done?.invoke(completed)
                    }
                }
            }
        })
    }

    fun rate(profileId: String?): Float = profileId?.let { prefs.getFloat("rate:$it", 1f) } ?: 1f

    fun speak(segments: List<String>, rate: Float, voice: String? = null): Boolean {
        if (segments.isEmpty()) return false
        val recorded = segments.map { lessonClip(it, voice) }
        val clips = if (recorded.all { it.asset != null }) recorded
            else listOf(SpeechClip(segments.joinToString(". ")))
        return playClips(clips, rate, voice, lesson = true)
    }

    fun speakSegment(text: String, rate: Float, voice: String?, onCompletion: (Boolean) -> Unit): Boolean =
        playClips(listOf(lessonClip(text, voice)), rate, voice, lesson = true, onCompletion = onCompletion)

    fun lessonClip(text: String, voice: String?): SpeechClip {
        val name = "${segmentKey(text)}.ogg"
        val path = if (deviceVoice(voice) == null && name in pathFiles) "$PATH_AUDIO/$name" else null
        return SpeechClip(text, path)
    }

    private fun deviceVoice(voice: String?) =
        if (phoneReady && voice != null && voice != RECORDED_VOICE) {
            engine?.voices.orEmpty().firstOrNull { it.name == voice && it.locale.language == vietnamese.language }
        } else null

    fun playClips(
        clips: List<SpeechClip>,
        rate: Float,
        voice: String?,
        lesson: Boolean,
        onPlayback: ((Boolean) -> Unit)? = null,
        interruptLesson: Boolean = false,
        onCompletion: ((Boolean) -> Unit)? = null
    ): Boolean {
        if (clips.isEmpty()) return false
        if (!lesson && reading && !interruptLesson) {
            queuedMay = { playClips(clips, rate, voice, lesson = false, onPlayback = onPlayback, onCompletion = onCompletion) }
            return true
        }
        stop()
        reading = lesson
        onFinished = onPlayback?.let { callback -> { callback(false) } }
        this.onCompletion = onCompletion
        return playNext(clips, 0, rate, voice).also { started ->
            if (started) onPlayback?.invoke(true)
        }
    }

    private fun playNext(clips: List<SpeechClip>, index: Int, rate: Float, voice: String?): Boolean {
        if (index >= clips.size) {
            finish(completed = true)
            return false
        }
        val clip = clips[index]
        val advance: () -> Unit = { playNext(clips, index + 1, rate, voice) }
        val onSpeechFinished: (Boolean) -> Unit = { completed ->
            if (completed || onCompletion == null) advance() else finish(completed = false)
        }
        if (clip.asset != null) {
            val next = MediaPlayer()
            try {
                assets.openFd(clip.asset).use { next.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                next.setAudioAttributes(attributes)
                next.setOnCompletionListener { done ->
                    if (player === done) {
                        player = null
                        done.release()
                        advance()
                    }
                }
                next.setOnErrorListener { failed, _, _ ->
                    if (player === failed) {
                        player = null
                        failed.release()
                        if (!speakOnDevice(clip.text, rate, voice, onSpeechFinished)) onSpeechFinished(false)
                    }
                    true
                }
                next.prepare()
                player = next
                if (rate != 1f) next.playbackParams = PlaybackParams().setSpeed(rate) else next.start()
                return true
            } catch (_: Exception) {
                player = null
                next.release()
            }
        }
        if (speakOnDevice(clip.text, rate, voice, onSpeechFinished)) return true
        if (onCompletion == null) return playNext(clips, index + 1, rate, voice)
        finish(completed = false)
        return false
    }

    private fun speakOnDevice(text: String, rate: Float, voice: String?, done: (Boolean) -> Unit): Boolean {
        val tts = engine ?: return false
        if (!phoneReady) return false
        tts.setLanguage(vietnamese)
        deviceVoice(voice)?.let { tts.voice = it }
        tts.setSpeechRate(rate)
        val id = "speech-${++utterance}"
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) return false
        pendingUtterance = id
        onUtteranceDone = done
        return true
    }

    private fun finish(completed: Boolean) {
        reading = false
        val done = onFinished
        val completion = onCompletion
        val next = queuedMay
        onFinished = null
        onCompletion = null
        queuedMay = null
        done?.invoke()
        completion?.invoke(completed)
        next?.invoke()
    }

    fun stopMay() {
        queuedMay = null
        if (!reading) stop()
    }

    fun stop() {
        session++
        following = false
        followFailed = false
        activeWord = null
        queuedMay = null
        player?.release()
        player = null
        pendingUtterance = null
        onUtteranceDone = null
        engine?.stop()
        finish(completed = false)
    }

    fun shutdown() {
        stop()
        engine?.shutdown()
    }
}
