package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropTest {
    @Test
    fun fullViewOfAWidePictureUsesItsWholeHeight() {
        val r = Crop.rect(2000, 1000, 1.3f, 1f, 1000f, 500f)
        assertEquals(1000f, r.height, 0.01f)
        assertEquals(1300f, r.width, 0.01f)
    }

    @Test
    fun fullViewOfATallPictureUsesItsWholeWidth() {
        val r = Crop.rect(1000, 3000, 1.3f, 1f, 500f, 1500f)
        assertEquals(1000f, r.width, 0.01f)
        assertEquals(1000f / 1.3f, r.height, 0.01f)
    }

    @Test
    fun zoomShowsLessAndKeepsTheShape() {
        val full = Crop.rect(2000, 1000, 1.3f, 1f, 1000f, 500f)
        val zoomed = Crop.rect(2000, 1000, 1.3f, 2f, 1000f, 500f)
        assertEquals(full.width / 2, zoomed.width, 0.01f)
        assertEquals(full.width / full.height, zoomed.width / zoomed.height, 0.001f)
    }

    @Test
    fun theViewNeverLeavesThePicture() {
        for (cx in listOf(-500f, 0f, 1000f, 5000f)) for (cy in listOf(-500f, 500f, 5000f)) for (z in listOf(0.5f, 1f, 3f, 9f)) {
            val r = Crop.rect(2000, 1000, 1.3f, z, cx, cy)
            assertTrue(r.left >= -0.01f && r.top >= -0.01f && r.right <= 2000.01f && r.bottom <= 1000.01f)
        }
    }

    @Test
    fun zipEntryIsTheRegularFontOrTheFirstFont() {
        assertEquals("a/Foo-Regular.ttf", FontLimits.pickEntry(listOf("readme.txt", "a/Foo-Bold.ttf", "a/Foo-Regular.ttf")))
        assertEquals("Fancy.otf", FontLimits.pickEntry(listOf("__MACOSX/._Fancy.otf", "Fancy.otf", "license.txt")))
        assertEquals(null, FontLimits.pickEntry(listOf("readme.txt", "fonts/", "x/.hidden.ttf")))
    }

    @Test
    fun weightsSnapToStepsInsideTheRange() {
        assertEquals(500, FontLimits.weight(510f))
        assertEquals(300, FontLimits.weight(100f))
        assertEquals(900, FontLimits.weight(2000f))
        assertEquals(650, FontLimits.weight(640f))
    }
}
