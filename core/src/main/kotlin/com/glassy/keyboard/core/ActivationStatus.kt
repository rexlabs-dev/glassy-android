package com.glassy.keyboard.core

/** How far the user has got in turning GLASSY on in Android settings. */
enum class ActivationStatus {
    NOT_ENABLED,
    ENABLED,
    SELECTED;

    companion object {
        fun from(enabled: Boolean, selected: Boolean): ActivationStatus = when {
            !enabled -> NOT_ENABLED
            selected -> SELECTED
            else -> ENABLED
        }
    }
}
