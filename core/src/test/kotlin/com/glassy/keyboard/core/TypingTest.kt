package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingTest {
    private val a = Key(KeyType.CHARACTER, "a")

    @Test
    fun singleShiftCapitalizesOneLetter() {
        val state = KeyboardState()
        state.tapShift(1_000)
        assertEquals("A", state.type(a))
        assertEquals("a", state.type(a))
    }

    @Test
    fun doubleTapLocksAndThirdTapUnlocks() {
        val state = KeyboardState()
        state.tapShift(1_000)
        state.tapShift(1_200)
        assertEquals(Shift.LOCKED, state.shift)
        assertEquals("A", state.type(a))
        assertEquals("A", state.type(a))
        state.tapShift(5_000)
        assertEquals(Shift.OFF, state.shift)
    }

    @Test
    fun slowSecondTapTurnsShiftOff() {
        val state = KeyboardState()
        state.tapShift(1_000)
        state.tapShift(2_000)
        assertEquals(Shift.OFF, state.shift)
    }

    @Test
    fun fieldTypesAreRecognised() {
        assertEquals(FieldKind.EMAIL, Field.from(0x21, 0).kind)
        assertEquals(FieldKind.URL, Field.from(0x11, 0).kind)
        assertEquals(FieldKind.NUMBER, Field.from(0x2, 0).kind)
        assertEquals(FieldKind.PHONE, Field.from(0x3, 0).kind)
        assertTrue(Field.from(0x81, 0).password)
        assertTrue(Field.from(0x12, 0).password)
        assertFalse(Field.from(0x1, 0).password)
    }

    @Test
    fun enterFollowsTheEditorAction() {
        assertEquals(EnterAction.SEARCH, Field.from(1, 3).enter)
        assertEquals(EnterAction.SEND, Field.from(1, 4).enter)
        assertEquals(EnterAction.NEWLINE, Field.from(1, 4 or 0x40000000).enter)
        assertEquals(EnterAction.NEWLINE, Field.from(1, 0).enter)
    }

    @Test
    fun backspaceRemovesWholeCharacters() {
        assertEquals(0, Deletion.lengthBeforeCursor(""))
        assertEquals(1, Deletion.lengthBeforeCursor("ab"))
        for (cluster in listOf("😀", "👍🏽", "❤️", "👨‍👩‍👧", "🇮🇩", "é", "1️⃣")) {
            assertEquals(cluster, cluster.length, Deletion.lengthBeforeCursor("x$cluster"))
        }
        assertEquals(4, Deletion.lengthBeforeCursor("🇮🇩🇮🇩"))
    }
}
