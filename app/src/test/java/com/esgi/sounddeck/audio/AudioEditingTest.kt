package com.esgi.sounddeck.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioEditingTest {

    @Test
    fun `a gain of 1 keeps the samples`() {
        val samples = shortArrayOf(0, 1_000, -1_000)

        assertArrayEquals(samples, applyGain(samples, 1f))
    }

    @Test
    fun `the gain multiplies the samples`() {
        assertArrayEquals(shortArrayOf(0, 2_000, -500), applyGain(shortArrayOf(0, 1_000, -250), 2f))
        assertArrayEquals(shortArrayOf(0, 0), applyGain(shortArrayOf(1_000, -1_000), 0f))
    }

    @Test
    fun `samples beyond the 16-bit range are clipped`() {
        assertArrayEquals(
            shortArrayOf(Short.MAX_VALUE, Short.MIN_VALUE),
            applyGain(shortArrayOf(20_000, -20_000), 2f),
        )
    }

    @Test
    fun `frame time depends on the sample rate`() {
        assertEquals(1_000_000L, frameTimeUs(44_100, 44_100))
        assertEquals(500_000L, frameTimeUs(24_000, 48_000))
    }
}
