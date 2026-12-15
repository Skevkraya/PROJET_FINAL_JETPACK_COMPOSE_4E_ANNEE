package com.esgi.sounddeck.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.WaveformReader
import com.esgi.sounddeck.audio.observePosition
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.SoundExporter
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import com.esgi.sounddeck.ui.common.formatDuration
import com.esgi.sounddeck.ui.common.formatLicense
import com.esgi.sounddeck.ui.common.formatLongDate
import com.esgi.sounddeck.ui.navigation.Routes
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * @param savedStateHandle holds the navigation arguments, including the id of the sound to show.
 */
class SoundDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val soundRepository: SoundRepository,
    private val soundboardRepository: SoundboardRepository,
    private val audioPlayer: AudioPlayer,
    private val waveformReader: WaveformReader,
    private val soundExporter: SoundExporter,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val soundId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.SOUND_ID_ARG)) { "Missing sound id" }
    private val playbackId = "detail-$soundId"
    private val deletion = MutableStateFlow(Deletion.NONE)
    private val waveform = MutableStateFlow<List<Float>>(emptyList())
    private val message = MutableStateFlow<DetailMessage?>(null)

    /** What the screen shows besides the sound itself, grouped because `combine` takes five flows at most. */
    private val extras = combine(deletion, waveform, message) { deletion, waveform, message ->
        Extras(deletion, waveform, message)
    }

    init {
        viewModelScope.launch { readWaveform() }
    }

    val uiState: StateFlow<SoundDetailUiState> =
        combine(
            soundRepository.observeSound(soundId),
            soundboardRepository.observeButtons(HOME_SOUNDBOARD_ID),
            audioPlayer.state,
            extras,
        ) { sound, homeButtons, playback, extras ->
            val deletion = extras.deletion
            val state: SoundDetailUiState = when {
                deletion == Deletion.DONE -> SoundDetailUiState.Deleted
                // While deleting, the sound disappears before the deletion ends: not a missing sound.
                sound == null && deletion == Deletion.IN_PROGRESS -> SoundDetailUiState.Loading
                sound == null -> SoundDetailUiState.NotFound
                else -> SoundDetailUiState.Loaded(
                    sound = sound.toDetailUi(),
                    homeButtonId = homeButtons.firstOrNull { it.sound.id == soundId }?.id,
                    isPlaying = playback.isActive(playbackId),
                    waveform = extras.waveform,
                    message = extras.message,
                )
            }
            state
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SoundDetailUiState.Loading,
        )

    /** Position of the sound while it plays, null otherwise; kept apart from [uiState], as it changes many times a second. */
    val playbackPositionMs: StateFlow<Long?> = audioPlayer.observePosition(playbackId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onTogglePlay() {
        val state = uiState.value as? SoundDetailUiState.Loaded ?: return
        audioPlayer.toggle(playbackId, state.sound.uri)
    }

    fun onStopPlayback() {
        audioPlayer.stopAll()
    }

    fun onToggleFavorite() {
        val state = uiState.value as? SoundDetailUiState.Loaded ?: return
        viewModelScope.launch { soundRepository.setFavorite(soundId, !state.sound.isFavorite) }
    }

    /** Adds the sound to the home soundboard, or removes its button if it is already there. */
    fun onToggleSoundboard() {
        val state = uiState.value as? SoundDetailUiState.Loaded ?: return
        viewModelScope.launch {
            val buttonId = state.homeButtonId
            if (buttonId != null) {
                soundboardRepository.removeButton(buttonId)
            } else {
                soundboardRepository.addSoundToSoundboard(soundId, HOME_SOUNDBOARD_ID)
            }
        }
    }

    fun onDelete() {
        if (deletion.value != Deletion.NONE) return
        audioPlayer.stopAll()
        deletion.value = Deletion.IN_PROGRESS
        viewModelScope.launch {
            soundRepository.deleteSound(soundId)
            deletion.value = Deletion.DONE
        }
    }

    private suspend fun readWaveform() {
        val sound = soundRepository.observeSound(soundId).first() ?: return
        waveform.value = try {
            waveformReader.read(sound.uri, WAVEFORM_BARS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Copies the sound to [targetUri], the document the user created in the system file picker. */
    fun onExport(targetUri: String) {
        val state = uiState.value as? SoundDetailUiState.Loaded ?: return
        viewModelScope.launch {
            message.value = try {
                soundExporter.export(state.sound.uri, targetUri)
                DetailMessage.EXPORTED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DetailMessage.EXPORT_FAILED
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    override fun onCleared() {
        audioPlayer.release()
    }

    private fun Sound.toDetailUi() = SoundDetailUi(
        name = name,
        uri = uri,
        origin = when (origin) {
            SoundOrigin.RECORDED -> "Enregistré au micro"
            SoundOrigin.IMPORTED -> "Importé du catalogue Freesound"
        },
        duration = formatDuration(durationMs / 1000.0),
        durationMs = durationMs,
        addedOn = formatLongDate(createdAt, zoneId),
        author = author,
        license = license?.let { formatLicense(it) },
        isFavorite = isFavorite,
        exportFileName = exportFileName(name, uri),
    )

    private enum class Deletion { NONE, IN_PROGRESS, DONE }

    private data class Extras(val deletion: Deletion, val waveform: List<Float>, val message: DetailMessage?)

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val WAVEFORM_BARS = 64

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                SoundDetailViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    soundRepository = container.soundRepository,
                    soundboardRepository = container.soundboardRepository,
                    audioPlayer = container.createAudioPlayer(),
                    waveformReader = container.waveformReader,
                    soundExporter = container.soundExporter,
                )
            }
        }
    }
}
