// ui/detail/SoundDetailScreen.kt
package com.esgi.sounddeck.ui.detail

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.esgi.sounddeck.ui.components.PlaceholderScreen

@Composable
fun SoundDetailScreen(soundId: Long, onEdit: (Long) -> Unit) {
    PlaceholderScreen(title = "Détail du son n° $soundId") {
        Button(onClick = { onEdit(soundId) }) { Text("Éditer") }
    }
}