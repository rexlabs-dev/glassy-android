package com.glassy.keyboard.core

/** Offers completions and spelling fixes from a fixed word list. It learns and stores nothing. */
class Suggester(wordsByFrequency: List<String>) {
    private val rank = HashMap<String, Int>(wordsByFrequency.size * 2).apply {
        wordsByFrequency.forEachIndexed { index, word -> putIfAbsent(word, index) }
    }
    private val sorted = rank.keys.toTypedArray().apply { sort() }

    fun suggest(typed: String, limit: Int = 3): List<String> {
        if (typed.isEmpty() || typed.length > MAX_LENGTH) return emptyList()
        val lower = typed.lowercase()
        val fixes = if (lower in rank || lower.length < 3) emptyList() else corrections(lower).take(2)
        return (fixes + completions(lower, limit)).distinct().take(limit).map { matchCase(typed, it) }
    }

    private fun completions(prefix: String, limit: Int): List<String> {
        val found = sorted.binarySearch(prefix)
        var i = if (found >= 0) found + 1 else -found - 1
        val matches = ArrayList<String>()
        while (i < sorted.size && sorted[i].startsWith(prefix)) matches.add(sorted[i++])
        return matches.sortedBy { rank.getValue(it) }.take(limit)
    }

    /** Known words one slip away: a missing, extra, swapped or wrong letter. */
    private fun corrections(word: String): List<String> {
        // Lower is better: a hit on a neighbouring key counts as more likely.
        val best = HashMap<String, Int>()
        fun consider(candidate: String, likely: Boolean) {
            val position = rank[candidate] ?: return
            val score = if (likely) position / LIKELY_BOOST else position
            if (score < (best[candidate] ?: Int.MAX_VALUE)) best[candidate] = score
        }
        for (i in word.indices) {
            consider(word.removeRange(i, i + 1), false)
            if (i + 1 < word.length) {
                consider(word.substring(0, i) + word[i + 1] + word[i] + word.substring(i + 2), true)
            }
            for (c in 'a'..'z') {
                if (c != word[i]) consider(word.substring(0, i) + c + word.substring(i + 1), neighbours(word[i], c))
            }
        }
        for (i in 0..word.length) {
            for (c in 'a'..'z') consider(word.substring(0, i) + c + word.substring(i), false)
        }
        return best.keys.sortedBy { best.getValue(it) }
    }

    private fun matchCase(typed: String, word: String) = when {
        typed.length > 1 && typed.all { it.isUpperCase() } -> word.uppercase()
        typed.first().isUpperCase() -> word.replaceFirstChar { it.uppercase() }
        else -> word
    }

    companion object {
        private const val MAX_LENGTH = 24
        private const val LIKELY_BOOST = 8
        private val ROWS = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        private val OFFSET = listOf(0f, 0.5f, 1.5f)

        private fun neighbours(a: Char, b: Char): Boolean {
            fun place(c: Char): Pair<Int, Float>? {
                val row = ROWS.indexOfFirst { c in it }
                return if (row < 0) null else row to ROWS[row].indexOf(c) + OFFSET[row]
            }
            val first = place(a) ?: return false
            val second = place(b) ?: return false
            return kotlin.math.abs(first.first - second.first) <= 1 &&
                kotlin.math.abs(first.second - second.second) <= 1f
        }

        /** The word that ends at the cursor, or empty. */
        fun wordBeforeCursor(before: CharSequence): String {
            var start = before.length
            while (start > 0 && before[start - 1].isAsciiLetter()) start--
            // Part of something like "abc123" is not a word to correct.
            if (start > 0 && before[start - 1].isLetterOrDigit()) return ""
            return before.substring(start)
        }

        private fun Char.isAsciiLetter() = this in 'a'..'z' || this in 'A'..'Z'
    }
}
