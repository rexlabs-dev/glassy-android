package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    private fun text(rows: List<List<Key>>) =
        rows.flatten().filter { it.type == KeyType.CHARACTER }.joinToString("") { it.text }

    @Test
    fun numberRowIsOptional() {
        val plain = Layouts.rows(Layer.LETTERS, FieldKind.TEXT)
        val full = Layouts.rows(Layer.LETTERS, FieldKind.TEXT, numberRow = true)
        assertEquals(plain.size + 1, full.size)
        assertEquals("1234567890", text(listOf(full.first())))
    }

    @Test
    fun lettersAreQwerty() {
        assertTrue(text(Layouts.rows(Layer.LETTERS, FieldKind.TEXT)).startsWith("qwertyuiopasdfghjklzxcvbnm"))
    }

    @Test
    fun everyLayoutFitsInsideTheScreenWithoutOverlap() {
        for (layer in Layer.entries) for (field in FieldKind.entries) {
            val rows = Layouts.rows(layer, field)
            val boxes = Geometry.place(rows, 720f, 400f)
            var offset = 0
            for (row in rows) {
                val placed = boxes.subList(offset, offset + row.size)
                offset += row.size
                assertEquals(0f, placed.first().left, 0.01f)
                assertEquals(720f, placed.last().right, 0.01f)
                placed.zipWithNext { a, b -> assertEquals(a.right, b.left, 0.01f) }
            }
            assertTrue(boxes.all { it.top >= 0f && it.bottom <= 400.01f })
        }
    }

    @Test
    fun commaKeyOpensEmojiWhenHeld() {
        for (layer in Layer.entries) {
            val bottom = Layouts.rows(layer, FieldKind.TEXT).last()
            val comma = bottom.first { it.type == KeyType.CHARACTER && it.text == "," }
            assertEquals(KeyType.EMOJI, comma.hold)
            assertTrue("A separate emoji key is still there", bottom.none { it.type == KeyType.EMOJI })
            // The comma sits right after the ?123 / ABC key, before the globe.
            assertTrue(bottom.indexOf(comma) < bottom.indexOfFirst { it.type == KeyType.SWITCH_KEYBOARD })
        }
    }

    @Test
    fun everyLayoutCanLeaveTheKeyboardAndDelete() {
        for (layer in Layer.entries) for (field in FieldKind.entries) {
            val types = Layouts.rows(layer, field).flatten().map { it.type }
            assertTrue(KeyType.SWITCH_KEYBOARD in types)
            assertTrue(KeyType.BACKSPACE in types)
            assertTrue(KeyType.ENTER in types)
        }
    }

    @Test
    fun emailAndUrlGetTheirKeys() {
        assertTrue("@" in text(Layouts.rows(Layer.LETTERS, FieldKind.EMAIL)))
        assertTrue("/" in text(Layouts.rows(Layer.LETTERS, FieldKind.URL)))
    }

    @Test
    fun marginTouchGoesToNearestLetter() {
        val boxes = Geometry.place(Layouts.rows(Layer.LETTERS, FieldKind.TEXT), 1000f, 400f)
        assertEquals("a", Geometry.hit(boxes, 1f, 150f)?.key?.text)
        assertEquals("l", Geometry.hit(boxes, 999f, 150f)?.key?.text)
    }
}
