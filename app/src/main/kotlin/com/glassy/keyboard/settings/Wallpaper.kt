package com.glassy.keyboard.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.glassy.keyboard.core.CropRect
import java.io.File
import java.io.IOException

/**
 * The photo behind the keys. It is picked with the system picker, so no storage permission
 * is needed, and a smaller private copy without the original's metadata is kept.
 */
object Wallpaper {
    private const val MAX_SIDE = 1080

    fun file(context: Context) = File(context.filesDir, "wallpaper.jpg")

    /** Returns false if the picture could not be read; the previous one then stays. */
    fun import(context: Context, source: Uri): Boolean {
        val temporary = File(context.cacheDir, "wallpaper_import")
        return try {
            val picture = decode(context, source) ?: return false
            temporary.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            temporary.copyTo(file(context), overwrite = true)
            true
        } catch (e: IOException) {
            false
        } catch (e: SecurityException) {
            false
        } finally {
            temporary.delete()
        }
    }

    /** Reads a picked picture, reduced to a screen-friendly size, so the user can crop it. Null if unreadable. */
    fun decodePicked(context: Context, source: Uri): Bitmap? = try {
        decode(context, source)
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }

    /** Keeps only [part] of [picture] as the wallpaper. The previous one stays if saving fails. */
    fun saveCropped(context: Context, picture: Bitmap, part: CropRect): Boolean {
        val temporary = File(context.cacheDir, "wallpaper_crop")
        return try {
            val left = part.left.toInt().coerceIn(0, picture.width - 1)
            val top = part.top.toInt().coerceIn(0, picture.height - 1)
            val cut = Bitmap.createBitmap(
                picture, left, top,
                part.width.toInt().coerceIn(1, picture.width - left),
                part.height.toInt().coerceIn(1, picture.height - top),
            )
            val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(cut.width, cut.height))
            val result = if (scale < 1f) {
                Bitmap.createScaledBitmap(cut, maxOf(1, (cut.width * scale).toInt()), maxOf(1, (cut.height * scale).toInt()), true)
            } else {
                cut
            }
            temporary.outputStream().use { result.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            temporary.copyTo(file(context), overwrite = true)
            true
        } catch (e: IOException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        } finally {
            temporary.delete()
        }
    }

    fun load(context: Context): Bitmap? = file(context).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun delete(context: Context) {
        file(context).delete()
    }

    private fun decode(context: Context, source: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // Also applies the camera's rotation.
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_SIDE) {
                    decoder.setTargetSize(
                        maxOf(1, info.size.width * MAX_SIDE / longest),
                        maxOf(1, info.size.height * MAX_SIDE / longest),
                    )
                }
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
