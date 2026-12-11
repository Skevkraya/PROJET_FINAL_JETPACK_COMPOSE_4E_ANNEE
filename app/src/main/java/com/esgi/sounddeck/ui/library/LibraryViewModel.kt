package com.esgi.sounddeck.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.ui.common.formatDuration
import com.esgi.sounddeck.ui.common.formatShortDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val soundRepository: SoundRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val filter = MutableStateFlow(LibraryFilter.ALL)
    private val query = MutableStateFlow("")

    val uiState: StateFlow<LibraryUiState> =
        combine(soundRepository.observeSounds(), filter, query) { sounds, filter, query ->
            LibraryUiState(
                isLoading = false,
                filter = filter,
                sounds = sounds
                    .filter { filter.matches(it) && it.matchesQuery(query) }
                    .map { it.toItemUi() },
                isLibraryEmpty = sounds.isEmpty(),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = LibraryUiState(),
        )

    fun onFilterSelected(filter: LibraryFilter) {
        this.filter.value = filter
    }

    fun onQueryChange(query: String) {
        this.query.value = query
    }

    fun onToggleFavorite(item: SoundItemUi) {
        viewModelScope.launch { soundRepository.setFavorite(item.id, !item.isFavorite) }
    }

    fun onDelete(item: SoundItemUi) {
        viewModelScope.launch { soundRepository.deleteSound(item.id) }
    }

    private fun LibraryFilter.matches(sound: Sound): Boolean = when (this) {
        LibraryFilter.ALL -> true
        LibraryFilter.RECORDED -> sound.origin == SoundOrigin.RECORDED
        LibraryFilter.IMPORTED -> sound.origin == SoundOrigin.IMPORTED
        LibraryFilter.FAVORITES -> sound.isFavorite
    }

    private fun Sound.matchesQuery(query: String): Boolean =
        query.isBlank() || name.contains(query.trim(), ignoreCase = true)

    private fun Sound.toItemUi(): SoundItemUi {
        val originLabel = when (origin) {
            SoundOrigin.RECORDED -> "Enregistré"
            SoundOrigin.IMPORTED -> "Importé"
        }
        val duration = formatDuration(durationMs / 1000.0)
        return SoundItemUi(
            id = id,
            name = name,
            origin = origin,
            details = "$originLabel · $duration · ${formatShortDate(createdAt, zoneId)}",
            isFavorite = isFavorite,
        )
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                LibraryViewModel(container.soundRepository)
            }
        }
    }
}
