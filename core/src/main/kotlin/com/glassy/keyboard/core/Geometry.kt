package com.glassy.keyboard.core

/** Touch area of one key in pixels. Neighbouring areas touch; drawing adds the gaps. */
data class KeyBox(val key: Key, val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX get() = (left + right) / 2
    val centerY get() = (top + bottom) / 2
}

object Geometry {
    /** Every row is stretched to exactly [width], so keys can never leave the screen. */
    fun place(rows: List<List<Key>>, width: Float, height: Float): List<KeyBox> {
        val rowHeight = height / rows.size
        return rows.flatMapIndexed { index, row ->
            val total = row.sumOf { it.weight.toDouble() }.toFloat()
            var used = 0f
            row.map { key ->
                val left = width * used / total
                used += key.weight
                KeyBox(key, left, rowHeight * index, width * used / total, rowHeight * (index + 1))
            }
        }
    }

    /** The key under a touch. Touches on the side margins go to the nearest key in that row. */
    fun hit(boxes: List<KeyBox>, x: Float, y: Float): KeyBox? =
        boxes.filter { it.key.type != KeyType.SPACER && y >= it.top && y < it.bottom }
            .minByOrNull { maxOf(it.left - x, x - it.right, 0f) }
}
