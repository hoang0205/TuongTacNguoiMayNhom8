package vn.edu.uet.learning.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import androidx.compose.runtime.compositionLocalOf
import androidx.core.content.edit
import vn.edu.uet.learning.R

internal enum class Effect(val res: Int, val volume: Float = .66f) {
    CHEER(R.raw.sound_cheer),
    CORRECT(R.raw.sound_correct),
    RETRY(R.raw.sound_retry),
    TAP(R.raw.sound_tap, .29f),
    SELECT(R.raw.sound_select, .43f),
    TAB(R.raw.sound_tab, .20f),
    SHEET_OPEN(R.raw.sound_sheet_open, .40f),
    SHEET_CLOSE(R.raw.sound_sheet_close, .38f),
    STAR(R.raw.sound_star),
    STICKER(R.raw.sound_sticker),
    LEVEL_UP(R.raw.sound_level_up),
    STREAK(R.raw.sound_streak),
    UNLOCK(R.raw.sound_unlock),
    LOCK(R.raw.sound_lock, .53f),
    MATCH(R.raw.sound_match),
    DROP(R.raw.sound_drop, .50f),
    FLIP(R.raw.sound_flip, .43f),
    WHOOSH(R.raw.sound_whoosh, .43f),
    MAY_BOING(R.raw.sound_may_boing, .49f),
    MAY_PUFF(R.raw.sound_may_puff, .43f)
}

internal val LocalPlayEffect = compositionLocalOf<(Effect) -> Unit> { {} }

internal class SoundEffects(context: Context, preview: Boolean = false) {
    private val prefs = context.getSharedPreferences("effects", Context.MODE_PRIVATE)
    private val thread = if (preview) null else HandlerThread("sound-effects").apply { start() }
    private val worker = thread?.let { Handler(it.looper) }
    private lateinit var pool: SoundPool
    private val ids = mutableMapOf<Effect, Int>()
    private val loaded = mutableSetOf<Int>()
    private val streams = ArrayDeque<Int>(2)
    private var active = false
    private var lastEffect: Effect? = null
    private var lastSound = -200L
    private var feedback: Runnable? = null
    private val tap = Runnable { playLoaded(Effect.TAP) }

    init {
        if (!preview) {
            val app = context.applicationContext
            worker?.post {
                pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
                pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded.add(id) }
                Effect.entries.forEach { ids[it] = pool.load(app, it.res, 1) }
            }
        }
    }

    fun enabled(profileId: String?) = profileId == null || prefs.getBoolean(profileId, true)

    fun setEnabled(profileId: String, value: Boolean) {
        prefs.edit { putBoolean(profileId, value) }
        if (!value) worker?.post { stopStreams() }
    }

    fun play(effect: Effect) {
        val w = worker ?: return
        w.post {
            if (!active) return@post
            w.removeCallbacks(tap)
            val sinceLast = SystemClock.elapsedRealtime() - lastSound
            when {
                effect == Effect.TAP -> w.postDelayed(tap, 40)
                lastEffect == Effect.SELECT && sinceLast < 110 &&
                    (effect == Effect.CORRECT || effect == Effect.RETRY) -> {
                    feedback?.let(w::removeCallbacks)
                    val pending = Runnable {
                        feedback = null
                        playLoaded(effect)
                    }
                    feedback = pending
                    w.postDelayed(pending, 110 - sinceLast)
                }
                else -> {
                    feedback?.let(w::removeCallbacks)
                    feedback = null
                    playLoaded(effect)
                }
            }
        }
    }

    private fun playLoaded(effect: Effect) {
        val id = ids[effect] ?: return
        if (id !in loaded) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastSound < (if (effect == Effect.TAP) 150 else 65)) return
        val stream = pool.play(id, effect.volume, effect.volume, if (effect == Effect.TAP) 0 else 1, 0, 1f)
        if (stream != 0) {
            if (streams.size == 2) streams.removeFirst()
            streams.addLast(stream)
            lastEffect = effect
            lastSound = now
        }
    }

    private fun stopStreams() {
        worker?.removeCallbacks(tap)
        feedback?.let { worker?.removeCallbacks(it) }
        feedback = null
        if (::pool.isInitialized) streams.forEach(pool::stop)
        streams.clear()
    }

    fun resume() {
        worker?.post { active = true }
    }

    fun pause() {
        worker?.post {
            active = false
            stopStreams()
        }
    }

    fun release() {
        worker?.post {
            active = false
            stopStreams()
            if (::pool.isInitialized) {
                pool.setOnLoadCompleteListener(null)
                pool.release()
            }
            thread?.quitSafely()
        }
    }
}
