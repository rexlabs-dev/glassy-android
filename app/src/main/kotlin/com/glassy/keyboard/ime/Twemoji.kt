package com.glassy.keyboard.ime

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ImageSpan
import android.util.LruCache

/**
 * Draws emoji with the Twemoji pictures that ship inside the app (graphics by Twitter/X and contributors, CC-BY 4.0).
 * The text that is typed is still the plain emoji; only what is shown changes. An emoji without a picture is shown
 * with the phone's own font.
 */
object Twemoji {
    private var available: Set<String>? = null
    private val bitmaps by lazy { LruCache<String, Bitmap>(400) }

    /** File name for an emoji: its code points in lowercase hex, without the variation selector unless it is a joined sequence. */
    fun fileName(emoji: String): String {
        val points = emoji.codePoints().toArray().map { Integer.toHexString(it) }
        val kept = if ("200d" in points) points else points.filter { it != "fe0f" }
        return kept.joinToString("-")
    }

    private fun names(context: Context): Set<String> =
        available ?: (context.assets.list("twemoji")?.map { it.removeSuffix(".png") }?.toSet() ?: emptySet()).also { available = it }

    fun has(context: Context, emoji: String) = fileName(emoji) in names(context)

    private fun bitmap(context: Context, emoji: String): Bitmap? {
        val name = fileName(emoji)
        if (name !in names(context)) return null
        bitmaps.get(name)?.let { return it }
        return try {
            context.assets.open("twemoji/$name.png").use { BitmapFactory.decodeStream(it) }?.also { bitmaps.put(name, it) }
        } catch (_: java.io.IOException) {
            null
        }
    }

    /** [emoji] as text that shows the picture at about [sizePx] pixels wide. */
    fun text(context: Context, emoji: String, sizePx: Int): CharSequence {
        val picture = bitmap(context, emoji) ?: return emoji
        val drawable = BitmapDrawable(context.resources, picture).apply {
            setBounds(0, 0, sizePx, sizePx)
            paint.isFilterBitmap = true
        }
        return SpannableString(emoji).apply {
            setSpan(CenteredSpan(drawable), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    /** Keeps the picture in the middle of the line so it sits where the font's emoji would. */
    private class CenteredSpan(drawable: BitmapDrawable) : ImageSpan(drawable) {
        override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
            val d = drawable
            canvas.save()
            canvas.translate(x, top + (bottom - top - d.bounds.height()) / 2f)
            d.draw(canvas)
            canvas.restore()
        }
    }
}
