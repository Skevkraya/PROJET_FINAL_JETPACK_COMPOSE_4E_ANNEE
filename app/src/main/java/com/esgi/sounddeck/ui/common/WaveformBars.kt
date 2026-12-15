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
 * @param highlight when set, only the bars in this fraction of the waveform (0 to 1) use [color];
 * the others use [dimmedColor].
 * @param progress fraction already played (0 to 1), or null when the sound does not play: the bars after it
 * are lighter. It is a lambda read while drawing, so that a moving progress only redraws the waveform
 * instead of recomposing the whole screen.
 */
@Composable
fun WaveformBars(
    levels: List<Float>,
    modifier: Modifier = Modifier,
    slots: Int = levels.size,
    color: Color = MaterialTheme.colorScheme.primary,
    highlight: ClosedFloatingPointRange<Float>? = null,
    dimmedColor: Color = MaterialTheme.colorScheme.outlineVariant,
    progress: () -> Float? = { null },
) {
    Canvas(modifier) {
        if (slots <= 0) return@Canvas
        val slotWidth = size.width / slots
        val barWidth = slotWidth * BAR_FILL
        val minHeight = 2.dp.toPx()
        val firstSlot = slots - levels.size
        val played = progress()
        levels.takeLast(slots).forEachIndexed { index, level ->
            val height = maxOf(minHeight, level.coerceIn(0f, 1f) * size.height)
            val left = (firstSlot.coerceAtLeast(0) + index) * slotWidth + (slotWidth - barWidth) / 2
            val position = (index + 0.5f) / levels.size
            val isHighlighted = highlight == null || position in highlight
            val barColor = when {
                !isHighlighted -> dimmedColor
                played == null || position <= played -> color
                else -> color.copy(alpha = UNPLAYED_ALPHA)
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, (size.height - height) / 2),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }
    }
}

private const val BAR_FILL = 0.6f
private const val UNPLAYED_ALPHA = 0.35f
