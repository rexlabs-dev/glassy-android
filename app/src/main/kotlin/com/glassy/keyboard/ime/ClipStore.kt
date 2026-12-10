package com.glassy.keyboard.ime

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.glassy.keyboard.core.Clip
import com.glassy.keyboard.core.ClipHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.clipData by preferencesDataStore("clipboard")

/**
 * Opt-in clipboard history. Off until the user turns it on; kept only in app storage,
 * which is excluded from backup. Content an app marks as sensitive is never saved.
 */
class ClipStore(context: Context) {
    private val data = context.applicationContext.clipData
    private val clipboard = context.getSystemService(ClipboardManager::class.java)
    private val enabledKey = booleanPreferencesKey("enabled")
    private val sinceKey = longPreferencesKey("since")
    private val clipsKey = stringPreferencesKey("clips")

    // One writer at a time keeps saves in order.
    private val scope = CoroutineScope(Dispatchers.IO.limitedParallelism(1))

    var enabled = false
        private set

    // Copies made at or before this moment are ignored, so deleted items do not return.
    private var since = 0L
    private var history = ClipHistory.parse("")

    init {
        try {
            val saved = runBlocking { data.data.first() }
            enabled = saved[enabledKey] ?: false
            since = saved[sinceKey] ?: 0L
            history = ClipHistory.parse(saved[clipsKey].orEmpty())
        } catch (e: IOException) {
            // Start empty and switched off.
        }
    }

    fun enable() {
        enabled = true
        // Whatever was copied before opting in stays out.
        since = System.currentTimeMillis()
        save()
    }

    /** Turning the history off also erases it, pinned items included. */
    fun disable() {
        enabled = false
        history.clear()
        save()
    }

    /** Saves the current clipboard text if it is new. Does nothing while switched off. */
    fun capture() {
        if (!enabled) return
        val description = clipboard.primaryClipDescription ?: return
        if (description.timestamp <= since) return
        if (description.extras?.getBoolean(SENSITIVE) == true) return
        if (!description.hasMimeType("text/*") && !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST)) return
        val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: return
        since = description.timestamp
        history.add(text, System.currentTimeMillis())
        save()
    }

    fun clips(): List<Clip> {
        val before = history.serialize()
        val visible = history.visible(System.currentTimeMillis())
        if (history.serialize() != before) save()
        return visible
    }

    fun togglePin(text: String) {
        history.togglePin(text, System.currentTimeMillis())
        save()
    }

    fun remove(text: String) {
        history.remove(text)
        save()
    }

    private fun save() {
        val on = enabled
        val after = since
        val clips = history.serialize()
        scope.launch {
            try {
                data.edit {
                    it[enabledKey] = on
                    it[sinceKey] = after
                    it[clipsKey] = clips
                }
            } catch (e: IOException) {
                // The list stays usable in memory.
            }
        }
    }

    private companion object {
        // ClipDescription.EXTRA_IS_SENSITIVE, spelled out because it was added in Android 13.
        const val SENSITIVE = "android.content.extra.IS_SENSITIVE"
    }
}
