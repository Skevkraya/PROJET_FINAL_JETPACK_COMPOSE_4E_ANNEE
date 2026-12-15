package com.esgi.sounddeck.ui.search

import com.esgi.sounddeck.domain.model.SearchError

sealed interface SearchContent {
    /** Nothing typed yet. */
    data object Idle : SearchContent

    data object Loading : SearchContent

    /** @property isOffline results kept from an earlier search, shown because the network is unreachable. */
    data class Results(val items: List<SearchResultUi>, val isOffline: Boolean = false) : SearchContent

    data object NoResult : SearchContent

    data class Error(val error: SearchError) : SearchContent
}

data class SearchUiState(
    val query: String = "",
    val content: SearchContent = SearchContent.Idle,
    val recentSearches: List<String> = emptyList(),
    /** One-time message, cleared with `onMessageShown` once displayed. */
    val message: SearchMessage? = null,
)

sealed interface SearchMessage {
    data class Imported(val name: String) : SearchMessage

    data class AlreadyImported(val name: String) : SearchMessage

    data class ImportFailed(val isOffline: Boolean) : SearchMessage
}

enum class ImportState {
    NOT_IMPORTED,
    IMPORTING,
    IMPORTED,
}

/**
 * @property details duration and author, ready to display: `0:03 · alice`.
 * @property playbackId identifies the preview in the audio player.
 * @property isBuffering the preview is starting, which can take a moment when streamed.
 */
data class SearchResultUi(
    val id: Long,
    val name: String,
    val details: String,
    val playbackId: String,
    val previewUrl: String,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasFailed: Boolean = false,
    val importState: ImportState = ImportState.NOT_IMPORTED,
)
