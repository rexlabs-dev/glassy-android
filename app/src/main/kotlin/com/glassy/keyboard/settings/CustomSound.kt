package com.glassy.keyboard.settings

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.glassy.keyboard.core.SoundLimits
import com.glassy.keyboard.core.SoundProblem
import java.io.File
import java.io.IOException

/**
 * A key sound the user picked with the system file picker. A private copy is kept, so no
 * storage permission and no lasting access to the original file are needed.
 */
object CustomSound {
    fun file(context: Context) = File(context.filesDir, "custom_sound")

    /** Returns null on success. The previous sound stays if the new one is rejected. */
    fun import(context: Context, source: Uri): SoundProblem? {
        val temporary = File(context.cacheDir, "sound_import")
        return try {
            var size = 0L
            val input = context.contentResolver.openInputStream(source) ?: return SoundProblem.NOT_AUDIO
            input.use { from ->
                temporary.outputStream().use { to ->
                    val buffer = ByteArray(8_192)
                    // Stop as soon as the file is known to be too large.
                    while (size <= SoundLimits.MAX_BYTES) {
                        val count = from.read(buffer)
                        if (count < 0) break
                        to.write(buffer, 0, count)
                        size += count
                    }
                }
            }
            val problem = SoundLimits.check(size, duration(temporary))
            if (problem == null) temporary.copyTo(file(context), overwrite = true)
            problem
        } catch (e: IOException) {
            SoundProblem.NOT_AUDIO
        } catch (e: SecurityException) {
            SoundProblem.NOT_AUDIO
        } finally {
            temporary.delete()
        }
    }

    private fun duration(file: File): Long? {
        val reader = MediaMetadataRetriever()
        return try {
            reader.setDataSource(file.path)
            reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (e: RuntimeException) {
            null
        } finally {
            reader.release()
        }
    }
}
