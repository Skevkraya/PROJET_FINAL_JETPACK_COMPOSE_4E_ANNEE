package com.esgi.sounddeck.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.PlaybackState
import com.esgi.sounddeck.domain.model.FreesoundSound
import com.esgi.sounddeck.domain.model.ImportError
import com.esgi.sounddeck.domain.model.ImportResult
import com.esgi.sounddeck.domain.model.SearchResult
import com.esgi.sounddeck.domain.repository.FreesoundRepository
import com.esgi.sounddeck.domain.repository.SoundImporter
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.ui.common.formatDuration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val freesoundRepository: FreesoundRepository,
    soundRepository: SoundRepository,
    private val soundImporter: SoundImporter,
    private val audioPlayer: AudioPlayer,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val retryRequests = MutableStateFlow(0)
    private val importingIds = MutableStateFlow<Set<Long>>(emptySet())
    private val message = MutableStateFlow<SearchMessage?>(null)

    /** Results of the last search, to find the sound to import from a row. */
    private var resultsById: Map<Long, FreesoundSound> = emptyMap()

    /** Freesound ids already in the library, so that their rows show as imported. */
    private val importedIds: Flow<Set<Long>> =
        soundRepository.observeSounds().map { sounds -> sounds.mapNotNull { it.freesoundId }.toSet() }

    private val imports: Flow<Imports> = combine(importedIds, importingIds, message) { imported, importing, message ->
        Imports(imported, importing, message)
    }

    /** Waits for the user to stop typing, so that a word is one request rather than one per letter. */
    private val content: Flow<SearchContent> =
        combine(
            query.debounce(DEBOUNCE_MS).map { it.trim() }.distinctUntilChanged(),
            retryRequests,
        ) { query, _ -> query }
            .flatMapLatest { query ->
                if (query.isEmpty()) {
                    flowOf<SearchContent>(SearchContent.Idle)
                } else {
                    flow<SearchContent> {
                        audioPlayer.stopAll()
                        emit(SearchContent.Loading)
                        emit(freesoundRepository.search(query).toContent())
                    }
                }
            }

    val uiState: StateFlow<SearchUiState> =
        combine(
            content,
            query,
            audioPlayer.state,
            freesoundRepository.observeRecentSearches(),
            imports,
        ) { content, query, playback, recentSearches, imports ->
            SearchUiState(
                query = query.trim(),
                content = content.decorate(playback, imports),
                recentSearches = recentSearches,
                message = imports.message,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SearchUiState(),
        )

    fun onQueryChange(query: String) {
        this.query.value = query
    }

    fun onRetry() {
        retryRequests.update { it + 1 }
    }

    /** Only one preview plays at a time: starting one stops the others. */
    fun onTogglePreview(item: SearchResultUi) {
        if (audioPlayer.state.value.isActive(item.playbackId)) {
            audioPlayer.stop(item.playbackId)
        } else {
            audioPlayer.stopAll()
            audioPlayer.play(item.playbackId, item.previewUrl)
        }
    }

    fun onImport(item: SearchResultUi) {
        val sound = resultsById[item.id] ?: return
        if (item.id in importingIds.value) return
        importingIds.update { it + item.id }
        viewModelScope.launch {
            val result = soundImporter.import(sound)
            importingIds.update { it - item.id }
            message.value = when (result) {
                is ImportResult.Imported -> SearchMessage.Imported(sound.name)
                is ImportResult.AlreadyImported -> SearchMessage.AlreadyImported(sound.name)
                is ImportResult.Failure -> SearchMessage.ImportFailed(isOffline = result.error == ImportError.NO_CONNECTION)
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    fun onStopPreview() {
        audioPlayer.stopAll()
    }

    override fun onCleared() {
        audioPlayer.release()
    }

    private fun SearchResult.toContent(): SearchContent = when (this) {
        is SearchResult.Success -> {
            resultsById = sounds.associateBy { it.freesoundId }
            if (sounds.isEmpty()) {
                SearchContent.NoResult
            } else {
                SearchContent.Results(sounds.map { it.toResultUi() }, isOffline = isFromCache)
            }
        }
        is SearchResult.Failure -> SearchContent.Error(error)
    }

    private fun SearchContent.decorate(playback: PlaybackState, imports: Imports): SearchContent =
        if (this is SearchContent.Results) {
            copy(
                items = items.map {
                    it.copy(
                        isPlaying = it.playbackId in playback.playingIds,
                        isBuffering = it.playbackId in playback.loadingIds,
                        hasFailed = playback.failedId == it.playbackId,
                        importState = when (it.id) {
                            in imports.importedIds -> ImportState.IMPORTED
                            in imports.importingIds -> ImportState.IMPORTING
                            else -> ImportState.NOT_IMPORTED
                        },
                    )
                },
            )
        } else {
            this
        }

    private fun FreesoundSound.toResultUi() = SearchResultUi(
        id = freesoundId,
        name = name,
        details = "${formatDuration(durationMs / 1000.0)} · $author",
        playbackId = "freesound-$freesoundId",
        previewUrl = previewUrl,
    )

    private data class Imports(
        val importedIds: Set<Long>,
        val importingIds: Set<Long>,
        val message: SearchMessage?,
    )

    companion object {
        const val DEBOUNCE_MS = 400L
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                SearchViewModel(
                    freesoundRepository = container.freesoundRepository,
                    soundRepository = container.soundRepository,
                    soundImporter = container.soundImporter,
                    audioPlayer = container.createAudioPlayer(),
                )
            }
        }
    }
}
