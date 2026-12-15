package com.esgi.sounddeck.ui.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

/** Explains why the microphone is needed, with the action that can still grant it. */
@Composable
fun MicPermissionRequired(
    status: MicPermissionStatus,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPermanentlyDenied = status == MicPermissionStatus.PERMANENTLY_DENIED

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Accès au micro nécessaire",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (isPermanentlyDenied) {
                "L'accès au micro a été refusé. Pour enregistrer des sons, " +
                    "autorisez le micro dans les réglages du téléphone."
            } else {
                "SoundDeck utilise le micro uniquement pendant que vous enregistrez un son."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (isPermanentlyDenied) {
            Button(onClick = onOpenSettings) { Text("Ouvrir les réglages") }
        } else {
            Button(onClick = onRequest) { Text("Autoriser le micro") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MicPermissionRequiredPreview() {
    SoundDeckTheme {
        MicPermissionRequired(MicPermissionStatus.DENIED, onRequest = {}, onOpenSettings = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun MicPermissionRequiredPermanentlyDeniedPreview() {
    SoundDeckTheme {
        MicPermissionRequired(MicPermissionStatus.PERMANENTLY_DENIED, onRequest = {}, onOpenSettings = {})
    }
}
