package com.esgi.sounddeck.ui.record

import com.esgi.sounddeck.audio.FakeAudioPlayer
import com.esgi.sounddeck.audio.FakeAudioRecorder
import com.esgi.sounddeck.audio.FakeWaveformReader
import com.esgi.sounddeck.data.file.FakeSoundFileStorage
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import com.esgi.sounddeck.domain.repository.FakeSoundboardRepository
import com.esgi.sounddeck.domain.sound
import com.esgi.sounddeck.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecordViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recorder = FakeAudioRecorder()
    private val audioPlayer = FakeAudioPlayer()
    private val fileStorage = FakeSoundFileStorage()
    private val soundRepository = FakeSoundRepository(
        sound(id = 1, name = "Mon rire"),
        sound(id = 2, name = "Klaxon").copy(origin = SoundOrigin.IMPORTED),
    )
    private val soundboardRepository = FakeSoundboardRepository()
    private val waveformReader = FakeWaveformReader()
    private var now = 10_000L

    private fun TestScope.createViewModel(): RecordViewModel {
        val viewModel = RecordViewModel(
            recorder = recorder,
            audioPlayer = audioPlayer,
            fileStorage = fileStorage,
            soundRepository = soundRepository,
            soundboardRepository = soundboardRepository,
            waveformReader = waveformReader,
            elapsedClock = { now },
            wallClock = { CREATED_AT },
        )
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun RecordViewModel.record(durationMs: Long) {
        onStartRecording()
        now += durationMs
        onStopRecording()
    }

    private val recordedUri get() = fileStorage.uriOf(recorder.startedFiles.last())

    @Test
    fun `starts ready to record`() = runTest {
        val state = createViewModel().uiState.value

        assertEquals(RecordPhase.READY, state.phase)
        assertEquals("0:00", state.elapsed)
        assertFalse(state.canSave)
    }

    @Test
    fun `starting records into a new sound file`() = runTest {
        val viewModel = createViewModel()

        viewModel.onStartRecording()

        assertEquals(RecordPhase.RECORDING, viewModel.uiState.value.phase)
        assertTrue(recorder.isRecording)
        assertEquals(1, recorder.startedFiles.size)
        viewModel.onStopRecording()
    }

    @Test
    fun `the stopwatch follows the elapsed time`() = runTest {
        val viewModel = createViewModel()
        viewModel.onStartRecording()

        now += 2_600
        advanceTimeBy(150)

        assertEquals("0:02", viewModel.uiState.value.elapsed)
        viewModel.onStopRecording()
    }

    @Test
    fun `a recording of one second or more is kept and gets a default name`() = runTest {
        val viewModel = createViewModel()

        viewModel.record(durationMs = 3_400)

        val state = viewModel.uiState.value
        assertEquals(RecordPhase.RECORDED, state.phase)
        assertEquals(3_400, state.elapsedMs)
        assertEquals("Enregistrement 2", state.name)
        assertTrue(state.canSave)
        assertFalse(recorder.isRecording)
        assertTrue(fileStorage.deletedUris.isEmpty())
    }

    @Test
    fun `a recording shorter than one second is discarded`() = runTest {
        val viewModel = createViewModel()

        viewModel.record(durationMs = RecordViewModel.MIN_DURATION_MS - 1)

        val state = viewModel.uiState.value
        assertEquals(RecordPhase.READY, state.phase)
        assertEquals(RecordMessage.TOO_SHORT, state.message)
        assertEquals(listOf(recordedUri), fileStorage.deletedUris)
    }

    @Test
    fun `a recording without audio data is discarded`() = runTest {
        val viewModel = createViewModel()
        recorder.capturesAudio = false

        viewModel.record(durationMs = 2_000)

        assertEquals(RecordPhase.READY, viewModel.uiState.value.phase)
        assertEquals(RecordMessage.TOO_SHORT, viewModel.uiState.value.message)
        assertEquals(listOf(recordedUri), fileStorage.deletedUris)
    }

    @Test
    fun `a microphone failure shows an error and deletes the file`() = runTest {
        val viewModel = createViewModel()
        recorder.failOnStart = true

        viewModel.onStartRecording()

        assertEquals(RecordPhase.READY, viewModel.uiState.value.phase)
        assertEquals(RecordMessage.ERROR, viewModel.uiState.value.message)
        assertEquals(1, fileStorage.deletedUris.size)
    }

    @Test
    fun `saving adds the sound to the library and a button to Accueil`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 2_500)
        viewModel.onNameChange("  Ma blague  ")

        viewModel.onSave()

        val saved = soundRepository.allSounds.last()
        assertEquals("Ma blague", saved.name)
        assertEquals(recordedUri, saved.uri)
        assertEquals(2_500, saved.durationMs)
        assertEquals(SoundOrigin.RECORDED, saved.origin)
        assertEquals(CREATED_AT, saved.createdAt)
        assertEquals(listOf(saved.id to HOME_SOUNDBOARD_ID), soundboardRepository.addedSounds)

        val state = viewModel.uiState.value
        assertEquals(RecordPhase.READY, state.phase)
        assertEquals(RecordMessage.SAVED, state.message)
        assertTrue(fileStorage.deletedUris.isEmpty())
    }

    @Test
    fun `a blank name cannot be saved`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 2_000)
        viewModel.onNameChange("   ")

        viewModel.onSave()

        assertFalse(viewModel.uiState.value.canSave)
        assertEquals(2, soundRepository.allSounds.size)
        assertEquals(RecordPhase.RECORDED, viewModel.uiState.value.phase)
    }

    @Test
    fun `a save failure keeps the recording and shows an error`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 2_000)
        soundRepository.failOnAdd = true

        viewModel.onSave()

        val state = viewModel.uiState.value
        assertEquals(RecordPhase.RECORDED, state.phase)
        assertEquals(RecordMessage.ERROR, state.message)
        assertFalse(state.isSaving)
        assertTrue(fileStorage.deletedUris.isEmpty())
    }

    @Test
    fun `restarting discards the recording`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 2_000)

        viewModel.onRestart()

        assertEquals(RecordPhase.READY, viewModel.uiState.value.phase)
        assertEquals(listOf(recordedUri), fileStorage.deletedUris)
    }

    @Test
    fun `recording again discards the previous unsaved recording`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 2_000)
        val firstUri = recordedUri

        viewModel.record(durationMs = 2_000)

        assertEquals(listOf(firstUri), fileStorage.deletedUris)
        assertEquals(RecordPhase.RECORDED, viewModel.uiState.value.phase)
    }

    @Test
    fun `the preview plays the recording and stops on second tap`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 2_000)

        viewModel.onTogglePreview()

        assertEquals(listOf(recordedUri), audioPlayer.playedUris)
        assertTrue(viewModel.uiState.value.isPreviewPlaying)

        viewModel.onTogglePreview()

        assertFalse(viewModel.uiState.value.isPreviewPlaying)
    }

    @Test
    fun `leaving the screen while recording stops and keeps the recording`() = runTest {
        val viewModel = createViewModel()
        viewModel.onStartRecording()
        now += 1_500

        viewModel.onLeave()

        assertFalse(recorder.isRecording)
        assertEquals(RecordPhase.RECORDED, viewModel.uiState.value.phase)
    }

    @Test
    fun `a shown message is cleared`() = runTest {
        val viewModel = createViewModel()
        viewModel.record(durationMs = 100)

        viewModel.onMessageShown()

        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `while recording, the live waveform follows the microphone level`() = runTest {
        val viewModel = createViewModel()
        recorder.amplitude = 32_767
        viewModel.onStartRecording()

        advanceTimeBy(250)

        val levels = viewModel.uiState.value.liveLevels
        assertEquals(3, levels.size)
        assertTrue(levels.all { it == 1f })
        viewModel.onStopRecording()
    }

    @Test
    fun `the live waveform keeps only the last moments`() = runTest {
        val viewModel = createViewModel()
        viewModel.onStartRecording()

        advanceTimeBy(100L * (RecordViewModel.LIVE_BARS + 10))

        assertEquals(RecordViewModel.LIVE_BARS, viewModel.uiState.value.liveLevels.size)
        viewModel.onStopRecording()
    }

    @Test
    fun `a finished recording shows the waveform of its file`() = runTest {
        val viewModel = createViewModel()

        viewModel.record(durationMs = 2_000)

        assertEquals(listOf(recordedUri), waveformReader.readUris)
        assertEquals(listOf(0.2f, 1f, 0.5f), viewModel.uiState.value.waveform)
        assertTrue(viewModel.uiState.value.liveLevels.isEmpty())
    }

    @Test
    fun `an unreadable recording is kept, without waveform`() = runTest {
        waveformReader.error = IllegalStateException("Unsupported format")
        val viewModel = createViewModel()

        viewModel.record(durationMs = 2_000)

        assertEquals(RecordPhase.RECORDED, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.waveform.isEmpty())
    }

    private companion object {
        const val CREATED_AT = 1_765_000_000_000L
    }
}
