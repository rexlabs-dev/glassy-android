package com.glassy.keyboard.core

/** Limits for an imported keyboard font file. */
object FontLimits {
    const val MAX_BYTES = 3L * 1024 * 1024
    const val MIN_WEIGHT = 300
    const val MAX_WEIGHT = 900
    const val DEFAULT_WEIGHT = 500

    /** Rounds a slider value to a weight step of 50 inside the allowed range. */
    fun weight(value: Float): Int = (Math.round(value / 50f) * 50).coerceIn(MIN_WEIGHT, MAX_WEIGHT)

    /** At most this many entries of a downloaded .zip are looked at. */
    const val MAX_ZIP_ENTRIES = 100

    /**
     * Which file inside a downloaded font .zip to use: the first .ttf or .otf, preferring a "regular"
     * one. Folders, macOS leftovers and hidden files are ignored. Null if there is none.
     */
    fun pickEntry(names: List<String>): String? {
        val fonts = names.filter { name ->
            val lower = name.lowercase()
            !lower.endsWith("/") && !lower.startsWith("__macosx") && !lower.substringAfterLast('/').startsWith(".") &&
                (lower.endsWith(".ttf") || lower.endsWith(".otf"))
        }
        return fonts.firstOrNull { it.lowercase().contains("regular") } ?: fonts.firstOrNull()
    }

    /** Heavy weights get slightly thicker symbol strokes. */
    fun isHeavy(weight: Int) = weight >= 600
}
