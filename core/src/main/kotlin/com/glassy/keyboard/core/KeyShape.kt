package com.glassy.keyboard.core

/** The shapes a key can have. The number is what is saved in the settings. */
object KeyShape {
    const val ROUNDED = 0
    const val SQUARE = 1
    const val PILL = 2
    const val CHAMFER = 3
    const val FLAT = 4
    const val COUNT = 5

    fun coerce(value: Int) = if (value in 0 until COUNT) value else ROUNDED
}
