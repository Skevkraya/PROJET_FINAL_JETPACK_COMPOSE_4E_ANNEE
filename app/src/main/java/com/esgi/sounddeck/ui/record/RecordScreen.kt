package com.esgi.sounddeck.ui.record

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.common.WaveformBars
import com.esgi.sounddeck.ui.permission.MicPermissionRequired
import com.esgi.sounddeck.ui.permission.rememberMicPermissionState
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

/** Entry point of the Record tab: asks for the microphone first, then shows the recorder. */
@Composable
fun RecordRoute() {
    val micPermission = rememberMicPermissionState()

    if (micPermission.isGranted) {
        RecorderRoute()
    } else {
        MicPermissionRequired(
            status = micPermission.status,
            onRequest = micPermission::request,
            onOpenSettings = micPermission::openAppSettings,
        )
    }
}

@Composable
private fun RecorderRoute(
    viewModel: RecordViewModel = viewModel(factory = RecordViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackPosition = viewModel.playbackPositionMs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.text())
        viewModel.onMessageShown()
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.onLeave() }
    }

    Box(Modifier.fillMaxSize()) {
        RecordScreen(
            uiState = uiState,
            onStartRecording = viewModel::onStartRecording,
            onStopRecording = viewModel::onStopRecording,
            onTogglePreview = viewModel::onTogglePreview,
            onNameChange = viewModel::onNameChange,
            onRestart = viewModel::onRestart,
            onSave = viewModel::onSave,
            playbackPositionMs = { playbackPosition.value },
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun RecordScreen(
    uiState: RecordUiState,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onTogglePreview: () -> Unit,
    onNameChange: (String) -> Unit,
    onRestart: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    playbackPositionMs: () -> Long? = { null },
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = uiState.elapsed,
            style = MaterialTheme.typography.displayMedium,
            color = if (uiState.phase == RecordPhase.RECORDING) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        if (uiState.phase == RecordPhase.RECORDING) {
            WaveformBars(
                levels = uiState.liveLevels,
                slots = RecordViewModel.LIVE_BARS,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WaveformHeight),
            )
        }
        Text(
            text = hint(uiState.phase),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        when (uiState.phase) {
            RecordPhase.READY, RecordPhase.RECORDING -> RecordButton(
                isRecording = uiState.phase == RecordPhase.RECORDING,
                onClick = if (uiState.phase == RecordPhase.RECORDING) onStopRecording else onStartRecording,
            )
            RecordPhase.RECORDED -> RecordedActions(
                uiState,
                playbackPositionMs,
                onTogglePreview,
                onNameChange,
                onRestart,
                onSave,
            )
        }
    }
}

@Composable
private fun RecordButton(isRecording: Boolean, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(96.dp),
        colors = if (isRecording) {
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            IconButtonDefaults.filledIconButtonColors()
        },
    ) {
        Icon(
            painter = painterResource(if (isRecording) R.drawable.ic_stop else R.drawable.ic_mic),
            contentDescription = if (isRecording) "Arrêter l'enregistrement" else "Démarrer l'enregistrement",
            modifier = Modifier.size(40.dp),
        )
    }
}

@Composable
private fun RecordedActions(
    uiState: RecordUiState,
    playbackPositionMs: () -> Long?,
    onTogglePreview: () -> Unit,
    onNameChange: (String) -> Unit,
    onRestart: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (uiState.waveform.isNotEmpty()) {
            WaveformBars(
                levels = uiState.waveform,
                progress = { playbackPositionMs()?.let { it.toFloat() / uiState.elapsedMs.coerceAtLeast(1) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WaveformHeight),
            )
        }
        OutlinedButton(onClick = onTogglePreview) {
            Icon(
                painter = painterResource(if (uiState.isPreviewPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow),
                contentDescription = null,
            )
            Text(
                text = if (uiState.isPreviewPlaying) "Arrêter" else "Réécouter",
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        OutlinedTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            label = { Text("Nom du son") },
            singleLine = true,
            enabled = !uiState.isSaving,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onRestart, enabled = !uiState.isSaving) { Text("Recommencer") }
            Button(onClick = onSave, enabled = uiState.canSave) { Text("Enregistrer") }
        }
    }
}

private val WaveformHeight = 64.dp

private fun hint(phase: RecordPhase): String = when (phase) {
    RecordPhase.READY -> "Appuie sur le micro pour enregistrer"
    RecordPhase.RECORDING -> "Enregistrement en cours… appuie pour arrêter"
    RecordPhase.RECORDED -> "Réécoute, donne-lui un nom, puis enregistre-le"
}

private fun RecordMessage.text(): String = when (this) {
    RecordMessage.TOO_SHORT -> "Trop court : un son doit durer au moins 1 seconde"
    RecordMessage.SAVED -> "Son ajouté à la bibliothèque et à Accueil"
    RecordMessage.ERROR -> "Une erreur est survenue, réessaie"
}

private val previewLevels = List(64) { index -> 0.2f + 0.8f * ((index * 37) % 11) / 10f }

@Preview(showBackground = true)
@Composable
private fun RecordScreenReadyPreview() {
    SoundDeckTheme {
        RecordScreen(RecordUiState(), {}, {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordScreenRecordingPreview() {
    SoundDeckTheme {
        RecordScreen(
            RecordUiState(phase = RecordPhase.RECORDING, elapsedMs = 4_200, liveLevels = previewLevels.take(30)),
            {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordScreenRecordedPreview() {
    SoundDeckTheme {
        RecordScreen(
            RecordUiState(
                phase = RecordPhase.RECORDED,
                elapsedMs = 3_000,
                name = "Enregistrement 3",
                waveform = previewLevels,
            ),
            {}, {}, {}, {}, {}, {},
        )
    }
}
