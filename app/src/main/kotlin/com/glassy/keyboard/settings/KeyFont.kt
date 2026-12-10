package com.glassy.keyboard.settings

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import com.glassy.keyboard.core.FontLimits
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipInputStream

/**
 * The font of the key labels: one of the fonts already on the phone, or a .ttf/.otf file the
 * user picked with the system file picker (a .zip from a font site is opened). A private copy is kept, so no storage permission
 * is needed. Nothing is downloaded.
 */
object KeyFont {
    /** System font families, in the order shown in the app. */
    val FAMILIES = listOf("sans-serif", "serif", "monospace", "sans-serif-condensed", "casual", "cursive")

    /** The [KeyboardSettings.fontStyle] value for the imported font. */
    val CUSTOM = FAMILIES.size

    fun file(context: Context) = File(context.filesDir, "custom_font")

    fun hasCustom(context: Context) = file(context).exists()

    /** The typeface for a style and thickness. An unreadable custom font falls back to the default. */
    fun typeface(context: Context, style: Int, weight: Int): Typeface {
        val base = if (style == CUSTOM) {
            file(context).takeIf { it.exists() }?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() }
                ?: Typeface.DEFAULT
        } else {
            Typeface.create(FAMILIES[style.coerceIn(0, FAMILIES.size - 1)], Typeface.NORMAL)
        }
        val w = weight.coerceIn(FontLimits.MIN_WEIGHT, FontLimits.MAX_WEIGHT)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, w, false)
        } else {
            Typeface.create(base, if (FontLimits.isHeavy(w)) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    /** Copies at most [FontLimits.MAX_BYTES] + 1 bytes, so that a too large file is noticed without reading it all. */
    private fun copyLimited(from: InputStream, to: OutputStream): Long {
        var size = 0L
        val buffer = ByteArray(8_192)
        while (size <= FontLimits.MAX_BYTES) {
            val count = from.read(buffer)
            if (count < 0) break
            to.write(buffer, 0, count)
            size += count
        }
        return size
    }

    /** A font download from a site such as dafont is a .zip; copies the chosen font file out of it. */
    private fun copyFromZip(from: InputStream, to: OutputStream): Long {
        // Entries can only be read in order, so each font entry is read in turn and the best one is kept.
        val zip = ZipInputStream(from)
        var best: Pair<String, ByteArray>? = null
        var seen = 0
        while (seen < FontLimits.MAX_ZIP_ENTRIES) {
            val entry = zip.nextEntry ?: break
            seen++
            if (entry.isDirectory || FontLimits.pickEntry(listOf(entry.name)) == null) continue
            val data = java.io.ByteArrayOutputStream()
            val size = copyLimited(zip, data)
            if (size > FontLimits.MAX_BYTES) continue
            val regular = entry.name.lowercase().contains("regular")
            // Keep the first font found, but a "regular" one wins and ends the search.
            if (best == null || regular) best = entry.name to data.toByteArray()
            if (regular) break
        }
        val chosen = best ?: return 0L
        to.write(chosen.second)
        return chosen.second.size.toLong()
    }

    /** Returns true if the file was a usable font and is now the custom font. */
    fun import(context: Context, source: Uri): Boolean {
        val temporary = File(context.cacheDir, "font_import")
        return try {
            var size = 0L
            val input = context.contentResolver.openInputStream(source) ?: return false
            BufferedInputStream(input).use { from ->
                from.mark(4)
                val magic = ByteArray(4)
                val isZip = from.read(magic) == 4 && magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte()
                from.reset()
                temporary.outputStream().use { to ->
                    size = if (isZip) copyFromZip(from, to) else copyLimited(from, to)
                }
            }
            if (size == 0L || size > FontLimits.MAX_BYTES) return false
            // Only keep it if Android can really read it as a font.
            if (Typeface.Builder(temporary).build() == null) return false
            temporary.copyTo(file(context), overwrite = true)
            true
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            false
        } finally {
            temporary.delete()
        }
    }
}
