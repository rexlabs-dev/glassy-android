package com.glassy.keyboard.core

/**
 * Offers emoji for a word, from a small fixed table built into the app. It learns nothing from what is
 * typed and stores nothing: the same word always gives the same answer. Each line of the table is
 * `emoji=word1,word2,...` and may list Indonesian and English words.
 */
class EmojiHints(lines: List<String>) {
    private val exact = HashMap<String, MutableList<String>>()
    private val keywords = ArrayList<Pair<String, String>>()

    init {
        for (line in lines) {
            val at = line.indexOf('=')
            if (at <= 0) continue
            val emoji = line.substring(0, at).trim()
            if (emoji.isEmpty()) continue
            for (word in line.substring(at + 1).split(',')) {
                val key = word.trim().lowercase()
                if (key.isEmpty()) continue
                val list = exact.getOrPut(key) { ArrayList() }
                if (emoji !in list) list.add(emoji)
                keywords.add(key to emoji)
            }
        }
    }

    /**
     * Emoji for [typed]. A whole word matches exactly; a word of at least [MIN_PREFIX] letters
     * also matches the start of a longer keyword (`nang` finds the emoji for `nangis`).
     */
    fun forWord(typed: String, limit: Int = 3, prefix: Boolean = true): List<String> {
        val word = typed.trim().lowercase()
        if (word.length < 2 || word.length > MAX_LENGTH) return emptyList()
        val found = LinkedHashSet<String>()
        exact[word]?.let(found::addAll)
        if (prefix && word.length >= MIN_PREFIX && found.size < limit) {
            for ((key, emoji) in keywords) {
                if (key.length > word.length && key.startsWith(word)) found.add(emoji)
                if (found.size >= limit) break
            }
        }
        return found.take(limit)
    }

    companion object {
        const val MIN_PREFIX = 3
        private const val MAX_LENGTH = 24
    }
}
