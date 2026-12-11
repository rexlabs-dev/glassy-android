package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorsTest {
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    @Test
    fun textContrastsWithTheColour() {
        assertEquals(Colors.DARK_TEXT, Colors.textOn(white))
        assertEquals(Colors.LIGHT_TEXT, Colors.textOn(black))
        assertEquals(Colors.LIGHT_TEXT, Colors.textOn(0xFF3E63DD.toInt()))
        assertEquals(Colors.DARK_TEXT, Colors.textOn(0xFFF5C518.toInt()))
    }

    @Test
    fun mixesAndKeepsAlpha() {
        assertEquals(127, Colors.red(Colors.mix(black, white, 0.5f)))
        assertEquals(0x80, Colors.alpha(Colors.mix(0x80000000.toInt(), white, 1f)))
        assertEquals(0xFF, Colors.red(Colors.mix(black, white, 1f)))
    }

    @Test
    fun shiftMovesAwayFromTheMiddle() {
        assertTrue(Colors.luminance(Colors.shift(0xFF202020.toInt(), 0.3f)) > Colors.luminance(0xFF202020.toInt()))
        assertTrue(Colors.luminance(Colors.shift(0xFFE0E0E0.toInt(), 0.3f)) < Colors.luminance(0xFFE0E0E0.toInt()))
    }

    @Test
    fun paletteIsOpaqueAndDistinct() {
        assertEquals(Colors.PALETTE.size, Colors.PALETTE.toSet().size)
        assertTrue(Colors.PALETTE.all { Colors.alpha(it) == 255 })
    }

    @Test
    fun keyShapeFallsBackToRounded() {
        assertEquals(KeyShape.ROUNDED, KeyShape.coerce(-1))
        assertEquals(KeyShape.ROUNDED, KeyShape.coerce(99))
        assertEquals(KeyShape.FLAT, KeyShape.coerce(KeyShape.FLAT))
    }
}
