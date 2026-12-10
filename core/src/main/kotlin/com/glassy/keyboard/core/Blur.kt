package com.glassy.keyboard.core

/** A small box blur for the keyboard wallpaper. Pixels are opaque ARGB values. */
object Blur {
    fun box(pixels: IntArray, width: Int, height: Int, radius: Int, passes: Int = 3) {
        if (radius <= 0 || width <= 0 || height <= 0) return
        val line = IntArray(maxOf(width, height))
        repeat(passes) {
            for (y in 0 until height) smooth(pixels, y * width, 1, width, radius, line)
            for (x in 0 until width) smooth(pixels, x, width, height, radius, line)
        }
    }

    // Running average along one row or column; the edge pixel repeats beyond the ends.
    private fun smooth(pixels: IntArray, start: Int, step: Int, count: Int, radius: Int, line: IntArray) {
        for (i in 0 until count) line[i] = pixels[start + i * step]
        var red = 0
        var green = 0
        var blue = 0
        for (i in -radius..radius) {
            val c = line[i.coerceIn(0, count - 1)]
            red += c shr 16 and 0xFF
            green += c shr 8 and 0xFF
            blue += c and 0xFF
        }
        val size = radius * 2 + 1
        for (i in 0 until count) {
            pixels[start + i * step] =
                (0xFF shl 24) or (red / size shl 16) or (green / size shl 8) or (blue / size)
            val gone = line[(i - radius).coerceIn(0, count - 1)]
            val next = line[(i + radius + 1).coerceIn(0, count - 1)]
            red += (next shr 16 and 0xFF) - (gone shr 16 and 0xFF)
            green += (next shr 8 and 0xFF) - (gone shr 8 and 0xFF)
            blue += (next and 0xFF) - (gone and 0xFF)
        }
    }
}
