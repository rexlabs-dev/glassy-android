package com.glassy.keyboard

import com.glassy.keyboard.core.Emoji
import com.glassy.keyboard.ime.Twemoji
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every emoji the keyboard can show must have its Twemoji picture, so none falls back to a different style. */
class TwemojiFilesTest {
    private val folder = File("src/main/assets/twemoji")

    @Test
    fun namesFollowTheTwemojiRule() {
        assertEquals("1f600", Twemoji.fileName("😀"))
        assertEquals("2764", Twemoji.fileName("❤️"))
        assertEquals("1f1ee-1f1e9", Twemoji.fileName("🇮🇩"))
    }

    @Test
    fun everyPanelEmojiHasAPicture() {
        val missing = Emoji.categories.flatten().filter { !File(folder, Twemoji.fileName(it) + ".png").isFile }
        assertTrue("missing pictures: $missing", missing.isEmpty())
    }

    @Test
    fun everySuggestedEmojiHasAPicture() {
        val suggested = File("src/main/assets/emoji_words.txt").readLines().filter { '=' in it }.map { it.substringBefore('=') }
        val missing = suggested.filter { !File(folder, Twemoji.fileName(it) + ".png").isFile }
        assertTrue("missing pictures: $missing", missing.isEmpty())
    }
}
