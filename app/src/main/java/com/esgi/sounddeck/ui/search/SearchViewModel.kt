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
import com.esgi.sounddeck.domain.model.SearchResult
import com.esgi.sounddeck.domain.repository.FreesoundRepository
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

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val freesoundRepository: FreesoundRepository,
    private val audioPlayer: AudioPlayer,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val retryRequests = MutableStateFlow(0)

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
        ) { content, query, playback, recentSearches ->
            SearchUiState(
                query = query.trim(),
                content = content.withPlayback(playback),
                recentSearches = recentSearches,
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

    fun onStopPreview() {
        audioPlayer.stopAll()
    }

    override fun onCleared() {
        audioPlayer.release()
    }

    private fun SearchResult.toContent(): SearchContent = when (this) {
        is SearchResult.Success ->
            if (sounds.isEmpty()) {
                SearchContent.NoResult
            } else {
                SearchContent.Results(sounds.map { it.toResultUi() }, isOffline = isFromCache)
            }
        is SearchResult.Failure -> SearchContent.Error(error)
    }

    private fun SearchContent.withPlayback(playback: PlaybackState): SearchContent =
        if (this is SearchContent.Results) {
            copy(
                items = items.map {
                    it.copy(
                        isPlaying = it.playbackId in playback.playingIds,
                        isBuffering = it.playbackId in playback.loadingIds,
                        hasFailed = playback.failedId == it.playbackId,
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

    companion object {
        const val DEBOUNCE_MS = 400L
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                SearchViewModel(
                    freesoundRepository = container.freesoundRepository,
                    audioPlayer = container.createAudioPlayer(),
                )
            }
        }
    }
}
