package com.glassy.keyboard.ime

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.glassy.keyboard.R
import com.glassy.keyboard.settings.CustomSound
import com.glassy.keyboard.settings.KeyboardSettings

/** Plays the key click. Silent when switched off or when the phone is silent or on vibrate. */
class KeySound(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    // The five built-in clicks, small files loaded once; settings.soundType picks one.
    private val builtIn = intArrayOf(
        R.raw.key_click, R.raw.key_click_2, R.raw.key_click_3, R.raw.key_click_4, R.raw.key_click_5,
    ).map { pool.load(context, it, 1) }
    private var custom = 0
    private var customStamp = 0L
    private var settings = KeyboardSettings()

    fun configure(next: KeyboardSettings) {
        settings = next
        // App storage is touched only when a custom sound is on: before the first unlock it is unreadable.
        val file = if (next.customSound) CustomSound.file(context) else null
        val stamp = if (file != null && file.exists()) file.lastModified() else 0L
        if (stamp == customStamp) return
        if (custom != 0) pool.unload(custom)
        custom = if (file == null || stamp == 0L) 0 else pool.load(file.path, 1)
        customStamp = stamp
    }

    /** Plays the chosen sound, or built-in sound [type] when previewing a choice that is not saved yet. */
    fun play(type: Int? = null) {
        if (!settings.sound || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val chosen = builtIn[(type ?: settings.soundType).coerceIn(0, builtIn.size - 1)]
        val sound = if (type == null && custom != 0) custom else chosen
        pool.play(sound, settings.volume, settings.volume, 1, 0, 1f)
    }

    fun release() = pool.release()
}
