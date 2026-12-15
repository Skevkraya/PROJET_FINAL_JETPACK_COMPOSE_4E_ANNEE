package com.esgi.sounddeck.ui.common

/** Formats milliseconds as `m:ss,d`, to the tenth of a second: 2_800 gives `0:02,8`. */
fun formatPreciseTime(ms: Long): String {
    val tenths = ms.coerceAtLeast(0) / 100
    val minutes = tenths / 600
    val seconds = tenths / 10 % 60
    return "$minutes:${seconds.toString().padStart(2, '0')},${tenths % 10}"
}

/** Formats milliseconds as seconds to the tenth: 2_400 gives `2,4 s`. */
fun formatSeconds(ms: Long): String {
    val tenths = ms.coerceAtLeast(0) / 100
    return "${tenths / 10},${tenths % 10} s"
}
