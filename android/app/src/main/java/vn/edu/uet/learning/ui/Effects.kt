package vn.edu.uet.learning.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.core.content.edit
import vn.edu.uet.learning.R

internal enum class Effect(val res: Int) { CHEER(R.raw.sound_cheer), CORRECT(R.raw.sound_correct), RETRY(R.raw.sound_retry) }

// Short sound effects on the result screen. They only repeat what the screen already says (F15), and can be
// switched off per profile; like the voice, the switch is kept on this device only.
internal class Effects(context: Context) {
    private val prefs = context.getSharedPreferences("effects", Context.MODE_PRIVATE)
    private val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val ids = Effect.entries.associateWith { pool.load(context, it.res, 1) }

    fun enabled(profileId: String?) = profileId == null || prefs.getBoolean(profileId, true)
    fun setEnabled(profileId: String, value: Boolean) { prefs.edit { putBoolean(profileId, value) } }
    fun play(effect: Effect) { ids[effect]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) } }
    fun release() { pool.release() }
}
