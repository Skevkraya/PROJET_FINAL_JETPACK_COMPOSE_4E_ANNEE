package com.esgi.sounddeck.ui.soundboard

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.audio.AudioRecorder
import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import com.esgi.sounddeck.ui.common.formatDuration
import com.esgi.sounddeck.ui.record.RecordMessage
import com.esgi.sounddeck.ui.record.RecordViewModel
import com.esgi.sounddeck.ui.record.nextRecordingName
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuickRecordUiState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0,
    val message: RecordMessage? = null,
) {
    /** Elapsed time as `m:ss`, rounded down like a stopwatch. */
    val elapsed: String get() = formatDuration((elapsedMs / 1_000).toDouble())
}

/**
 * Hold-to-record button of the soundboard: recording starts on press and stops on release.
 * A long enough recording is saved right away under an automatic name, with a button on [soundboardId].
 *
 * @param elapsedClock monotonic clock in milliseconds, used for the stopwatch and the duration.
 * @param wallClock current time in milliseconds, stored as the sound's creation date.
 */
class QuickRecordViewModel(
    private val recorder: AudioRecorder,
    private val fileStorage: SoundFileStorage,
    private val soundRepository: SoundRepository,
    private val soundboardRepository: SoundboardRepository,
    private val elapsedClock: () -> Long,
    private val wallClock: () -> Long = System::currentTimeMillis,
    private val soundboardId: Long = HOME_SOUNDBOARD_ID,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickRecordUiState())
    val uiState: StateFlow<QuickRecordUiState> = _uiState.asStateFlow()

    /** File of the recording in progress; deleted if the recording is not kept. */
    private var recordingFile: File? = null
    private var startedAt = 0L
    private var tickerJob: Job? = null

    fun onPress() {
        if (recordingFile != null) return
        val file = fileStorage.newSoundFile()
        try {
            recorder.start(file)
        } catch (e: Exception) {
            fileStorage.delete(fileStorage.uriOf(file))
            _uiState.update { it.copy(message = RecordMessage.ERROR) }
            return
        }
        recordingFile = file
        startedAt = elapsedClock()
        _uiState.value = QuickRecordUiState(isRecording = true)
        tickerJob = viewModelScope.launch {
            while (true) {
                _uiState.update { it.copy(elapsedMs = elapsedClock() - startedAt) }
                delay(TICK_MS)
            }
        }
    }

    /** Safe to call more than once: does nothing when no recording is in progress. */
    fun onRelease() {
        val file = recordingFile ?: return
        recordingFile = null
        tickerJob?.cancel()
        val durationMs = elapsedClock() - startedAt
        val hasAudio = recorder.stop()

        if (!hasAudio || durationMs < RecordViewModel.MIN_DURATION_MS) {
            fileStorage.delete(fileStorage.uriOf(file))
            _uiState.value = QuickRecordUiState(message = RecordMessage.TOO_SHORT)
            return
        }
        _uiState.value = QuickRecordUiState()
        viewModelScope.launch { save(file, durationMs) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        recorder.release()
        recordingFile?.let { fileStorage.delete(fileStorage.uriOf(it)) }
    }

    private suspend fun save(file: File, durationMs: Long) {
        val uri = fileStorage.uriOf(file)
        var soundId: Long? = null
        try {
            val sound = Sound(
                name = soundRepository.nextRecordingName(),
                uri = uri,
                durationMs = durationMs,
                origin = SoundOrigin.RECORDED,
                createdAt = wallClock(),
            )
            soundId = soundRepository.addSound(sound)
            soundboardRepository.addSoundToSoundboard(soundId, soundboardId)
            _uiState.update { it.copy(message = RecordMessage.SAVED) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Once the sound is in the library its file must stay, even if the soundboard button is missing.
            if (soundId == null) fileStorage.delete(uri)
            _uiState.update { it.copy(message = RecordMessage.ERROR) }
        }
    }

    companion object {
        private const val TICK_MS = 100L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                QuickRecordViewModel(
                    recorder = container.createAudioRecorder(),
                    fileStorage = container.soundFileStorage,
                    soundRepository = container.soundRepository,
                    soundboardRepository = container.soundboardRepository,
                    elapsedClock = SystemClock::elapsedRealtime,
                )
            }
        }
    }
}
