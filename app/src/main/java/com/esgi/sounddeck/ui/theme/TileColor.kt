package com.esgi.sounddeck.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Color of a sound tile or badge. The palette follows the surface of the current theme
 * rather than the system setting, so a theme forced from the settings is respected.
 */
@Composable
fun tileColor(index: Int): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val palette = if (isDark) tileColorsDark else tileColorsLight
    return palette[index.mod(palette.size)]
}
