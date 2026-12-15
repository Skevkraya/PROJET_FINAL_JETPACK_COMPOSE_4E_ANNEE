package com.esgi.sounddeck.ui.record

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.AudioRecorder
import com.esgi.sounddeck.audio.WaveformReader
import com.esgi.sounddeck.audio.normalizeAmplitude
import com.esgi.sounddeck.audio.observePosition
import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Records a sound, lets the user play it back and name it, then saves it to the library
 * with a button on the "Accueil" soundboard.
 *
 * @param elapsedClock monotonic clock in milliseconds, used for the stopwatch and the duration.
 * @param wallClock current time in milliseconds, stored as the sound's creation date.
 */
class RecordViewModel(
    private val recorder: AudioRecorder,
    private val audioPlayer: AudioPlayer,
    private val fileStorage: SoundFileStorage,
    private val soundRepository: SoundRepository,
    private val soundboardRepository: SoundboardRepository,
    private val waveformReader: WaveformReader,
    private val elapsedClock: () -> Long,
    private val wallClock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordUiState())

    val uiState: StateFlow<RecordUiState> =
        combine(_uiState, audioPlayer.state) { state, playback ->
            state.copy(isPreviewPlaying = playback.isActive(PREVIEW_ID))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = RecordUiState(),
        )

    /** Position of the preview while it plays, null otherwise; kept apart from [uiState], as it changes many times a second. */
    val playbackPositionMs: StateFlow<Long?> = audioPlayer.observePosition(PREVIEW_ID)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** File of the current recording, deleted unless the sound is saved. */
    private var recordingFile: File? = null
    private var startedAt = 0L
    private var recordedDurationMs = 0L
    private var tickerJob: Job? = null

    fun onStartRecording() {
        if (_uiState.value.phase == RecordPhase.RECORDING) return
        discardRecording()

        val file = fileStorage.newSoundFile()
        try {
            recorder.start(file)
        } catch (e: Exception) {
            fileStorage.delete(fileStorage.uriOf(file))
            _uiState.value = RecordUiState(message = RecordMessage.ERROR)
            return
        }
        recordingFile = file
        startedAt = elapsedClock()
        _uiState.value = RecordUiState(phase = RecordPhase.RECORDING)
        tickerJob = viewModelScope.launch {
            while (true) {
                val level = normalizeAmplitude(recorder.maxAmplitude())
                _uiState.update {
                    it.copy(
                        elapsedMs = elapsedClock() - startedAt,
                        liveLevels = (it.liveLevels + level).takeLast(LIVE_BARS),
                    )
                }
                delay(TICK_MS)
            }
        }
    }

    fun onStopRecording() {
        if (_uiState.value.phase != RecordPhase.RECORDING) return
        tickerJob?.cancel()
        val durationMs = elapsedClock() - startedAt
        val hasAudio = recorder.stop()

        if (!hasAudio || durationMs < MIN_DURATION_MS) {
            discardRecording()
            _uiState.value = RecordUiState(message = RecordMessage.TOO_SHORT)
            return
        }
        recordedDurationMs = durationMs
        _uiState.value = RecordUiState(phase = RecordPhase.RECORDED, elapsedMs = durationMs)
        viewModelScope.launch { suggestName() }
        recordingFile?.let { file -> viewModelScope.launch { readWaveform(file) } }
    }

    fun onTogglePreview() {
        val file = recordingFile ?: return
        if (_uiState.value.phase != RecordPhase.RECORDED) return
        audioPlayer.toggle(PREVIEW_ID, fileStorage.uriOf(file))
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun onRestart() {
        discardRecording()
        _uiState.value = RecordUiState()
    }

    fun onSave() {
        val file = recordingFile ?: return
        val state = _uiState.value
        if (!state.canSave) return
        audioPlayer.stop(PREVIEW_ID)
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                val sound = Sound(
                    name = state.name.trim(),
                    uri = fileStorage.uriOf(file),
                    durationMs = recordedDurationMs,
                    origin = SoundOrigin.RECORDED,
                    createdAt = wallClock(),
                )
                val soundId = soundRepository.addSound(sound)
                soundboardRepository.addSoundToSoundboard(soundId, HOME_SOUNDBOARD_ID)
                recordingFile = null
                _uiState.value = RecordUiState(message = RecordMessage.SAVED)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, message = RecordMessage.ERROR) }
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    /** Called when the screen leaves: a recording in progress is stopped and kept for later. */
    fun onLeave() {
        onStopRecording()
        audioPlayer.stop(PREVIEW_ID)
    }

    override fun onCleared() {
        tickerJob?.cancel()
        recorder.release()
        audioPlayer.release()
        recordingFile?.let { fileStorage.delete(fileStorage.uriOf(it)) }
    }

    private suspend fun suggestName() {
        val name = try {
            soundRepository.nextRecordingName()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        _uiState.update { if (it.phase == RecordPhase.RECORDED && it.name.isEmpty()) it.copy(name = name) else it }
    }

    private suspend fun readWaveform(file: File) {
        val waveform = try {
            waveformReader.read(fileStorage.uriOf(file), WAVEFORM_BARS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        _uiState.update { if (it.phase == RecordPhase.RECORDED && recordingFile == file) it.copy(waveform = waveform) else it }
    }

    private fun discardRecording() {
        audioPlayer.stop(PREVIEW_ID)
        recordingFile?.let { fileStorage.delete(fileStorage.uriOf(it)) }
        recordingFile = null
    }

    companion object {
        const val MIN_DURATION_MS = 1_000L
        private const val TICK_MS = 100L
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val PREVIEW_ID = "record-preview"
        const val LIVE_BARS = 48
        private const val WAVEFORM_BARS = 64

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                RecordViewModel(
                    recorder = container.createAudioRecorder(),
                    audioPlayer = container.createAudioPlayer(),
                    fileStorage = container.soundFileStorage,
                    soundRepository = container.soundRepository,
                    soundboardRepository = container.soundboardRepository,
                    waveformReader = container.waveformReader,
                    elapsedClock = SystemClock::elapsedRealtime,
                )
            }
        }
    }
}
