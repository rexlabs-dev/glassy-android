package com.glassy.keyboard.core

import org.junit.Test
import org.junit.Assert.assertEquals

class NextWordsTest {
    private val words = NextWords(
        listOf("terima=kasih,banyak", "Good=morning,night,luck,job", "broken line", "=x", "empty="),
    )

    @Test
    fun givesTheNextWordsInOrderAndIgnoresCase() {
        assertEquals(listOf("kasih", "banyak"), words.after("Terima"))
        assertEquals(listOf("morning", "night", "luck"), words.after("good"))
        assertEquals(listOf("morning"), words.after("good", limit = 1))
    }

    @Test
    fun unknownOrBadEntriesGiveNothing() {
        assertEquals(emptyList<String>(), words.after("zzz"))
        assertEquals(emptyList<String>(), words.after(""))
        assertEquals(emptyList<String>(), words.after("empty"))
        assertEquals(emptyList<String>(), words.after("broken"))
    }

    @Test
    fun findsTheFinishedWordBeforeTheCursor() {
        assertEquals("you", NextWords.previousWord("see you "))
        assertEquals("Halo", NextWords.previousWord("Halo "))
        assertEquals("aku", NextWords.previousWord("a. aku "))
    }

    @Test
    fun staysQuietWhenNothingIsFinished() {
        assertEquals("", NextWords.previousWord(""))
        assertEquals("", NextWords.previousWord("halo"))
        assertEquals("", NextWords.previousWord("halo  "))
        assertEquals("", NextWords.previousWord("halo, "))
        assertEquals("", NextWords.previousWord("abc123 "))
        assertEquals("", NextWords.previousWord("123 "))
        assertEquals("", NextWords.previousWord(" "))
    }
}
