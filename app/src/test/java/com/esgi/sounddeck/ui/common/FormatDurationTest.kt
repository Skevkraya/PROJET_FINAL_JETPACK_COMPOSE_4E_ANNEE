package com.esgi.sounddeck.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatDurationTest {

    @Test
    fun `rounds to the nearest second`() {
        assertEquals("0:07", formatDuration(6.77909))
    }

    @Test
    fun `pads seconds with a leading zero`() {
        assertEquals("1:05", formatDuration(65.0))
    }

    @Test
    fun `carries over to the next minute when rounding up`() {
        assertEquals("1:00", formatDuration(59.6))
    }

    @Test
    fun `formats zero`() {
        assertEquals("0:00", formatDuration(0.0))
    }

    @Test
    fun `treats negative durations as zero`() {
        assertEquals("0:00", formatDuration(-3.0))
    }
}
