package com.esgi.sounddeck.ui.soundboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.PlaybackState
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.SoundboardButton
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import com.esgi.sounddeck.ui.common.formatDuration
import kotlin.random.Random
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SoundboardViewModel(
    private val soundboardRepository: SoundboardRepository,
    private val audioPlayer: AudioPlayer,
    private val soundboardId: Long = HOME_SOUNDBOARD_ID,
) : ViewModel() {

    val uiState: StateFlow<SoundboardUiState> =
        combine(soundboardRepository.observeButtons(soundboardId), audioPlayer.state) { buttons, playback ->
            SoundboardUiState(isLoading = false, tiles = buttons.map { it.toTileUi(playback) })
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SoundboardUiState(),
        )

    fun onTileClick(tile: SoundTileUi) {
        audioPlayer.toggle(playbackId(tile.soundId), tile.uri)
    }

    fun onStopAll() {
        audioPlayer.stopAll()
    }

    fun onRemoveTile(tile: SoundTileUi) {
        audioPlayer.stop(playbackId(tile.soundId))
        viewModelScope.launch { soundboardRepository.removeButton(tile.buttonId) }
    }

    override fun onCleared() {
        audioPlayer.release()
    }

    private fun SoundboardButton.toTileUi(playback: PlaybackState) = SoundTileUi(
        buttonId = id,
        soundId = sound.id,
        name = sound.name,
        uri = sound.uri,
        duration = formatDuration(sound.durationMs / 1000.0),
        isPlaying = playback.isActive(playbackId(sound.id)),
        colorIndex = Random(id).nextInt(TILE_COLOR_COUNT),
    )

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        private fun playbackId(soundId: Long) = "sound-$soundId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                SoundboardViewModel(container.soundboardRepository, container.createAudioPlayer())
            }
        }
    }
}
