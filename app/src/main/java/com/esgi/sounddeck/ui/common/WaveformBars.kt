package com.esgi.sounddeck.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Draws [levels] (between 0 and 1) as vertical bars centered on the middle line.
 *
 * @param slots number of bar positions; when there are fewer levels, they are aligned to the right,
 * so that a live waveform grows from the right and scrolls to the left.
 */
@Composable
fun WaveformBars(
    levels: List<Float>,
    modifier: Modifier = Modifier,
    slots: Int = levels.size,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier) {
        if (slots <= 0) return@Canvas
        val slotWidth = size.width / slots
        val barWidth = slotWidth * BAR_FILL
        val minHeight = 2.dp.toPx()
        val firstSlot = slots - levels.size
        levels.takeLast(slots).forEachIndexed { index, level ->
            val height = maxOf(minHeight, level.coerceIn(0f, 1f) * size.height)
            val left = (firstSlot.coerceAtLeast(0) + index) * slotWidth + (slotWidth - barWidth) / 2
            drawRoundRect(
                color = color,
                topLeft = Offset(left, (size.height - height) / 2),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }
    }
}

private const val BAR_FILL = 0.6f
