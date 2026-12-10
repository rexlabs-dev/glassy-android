package com.glassy.keyboard.core

enum class Shift { OFF, ONCE, LOCKED }

/** Layer and shift state. Holds no typed text. */
class KeyboardState {
    var layer = Layer.LETTERS
        private set
    var shift = Shift.OFF
        private set
    private var lastShiftTap = NEVER

    fun reset(field: FieldKind) {
        layer = if (field == FieldKind.DATETIME) Layer.SYMBOLS else Layer.LETTERS
        shift = Shift.OFF
        lastShiftTap = NEVER
    }

    /** One tap shifts the next letter; a quick second tap locks capitals. */
    fun tapShift(timeMs: Long) {
        shift = when {
            shift == Shift.ONCE && timeMs - lastShiftTap <= DOUBLE_TAP_MS -> Shift.LOCKED
            shift == Shift.OFF -> Shift.ONCE
            else -> Shift.OFF
        }
        lastShiftTap = timeMs
    }

    /** Returns the text a character key produces and releases a one-time shift. */
    fun type(key: Key): String {
        val text = display(key)
        if (shift == Shift.ONCE && key.text.any { it.isLetter() }) shift = Shift.OFF
        return text
    }

    fun display(key: Key): String = if (shift == Shift.OFF) key.text else key.text.uppercase()

    fun show(target: Layer) {
        layer = target
    }

    private companion object {
        const val DOUBLE_TAP_MS = 350L
        const val NEVER = -10_000L
    }
}
