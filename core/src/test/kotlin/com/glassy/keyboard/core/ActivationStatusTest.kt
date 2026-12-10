package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ActivationStatusTest {
    @Test
    fun notEnabled() {
        assertEquals(ActivationStatus.NOT_ENABLED, ActivationStatus.from(enabled = false, selected = false))
    }

    @Test
    fun enabledButNotSelected() {
        assertEquals(ActivationStatus.ENABLED, ActivationStatus.from(enabled = true, selected = false))
    }

    @Test
    fun enabledAndSelected() {
        assertEquals(ActivationStatus.SELECTED, ActivationStatus.from(enabled = true, selected = true))
    }

    @Test
    fun staleSelectionOfDisabledKeyboardCountsAsNotEnabled() {
        assertEquals(ActivationStatus.NOT_ENABLED, ActivationStatus.from(enabled = false, selected = true))
    }
}
