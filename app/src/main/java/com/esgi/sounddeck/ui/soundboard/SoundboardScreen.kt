package com.esgi.sounddeck.ui.soundboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.permission.MicPermissionStatus
import com.esgi.sounddeck.ui.permission.rememberMicPermissionState
import com.esgi.sounddeck.ui.record.RecordMessage
import com.esgi.sounddeck.ui.theme.SoundDeckTheme
import kotlinx.coroutines.launch

/** Leaves room at the bottom of the grid for the floating buttons. */
private val FloatingButtonsSpace = 96.dp

@Composable
fun SoundboardRoute(
    viewModel: SoundboardViewModel = viewModel(factory = SoundboardViewModel.Factory),
    quickRecordViewModel: QuickRecordViewModel = viewModel(factory = QuickRecordViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val quickRecordState by quickRecordViewModel.uiState.collectAsStateWithLifecycle()
    val micPermission = rememberMicPermissionState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(quickRecordState.message) {
        val message = quickRecordState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.quickRecordText())
        quickRecordViewModel.onMessageShown()
    }
    // Leaving the screen while the button is held must not leave the microphone open.
    DisposableEffect(quickRecordViewModel) {
        onDispose { quickRecordViewModel.onRelease() }
    }

    Box(Modifier.fillMaxSize()) {
        SoundboardScreen(
            uiState = uiState,
            onTileClick = viewModel::onTileClick,
            onRemoveTile = viewModel::onRemoveTile,
            onStopAll = viewModel::onStopAll,
            quickRecord = quickRecordState,
            onRecordPress = {
                when {
                    micPermission.isGranted -> {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        quickRecordViewModel.onPress()
                    }
                    micPermission.status == MicPermissionStatus.PERMANENTLY_DENIED -> scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Autorise le micro dans les réglages pour enregistrer",
                            actionLabel = "Réglages",
                        )
                        if (result == SnackbarResult.ActionPerformed) micPermission.openAppSettings()
                    }
                    else -> micPermission.request()
                }
            },
            onRecordRelease = quickRecordViewModel::onRelease,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = FloatingButtonsSpace),
        )
    }
}

@Composable
fun SoundboardScreen(
    uiState: SoundboardUiState,
    onTileClick: (SoundTileUi) -> Unit,
    onRemoveTile: (SoundTileUi) -> Unit,
    onStopAll: () -> Unit,
    modifier: Modifier = Modifier,
    quickRecord: QuickRecordUiState = QuickRecordUiState(),
    onRecordPress: () -> Unit = {},
    onRecordRelease: () -> Unit = {},
) {
    Box(modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            uiState.isEmpty -> EmptySoundboard(Modifier.align(Alignment.Center))
            else -> SoundGrid(uiState, onTileClick, onRemoveTile)
        }
        if (uiState.tiles.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onStopAll,
                icon = { Icon(painterResource(R.drawable.ic_stop), contentDescription = null) },
                text = { Text("Tout arrêter") },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            )
        }
        QuickRecordButton(
            isRecording = quickRecord.isRecording,
            elapsed = quickRecord.elapsed,
            onPress = onRecordPress,
            onRelease = onRecordRelease,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }
}

@Composable
private fun SoundGrid(
    uiState: SoundboardUiState,
    onTileClick: (SoundTileUi) -> Unit,
    onRemoveTile: (SoundTileUi) -> Unit,
) {
    Column {
        Text(
            text = subtitle(uiState),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = FloatingButtonsSpace),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(uiState.tiles, key = { it.buttonId }) { tile ->
                SoundTile(
                    tile = tile,
                    onClick = { onTileClick(tile) },
                    onRemove = { onRemoveTile(tile) },
                )
            }
        }
    }
}

@Composable
private fun EmptySoundboard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Ta soundboard est vide", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Enregistre un son, ou ajoute-en un depuis la bibliothèque ou la recherche.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun RecordMessage.quickRecordText(): String = when (this) {
    RecordMessage.TOO_SHORT -> "Trop court : maintiens le bouton au moins 1 seconde"
    RecordMessage.SAVED -> "Son enregistré et ajouté à la soundboard"
    RecordMessage.ERROR -> "Une erreur est survenue, réessaie"
}

private fun subtitle(uiState: SoundboardUiState): String {
    val count = uiState.tiles.size
    val sounds = if (count > 1) "$count sons" else "$count son"
    return "$sounds · ${uiState.playingCount} en lecture · appui long pour plus d'options"
}

@Preview(showBackground = true)
@Composable
private fun SoundboardScreenPreview() {
    val tiles = listOf("Applaudissements", "Ba dum tss", "Klaxon", "Mon rire", "Suspense").mapIndexed { index, name ->
        SoundTileUi(
            buttonId = index.toLong(),
            soundId = index.toLong(),
            name = name,
            uri = "",
            duration = "0:0${index + 1}",
            isPlaying = index == 1,
            colorIndex = index % TILE_COLOR_COUNT,
        )
    }
    SoundDeckTheme {
        SoundboardScreen(
            uiState = SoundboardUiState(isLoading = false, tiles = tiles),
            onTileClick = {},
            onRemoveTile = {},
            onStopAll = {},
        )
    }
}
