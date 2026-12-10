package com.glassy.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundLimitsTest {
    @Test
    fun acceptsUpToTheLimitsAndRejectsBeyond() {
        assertNull(SoundLimits.check(SoundLimits.MAX_BYTES, SoundLimits.MAX_MILLIS))
        assertEquals(SoundProblem.TOO_LARGE, SoundLimits.check(SoundLimits.MAX_BYTES + 1, 10))
        assertEquals(SoundProblem.TOO_LONG, SoundLimits.check(100, SoundLimits.MAX_MILLIS + 1))
        assertEquals(SoundProblem.NOT_AUDIO, SoundLimits.check(100, null))
        assertEquals(SoundProblem.NOT_AUDIO, SoundLimits.check(0, 10))
    }
}
