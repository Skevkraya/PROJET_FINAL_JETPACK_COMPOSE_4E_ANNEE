package com.esgi.sounddeck.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.audio.AudioEditor
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.WaveformReader
import com.esgi.sounddeck.audio.observePosition
import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.ui.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Cuts a sound and changes its volume. The original is never modified:
 * the result is saved as a new sound of the library.
 */
class EditViewModel(
    savedStateHandle: SavedStateHandle,
    private val soundRepository: SoundRepository,
    private val waveformReader: WaveformReader,
    private val audioEditor: AudioEditor,
    private val audioPlayer: AudioPlayer,
    private val fileStorage: SoundFileStorage,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val soundId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.SOUND_ID_ARG)) { "Missing sound id" }
    private val state = MutableStateFlow<EditUiState>(EditUiState.Loading)
    private var original: Sound? = null

    val uiState: StateFlow<EditUiState> =
        combine(state, audioPlayer.state) { state, playback ->
            if (state is EditUiState.Editing) state.copy(isPreviewPlaying = playback.isActive(PREVIEW_ID)) else state
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = EditUiState.Loading,
        )

    /**
     * Position of the preview while it plays, from the start of the selection; null otherwise.
     * Kept apart from [uiState], as it changes many times a second.
     */
    val playbackPositionMs: StateFlow<Long?> = audioPlayer.observePosition(PREVIEW_ID)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        viewModelScope.launch { load() }
    }

    fun onNameChange(name: String) = updateEditing { it.copy(name = name) }

    /** The selection changes the sound to hear: the preview is stopped. */
    fun onSelectionChange(startMs: Long, endMs: Long) {
        audioPlayer.stop(PREVIEW_ID)
        updateEditing { editing ->
            val start = startMs.coerceIn(0, editing.durationMs)
            editing.copy(startMs = start, endMs = endMs.coerceIn(start, editing.durationMs))
        }
    }

    fun onGainChange(percent: Int) = updateEditing { it.copy(gainPercent = percent.coerceIn(0, MAX_GAIN_PERCENT)) }

    /** Plays the selection only, at the original volume. */
    fun onTogglePreview() {
        val editing = state.value as? EditUiState.Editing ?: return
        val sound = original ?: return
        if (audioPlayer.state.value.isActive(PREVIEW_ID)) {
            audioPlayer.stop(PREVIEW_ID)
        } else {
            audioPlayer.play(PREVIEW_ID, sound.uri, clipMs = editing.startMs..editing.endMs)
        }
    }

    fun onStopPreview() {
        audioPlayer.stop(PREVIEW_ID)
    }

    fun onErrorShown() = updateEditing { it.copy(hasError = false) }

    fun onSave() {
        val editing = state.value as? EditUiState.Editing ?: return
        val sound = original ?: return
        if (!editing.canSave) return
        audioPlayer.stop(PREVIEW_ID)
        updateEditing { it.copy(isSaving = true) }

        viewModelScope.launch {
            val file = fileStorage.newSoundFile()
            val uri = fileStorage.uriOf(file)
            try {
                audioEditor.export(sound.uri, editing.startMs, editing.endMs, editing.gainPercent / 100f, file)
                val copyId = soundRepository.addSound(
                    Sound(
                        name = editing.name.trim(),
                        uri = uri,
                        durationMs = editing.selectionMs,
                        origin = sound.origin,
                        createdAt = now(),
                        // Not the Freesound id: it identifies the original, and must stay unique in the library.
                        author = sound.author,
                        license = sound.license,
                    ),
                )
                updateEditing { it.copy(isSaving = false, savedSoundId = copyId) }
            } catch (e: CancellationException) {
                fileStorage.delete(uri)
                throw e
            } catch (e: Exception) {
                fileStorage.delete(uri)
                updateEditing { it.copy(isSaving = false, hasError = true) }
            }
        }
    }

    override fun onCleared() {
        audioPlayer.release()
    }

    private suspend fun load() {
        val sound = soundRepository.observeSound(soundId).first()
        if (sound == null) {
            state.value = EditUiState.NotFound
            return
        }
        original = sound
        state.value = EditUiState.Editing(
            durationMs = sound.durationMs,
            name = "${sound.name} (modifié)",
            startMs = 0,
            endMs = sound.durationMs,
        )
        val waveform = try {
            waveformReader.read(sound.uri, WAVEFORM_BARS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        updateEditing { it.copy(waveform = waveform) }
    }

    private fun updateEditing(transform: (EditUiState.Editing) -> EditUiState.Editing) {
        state.update { if (it is EditUiState.Editing) transform(it) else it }
    }

    companion object {
        const val MIN_SELECTION_MS = 500L
        const val MAX_GAIN_PERCENT = 200
        private const val WAVEFORM_BARS = 64
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val PREVIEW_ID = "edit-preview"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                EditViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    soundRepository = container.soundRepository,
                    waveformReader = container.waveformReader,
                    audioEditor = container.audioEditor,
                    audioPlayer = container.createAudioPlayer(),
                    fileStorage = container.soundFileStorage,
                )
            }
        }
    }
}
