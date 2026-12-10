package com.glassy.keyboard.core

enum class SoundProblem { TOO_LARGE, TOO_LONG, NOT_AUDIO }

/** Limits for an imported key sound. */
object SoundLimits {
    const val MAX_BYTES = 500L * 1024
    const val MAX_MILLIS = 1_000L

    /** [millis] is null when the file has no readable duration. */
    fun check(bytes: Long, millis: Long?): SoundProblem? = when {
        bytes > MAX_BYTES -> SoundProblem.TOO_LARGE
        millis == null || bytes == 0L -> SoundProblem.NOT_AUDIO
        millis > MAX_MILLIS -> SoundProblem.TOO_LONG
        else -> null
    }
}
