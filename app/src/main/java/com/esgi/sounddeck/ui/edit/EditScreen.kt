package com.esgi.sounddeck.ui.edit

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.common.WaveformBars
import com.esgi.sounddeck.ui.common.formatPreciseTime
import com.esgi.sounddeck.ui.common.formatSeconds
import com.esgi.sounddeck.ui.theme.SoundDeckTheme
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun EditRoute(
    onSaved: (Long) -> Unit,
    onCancel: () -> Unit,
    viewModel: EditViewModel = viewModel(factory = EditViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackPosition = viewModel.playbackPositionMs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStopPreview() }
    LaunchedEffect(uiState) {
        val editing = uiState as? EditUiState.Editing ?: return@LaunchedEffect
        editing.savedSoundId?.let(onSaved)
        if (editing.hasError) {
            snackbarHostState.showSnackbar("Impossible de créer la copie. Réessaie.")
            viewModel.onErrorShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        EditScreen(
            uiState = uiState,
            onNameChange = viewModel::onNameChange,
            onSelectionChange = viewModel::onSelectionChange,
            onGainChange = viewModel::onGainChange,
            onTogglePreview = viewModel::onTogglePreview,
            onSave = viewModel::onSave,
            onCancel = onCancel,
            playbackPositionMs = { playbackPosition.value },
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun EditScreen(
    uiState: EditUiState,
    onNameChange: (String) -> Unit,
    onSelectionChange: (Long, Long) -> Unit,
    onGainChange: (Int) -> Unit,
    onTogglePreview: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    playbackPositionMs: () -> Long? = { null },
) {
    Box(modifier.fillMaxSize()) {
        when (uiState) {
            EditUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            EditUiState.NotFound -> Text(
                text = "Ce son n'existe plus.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
            )
            is EditUiState.Editing -> Editor(
                editing = uiState,
                onNameChange = onNameChange,
                onSelectionChange = onSelectionChange,
                onGainChange = onGainChange,
                onTogglePreview = onTogglePreview,
                onSave = onSave,
                onCancel = onCancel,
                playbackPositionMs = playbackPositionMs,
            )
        }
    }
}

@Composable
private fun Editor(
    editing: EditUiState.Editing,
    onNameChange: (String) -> Unit,
    onSelectionChange: (Long, Long) -> Unit,
    onGainChange: (Int) -> Unit,
    onTogglePreview: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    playbackPositionMs: () -> Long?,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = editing.name,
                onValueChange = onNameChange,
                label = { Text("Nom") },
                singleLine = true,
                enabled = !editing.isSaving,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            CutCard(editing, playbackPositionMs, onSelectionChange, onTogglePreview)
            VolumeSection(editing.gainPercent, onGainChange)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = "L'original reste intact : une copie modifiée sera ajoutée à la bibliothèque.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onCancel, enabled = !editing.isSaving, modifier = Modifier.weight(1f)) {
                Text("Annuler")
            }
            Button(onClick = onSave, enabled = editing.canSave, modifier = Modifier.weight(1f)) {
                if (editing.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Enregistrer la copie")
                }
            }
        }
    }
}

@Composable
private fun CutCard(
    editing: EditUiState.Editing,
    playbackPositionMs: () -> Long?,
    onSelectionChange: (Long, Long) -> Unit,
    onTogglePreview: () -> Unit,
) {
    val duration = editing.durationMs.coerceAtLeast(1).toFloat()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Découpe", style = MaterialTheme.typography.titleSmall)
            if (editing.waveform.isNotEmpty()) {
                WaveformBars(
                    levels = editing.waveform,
                    highlight = editing.startMs / duration..editing.endMs / duration,
                    // The preview position starts at the beginning of the selection.
                    progress = { playbackPositionMs()?.let { (editing.startMs + it) / duration } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                )
            }
            RangeSlider(
                value = editing.startMs.toFloat()..editing.endMs.toFloat(),
                onValueChange = { range ->
                    onSelectionChange(range.start.roundToLong(), range.endInclusive.roundToLong())
                },
                valueRange = 0f..duration,
                enabled = !editing.isSaving,
            )
            Row(Modifier.fillMaxWidth()) {
                Text("Début ${formatPreciseTime(editing.startMs)}", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = "Sélection ${formatSeconds(editing.selectionMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    textAlign = TextAlign.Center,
                )
                Text("Fin ${formatPreciseTime(editing.endMs)}", style = MaterialTheme.typography.labelMedium)
            }
            if (editing.selectionMs < EditViewModel.MIN_SELECTION_MS) {
                Text(
                    text = "La sélection doit durer au moins ${formatSeconds(EditViewModel.MIN_SELECTION_MS)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            FilledTonalButton(
                onClick = onTogglePreview,
                enabled = !editing.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(if (editing.isPreviewPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (editing.isPreviewPlaying) "Arrêter" else "Écouter la sélection",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun VolumeSection(gainPercent: Int, onGainChange: (Int) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Volume", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("$gainPercent %", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = gainPercent.toFloat(),
            onValueChange = { onGainChange((it / GAIN_STEP).roundToInt() * GAIN_STEP) },
            valueRange = 0f..EditViewModel.MAX_GAIN_PERCENT.toFloat(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0 %", style = MaterialTheme.typography.labelSmall)
            Text("100 %", style = MaterialTheme.typography.labelSmall)
            Text("200 %", style = MaterialTheme.typography.labelSmall)
        }
    }
}

private const val GAIN_STEP = 5

@Preview(showBackground = true)
@Composable
private fun EditScreenPreview() {
    SoundDeckTheme {
        EditScreen(
            uiState = EditUiState.Editing(
                durationMs = 4_000,
                name = "Applaudissements (modifié)",
                startMs = 400,
                endMs = 2_800,
                gainPercent = 120,
                waveform = List(64) { index -> 0.2f + 0.8f * ((index * 37) % 11) / 10f },
            ),
            onNameChange = {},
            onSelectionChange = { _, _ -> },
            onGainChange = {},
            onTogglePreview = {},
            onSave = {},
            onCancel = {},
        )
    }
}
