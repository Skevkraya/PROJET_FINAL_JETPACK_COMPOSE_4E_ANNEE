package com.esgi.sounddeck.ui.detail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.common.PlaybackTime
import com.esgi.sounddeck.ui.common.WaveformBars
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

@Composable
fun SoundDetailRoute(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    viewModel: SoundDetailViewModel = viewModel(factory = SoundDetailViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackPosition = viewModel.playbackPositionMs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    // The system file picker creates the document; the app then only writes into it.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(EXPORT_MIME_TYPE)) { uri ->
        uri?.let { viewModel.onExport(it.toString()) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStopPlayback() }
    LaunchedEffect(uiState) {
        if (uiState == SoundDetailUiState.Deleted) onBack()
        val message = (uiState as? SoundDetailUiState.Loaded)?.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            when (message) {
                DetailMessage.EXPORTED -> "Son exporté."
                DetailMessage.EXPORT_FAILED -> "Export impossible. Réessaie."
            },
        )
        viewModel.onMessageShown()
    }

    Box(Modifier.fillMaxSize()) {
        SoundDetailScreen(
            uiState = uiState,
            onTogglePlay = viewModel::onTogglePlay,
            onToggleFavorite = viewModel::onToggleFavorite,
            onToggleSoundboard = viewModel::onToggleSoundboard,
            onDelete = viewModel::onDelete,
            onEdit = onEdit,
            onExport = { fileName -> exportLauncher.launch(fileName) },
            playbackPositionMs = { playbackPosition.value },
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

private const val EXPORT_MIME_TYPE = "audio/*"

@Composable
fun SoundDetailScreen(
    uiState: SoundDetailUiState,
    onTogglePlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleSoundboard: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onExport: (fileName: String) -> Unit,
    modifier: Modifier = Modifier,
    playbackPositionMs: () -> Long? = { null },
) {
    Box(modifier.fillMaxSize()) {
        when (uiState) {
            SoundDetailUiState.Loading, SoundDetailUiState.Deleted ->
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            SoundDetailUiState.NotFound -> Text(
                text = "Ce son n'existe plus.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
            )
            is SoundDetailUiState.Loaded -> SoundDetail(
                state = uiState,
                onTogglePlay = onTogglePlay,
                onToggleFavorite = onToggleFavorite,
                onToggleSoundboard = onToggleSoundboard,
                onDelete = onDelete,
                onEdit = onEdit,
                onExport = onExport,
                playbackPositionMs = playbackPositionMs,
            )
        }
    }
}

@Composable
private fun SoundDetail(
    state: SoundDetailUiState.Loaded,
    onTogglePlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleSoundboard: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onExport: (fileName: String) -> Unit,
    playbackPositionMs: () -> Long?,
) {
    val sound = state.sound
    var isDeleteDialogOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlayerCard(
            durationMs = sound.durationMs,
            isPlaying = state.isPlaying,
            waveform = state.waveform,
            positionMs = playbackPositionMs,
            onTogglePlay = onTogglePlay,
        )

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sound.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        painter = painterResource(if (sound.isFavorite) R.drawable.ic_star else R.drawable.ic_star_border),
                        contentDescription = if (sound.isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = sound.origin,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoundboardButton(
                isOnSoundboard = state.isOnSoundboard,
                onClick = onToggleSoundboard,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Icon(painterResource(R.drawable.ic_edit), contentDescription = null, Modifier.size(18.dp))
                Text("Éditer", Modifier.padding(start = 8.dp))
            }
        }

        Column {
            InfoRow("Durée", sound.duration)
            InfoRow("Ajouté le", sound.addedOn)
            sound.author?.let { InfoRow("Auteur", it) }
            sound.license?.let { InfoRow("Licence", it) }
        }

        OutlinedButton(onClick = { onExport(sound.exportFileName) }, modifier = Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_download), contentDescription = null, Modifier.size(18.dp))
            Text("Exporter dans les fichiers", Modifier.padding(start = 8.dp))
        }

        TextButton(
            onClick = { isDeleteDialogOpen = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Icon(painterResource(R.drawable.ic_delete), contentDescription = null, Modifier.size(18.dp))
            Text("Supprimer le son", Modifier.padding(start = 8.dp))
        }
    }

    if (isDeleteDialogOpen) {
        AlertDialog(
            onDismissRequest = { isDeleteDialogOpen = false },
            title = { Text("Supprimer « ${sound.name} » ?") },
            text = { Text("Le son sera retiré de la bibliothèque et de tes soundboards. Cette action est définitive.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        isDeleteDialogOpen = false
                        onDelete()
                    },
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { isDeleteDialogOpen = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun PlayerCard(
    durationMs: Long,
    isPlaying: Boolean,
    waveform: List<Float>,
    positionMs: () -> Long?,
    onTogglePlay: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (waveform.isNotEmpty()) {
                WaveformBars(
                    levels = waveform,
                    progress = { positionMs()?.let { it.toFloat() / durationMs.coerceAtLeast(1) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilledIconButton(onClick = onTogglePlay, modifier = Modifier.size(56.dp)) {
                    Icon(
                        painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow),
                        contentDescription = if (isPlaying) "Arrêter" else "Écouter",
                    )
                }
                PlaybackTime(positionMs = positionMs, durationMs = durationMs)
            }
        }
    }
}

@Composable
private fun SoundboardButton(isOnSoundboard: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (isOnSoundboard) {
        FilledTonalButton(onClick = onClick, modifier = modifier) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(18.dp))
            Text("Sur la soundboard", Modifier.padding(start = 8.dp))
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
            Text("Ajouter", Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
    HorizontalDivider()
}

private val previewSound = SoundDetailUi(
    name = "Applaudissements",
    uri = "",
    origin = "Importé du catalogue Freesound",
    duration = "0:04",
    durationMs = 4_000,
    addedOn = "18 nov. 2026",
    author = "alice",
    license = "CC BY 4.0",
    isFavorite = true,
    exportFileName = "Applaudissements.mp3",
)

@Preview(showBackground = true)
@Composable
private fun SoundDetailScreenPreview() {
    SoundDeckTheme {
        SoundDetailScreen(
            uiState = SoundDetailUiState.Loaded(
                previewSound,
                homeButtonId = 1,
                isPlaying = false,
                waveform = List(64) { index -> 0.2f + 0.8f * ((index * 37) % 11) / 10f },
            ),
            onTogglePlay = {},
            onToggleFavorite = {},
            onToggleSoundboard = {},
            onDelete = {},
            onEdit = {},
            onExport = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecordedSoundDetailPreview() {
    val recorded = previewSound.copy(
        name = "Mon rire",
        origin = "Enregistré au micro",
        author = null,
        license = null,
        isFavorite = false,
    )
    SoundDeckTheme {
        SoundDetailScreen(
            uiState = SoundDetailUiState.Loaded(recorded, homeButtonId = null, isPlaying = true),
            onTogglePlay = {},
            onToggleFavorite = {},
            onToggleSoundboard = {},
            onDelete = {},
            onEdit = {},
            onExport = {},
        )
    }
}
