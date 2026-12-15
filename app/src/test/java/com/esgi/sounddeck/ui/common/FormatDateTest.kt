package com.esgi.sounddeck.ui.common

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatDateTest {

    private fun epochMillis(dateTime: String) =
        LocalDateTime.parse(dateTime).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `formats day and abbreviated month in French`() {
        assertEquals("18 nov.", formatShortDate(epochMillis("2026-11-18T10:00:00"), ZoneOffset.UTC))
        assertEquals("5 mai", formatShortDate(epochMillis("2026-05-05T10:00:00"), ZoneOffset.UTC))
    }

    @Test
    fun `uses the given time zone`() {
        val lateEveningUtc = epochMillis("2026-11-18T23:30:00")

        assertEquals("18 nov.", formatShortDate(lateEveningUtc, ZoneOffset.UTC))
        assertEquals("19 nov.", formatShortDate(lateEveningUtc, ZoneId.of("Europe/Paris")))
    }

    @Test
    fun `long date adds the year`() {
        assertEquals("18 nov. 2026", formatLongDate(epochMillis("2026-11-18T10:00:00"), ZoneOffset.UTC))
    }
}
