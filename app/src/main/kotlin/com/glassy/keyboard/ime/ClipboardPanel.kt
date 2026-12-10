package com.glassy.keyboard.ime

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.glassy.keyboard.R

/** Shows the saved copies. Tapping one pastes it. */
@SuppressLint("ViewConstructor")
class ClipboardPanel(
    context: Context,
    private val store: ClipStore,
    private val onPaste: (String) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density

    init {
        orientation = VERTICAL
        build()
    }

    private fun build() {
        removeAllViews()
        val header = LinearLayout(context)
        header.addView(chip(R.string.a11y_letters, "ABC", onClose))
        header.addView(label(context.getString(R.string.clipboard_title), 17f), LayoutParams(0, px(44), 1f))
        if (store.enabled) {
            header.addView(
                chip(R.string.clipboard_off, context.getString(R.string.clipboard_off)) {
                    store.disable()
                    build()
                },
            )
        }
        addView(header)

        val clips = if (store.enabled) store.clips() else emptyList()
        if (clips.isEmpty()) {
            val message = if (store.enabled) R.string.clipboard_empty else R.string.clipboard_explain
            addView(label(context.getString(message), 15f).apply { setPadding(px(20), px(16), px(20), px(16)) })
            if (!store.enabled) {
                val on = chip(R.string.clipboard_on, context.getString(R.string.clipboard_on)) {
                    store.enable()
                    build()
                }
                addView(on, LayoutParams(LayoutParams.WRAP_CONTENT, px(44)).apply { gravity = Gravity.CENTER })
            }
            return
        }

        val list = LinearLayout(context).apply { orientation = VERTICAL }
        for (clip in clips) {
            val row = LinearLayout(context).apply { background = card() }
            val text = label(clip.text.take(PREVIEW), 15f).apply {
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(px(14), px(6), px(8), px(6))
                setOnClickListener { onPaste(clip.text) }
            }
            row.addView(text, LayoutParams(0, px(54), 1f))
            val pin = if (clip.pinned) R.string.clipboard_unpin else R.string.clipboard_pin
            row.addView(
                chip(pin, context.getString(pin)) {
                    store.togglePin(clip.text)
                    build()
                },
            )
            row.addView(
                chip(R.string.a11y_delete, "✕") {
                    store.remove(clip.text)
                    build()
                },
            )
            list.addView(
                row,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(px(8), px(3), px(8), px(3))
                },
            )
        }
        addView(ScrollView(context).apply { addView(list) }, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    private fun card() = GradientDrawable().apply {
        setColor(context.getColor(R.color.pane_card))
        cornerRadius = 14 * density
    }

    private fun chip(description: Int, text: String, action: () -> Unit) = label(text, 14f).apply {
        contentDescription = context.getString(description)
        minWidth = px(52)
        minHeight = px(44)
        setPadding(px(10), 0, px(10), 0)
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Float) = TextView(context).apply {
        text = value
        gravity = Gravity.CENTER
        setTextColor(context.getColor(R.color.pane_text))
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, size)
    }

    private fun px(dp: Int) = (dp * density).toInt()

    private companion object {
        const val PREVIEW = 200
    }
}
