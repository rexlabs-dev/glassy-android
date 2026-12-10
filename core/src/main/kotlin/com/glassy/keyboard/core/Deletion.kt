package com.glassy.keyboard.core

/** How many UTF-16 units one Backspace should remove, so emoji are never cut in half. */
object Deletion {
    private const val ZWJ = 0x200D

    fun lengthBeforeCursor(before: CharSequence): Int {
        if (before.isEmpty()) return 0
        if (before.endsWith("\r\n")) return 2
        var start = clusterStart(before, before.length)
        // Joined emoji such as families: keep consuming across zero-width joiners.
        while (start > 1 && before[start - 1].code == ZWJ) {
            start = clusterStart(before, start - 1)
        }
        return before.length - start
    }

    private fun clusterStart(text: CharSequence, end: Int): Int {
        var index = end
        var code = Character.codePointBefore(text, index)
        index -= Character.charCount(code)
        // Marks that attach to the character before them.
        while (index > 0 && isAttached(code)) {
            code = Character.codePointBefore(text, index)
            index -= Character.charCount(code)
        }
        // Flags are pairs of regional indicators; count the run to find the pair boundary.
        if (isRegional(code)) {
            var count = 0
            var probe = index
            while (probe > 0 && isRegional(Character.codePointBefore(text, probe))) {
                probe -= 2
                count++
            }
            if (count % 2 == 1) index -= 2
        }
        return index
    }

    private fun isRegional(code: Int) = code in 0x1F1E6..0x1F1FF

    private fun isAttached(code: Int): Boolean {
        val type = Character.getType(code).toByte()
        return code in 0xFE00..0xFE0F || code in 0x1F3FB..0x1F3FF || code in 0xE0020..0xE007F ||
            type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK ||
            type == Character.COMBINING_SPACING_MARK
    }
}
