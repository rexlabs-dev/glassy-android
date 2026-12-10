package com.glassy.keyboard.core

enum class KeyType { CHARACTER, SHIFT, BACKSPACE, SPACE, ENTER, SYMBOLS, SYMBOLS_ALT, LETTERS, EMOJI, SWITCH_KEYBOARD, SPACER }

/**
 * One key. [weight] is its width in tenths of a full letter row. [hold] is what pressing and
 * holding the key does instead of typing it, if anything.
 */
data class Key(val type: KeyType, val text: String = "", val weight: Float = 1f, val hold: KeyType? = null)

enum class Layer { LETTERS, SYMBOLS, SYMBOLS_ALT }

object Layouts {
    private fun chars(s: String) = s.map { Key(KeyType.CHARACTER, it.toString()) }
    private fun key(type: KeyType, weight: Float = 1f) = Key(type, weight = weight)
    private fun spacer(weight: Float) = Key(KeyType.SPACER, weight = weight)

    /** [numberRow] adds 1 to 0 above the letters. */
    fun rows(
        layer: Layer,
        field: FieldKind,
        numberRow: Boolean = false,
    ): List<List<Key>> = when {
        field == FieldKind.NUMBER -> pad("-", ".", ",")
        field == FieldKind.PHONE -> pad("+", "*", "#")
        layer == Layer.LETTERS -> listOfNotNull(
            if (numberRow) chars("1234567890") else null,
            chars("qwertyuiop"),
            listOf(spacer(0.5f)) + chars("asdfghjkl") + spacer(0.5f),
            listOf(key(KeyType.SHIFT, 1.5f)) + chars("zxcvbnm") + key(KeyType.BACKSPACE, 1.5f),
            bottomRow(key(KeyType.SYMBOLS, 1.5f), field),
        )
        layer == Layer.SYMBOLS -> listOf(
            chars("1234567890"),
            chars("@#\$_&-+()/"),
            listOf(key(KeyType.SYMBOLS_ALT, 1.5f)) + chars("*\"':;!?") + key(KeyType.BACKSPACE, 1.5f),
            bottomRow(key(KeyType.LETTERS, 1.5f), field),
        )
        else -> listOf(
            chars("~`|•√π÷×§∆"),
            chars("£¢€¥^°={}\\"),
            listOf(key(KeyType.SYMBOLS, 1.5f)) + chars("%©®™✓[]") + key(KeyType.BACKSPACE, 1.5f),
            bottomRow(key(KeyType.LETTERS, 1.5f), field),
        )
    }

    private fun bottomRow(layerKey: Key, field: FieldKind): List<Key> {
        val extra = when (field) {
            FieldKind.EMAIL -> "@"
            FieldKind.URL -> "/"
            else -> null
        }
        return buildList {
            add(layerKey)
            // A tap types a comma; pressing and holding opens the emoji panel.
            add(Key(KeyType.CHARACTER, ",", hold = KeyType.EMOJI))
            add(key(KeyType.SWITCH_KEYBOARD))
            extra?.let { add(Key(KeyType.CHARACTER, it)) }
            add(key(KeyType.SPACE, if (extra == null) 4f else 3f))
            add(Key(KeyType.CHARACTER, "."))
            add(key(KeyType.ENTER, 1.5f))
        }
    }

    private fun pad(first: String, second: String, third: String): List<List<Key>> = listOf(
        chars("123") + key(KeyType.BACKSPACE),
        chars("456") + Key(KeyType.CHARACTER, first),
        chars("789") + Key(KeyType.CHARACTER, second),
        listOf(key(KeyType.SWITCH_KEYBOARD), Key(KeyType.CHARACTER, "0"), Key(KeyType.CHARACTER, third), key(KeyType.ENTER)),
    )
}
