package com.glassy.keyboard.ime

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.glassy.keyboard.R

/** The strip above the keys: clipboard on the left, frequent emoji, voice typing on the right. */
@SuppressLint("ViewConstructor")
class TopBar(
    context: Context,
    private val onEmoji: (String) -> Unit,
    private val onSuggestion: (String) -> Unit,
    onVoice: () -> Unit,
    onClipboard: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val emojiRow = LinearLayout(context)
    // A long list of suggestions can be swiped sideways.
    private val scroller = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        isFillViewport = true
        overScrollMode = View.OVER_SCROLL_NEVER
        addView(emojiRow, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }
    private var frequent: List<String> = emptyList()
    private var emoji: List<String> = emptyList()
    private var words: List<String> = emptyList()
    private val clipboard = IconButton(context, KeyIcons.clipboard).apply {
        contentDescription = context.getString(R.string.clipboard_title)
        isClickable = true
        setOnClickListener { onClipboard() }
    }
    private val mic = IconButton(context, KeyIcons.microphone).apply {
        contentDescription = context.getString(R.string.a11y_voice)
        isClickable = true
        setOnClickListener { onVoice() }
    }

    init {
        addView(clipboard, LayoutParams((52 * density).toInt(), LayoutParams.MATCH_PARENT))
        addView(scroller, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(mic, LayoutParams((52 * density).toInt(), LayoutParams.MATCH_PARENT))
    }

    fun show(emoji: List<String>, voice: Boolean, clips: Boolean) {
        clipboard.visibility = if (clips) View.VISIBLE else View.INVISIBLE
        mic.visibility = if (voice) View.VISIBLE else View.INVISIBLE
        frequent = emoji
        this.emoji = emptyList()
        words = emptyList()
        fill()
    }

    /** Emoji for the word and then words take the place of the usual emoji while there is something to suggest. */
    fun suggest(hints: List<String>, suggestions: List<String>) {
        if (hints == emoji && suggestions == words) return
        emoji = hints
        words = suggestions
        fill()
    }

    private fun fill() {
        emojiRow.removeAllViews()
        scroller.scrollTo(0, 0)
        val suggesting = emoji.isNotEmpty() || words.isNotEmpty()
        val items = if (suggesting) emoji.map { it to true } + words.map { it to false } else frequent.map { it to true }
        // Up to three share the width; more than that sit side by side and can be swiped.
        val crowded = suggesting && items.size > 3
        for ((value, isEmoji) in items) {
            val view = TextView(context).apply {
                text = if (isEmoji) EmojiArt.text(context, value, (26 * density).toInt()) else value
                gravity = Gravity.CENTER
                maxLines = 1
                setTextColor(context.getColor(R.color.pane_text))
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (isEmoji) 22f else 17f)
                if (crowded) {
                    setPadding((14 * density).toInt(), 0, (14 * density).toInt(), 0)
                    minWidth = (56 * density).toInt()
                }
                setOnClickListener { if (isEmoji) onEmoji(value) else onSuggestion(value) }
            }
            emojiRow.addView(
                view,
                if (crowded) LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
                else LayoutParams(0, LayoutParams.MATCH_PARENT, 1f),
            )
        }
    }

    private class IconButton(context: Context, private val icon: Path) : View(context) {
        private val density = resources.displayMetrics.density
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.pane_card) }
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = context.getColor(R.color.pane_text)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            val unit = 22 * density / 24f
            canvas.drawCircle(width / 2f, height / 2f, 18 * density, fill)
            canvas.translate(width / 2f - 12 * unit, height / 2f - 12 * unit)
            canvas.scale(unit, unit)
            canvas.drawPath(icon, line)
        }
    }
}
