package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Test

class EmojiUsageTest {
    @Test
    fun mostUsedComesFirstAndSurvivesSaving() {
        val usage = EmojiUsage.parse("")
        repeat(2) { usage.record("🙏") }
        usage.record("👍")
        assertEquals(listOf("🙏", "👍"), usage.top(2))
        assertEquals(listOf("🙏", "👍"), EmojiUsage.parse(usage.serialize()).top(2))
        assertEquals(7, usage.top(7).distinct().size)
    }

    @Test
    fun typedTextIsNeverStored() {
        val usage = EmojiUsage.parse("secret 5")
        usage.record("password")
        usage.record("a")
        assertEquals("", usage.serialize())
    }
}
