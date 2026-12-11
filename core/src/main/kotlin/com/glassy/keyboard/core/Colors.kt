package com.glassy.keyboard.core

/** Small colour helpers on ARGB integers, kept free of Android classes so they can be tested. */
object Colors {
    /** The choices offered for the keyboard and key colours. */
    val PALETTE: List<Int> = listOf(
        0xFFE5484D.toInt(), 0xFFF76B15.toInt(), 0xFFF5C518.toInt(), 0xFF30A46C.toInt(),
        0xFF12A594.toInt(), 0xFF3E63DD.toInt(), 0xFF8E4EC6.toInt(), 0xFFE93D82.toInt(),
        0xFFA18072.toInt(), 0xFF8B8D98.toInt(), 0xFFF4F5F8.toInt(), 0xFF1B1B1F.toInt(),
    )

    fun alpha(color: Int) = color ushr 24 and 0xFF
    fun red(color: Int) = color shr 16 and 0xFF
    fun green(color: Int) = color shr 8 and 0xFF
    fun blue(color: Int) = color and 0xFF

    fun argb(a: Int, r: Int, g: Int, b: Int) =
        (a.coerceIn(0, 255) shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    fun withAlpha(color: Int, a: Int) = (color and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    /** [amount] of [other] mixed into [color]; the result keeps the alpha of [color]. */
    fun mix(color: Int, other: Int, amount: Float): Int {
        val t = amount.coerceIn(0f, 1f)
        fun channel(a: Int, b: Int) = (a + (b - a) * t).toInt()
        return argb(
            alpha(color),
            channel(red(color), red(other)),
            channel(green(color), green(other)),
            channel(blue(color), blue(other)),
        )
    }

    /** Perceived brightness from 0 (black) to 1 (white). */
    fun luminance(color: Int): Float =
        (0.299f * red(color) + 0.587f * green(color) + 0.114f * blue(color)) / 255f

    const val DARK_TEXT = 0xFF15161A.toInt()
    const val LIGHT_TEXT = 0xFFFFFFFF.toInt()

    /** Dark text on light colours and light text on dark ones. */
    fun textOn(color: Int) = if (luminance(color) > 0.58f) DARK_TEXT else LIGHT_TEXT

    /** A shade that stands out a little from [color]: lighter when it is dark, darker when it is light. */
    fun shift(color: Int, amount: Float) =
        mix(color, if (luminance(color) > 0.5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), amount)
}
