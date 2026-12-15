package com.esgi.sounddeck.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatPreciseTimeTest {

    @Test
    fun `precise time shows tenths of a second`() {
        assertEquals("0:00,4", formatPreciseTime(400))
        assertEquals("0:02,8", formatPreciseTime(2_850))
        assertEquals("1:05,3", formatPreciseTime(65_300))
        assertEquals("0:00,0", formatPreciseTime(-50))
    }

    @Test
    fun `seconds are shown to the tenth`() {
        assertEquals("2,4 s", formatSeconds(2_400))
        assertEquals("0,5 s", formatSeconds(500))
    }
}
