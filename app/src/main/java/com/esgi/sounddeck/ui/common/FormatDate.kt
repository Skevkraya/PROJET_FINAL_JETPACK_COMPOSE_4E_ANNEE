package com.esgi.sounddeck.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
private val longDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)

/** Formats a timestamp as a short French date, such as `18 nov.`, in [zoneId]. */
fun formatShortDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(shortDateFormatter)

/** Formats a timestamp as a French date with the year, such as `18 nov. 2026`, in [zoneId]. */
fun formatLongDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(longDateFormatter)
