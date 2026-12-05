package com.esgi.sounddeck.ui.soundboard

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.ui.components.PlaceholderScreen

private const val LOCAL_DEMO_ID = "demo-local"
private const val REMOTE_DEMO_ID = "demo-remote"
private const val REMOTE_DEMO_URI = "https://cdn.freesound.org/previews/361/361552_1431924-hq.mp3"

// TODO(T14): replace this playback demo with the soundboard grid backed by a ViewModel.
@Composable
fun SoundboardScreen() {
    val context = LocalContext.current
    val audioPlayer = remember {
        (context.applicationContext as SoundDeckApplication).container.createAudioPlayer()
    }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }
    val playback by audioPlayer.state.collectAsStateWithLifecycle()
    val localUri = "android.resource://${context.packageName}/raw/demo_beep"

    PlaceholderScreen(title = "Soundboard") {
        Button(onClick = { audioPlayer.toggle(LOCAL_DEMO_ID, localUri) }) {
            Text(if (playback.isActive(LOCAL_DEMO_ID)) "Arrêter le bip (local)" else "Jouer le bip (local)")
        }
        Button(onClick = { audioPlayer.toggle(REMOTE_DEMO_ID, REMOTE_DEMO_URI) }) {
            val label = when {
                REMOTE_DEMO_ID in playback.loadingIds -> "Chargement…"
                REMOTE_DEMO_ID in playback.playingIds -> "Arrêter les applaudissements (Freesound)"
                else -> "Jouer les applaudissements (Freesound)"
            }
            Text(label)
        }
        OutlinedButton(onClick = audioPlayer::stopAll) {
            Text("Tout arrêter")
        }
        if (playback.failedId != null) {
            Text("Lecture impossible : ${playback.failedId}", color = MaterialTheme.colorScheme.error)
        }
    }
}
