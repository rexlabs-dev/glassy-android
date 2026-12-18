package com.glassy.keyboard

import com.glassy.keyboard.core.Emoji
import com.glassy.keyboard.ime.EmojiArt
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every emoji the keyboard can show must have its picture, so none falls back to a different style. */
class EmojiArtFilesTest {
    private val folders = listOf("fluent", "twemoji").map { File("src/main/assets/$it") }
    private fun has(emoji: String) = folders.any { File(it, EmojiArt.fileName(emoji) + ".png").isFile }

    @Test
    fun namesFollowTheTwemojiRule() {
        assertEquals("1f600", EmojiArt.fileName("😀"))
        assertEquals("2764", EmojiArt.fileName("❤️"))
        assertEquals("1f1ee-1f1e9", EmojiArt.fileName("🇮🇩"))
    }

    @Test
    fun everyPanelEmojiHasAPicture() {
        val missing = Emoji.categories.flatten().filter { !has(it) }
        assertTrue("missing pictures: $missing", missing.isEmpty())
    }

    @Test
    fun everySuggestedEmojiHasAPicture() {
        val suggested = File("src/main/assets/emoji_words.txt").readLines().filter { '=' in it }.map { it.substringBefore('=') }
        val missing = suggested.filter { !has(it) }
        assertTrue("missing pictures: $missing", missing.isEmpty())
    }
}
