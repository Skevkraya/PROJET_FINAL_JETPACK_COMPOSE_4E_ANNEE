package com.esgi.sounddeck.ui.soundboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

/**
 * Floating microphone button: [onPress] when the finger goes down, [onRelease] when it is lifted
 * or the gesture is cancelled. While [isRecording], the button turns red, grows and shows [elapsed].
 */
@Composable
fun QuickRecordButton(
    isRecording: Boolean,
    elapsed: String,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The gesture coroutine outlives recompositions: it must always call the latest callbacks.
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)

    val scale by animateFloatAsState(if (isRecording) 1.2f else 1f, label = "quickRecordScale")
    val containerColor by animateColorAsState(
        if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer,
        label = "quickRecordColor",
    )
    val contentColor =
        if (isRecording) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AnimatedVisibility(visible = isRecording) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Text(
                    text = elapsed,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Surface(
            shape = FloatingActionButtonDefaults.shape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(64.dp)
                .scale(scale)
                .semantics {
                    role = Role.Button
                    contentDescription = "Maintenir pour enregistrer"
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            currentOnPress()
                            try {
                                tryAwaitRelease()
                            } finally {
                                currentOnRelease()
                            }
                        },
                    )
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_mic), contentDescription = null)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickRecordButtonIdlePreview() {
    SoundDeckTheme {
        QuickRecordButton(isRecording = false, elapsed = "0:00", onPress = {}, onRelease = {}, Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickRecordButtonRecordingPreview() {
    SoundDeckTheme {
        QuickRecordButton(isRecording = true, elapsed = "0:03", onPress = {}, onRelease = {}, Modifier.padding(16.dp))
    }
}
