package com.parallelc.mixfliptool

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.pow

class PlayerRhythmSignalTest {
    @Test fun nativeFftKeepsTheOriginalPlayersDecibelScale() {
        for ((decibels, level) in listOf(0.0 to 0, 30.0 to 6, 60.0 to 12)) {
            val amplitude = (10.0.pow(decibels / 20.0) / 4096.0).toFloat()
            assertEquals(level, originalRhythmFftLevel(FloatArray(2048) { amplitude }))
        }
    }

    @Test fun nativeFftUsesThePlayersFirstHalfAndStride() {
        val values = FloatArray(4096) { 1f / 8192f }
        values[1] = 1000f
        values[2048] = 1000f
        assertEquals(0, originalRhythmFftLevel(values))
        values[2046] = 1000f / 8192f
        assertEquals(12, originalRhythmFftLevel(values))
    }
}
