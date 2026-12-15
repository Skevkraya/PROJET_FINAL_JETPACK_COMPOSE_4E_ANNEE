package com.esgi.sounddeck.ui.soundboard

import com.esgi.sounddeck.audio.FakeAudioRecorder
import com.esgi.sounddeck.data.file.FakeSoundFileStorage
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import com.esgi.sounddeck.domain.repository.FakeSoundboardRepository
import com.esgi.sounddeck.domain.sound
import com.esgi.sounddeck.testing.MainDispatcherRule
import com.esgi.sounddeck.ui.record.RecordMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuickRecordViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recorder = FakeAudioRecorder()
    private val fileStorage = FakeSoundFileStorage()
    private val soundRepository = FakeSoundRepository(
        sound(id = 1, name = "Mon rire"),
        sound(id = 2, name = "Klaxon").copy(origin = SoundOrigin.IMPORTED),
    )
    private val soundboardRepository = FakeSoundboardRepository()
    private var now = 10_000L

    private fun createViewModel(soundboardId: Long = HOME_SOUNDBOARD_ID) = QuickRecordViewModel(
        recorder = recorder,
        fileStorage = fileStorage,
        soundRepository = soundRepository,
        soundboardRepository = soundboardRepository,
        elapsedClock = { now },
        wallClock = { CREATED_AT },
        soundboardId = soundboardId,
    )

    private fun QuickRecordViewModel.hold(durationMs: Long) {
        onPress()
        now += durationMs
        onRelease()
    }

    private val recordedUri get() = fileStorage.uriOf(recorder.startedFiles.last())

    @Test
    fun `pressing starts recording into a new sound file`() = runTest {
        val viewModel = createViewModel()

        viewModel.onPress()

        assertTrue(viewModel.uiState.value.isRecording)
        assertTrue(recorder.isRecording)
        assertEquals(1, recorder.startedFiles.size)
        viewModel.onRelease()
    }

    @Test
    fun `the stopwatch follows the time held`() = runTest {
        val viewModel = createViewModel()

        viewModel.onPress()
        now += 2_500
        advanceTimeBy(150)

        assertEquals(2_500, viewModel.uiState.value.elapsedMs)
        assertEquals("0:02", viewModel.uiState.value.elapsed)
        viewModel.onRelease()
    }

    @Test
    fun `a second press while recording is ignored`() = runTest {
        val viewModel = createViewModel()

        viewModel.onPress()
        viewModel.onPress()

        assertEquals(1, recorder.startedFiles.size)
        viewModel.onRelease()
    }

    @Test
    fun `releasing after one second or more saves the sound and adds it to the soundboard`() = runTest {
        val viewModel = createViewModel(soundboardId = 7)

        viewModel.hold(durationMs = 1_800)

        val saved = soundRepository.allSounds.last()
        assertEquals("Enregistrement 2", saved.name)
        assertEquals(recordedUri, saved.uri)
        assertEquals(1_800, saved.durationMs)
        assertEquals(SoundOrigin.RECORDED, saved.origin)
        assertEquals(CREATED_AT, saved.createdAt)
        assertEquals(listOf(saved.id to 7L), soundboardRepository.addedSounds)
        assertFalse(recorder.isRecording)
        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(RecordMessage.SAVED, viewModel.uiState.value.message)
        assertTrue(fileStorage.deletedUris.isEmpty())
    }

    @Test
    fun `each new recording gets the next automatic name`() = runTest {
        val viewModel = createViewModel()

        viewModel.hold(durationMs = 1_000)
        viewModel.hold(durationMs = 1_000)

        assertEquals(
            listOf("Enregistrement 2", "Enregistrement 3"),
            soundRepository.allSounds.drop(2).map { it.name },
        )
    }

    @Test
    fun `releasing before one second creates nothing`() = runTest {
        val viewModel = createViewModel()

        viewModel.hold(durationMs = 900)

        assertEquals(2, soundRepository.allSounds.size)
        assertTrue(soundboardRepository.addedSounds.isEmpty())
        assertEquals(listOf(recordedUri), fileStorage.deletedUris)
        assertEquals(RecordMessage.TOO_SHORT, viewModel.uiState.value.message)
    }

    @Test
    fun `a recording with no audio captured is discarded`() = runTest {
        recorder.capturesAudio = false
        val viewModel = createViewModel()

        viewModel.hold(durationMs = 3_000)

        assertEquals(2, soundRepository.allSounds.size)
        assertEquals(listOf(recordedUri), fileStorage.deletedUris)
        assertEquals(RecordMessage.TOO_SHORT, viewModel.uiState.value.message)
    }

    @Test
    fun `a microphone failure shows an error and deletes the empty file`() = runTest {
        recorder.failOnStart = true
        val viewModel = createViewModel()

        viewModel.onPress()

        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(RecordMessage.ERROR, viewModel.uiState.value.message)
        assertEquals(listOf("file://sounds/1.m4a"), fileStorage.deletedUris)
    }

    @Test
    fun `a failed save shows an error and deletes the file`() = runTest {
        soundRepository.failOnAdd = true
        val viewModel = createViewModel()

        viewModel.hold(durationMs = 2_000)

        assertEquals(RecordMessage.ERROR, viewModel.uiState.value.message)
        assertEquals(listOf(recordedUri), fileStorage.deletedUris)
        assertTrue(soundboardRepository.addedSounds.isEmpty())
    }

    @Test
    fun `releasing without a recording in progress does nothing`() = runTest {
        val viewModel = createViewModel()

        viewModel.onRelease()

        assertEquals(QuickRecordUiState(), viewModel.uiState.value)
        assertTrue(fileStorage.deletedUris.isEmpty())
    }

    @Test
    fun `the message is cleared once shown`() = runTest {
        val viewModel = createViewModel()
        viewModel.hold(durationMs = 500)

        viewModel.onMessageShown()

        assertNull(viewModel.uiState.value.message)
    }

    private companion object {
        const val CREATED_AT = 1_765_000_000_000L
    }
}
