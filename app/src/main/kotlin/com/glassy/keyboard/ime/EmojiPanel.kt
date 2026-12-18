package com.glassy.keyboard.ime

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView
import com.glassy.keyboard.R
import com.glassy.keyboard.core.Emoji

/** Scrollable emoji grid with categories. No search and no stored "recently used" list. */
@SuppressLint("ViewConstructor")
class EmojiPanel(
    context: Context,
    height: Int,
    onEmoji: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val glyphs = Paint()

    // Leave out emoji this phone's font cannot draw.
    private val categories = Emoji.categories.map { list -> list.filter { EmojiArt.has(context, it) || glyphs.hasGlyph(it) } }
    private var shown = categories.first()

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val cell = convertView as? TextView ?: label("", 26f).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (44 * density).toInt())
            }
            cell.text = EmojiArt.text(context, shown[position], (28 * density).toInt())
            return cell
        }
    }

    init {
        orientation = VERTICAL
        val grid = GridView(context).apply {
            numColumns = GridView.AUTO_FIT
            columnWidth = (44 * density).toInt()
            adapter = this@EmojiPanel.adapter
            setOnItemClickListener { _, _, position, _ -> onEmoji(shown[position]) }
        }
        addView(grid, LayoutParams(LayoutParams.MATCH_PARENT, height - (44 * density).toInt()))

        val bar = LinearLayout(context)
        fun button(text: String, description: Int, emojiSizeDp: Float? = null, action: () -> Unit) {
            val view = label(text, 18f).apply {
                if (emojiSizeDp != null) this.text = EmojiArt.text(context, text, (emojiSizeDp * density).toInt())
                contentDescription = context.getString(description)
                setOnClickListener { action() }
            }
            bar.addView(view, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        button("ABC", R.string.a11y_letters, action = onClose)
        val names = listOf(
            R.string.emoji_smileys,
            R.string.emoji_gestures,
            R.string.emoji_animals,
            R.string.emoji_food,
            R.string.emoji_activities,
        )
        categories.forEachIndexed { index, list ->
            button(list.first(), names[index], 20f) {
                shown = list
                adapter.notifyDataSetChanged()
                grid.setSelection(0)
            }
        }
        button("⌫", R.string.a11y_delete, action = onBackspace)
        addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, (44 * density).toInt()))
    }

    private fun label(value: String, sizeDp: Float) = TextView(context).apply {
        text = value
        gravity = Gravity.CENTER
        setTextColor(context.getColor(R.color.pane_text))
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, sizeDp)
    }
}
