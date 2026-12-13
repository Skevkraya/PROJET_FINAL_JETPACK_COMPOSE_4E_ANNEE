package com.esgi.sounddeck.ui.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi.sounddeck.R
import com.esgi.sounddeck.domain.model.SearchError
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

private const val SKELETON_ROWS = 6

@Composable
fun SearchRoute(
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // The ViewModel outlives the tab, so a preview would keep playing without this.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStopPreview() }

    SearchScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onRetry = viewModel::onRetry,
        onTogglePreview = viewModel::onTogglePreview,
        onImport = viewModel::onImport,
        onMessageShown = viewModel::onMessageShown,
    )
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onTogglePreview: (SearchResultUi) -> Unit,
    onImport: (SearchResultUi) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.text)
        onMessageShown()
    }

    // Held here so that the text field is updated synchronously (see LibraryScreen).
    var query by rememberSaveable { mutableStateOf("") }
    val updateQuery: (String) -> Unit = {
        query = it
        onQueryChange(it)
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SearchField(query = query, onQueryChange = updateQuery)

            Box(Modifier.fillMaxSize()) {
                when (val content = uiState.content) {
                    SearchContent.Idle -> WithRecentSearches(
                        title = "Recherches récentes",
                        recentSearches = uiState.recentSearches,
                        onRecentSearchClick = updateQuery,
                    ) {
                        Message(
                            title = "Cherche un son dans le catalogue Freesound",
                            body = "Tape un mot-clé en anglais, par exemple « applause » ou « horn ».",
                        )
                    }
                    SearchContent.Loading -> LoadingResults()
                    is SearchContent.Results -> Results(
                        items = content.items,
                        isOffline = content.isOffline,
                        onTogglePreview = onTogglePreview,
                        onImport = onImport,
                    )
                    SearchContent.NoResult -> Message(
                        title = "Aucun son trouvé pour « ${uiState.query} »",
                        body = "Essaie un autre mot-clé, en anglais de préférence.",
                        modifier = Modifier.align(Alignment.Center),
                    )
                    is SearchContent.Error -> WithRecentSearches(
                        title = "Recherches disponibles hors ligne",
                        recentSearches = if (content.error == SearchError.NO_CONNECTION) uiState.recentSearches else emptyList(),
                        onRecentSearchClick = updateQuery,
                    ) {
                        ErrorMessage(error = content.error, onRetry = onRetry)
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Rechercher un son") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = "Effacer")
                }
            }
        },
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
private fun Results(
    items: List<SearchResultUi>,
    isOffline: Boolean,
    onTogglePreview: (SearchResultUi) -> Unit,
    onImport: (SearchResultUi) -> Unit,
) {
    Column {
        if (isOffline) {
            OfflineBanner()
            SectionTitle("Résultats enregistrés")
        } else {
            SectionTitle("Résultats Freesound · extraits en streaming")
        }
        LazyColumn {
            items(items, key = { it.playbackId }) { item ->
                SearchResultItem(
                    item = item,
                    onTogglePreview = { onTogglePreview(item) },
                    onImport = { onImport(item) },
                    isOffline = isOffline,
                )
            }
        }
    }
}

@Composable
private fun OfflineBanner() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(
            text = "Hors ligne · voici les résultats enregistrés de cette recherche. " +
                "L'écoute des extraits est indisponible.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp),
        )
    }
}

/** Shows [content] centered, below the recent searches when there are some. */
@Composable
private fun WithRecentSearches(
    title: String,
    recentSearches: List<String>,
    onRecentSearchClick: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (recentSearches.isNotEmpty()) {
            SectionTitle(title)
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recentSearches.forEach { search ->
                    SuggestionChip(onClick = { onRecentSearchClick(search) }, label = { Text(search) })
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun LoadingResults() {
    Column {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        SectionTitle("Recherche en cours…")
        repeat(SKELETON_ROWS) { SearchResultSkeleton() }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun Message(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorMessage(error: SearchError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = error.message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry) { Text("Réessayer") }
    }
}

private val SearchMessage.text: String
    get() = when (this) {
        is SearchMessage.Imported -> "« $name » ajouté à la bibliothèque."
        is SearchMessage.AlreadyImported -> "« $name » est déjà dans ta bibliothèque."
        is SearchMessage.ImportFailed ->
            if (isOffline) "Import impossible : pas de connexion Internet." else "Import impossible. Réessaie dans un instant."
    }

private val SearchError.message: String
    get() = when (this) {
        SearchError.NO_CONNECTION -> "Pas de connexion Internet."
        SearchError.INVALID_API_KEY -> "Clé Freesound absente ou invalide (voir le README)."
        SearchError.SERVER, SearchError.UNKNOWN -> "Freesound ne répond pas. Réessaie dans un instant."
    }

@Preview(showBackground = true)
@Composable
private fun SearchScreenResultsPreview() {
    val items = listOf(
        SearchResultUi(1, "Applause small room", "0:03 · alice", "freesound-1", "", isPlaying = true),
        SearchResultUi(2, "Crowd applause cheer", "0:05 · bob", "freesound-2", "", isBuffering = false),
        SearchResultUi(3, "Single clap", "0:01 · carol", "freesound-3", "", hasFailed = true, importState = ImportState.IMPORTED),
    )
    SoundDeckTheme {
        SearchScreen(
            uiState = SearchUiState(query = "applause", content = SearchContent.Results(items)),
            onQueryChange = {},
            onRetry = {},
            onTogglePreview = {},
            onImport = {},
            onMessageShown = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenLoadingPreview() {
    SoundDeckTheme {
        SearchScreen(
            uiState = SearchUiState(query = "applause", content = SearchContent.Loading),
            onQueryChange = {},
            onRetry = {},
            onTogglePreview = {},
            onImport = {},
            onMessageShown = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenErrorPreview() {
    SoundDeckTheme {
        SearchScreen(
            uiState = SearchUiState(query = "applause", content = SearchContent.Error(SearchError.NO_CONNECTION)),
            onQueryChange = {},
            onRetry = {},
            onTogglePreview = {},
            onImport = {},
            onMessageShown = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenOfflinePreview() {
    val items = listOf(
        SearchResultUi(1, "Applause small room", "0:03 · alice", "freesound-1", ""),
        SearchResultUi(2, "Crowd applause cheer", "0:05 · bob", "freesound-2", ""),
    )
    SoundDeckTheme {
        SearchScreen(
            uiState = SearchUiState(query = "applause", content = SearchContent.Results(items, isOffline = true)),
            onQueryChange = {},
            onRetry = {},
            onTogglePreview = {},
            onImport = {},
            onMessageShown = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenIdlePreview() {
    SoundDeckTheme {
        SearchScreen(
            uiState = SearchUiState(recentSearches = listOf("applause", "horn", "drum roll")),
            onQueryChange = {},
            onRetry = {},
            onTogglePreview = {},
            onImport = {},
            onMessageShown = {},
        )
    }
}
