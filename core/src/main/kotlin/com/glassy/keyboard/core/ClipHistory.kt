package com.glassy.keyboard.core

data class Clip(val text: String, val time: Long, val pinned: Boolean = false)

/** Copied texts, newest first. Unpinned ones expire; the list is kept small. */
class ClipHistory private constructor(private val clips: MutableList<Clip>) {

    fun add(text: String, now: Long) {
        if (text.isBlank() || text.length > MAX_LENGTH) return
        val pinned = clips.any { it.text == text && it.pinned }
        clips.removeAll { it.text == text }
        clips.add(0, Clip(text, now, pinned))
        var unpinned = 0
        clips.removeAll { !it.pinned && ++unpinned > MAX_UNPINNED }
    }

    /** Pinned first, then newest. Drops expired entries. */
    fun visible(now: Long): List<Clip> {
        clips.removeAll { !it.pinned && now - it.time >= LIFETIME_MS }
        return clips.sortedByDescending { it.pinned }
    }

    fun togglePin(text: String, now: Long) {
        val index = clips.indexOfFirst { it.text == text }
        if (index < 0) return
        // Unpinning starts the lifetime again instead of deleting at once.
        clips[index] = clips[index].copy(pinned = !clips[index].pinned, time = now)
    }

    fun remove(text: String) {
        clips.removeAll { it.text == text }
    }

    fun clear() = clips.clear()

    fun serialize(): String = clips.joinToString("\n") {
        "${if (it.pinned) 1 else 0}\t${it.time}\t${escape(it.text)}"
    }

    companion object {
        const val MAX_UNPINNED = 20
        const val MAX_LENGTH = 5_000
        const val LIFETIME_MS = 60 * 60 * 1000L

        fun parse(saved: String): ClipHistory {
            val clips = saved.split('\n').mapNotNull { line ->
                val parts = line.split('\t')
                val time = parts.getOrNull(1)?.toLongOrNull()
                if (parts.size != 3 || time == null) null else Clip(unescape(parts[2]), time, parts[0] == "1")
            }
            return ClipHistory(clips.toMutableList())
        }

        private fun escape(text: String) =
            text.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r")

        private fun unescape(text: String) = buildString {
            var i = 0
            while (i < text.length) {
                var c = text[i++]
                if (c == '\\' && i < text.length) {
                    c = when (val next = text[i++]) {
                        'n' -> '\n'
                        't' -> '\t'
                        'r' -> '\r'
                        else -> next
                    }
                }
                append(c)
            }
        }
    }
}
