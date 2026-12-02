package com.esgi.sounddeck.ui.library

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.esgi.sounddeck.ui.components.PlaceholderScreen

/**
 * @param onOpenSound appelé quand on ouvre un son.
 */
@Composable
fun LibraryScreen(onOpenSound: (Long) -> Unit) {
    PlaceholderScreen(title = "Bibliothèque") {
        // Bouton de test provisoire, en attendant la vraie liste de sons (T15).
        Button(onClick = { onOpenSound(42L) }) { Text("Ouvrir un son de test (id 42)") }
    }
}