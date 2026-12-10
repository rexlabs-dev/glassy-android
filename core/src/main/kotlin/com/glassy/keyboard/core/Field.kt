package com.glassy.keyboard.core

enum class FieldKind { TEXT, EMAIL, URL, NUMBER, PHONE, DATETIME }

enum class EnterAction { NEWLINE, GO, SEARCH, SEND, NEXT, DONE, PREVIOUS }

data class Field(val kind: FieldKind, val password: Boolean, val enter: EnterAction) {
    companion object {
        // Values of android.text.InputType and android.view.inputmethod.EditorInfo.
        private const val CLASS_MASK = 0x0f
        private const val VARIATION_MASK = 0xff0
        private const val CLASS_TEXT = 1
        private const val CLASS_NUMBER = 2
        private const val CLASS_PHONE = 3
        private const val CLASS_DATETIME = 4
        private const val FLAG_NO_ENTER_ACTION = 0x40000000
        private const val ACTION_MASK = 0xff

        fun from(inputType: Int, imeOptions: Int): Field {
            val variation = inputType and VARIATION_MASK
            val kind = when (inputType and CLASS_MASK) {
                CLASS_NUMBER -> FieldKind.NUMBER
                CLASS_PHONE -> FieldKind.PHONE
                CLASS_DATETIME -> FieldKind.DATETIME
                CLASS_TEXT -> when (variation) {
                    0x20, 0xd0 -> FieldKind.EMAIL
                    0x10 -> FieldKind.URL
                    else -> FieldKind.TEXT
                }
                else -> FieldKind.TEXT
            }
            val password = when (inputType and CLASS_MASK) {
                CLASS_TEXT -> variation == 0x80 || variation == 0x90 || variation == 0xe0
                CLASS_NUMBER -> variation == 0x10
                else -> false
            }
            val enter = if (imeOptions and FLAG_NO_ENTER_ACTION != 0) {
                EnterAction.NEWLINE
            } else {
                when (imeOptions and ACTION_MASK) {
                    2 -> EnterAction.GO
                    3 -> EnterAction.SEARCH
                    4 -> EnterAction.SEND
                    5 -> EnterAction.NEXT
                    6 -> EnterAction.DONE
                    7 -> EnterAction.PREVIOUS
                    else -> EnterAction.NEWLINE
                }
            }
            return Field(kind, password, enter)
        }
    }
}
