package com.esgi.sounddeck.ui.common

import kotlin.math.roundToInt

/**
 * Formats a duration in seconds as `m:ss`, rounded to the nearest second.
 * Negative values are treated as zero.
 */
fun formatDuration(seconds: Double): String {
    val totalSeconds = seconds.roundToInt().coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val remainingSeconds = totalSeconds % 60
    return "$minutes:${remainingSeconds.toString().padStart(2, '0')}"
}
