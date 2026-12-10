package com.glassy.keyboard.core

/** One way of leaving the current keyboard. */
enum class SwitchMethod { NEXT, PREVIOUS, PICKER }

/** What happened to one method that was tried. */
data class SwitchAttempt(val method: SwitchMethod, val accepted: Boolean)

/** Everything that was tried, in order. Contains no user data. */
data class SwitchReport(val attempts: List<SwitchAttempt>) {
    /** True when Android accepted a direct switch request. */
    val switched: Boolean
        get() = attempts.any { it.accepted && it.method != SwitchMethod.PICKER }

    /** True when the keyboard list was requested. Android does not say whether it appeared. */
    val pickerRequested: Boolean
        get() = attempts.any { it.accepted && it.method == SwitchMethod.PICKER }
}

/**
 * Tries the next keyboard, then the previous one, then asks for the keyboard list.
 *
 * @param next direct switch, or null where the Android version does not offer it.
 * @param previous direct switch back, or null where the Android version does not offer it.
 * @param picker asks Android to show the keyboard list.
 */
fun switchKeyboard(
    next: (() -> Boolean)?,
    previous: (() -> Boolean)?,
    picker: () -> Unit,
): SwitchReport {
    val attempts = mutableListOf<SwitchAttempt>()

    fun attempt(method: SwitchMethod, action: () -> Boolean): Boolean {
        // A vendor-specific failure must not crash the keyboard; treat it as "not accepted".
        val accepted = runCatching(action).getOrDefault(false)
        attempts += SwitchAttempt(method, accepted)
        return accepted
    }

    if (next != null && attempt(SwitchMethod.NEXT, next)) return SwitchReport(attempts)
    if (previous != null && attempt(SwitchMethod.PREVIOUS, previous)) return SwitchReport(attempts)
    attempt(SwitchMethod.PICKER) {
        picker()
        true
    }
    return SwitchReport(attempts)
}
