package com.esgi.sounddeck.ui.library

import com.esgi.sounddeck.domain.model.SoundOrigin

enum class LibraryFilter {
    ALL,
    RECORDED,
    IMPORTED,
    FAVORITES,
}

data class LibraryUiState(
    val isLoading: Boolean = true,
    val filter: LibraryFilter = LibraryFilter.ALL,
    val sounds: List<SoundItemUi> = emptyList(),
    val isLibraryEmpty: Boolean = false,
) {
    /** The library has sounds, but none of them matches the filter or the search. */
    val hasNoMatch: Boolean get() = !isLoading && !isLibraryEmpty && sounds.isEmpty()
}

/**
 * @property details origin, duration and date, ready to display: `Importé · 0:04 · 18 nov.`
 */
data class SoundItemUi(
    val id: Long,
    val name: String,
    val origin: SoundOrigin,
    val details: String,
    val isFavorite: Boolean,
)
