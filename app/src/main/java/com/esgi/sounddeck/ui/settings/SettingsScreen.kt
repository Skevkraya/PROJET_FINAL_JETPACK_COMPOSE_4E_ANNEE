package com.esgi.sounddeck.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.domain.model.ThemeMode
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

/** Entry point used by the navigation: connects [SettingsContent] to its ViewModel. */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.text())
        viewModel.onMessageShown()
    }

    Box(Modifier.fillMaxSize()) {
        SettingsContent(
            uiState = uiState,
            onThemeModeChange = viewModel::onThemeModeChange,
            onClearCache = viewModel::onClearCache,
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
    ) {
        SectionTitle("Thème")
        Column(Modifier.selectableGroup()) {
            ThemeMode.entries.forEach { mode ->
                ThemeOption(
                    mode = mode,
                    isSelected = mode == uiState.themeMode,
                    onSelect = { onThemeModeChange(mode) },
                )
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SectionTitle("Données")
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Recherches hors ligne", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = cacheDescription(uiState.cachedSearchCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onClearCache, enabled = uiState.canClearCache) {
                Text("Vider le cache des recherches")
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** The whole row is clickable, not only the radio button, which is easier to hit. */
@Composable
private fun ThemeOption(mode: ThemeMode, isSelected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(mode.label(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
    }
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "Système"
    ThemeMode.LIGHT -> "Clair"
    ThemeMode.DARK -> "Sombre"
}

private fun cacheDescription(count: Int): String = when (count) {
    0 -> "Aucune recherche gardée"
    1 -> "1 recherche gardée pour être consultée sans réseau"
    else -> "$count recherches gardées pour être consultées sans réseau"
}

private fun SettingsMessage.text(): String = when (this) {
    SettingsMessage.CACHE_CLEARED -> "Cache des recherches vidé"
    SettingsMessage.ERROR -> "Une erreur est survenue, réessaie"
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentPreview() {
    SoundDeckTheme {
        SettingsContent(
            uiState = SettingsUiState(themeMode = ThemeMode.SYSTEM, cachedSearchCount = 3),
            onThemeModeChange = {},
            onClearCache = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentDarkEmptyCachePreview() {
    SoundDeckTheme(darkTheme = true) {
        SettingsContent(
            uiState = SettingsUiState(themeMode = ThemeMode.DARK, cachedSearchCount = 0),
            onThemeModeChange = {},
            onClearCache = {},
        )
    }
}
