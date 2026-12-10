package com.glassy.keyboard.core

import com.glassy.keyboard.core.SwitchMethod.NEXT
import com.glassy.keyboard.core.SwitchMethod.PICKER
import com.glassy.keyboard.core.SwitchMethod.PREVIOUS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardSwitchTest {
    private val calls = mutableListOf<SwitchMethod>()

    private fun direct(method: SwitchMethod, result: Boolean): () -> Boolean = {
        calls += method
        result
    }

    private val picker: () -> Unit = { calls += PICKER }

    @Test
    fun nextSucceedsAndNothingElseRuns() {
        val report = switchKeyboard(direct(NEXT, true), direct(PREVIOUS, true), picker)

        assertEquals(listOf(NEXT), calls)
        assertTrue(report.switched)
        assertFalse(report.pickerRequested)
    }

    @Test
    fun previousIsUsedWhenNextFails() {
        val report = switchKeyboard(direct(NEXT, false), direct(PREVIOUS, true), picker)

        assertEquals(listOf(NEXT, PREVIOUS), calls)
        assertTrue(report.switched)
        assertFalse(report.pickerRequested)
    }

    @Test
    fun pickerIsRequestedWhenBothDirectSwitchesFail() {
        val report = switchKeyboard(direct(NEXT, false), direct(PREVIOUS, false), picker)

        assertEquals(listOf(NEXT, PREVIOUS, PICKER), calls)
        assertFalse(report.switched)
        assertTrue(report.pickerRequested)
    }

    @Test
    fun olderAndroidGoesStraightToThePicker() {
        val report = switchKeyboard(next = null, previous = null, picker = picker)

        assertEquals(listOf(PICKER), calls)
        assertFalse(report.switched)
        assertTrue(report.pickerRequested)
    }

    @Test
    fun exceptionFromNextFallsThroughToPrevious() {
        val report = switchKeyboard({ error("vendor failure") }, direct(PREVIOUS, true), picker)

        assertEquals(listOf(PREVIOUS), calls)
        assertEquals(SwitchAttempt(NEXT, false), report.attempts.first())
        assertTrue(report.switched)
    }

    @Test
    fun failureEverywhereIsReportedWithoutCrashing() {
        val report = switchKeyboard(direct(NEXT, false), direct(PREVIOUS, false)) { error("no picker") }

        assertFalse(report.switched)
        assertFalse(report.pickerRequested)
        assertEquals(listOf(NEXT, PREVIOUS, PICKER), report.attempts.map { it.method })
    }
}
