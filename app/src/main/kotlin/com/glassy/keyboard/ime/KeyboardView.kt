package com.glassy.keyboard.ime

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import com.glassy.keyboard.R
import com.glassy.keyboard.core.Colors
import com.glassy.keyboard.core.EnterAction
import com.glassy.keyboard.core.Field
import com.glassy.keyboard.core.Geometry
import com.glassy.keyboard.core.Key
import com.glassy.keyboard.core.KeyBox
import com.glassy.keyboard.core.KeyShape
import com.glassy.keyboard.core.KeyType
import com.glassy.keyboard.core.KeyboardState
import com.glassy.keyboard.core.Layouts
import com.glassy.keyboard.core.Shift

/**
 * Draws the keys and turns touches into key presses. It keeps no typed text and shows
 * no pop-up previews, so password fields behave the same as any other field.
 */
@SuppressLint("ViewConstructor")
class KeyboardView(
    context: Context,
    private val state: KeyboardState,
    private val listener: Listener,
) : View(context) {

    interface Listener {
        fun onKey(key: Key)
        fun onLongPress(key: Key)

        /** A finger went down on a key. */
        fun onPress()
    }

    var field: Field = Field.from(1, 0)
        set(value) {
            field = value
            refresh()
        }

    var numberRow = true
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
            refresh()
        }

    private val landscape: Boolean
        get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    /** Glossy sheen over the upper part of each key. */
    private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)

    private var cNormal = 0
    private var cSpecial = 0
    private var cActive = 0
    private var cEnter = 0
    private var cPressed = 0
    private var cGlow = 0
    private var cBorder = 0
    private var cText = 0
    private var cEnterText = 0
    private var cActiveText = 0
    private var cFlatText = 0

    private var shape = KeyShape.ROUNDED
    private var plain = false
    private var keyTint = 0
    private var panelTint = 0

    /**
     * The look of the keys: their [shape], flat colours when [plain], and optional colours for the
     * keys and for the pane behind them (0 keeps the standard ones).
     */
    fun setLook(shape: Int, plain: Boolean, keyColor: Int, panelColor: Int) {
        if (shape == this.shape && plain == this.plain && keyColor == keyTint && panelColor == panelTint) return
        this.shape = shape
        this.plain = plain
        keyTint = keyColor
        panelTint = panelColor
        loadColors()
    }

    private fun loadColors() {
        cNormal = context.getColor(R.color.key_normal)
        cSpecial = context.getColor(R.color.key_special)
        cActive = context.getColor(R.color.key_active)
        cEnter = context.getColor(R.color.key_enter)
        cPressed = context.getColor(R.color.key_pressed)
        cGlow = context.getColor(R.color.key_glow)
        cBorder = context.getColor(R.color.key_border)
        cText = context.getColor(R.color.key_text)
        cEnterText = context.getColor(R.color.key_enter_text)
        var sheenColor = context.getColor(R.color.key_sheen)
        cActiveText = Colors.textOn(cActive)
        cFlatText = context.getColor(R.color.pane_text)
        val tint = when {
            keyTint != 0 -> keyTint
            plain -> context.getColor(R.color.key_solid)
            else -> 0
        }
        if (tint != 0) {
            val special = if (keyTint != 0) Colors.shift(keyTint, 0.16f) else context.getColor(R.color.key_solid_special)
            val active = Colors.shift(tint, 0.35f)
            if (plain) {
                cNormal = Colors.withAlpha(tint, 255)
                cSpecial = Colors.withAlpha(special, 255)
                cActive = Colors.withAlpha(active, 255)
                cBorder = 0
                sheenColor = 0
            } else {
                cNormal = Colors.withAlpha(tint, 0xD9)
                cSpecial = Colors.withAlpha(special, 0xB0)
                cActive = Colors.withAlpha(active, 0xF2)
            }
            cPressed = Colors.withAlpha(Colors.shift(tint, 0.4f), 0x88)
            cText = Colors.textOn(tint)
            cActiveText = Colors.textOn(active)
        }
        if (panelTint != 0) cFlatText = Colors.textOn(panelTint)
        sheen.shader = LinearGradient(0f, 0f, 0f, 1f, sheenColor, 0, Shader.TileMode.CLAMP)
        invalidate()
    }

    // Light and dark theme use different colours.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        loadColors()
    }

    /** True for heavy fonts, which also get slightly thicker symbol strokes. */
    var bold = false
        private set

    /** The font of the key labels. */
    fun setFont(face: Typeface, heavy: Boolean) {
        if (face == typeface && heavy == bold) return
        typeface = face
        bold = heavy
        invalidate()
    }
    private val sheenMatrix = Matrix()

    /** Short status shown on the space bar, for example after a keyboard switch. */
    var spaceLabel: String? = null
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private var boxes: List<KeyBox> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val rect = RectF()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private var typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    /** Keys just let go, with the time of release, so their highlight can fade out. */
    private val released = HashMap<KeyBox, Long>()
    private val accessibility = KeyAccessibility()

    /** Fingers currently down, by pointer id. */
    private val pressed = LinkedHashMap<Int, KeyBox>()
    private var repeatPointer = -1
    private var longPressPointer = -1

    private val repeatDelete = object : Runnable {
        override fun run() {
            val box = pressed[repeatPointer] ?: return
            // No click sound while Backspace repeats; the first press already played one.
            listener.onKey(box.key)
            postDelayed(this, REPEAT_MS)
        }
    }
    private val longPress = Runnable {
        // Remove first so that lifting the finger does not also count as a tap.
        val box = pressed.remove(longPressPointer)
        if (box != null) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            listener.onLongPress(box.key)
            invalidate()
        }
    }

    init {
        contentDescription = context.getString(R.string.keys_description)
        loadColors()
        ViewCompat.setAccessibilityDelegate(this, accessibility)
    }

    // Lets TalkBack explore the keys one by one.
    override fun dispatchHoverEvent(event: MotionEvent): Boolean =
        accessibility.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)

    fun refresh() {
        if (width > 0) {
            val rows = Layouts.rows(state.layer, field.kind, numberRow = numberRow && !landscape)
            boxes = Geometry.place(rows, width.toFloat(), height.toFloat())
        }
        accessibility.invalidateRoot()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // Portrait has room for the number row. Every layer keeps the same total height.
        val heightDp = if (landscape) 160 else if (numberRow) 250 else 200
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (heightDp * density).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = refresh()

    override fun onDraw(canvas: Canvas) {
        val gapX = 3 * density
        val gapY = 5 * density
        val now = SystemClock.uptimeMillis()
        for (box in boxes) {
            val type = box.key.type
            if (type == KeyType.SPACER) continue
            // 1 while held, then fades to 0 after release.
            val press = if (pressed.containsValue(box)) {
                1f
            } else {
                val since = released[box]
                if (since == null) 0f else (1f - (now - since) / FADE_MS).coerceIn(0f, 1f)
            }
            val special = type != KeyType.CHARACTER && type != KeyType.SPACE
            rect.set(box.left + gapX, box.top + gapY, box.right - gapX, box.bottom - gapY)

            val flat = shape == KeyShape.FLAT
            // Flat keys have no body of their own, apart from Enter and a switched-on Shift.
            val filled = !flat || type == KeyType.ENTER || (type == KeyType.SHIFT && state.shift != Shift.OFF)
            shapePath(rect)

            val saved = canvas.save()
            val scale = 1f - PRESS_SHRINK * press
            canvas.scale(scale, scale, box.centerX, box.centerY)

            if (press > 0f) {
                line.color = cGlow
                line.alpha = (line.alpha * press).toInt()
                line.strokeWidth = 4 * density
                canvas.drawPath(keyPath, line)
            }
            paint.color = when {
                type == KeyType.ENTER -> cEnter
                type == KeyType.SHIFT && state.shift != Shift.OFF -> cActive
                special -> cSpecial
                else -> cNormal
            }
            if (filled) canvas.drawPath(keyPath, paint)
            if (press > 0f) {
                paint.color = cPressed
                paint.alpha = (paint.alpha * press).toInt()
                canvas.drawPath(keyPath, paint)
            }
            if (filled) {
                sheenMatrix.setScale(1f, rect.height() * 0.6f)
                sheenMatrix.postTranslate(0f, rect.top)
                sheen.shader.setLocalMatrix(sheenMatrix)
                canvas.drawPath(keyPath, sheen)
                if (cBorder != 0) {
                    line.color = cBorder
                    line.strokeWidth = density
                    canvas.drawPath(keyPath, line)
                }
            }

            val icon = icon(box.key)
            if (icon != null) drawIcon(canvas, box, icon) else drawLabel(canvas, box)
            if (box.key.hold == KeyType.EMOJI) drawEmojiHint(canvas, box)
            canvas.restoreToCount(saved)
        }
        // An explicit loop avoids creating a new object on every frame.
        val old = released.values.iterator()
        while (old.hasNext()) if (now - old.next() >= FADE_MS) old.remove()
        if (released.isNotEmpty()) postInvalidateOnAnimation()
    }

    private val keyPath = Path()

    // The outline of one key in the chosen shape, built into [keyPath].
    private fun shapePath(r: RectF) {
        keyPath.reset()
        when (shape) {
            KeyShape.SQUARE -> keyPath.addRoundRect(r, 2 * density, 2 * density, Path.Direction.CW)
            KeyShape.PILL -> {
                val round = minOf(r.width(), r.height()) / 2
                keyPath.addRoundRect(r, round, round, Path.Direction.CW)
            }
            KeyShape.CHAMFER -> {
                val c = minOf(r.height() * 0.3f, 10 * density)
                keyPath.moveTo(r.left + c, r.top)
                keyPath.lineTo(r.right - c, r.top)
                keyPath.lineTo(r.right, r.top + c)
                keyPath.lineTo(r.right, r.bottom - c)
                keyPath.lineTo(r.right - c, r.bottom)
                keyPath.lineTo(r.left + c, r.bottom)
                keyPath.lineTo(r.left, r.bottom - c)
                keyPath.lineTo(r.left, r.top + c)
                keyPath.close()
            }
            else -> keyPath.addRoundRect(r, 8 * density, 8 * density, Path.Direction.CW)
        }
    }

    private fun drawLabel(canvas: Canvas, box: KeyBox) {
        val label = label(box.key)
        paint.color = textColor(box.key)
        paint.typeface = typeface
        paint.textSize = (if (label.length > 1) 14 else 24) * density
        // Shrink long labels so they stay inside their key.
        val room = rect.width() - 4 * density
        val measured = paint.measureText(label)
        if (measured > room) paint.textSize *= room / measured
        // A key with a small hint on top keeps its label a little lower.
        val drop = if (box.key.hold != null) rect.height() * 0.12f else 0f
        canvas.drawText(label, box.centerX, box.centerY + drop - (paint.ascent() + paint.descent()) / 2, paint)
    }

    /** A small smiley near the top of a key that opens the emoji panel when held. */
    private fun drawEmojiHint(canvas: Canvas, box: KeyBox) {
        val unit = 13 * density / 24f
        val saved = canvas.save()
        canvas.translate(box.centerX - 12 * unit, rect.top + rect.height() * 0.1f)
        canvas.scale(unit, unit)
        line.color = if (shape == KeyShape.FLAT) cFlatText else cText
        line.strokeWidth = 2.6f
        canvas.drawPath(KeyIcons.smile, line)
        canvas.restoreToCount(saved)
    }

    private fun textColor(key: Key): Int = when {
        key.type == KeyType.ENTER -> cEnterText
        key.type == KeyType.SHIFT && state.shift != Shift.OFF && shape == KeyShape.FLAT -> cActiveText
        key.type == KeyType.SHIFT && state.shift != Shift.OFF && (keyTint != 0 || plain) -> cActiveText
        shape == KeyShape.FLAT -> cFlatText
        else -> cText
    }

    private fun icon(key: Key): Path? = when (key.type) {
        KeyType.SHIFT -> KeyIcons.shift
        KeyType.BACKSPACE -> KeyIcons.backspace
        KeyType.SWITCH_KEYBOARD -> KeyIcons.globe
        KeyType.EMOJI -> KeyIcons.smile
        KeyType.ENTER -> if (field.enter == EnterAction.NEWLINE) KeyIcons.enter else null
        else -> null
    }

    private fun drawIcon(canvas: Canvas, box: KeyBox, icon: Path) {
        val unit = minOf(22 * density, rect.width() * 0.8f) / 24f
        canvas.translate(box.centerX - 12 * unit, box.centerY - 12 * unit)
        canvas.scale(unit, unit)
        line.color = textColor(box.key)
        line.strokeWidth = if (bold) 2.4f else 1.9f
        if (box.key.type == KeyType.SHIFT && state.shift != Shift.OFF) {
            paint.color = line.color
            canvas.drawPath(icon, paint)
        }
        canvas.drawPath(icon, line)
        if (box.key.type == KeyType.SHIFT && state.shift == Shift.LOCKED) {
            canvas.drawPath(KeyIcons.capsBar, line)
        }
    }

    private fun label(key: Key): String = when (key.type) {
        KeyType.CHARACTER -> state.display(key)
        KeyType.SHIFT, KeyType.BACKSPACE, KeyType.EMOJI, KeyType.SWITCH_KEYBOARD -> ""
        KeyType.SPACE -> spaceLabel ?: context.getString(R.string.space)
        KeyType.SYMBOLS -> "?123"
        KeyType.SYMBOLS_ALT -> "=\\<"
        KeyType.LETTERS -> "ABC"
        KeyType.ENTER -> context.getString(
            when (field.enter) {
                EnterAction.NEWLINE -> R.string.enter_newline
                EnterAction.GO -> R.string.enter_go
                EnterAction.SEARCH -> R.string.enter_search
                EnterAction.SEND -> R.string.enter_send
                EnterAction.NEXT -> R.string.enter_next
                EnterAction.DONE -> R.string.enter_done
                EnterAction.PREVIOUS -> R.string.enter_previous
            },
        )
        KeyType.SPACER -> ""
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val id = event.getPointerId(index)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                // Fast typing: a second finger commits the key the first one is still holding.
                commitPending()
                val box = Geometry.hit(boxes, event.getX(index), event.getY(index)) ?: return true
                pressed[id] = box
                listener.onPress()
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                if (box.key.type == KeyType.BACKSPACE) {
                    repeatPointer = id
                    listener.onKey(box.key)
                    postDelayed(repeatDelete, ViewConfiguration.getLongPressTimeout().toLong())
                } else if (box.key.type == KeyType.SWITCH_KEYBOARD || box.key.hold != null) {
                    longPressPointer = id
                    postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (id == repeatPointer) stopRepeat()
                if (id == longPressPointer) removeCallbacks(longPress)
                val box = pressed.remove(id)
                box?.let(::fade)
                if (box != null && box.key.type != KeyType.BACKSPACE) {
                    performClick()
                    listener.onKey(box.key)
                }
            }
            MotionEvent.ACTION_CANCEL -> cancelTouches()
        }
        invalidate()
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    private fun commitPending() {
        val waiting = pressed.entries.filter { it.value.key.type != KeyType.BACKSPACE }
        for ((id, box) in waiting.map { it.key to it.value }) {
            if (id == longPressPointer) removeCallbacks(longPress)
            pressed.remove(id)
            fade(box)
            listener.onKey(box.key)
        }
    }

    // Respects the system setting that turns animations off.
    private fun fade(box: KeyBox) {
        if (ValueAnimator.areAnimatorsEnabled()) released[box] = SystemClock.uptimeMillis()
    }

    /** What TalkBack says for a key. */
    private fun describe(key: Key): String = when (key.type) {
        KeyType.CHARACTER ->
            if (key.hold == KeyType.EMOJI) context.getString(R.string.a11y_comma_emoji) else state.display(key)
        KeyType.SHIFT -> context.getString(
            when (state.shift) {
                Shift.OFF -> R.string.a11y_shift
                Shift.ONCE -> R.string.a11y_shift_on
                Shift.LOCKED -> R.string.a11y_caps_lock
            },
        )
        KeyType.BACKSPACE -> context.getString(R.string.a11y_delete)
        KeyType.SPACE -> context.getString(R.string.space)
        KeyType.SYMBOLS -> context.getString(R.string.a11y_symbols)
        KeyType.SYMBOLS_ALT -> context.getString(R.string.a11y_more_symbols)
        KeyType.LETTERS -> context.getString(R.string.a11y_letters)
        KeyType.EMOJI -> context.getString(R.string.a11y_emoji)
        KeyType.SWITCH_KEYBOARD -> context.getString(R.string.a11y_switch)
        KeyType.ENTER ->
            if (field.enter == EnterAction.NEWLINE) context.getString(R.string.a11y_enter) else label(key)
        KeyType.SPACER -> ""
    }

    /** Exposes each drawn key to screen readers as a button. */
    private inner class KeyAccessibility : ExploreByTouchHelper(this@KeyboardView) {
        override fun getVirtualViewAt(x: Float, y: Float): Int {
            val box = Geometry.hit(boxes, x, y) ?: return HOST_ID
            val index = boxes.indexOf(box)
            return if (index < 0 || box.key.type == KeyType.SPACER) HOST_ID else index
        }

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            boxes.forEachIndexed { index, box ->
                if (box.key.type != KeyType.SPACER) virtualViewIds.add(index)
            }
        }

        @Suppress("DEPRECATION")
        override fun onPopulateNodeForVirtualView(virtualViewId: Int, node: AccessibilityNodeInfoCompat) {
            val box = boxes.getOrNull(virtualViewId)
            node.className = "android.widget.Button"
            node.contentDescription = box?.let { describe(it.key) }.orEmpty()
            node.setBoundsInParent(
                if (box == null) {
                    Rect(0, 0, 1, 1)
                } else {
                    Rect(box.left.toInt(), box.top.toInt(), box.right.toInt(), box.bottom.toInt())
                },
            )
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
            if (box?.key?.type == KeyType.SWITCH_KEYBOARD || box?.key?.hold != null) {
                node.addAction(AccessibilityNodeInfoCompat.ACTION_LONG_CLICK)
            }
        }

        override fun onPerformActionForVirtualView(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
            val box = boxes.getOrNull(virtualViewId) ?: return false
            return when {
                action == AccessibilityNodeInfoCompat.ACTION_CLICK -> {
                    listener.onKey(box.key)
                    true
                }
                action == AccessibilityNodeInfoCompat.ACTION_LONG_CLICK &&
                    (box.key.type == KeyType.SWITCH_KEYBOARD || box.key.hold != null) -> {
                    listener.onLongPress(box.key)
                    true
                }
                else -> false
            }
        }
    }

    private fun stopRepeat() {
        removeCallbacks(repeatDelete)
        repeatPointer = -1
    }

    fun cancelTouches() {
        stopRepeat()
        removeCallbacks(longPress)
        pressed.clear()
        released.clear()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        cancelTouches()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val REPEAT_MS = 50L
        const val FADE_MS = 140f
        const val PRESS_SHRINK = 0.07f
    }
}
