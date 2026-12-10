package com.glassy.keyboard.ime

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import com.glassy.keyboard.R
import com.glassy.keyboard.core.Blur
import com.glassy.keyboard.core.Colors

/**
 * Simulated frosted glass: a blue-to-purple gradient with two soft colour glows.
 * It is painted by the keyboard itself and never reads what is on screen behind it.
 */
class GlassBackground(context: Context) : Drawable() {
    /** Below 1 the app behind the keyboard shows through. */
    var opacity = 1f
        set(value) {
            field = value
            invalidateSelf()
        }

    private var photo: Bitmap? = null
    private var softness = 0f
    private var fade = 0f
    private var prepared: Bitmap? = null
    private val picture = Paint(Paint.FILTER_BITMAP_FLAG)
    private val veil = Paint()
    private val veilColor = context.getColor(R.color.wallpaper_veil)

    /** Shows [bitmap] instead of the glass colours; null goes back to glass. */
    fun setWallpaper(bitmap: Bitmap?, blur: Float, veilStrength: Float) {
        if (bitmap === photo && blur == softness && veilStrength == fade) return
        photo = bitmap
        softness = blur
        fade = veilStrength
        prepare()
        invalidateSelf()
    }

    // Crops to the pane's shape once, so that drawing a frame stays cheap.
    private fun prepare() {
        prepared = null
        val source = photo ?: return
        val w = bounds.width()
        val h = bounds.height()
        if (w <= 0 || h <= 0) return
        // Blurring a smaller copy is faster and looks softer.
        val shrink = if (softness > 0f) 4 else 1
        val target = Bitmap.createBitmap(maxOf(1, w / shrink), maxOf(1, h / shrink), Bitmap.Config.ARGB_8888)
        val scale = maxOf(target.width.toFloat() / source.width, target.height.toFloat() / source.height)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate((target.width - source.width * scale) / 2, (target.height - source.height * scale) / 2)
        }
        Canvas(target).drawBitmap(source, matrix, picture)
        if (softness > 0f) {
            val pixels = IntArray(target.width * target.height)
            target.getPixels(pixels, 0, target.width, 0, 0, target.width, target.height)
            Blur.box(pixels, target.width, target.height, (softness * MAX_RADIUS).toInt())
            target.setPixels(pixels, 0, target.width, 0, 0, target.width, target.height)
        }
        prepared = target
    }

    private val defaultTop = context.getColor(R.color.glass_top)
    private val defaultBottom = context.getColor(R.color.glass_bottom)
    private val defaultGlowA = context.getColor(R.color.glass_glow_a)
    private val defaultGlowB = context.getColor(R.color.glass_glow_b)
    private val defaultSolid = context.getColor(R.color.pane_solid)
    private var top = defaultTop
    private var bottom = defaultBottom
    private var glowA = defaultGlowA
    private var glowB = defaultGlowB
    private var solid = false
    private var solidColor = defaultSolid

    /**
     * Colours the pane. [tint] 0 keeps the standard colours. [plain] swaps the glass for one flat colour.
     */
    fun setLook(tint: Int, plain: Boolean) {
        solid = plain
        solidColor = if (tint != 0) tint else defaultSolid
        if (tint != 0) {
            top = Colors.mix(tint, 0xFFFFFFFF.toInt(), 0.22f)
            bottom = Colors.mix(tint, 0xFF000000.toInt(), 0.18f)
            glowA = Colors.withAlpha(0xFFFFFFFF.toInt(), 0x40)
            glowB = Colors.withAlpha(Colors.mix(tint, 0xFFFFFFFF.toInt(), 0.5f), 0x4D)
        } else {
            top = defaultTop
            bottom = defaultBottom
            glowA = defaultGlowA
            glowB = defaultGlowB
        }
        buildShaders()
        invalidateSelf()
    }

    private var shaderWidth = 1f
    private var shaderHeight = 1f

    private fun buildShaders() {
        val w = shaderWidth
        val h = shaderHeight
        base.shader = LinearGradient(0f, 0f, w, h, top, bottom, Shader.TileMode.CLAMP)
        first.shader = glow(w * 0.15f, h * 0.25f, w * 0.65f, glowA)
        second.shader = glow(w * 0.9f, h * 0.8f, w * 0.7f, glowB)
    }
    private val edge = context.getColor(R.color.key_border)
    private val edgeHeight = context.resources.displayMetrics.density

    private val corner = 28 * context.resources.displayMetrics.density
    private val pane = Path()
    private val base = Paint()
    private val first = Paint()
    private val second = Paint()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = edge
        style = Paint.Style.STROKE
        strokeWidth = edgeHeight
    }

    override fun onBoundsChange(bounds: Rect) {
        val w = bounds.width().toFloat().coerceAtLeast(1f)
        val h = bounds.height().toFloat().coerceAtLeast(1f)
        // A floating pane with every corner rounded.
        pane.reset()
        pane.addRoundRect(
            0f, 0f, w, h,
            corner, corner,
            Path.Direction.CW,
        )
        shaderWidth = w
        shaderHeight = h
        buildShaders()
        prepare()
    }

    private fun glow(x: Float, y: Float, radius: Float, color: Int) =
        RadialGradient(x, y, radius, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)

    override fun draw(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(pane)
        val wallpaper = prepared
        if (wallpaper != null) {
            canvas.drawBitmap(wallpaper, null, bounds, picture)
            veil.color = veilColor
            veil.alpha = (fade * 255).toInt()
            canvas.drawRect(bounds, veil)
        } else {
            if (solid) {
                veil.color = solidColor
                veil.alpha = 255
                canvas.drawRect(bounds, veil)
            } else {
                val alpha = (opacity * 255).toInt()
                base.alpha = alpha
                first.alpha = alpha
                second.alpha = alpha
                canvas.drawRect(bounds, base)
                canvas.drawRect(bounds, first)
                canvas.drawRect(bounds, second)
            }
        }
        // Thin highlight along the top edge of the pane.
        canvas.drawPath(pane, line)
        canvas.restore()
    }

    private companion object {
        const val MAX_RADIUS = 8
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
