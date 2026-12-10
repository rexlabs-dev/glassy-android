package com.glassy.keyboard.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurTest {
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    @Test
    fun flatColourAndZeroRadiusDoNotChange() {
        val flat = IntArray(20) { 0xFF336699.toInt() }
        Blur.box(flat, 5, 4, 3)
        assertArrayEquals(IntArray(20) { 0xFF336699.toInt() }, flat)
        val dot = IntArray(9) { if (it == 4) white else black }
        val copy = dot.copyOf()
        Blur.box(dot, 3, 3, 0)
        assertArrayEquals(copy, dot)
    }

    @Test
    fun aBrightPixelSpreadsToItsNeighbours() {
        val pixels = IntArray(25) { if (it == 12) white else black }
        Blur.box(pixels, 5, 5, 1, passes = 1)
        assertTrue(pixels[12] and 0xFF < 255)
        assertTrue(pixels[11] and 0xFF > 0)
        assertTrue(pixels[7] and 0xFF > 0)
        assertTrue(pixels[0] == black)
    }
}
