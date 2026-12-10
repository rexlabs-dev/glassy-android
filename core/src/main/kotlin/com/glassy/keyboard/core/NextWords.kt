package com.glassy.keyboard.core

/**
 * Offers the word that usually comes next after a finished word, from a small fixed table built into
 * the app. It learns nothing from what is typed and stores nothing: the same word always gives the
 * same answer. Each line of the table is `word=next1,next2,next3`.
 */
class NextWords(lines: List<String>) {
    private val table: Map<String, List<String>> = buildMap {
        for (line in lines) {
            val parts = line.split('=', limit = 2)
            if (parts.size != 2) continue
            val word = parts[0].trim().lowercase()
            val next = parts[1].split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
            if (word.isNotEmpty() && next.isNotEmpty()) putIfAbsent(word, next)
        }
    }

    fun after(previous: String, limit: Int = 3): List<String> =
        if (previous.isEmpty()) emptyList() else table[previous.lowercase()].orEmpty().take(limit)

    companion object {
        /**
         * The finished word right before the cursor, when the text ends with exactly one space after it
         * (`"see you "` gives `you`). Anything else gives an empty string: still typing a word, two
         * spaces, punctuation, or a mix of letters and digits.
         */
        fun previousWord(before: CharSequence): String {
            if (before.isEmpty() || before.last() != ' ') return ""
            var end = before.length - 1
            if (end > 0 && before[end - 1] == ' ') return ""
            var start = end
            while (start > 0 && before[start - 1].let { it in 'a'..'z' || it in 'A'..'Z' }) start--
            if (start == end) return ""
            if (start > 0 && before[start - 1].isLetterOrDigit()) return ""
            return before.substring(start, end)
        }
    }
}
