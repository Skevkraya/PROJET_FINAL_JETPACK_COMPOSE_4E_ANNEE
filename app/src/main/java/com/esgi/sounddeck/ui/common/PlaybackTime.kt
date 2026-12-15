package com.esgi.sounddeck.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Shows `position / duration` while the sound plays (`0:01 / 0:04`), and the duration alone otherwise.
 * The position is read here, so only this text recomposes when it moves.
 */
@Composable
fun PlaybackTime(positionMs: () -> Long?, durationMs: Long, modifier: Modifier = Modifier) {
    val position = positionMs()
    val duration = formatDuration(durationMs / 1000.0)
    Text(
        text = if (position == null) duration else "${formatDuration((position / 1000).toDouble())} / $duration",
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier,
    )
}
