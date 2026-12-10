package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggesterTest {
    private val suggester = Suggester(listOf("yang", "saya", "sudah", "sama", "makan", "the", "sayang"))

    @Test
    fun completesByFrequency() {
        assertEquals(listOf("saya", "sama", "sayang"), suggester.suggest("sa"))
        assertEquals(listOf("sayang"), suggester.suggest("saya"))
    }

    @Test
    fun fixesOneSlip() {
        assertEquals("yang", suggester.suggest("yamg").first())
        assertEquals("sudah", suggester.suggest("sduah").first())
        assertEquals("makan", suggester.suggest("makn").first())
        assertEquals("the", suggester.suggest("thhe").first())
    }

    @Test
    fun keepsCapitals() {
        assertEquals("Yang", suggester.suggest("Yamg").first())
        assertEquals("YANG", suggester.suggest("YAMG").first())
    }

    @Test
    fun nothingForEmptyOrNonsense() {
        assertTrue(suggester.suggest("").isEmpty())
        assertTrue(suggester.suggest("qqqqqq").isEmpty())
    }

    @Test
    fun findsTheWordAtTheCursor() {
        assertEquals("mak", Suggester.wordBeforeCursor("saya mak"))
        assertEquals("", Suggester.wordBeforeCursor("saya "))
        assertEquals("", Suggester.wordBeforeCursor("abc1de"))
    }
}
