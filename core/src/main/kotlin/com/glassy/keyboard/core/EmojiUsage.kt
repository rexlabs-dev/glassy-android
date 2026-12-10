package com.glassy.keyboard.core

/** Counts which emoji are used, for the bar above the keys. It holds emoji only, never text. */
class EmojiUsage private constructor(private val counts: LinkedHashMap<String, Int>) {

    fun record(emoji: String) {
        if (emoji !in KNOWN) return
        // Re-insert so that the latest use wins a tie.
        counts[emoji] = (counts.remove(emoji) ?: 0) + 1
    }

    /** Most used first, then filled up with common ones. */
    fun top(size: Int): List<String> {
        val used = counts.entries.reversed().sortedByDescending { it.value }.map { it.key }
        return (used + DEFAULTS).distinct().take(size)
    }

    fun serialize(): String = counts.entries.joinToString("\n") { "${it.key} ${it.value}" }

    companion object {
        private val DEFAULTS = listOf("😂", "❤️", "👍", "🙏", "😭", "😘", "🥺")
        private val KNOWN by lazy { (Emoji.categories.flatten() + DEFAULTS).toSet() }

        fun parse(saved: String): EmojiUsage {
            val counts = LinkedHashMap<String, Int>()
            for (line in saved.lines()) {
                val emoji = line.substringBefore(' ')
                val count = line.substringAfter(' ', "").toIntOrNull()
                if (count != null && count > 0 && emoji in KNOWN) counts[emoji] = count
            }
            return EmojiUsage(counts)
        }
    }
}
