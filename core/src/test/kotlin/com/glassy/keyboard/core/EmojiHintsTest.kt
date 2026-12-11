package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiHintsTest {
    private val hints = EmojiHints(
        listOf("😭=nangis,menangis,cry", "😢=sedih,sad", "😂=ngakak,lol", "🍚=nasi,makan", "🍽️=makan,dinner"),
    )

    @Test
    fun matchesAWholeWordInEitherLanguage() {
        assertEquals(listOf("😭"), hints.forWord("nangis"))
        assertEquals(listOf("😭"), hints.forWord("Cry"))
        assertEquals(listOf("🍚", "🍽️"), hints.forWord("makan"))
    }

    @Test
    fun matchesTheStartOfALongerKeyword() {
        assertEquals(listOf("😭"), hints.forWord("nang"))
        assertEquals(listOf("😭"), hints.forWord("menan"))
    }

    @Test
    fun shortOrUnknownWordsGiveNothing() {
        assertTrue(hints.forWord("na").isEmpty())
        assertTrue(hints.forWord("zzzz").isEmpty())
        assertTrue(hints.forWord("").isEmpty())
    }

    @Test
    fun aFinishedWordNeedsAnExactMatch() {
        assertTrue(hints.forWord("nang", prefix = false).isEmpty())
        assertEquals(listOf("😭"), hints.forWord("nangis", prefix = false))
    }

    @Test
    fun respectsTheLimit() {
        assertEquals(1, hints.forWord("makan", limit = 1).size)
    }

    @Test
    fun theBundledTableHasTheCommonCases() {
        val table = EmojiHints(File("../app/src/main/assets/emoji_words.txt").readLines())
        assertTrue("😭" in table.forWord("nangis"))
        assertTrue("😂" in table.forWord("ngakak"))
        assertTrue("🙏" in table.forWord("makasih"))
        assertTrue("❤️" in table.forWord("love"))
        assertTrue("🔥" in table.forWord("fire"))
        assertTrue(table.forWord("kucing").contains("🐱"))
    }
}
