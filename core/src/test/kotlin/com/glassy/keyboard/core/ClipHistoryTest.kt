package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipHistoryTest {
    private val hour = ClipHistory.LIFETIME_MS

    private fun texts(history: ClipHistory, now: Long) = history.visible(now).map { it.text }

    @Test
    fun newestFirstWithoutDuplicatesOrBlanks() {
        val history = ClipHistory.parse("")
        history.add("a", 1)
        history.add("b", 2)
        history.add("a", 3)
        history.add("  \n", 4)
        assertEquals(listOf("a", "b"), texts(history, 5))
    }

    @Test
    fun unpinnedExpireButPinnedStay() {
        val history = ClipHistory.parse("")
        history.add("keep", 0)
        history.add("drop", 0)
        history.togglePin("keep", 0)
        assertEquals(listOf("keep"), texts(history, hour))
        assertTrue("drop" !in history.serialize())
    }

    @Test
    fun listIsLimited() {
        val history = ClipHistory.parse("")
        history.add("pinned", 0)
        history.togglePin("pinned", 0)
        repeat(50) { history.add("n$it", 1) }
        assertEquals(ClipHistory.MAX_UNPINNED + 1, history.visible(2).size)
        history.add("x".repeat(ClipHistory.MAX_LENGTH + 1), 2)
        assertEquals(ClipHistory.MAX_UNPINNED + 1, history.visible(2).size)
    }

    @Test
    fun specialCharactersSurviveSaving() {
        val text = "line1\nline2\ttab \\n literal\r end\\"
        val history = ClipHistory.parse("")
        history.add(text, 1)
        assertEquals(listOf(text), texts(ClipHistory.parse(history.serialize()), 2))
        history.remove(text)
        assertEquals("", history.serialize())
    }
}
