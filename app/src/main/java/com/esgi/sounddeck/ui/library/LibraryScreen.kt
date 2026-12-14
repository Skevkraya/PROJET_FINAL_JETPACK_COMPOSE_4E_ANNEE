package com.esgi.sounddeck.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.R
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

@Composable
fun LibraryRoute(
    onOpenSound: (Long) -> Unit,
    onRecord: () -> Unit,
    onSearch: () -> Unit,
    viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LibraryScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onFilterSelected = viewModel::onFilterSelected,
        onOpenSound = onOpenSound,
        onToggleFavorite = viewModel::onToggleFavorite,
        onDelete = viewModel::onDelete,
        onRecord = onRecord,
        onSearch = onSearch,
    )
}

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (LibraryFilter) -> Unit,
    onOpenSound: (Long) -> Unit,
    onToggleFavorite: (SoundItemUi) -> Unit,
    onDelete: (SoundItemUi) -> Unit,
    onRecord: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Held here rather than read back from the ViewModel: a text field must be updated
    // synchronously, otherwise fast typing can lose characters or move the cursor.
    var query by rememberSaveable { mutableStateOf("") }
    var pendingDeletionId by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(modifier.fillMaxSize()) {
        if (!uiState.isLibraryEmpty) {
            SearchField(
                query = query,
                onQueryChange = {
                    query = it
                    onQueryChange(it)
                },
            )
            FilterChips(selected = uiState.filter, onFilterSelected = onFilterSelected)
            CountRow(count = uiState.sounds.size)
        }
        Box(Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                uiState.isLibraryEmpty -> EmptyLibrary(onRecord, onSearch, Modifier.align(Alignment.Center))
                uiState.hasNoMatch -> NoMatch(Modifier.align(Alignment.Center))
                else -> LazyColumn {
                    items(uiState.sounds, key = { it.id }) { item ->
                        SoundListItem(
                            item = item,
                            onClick = { onOpenSound(item.id) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            onDelete = { pendingDeletionId = item.id },
                        )
                    }
                }
            }
        }
    }

    uiState.sounds.firstOrNull { it.id == pendingDeletionId }?.let { item ->
        DeleteSoundDialog(
            name = item.name,
            onConfirm = {
                pendingDeletionId = null
                onDelete(item)
            },
            onDismiss = { pendingDeletionId = null },
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Rechercher dans mes sons") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun FilterChips(selected: LibraryFilter, onFilterSelected: (LibraryFilter) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LibraryFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            FilterChip(
                selected = isSelected,
                onClick = { onFilterSelected(filter) },
                label = { Text(filter.label) },
                leadingIcon = if (isSelected) {
                    { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(18.dp)) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun CountRow(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (count > 1) "$count sons" else "$count son",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "Récents",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun EmptyLibrary(onRecord: () -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Ta bibliothèque est vide", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Enregistre un son au micro, ou trouves-en un dans le catalogue Freesound.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Button(onClick = onRecord) { Text("Enregistrer un son") }
            OutlinedButton(onClick = onSearch) { Text("Rechercher") }
        }
    }
}

@Composable
private fun NoMatch(modifier: Modifier = Modifier) {
    Text(
        text = "Aucun son ne correspond.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(32.dp),
    )
}

@Composable
private fun DeleteSoundDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supprimer « $name » ?") },
        text = { Text("Le son sera aussi retiré de tes soundboards. Cette action est définitive.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Supprimer", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

private val LibraryFilter.label: String
    get() = when (this) {
        LibraryFilter.ALL -> "Tous"
        LibraryFilter.RECORDED -> "Enregistrés"
        LibraryFilter.IMPORTED -> "Importés"
        LibraryFilter.FAVORITES -> "Favoris"
    }

@Preview(showBackground = true)
@Composable
private fun LibraryScreenPreview() {
    val sounds = listOf(
        SoundItemUi(1, "Applaudissements", SoundOrigin.IMPORTED, "Importé · 0:04 · 18 nov.", isFavorite = true),
        SoundItemUi(2, "Salut", SoundOrigin.RECORDED, "Enregistré · 0:02 · 17 nov.", isFavorite = false),
        SoundItemUi(3, "Ba dum tss", SoundOrigin.IMPORTED, "Importé · 0:02 · 15 nov.", isFavorite = false),
        SoundItemUi(4, "Annonce réunion", SoundOrigin.RECORDED, "Enregistré · 0:09 · 14 nov.", isFavorite = false),
    )
    SoundDeckTheme {
        LibraryScreen(
            uiState = LibraryUiState(isLoading = false, sounds = sounds),
            onQueryChange = {},
            onFilterSelected = {},
            onOpenSound = {},
            onToggleFavorite = {},
            onDelete = {},
            onRecord = {},
            onSearch = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyLibraryPreview() {
    SoundDeckTheme {
        LibraryScreen(
            uiState = LibraryUiState(isLoading = false, isLibraryEmpty = true),
            onQueryChange = {},
            onFilterSelected = {},
            onOpenSound = {},
            onToggleFavorite = {},
            onDelete = {},
            onRecord = {},
            onSearch = {},
        )
    }
}
