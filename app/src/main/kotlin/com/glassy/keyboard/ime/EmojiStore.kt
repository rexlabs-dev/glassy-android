package com.glassy.keyboard.ime

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.glassy.keyboard.core.EmojiUsage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.emojiData by preferencesDataStore("emoji_usage")

/** Keeps emoji counts on this phone only; backup is disabled for the whole app. */
class EmojiStore(context: Context) {
    private val data = context.applicationContext.emojiData
    private val key = stringPreferencesKey("counts")
    private val scope = CoroutineScope(Dispatchers.IO)

    // The file holds a few hundred bytes at most, so one blocking read at start is fine.
    private val usage = EmojiUsage.parse(
        try {
            runBlocking { data.data.first()[key].orEmpty() }
        } catch (e: IOException) {
            ""
        },
    )

    fun top(size: Int) = usage.top(size)

    fun record(emoji: String) {
        usage.record(emoji)
        val saved = usage.serialize()
        scope.launch {
            try {
                data.edit { it[key] = saved }
            } catch (e: IOException) {
                // Losing a count is harmless.
            }
        }
    }
}
