package com.esgi.sounddeck.ui.edit

import androidx.lifecycle.SavedStateHandle
import com.esgi.sounddeck.audio.FakeAudioEditor
import com.esgi.sounddeck.audio.FakeAudioPlayer
import com.esgi.sounddeck.audio.FakeWaveformReader
import com.esgi.sounddeck.data.file.FakeSoundFileStorage
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import com.esgi.sounddeck.testing.MainDispatcherRule
import com.esgi.sounddeck.ui.navigation.Routes
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val applause = Sound(
        id = 1,
        name = "Applaudissements",
        uri = "file:///sounds/1.mp3",
        durationMs = 4_000,
        origin = SoundOrigin.IMPORTED,
        createdAt = 0,
        freesoundId = 324187,
        author = "alice",
        license = "https://creativecommons.org/licenses/by/4.0/",
    )

    private val soundRepository = FakeSoundRepository(applause)
    private val waveformReader = FakeWaveformReader()
    private val audioEditor = FakeAudioEditor()
    private val audioPlayer = FakeAudioPlayer()
    private val fileStorage = FakeSoundFileStorage()

    private fun TestScope.createViewModel(soundId: Long = 1): EditViewModel {
        val viewModel = EditViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.SOUND_ID_ARG to soundId)),
            soundRepository = soundRepository,
            waveformReader = waveformReader,
            audioEditor = audioEditor,
            audioPlayer = audioPlayer,
            fileStorage = fileStorage,
            now = { 5_000L },
        )
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun EditViewModel.editing() = uiState.value as EditUiState.Editing

    @Test
    fun `starts with the whole sound selected, its waveform and a default name`() = runTest {
        val editing = createViewModel().editing()

        assertEquals("Applaudissements (modifié)", editing.name)
        assertEquals(0L, editing.startMs)
        assertEquals(4_000L, editing.endMs)
        assertEquals(100, editing.gainPercent)
        assertEquals(listOf(0.2f, 1f, 0.5f), editing.waveform)
        assertTrue(editing.canSave)
    }

    @Test
    fun `an unknown sound shows the not found state`() = runTest {
        assertEquals(EditUiState.NotFound, createViewModel(soundId = 99).uiState.value)
    }

    @Test
    fun `the selection stays within the sound`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSelectionChange(startMs = -200, endMs = 9_000)

        assertEquals(0L, viewModel.editing().startMs)
        assertEquals(4_000L, viewModel.editing().endMs)
    }

    @Test
    fun `the preview plays only the selection`() = runTest {
        val viewModel = createViewModel()
        viewModel.onSelectionChange(400, 2_800)

        viewModel.onTogglePreview()

        assertEquals(listOf(applause.uri), audioPlayer.playedUris)
        assertEquals(listOf<LongRange?>(400L..2_800L), audioPlayer.playedClips)
        assertTrue(viewModel.editing().isPreviewPlaying)
    }

    @Test
    fun `changing the selection stops the preview`() = runTest {
        val viewModel = createViewModel()
        viewModel.onTogglePreview()

        viewModel.onSelectionChange(400, 2_800)

        assertFalse(viewModel.editing().isPreviewPlaying)
    }

    @Test
    fun `the volume stays between 0 and 200 percent`() = runTest {
        val viewModel = createViewModel()

        viewModel.onGainChange(250)
        assertEquals(200, viewModel.editing().gainPercent)

        viewModel.onGainChange(-10)
        assertEquals(0, viewModel.editing().gainPercent)
    }

    @Test
    fun `saving exports the selection with its volume and adds a copy to the library`() = runTest {
        val viewModel = createViewModel()
        viewModel.onSelectionChange(400, 2_800)
        viewModel.onGainChange(120)
        viewModel.onNameChange("  Applaudissements (court) ")

        viewModel.onSave()

        val export = audioEditor.exports.single()
        assertEquals(applause.uri, export.sourceUri)
        assertEquals(400L, export.startMs)
        assertEquals(2_800L, export.endMs)
        assertEquals(1.2f, export.gain, 0.001f)

        val copy = soundRepository.allSounds.single { it.id != applause.id }
        assertEquals("Applaudissements (court)", copy.name)
        assertEquals(fileStorage.uriOf(export.target), copy.uri)
        assertEquals(2_400L, copy.durationMs)
        assertEquals(SoundOrigin.IMPORTED, copy.origin)
        assertEquals(5_000L, copy.createdAt)
        assertEquals("alice", copy.author)
        assertEquals(applause.license, copy.license)
        assertNull(copy.freesoundId)
        assertEquals(copy.id, viewModel.editing().savedSoundId)
    }

    @Test
    fun `the original sound is left untouched`() = runTest {
        val viewModel = createViewModel()
        viewModel.onSelectionChange(400, 2_800)

        viewModel.onSave()

        assertEquals(applause, soundRepository.allSounds.first { it.id == applause.id })
    }

    @Test
    fun `a failed export shows an error and leaves no file behind`() = runTest {
        audioEditor.error = IllegalStateException("Encoder unavailable")
        val viewModel = createViewModel()

        viewModel.onSave()

        val editing = viewModel.editing()
        assertTrue(editing.hasError)
        assertFalse(editing.isSaving)
        assertNull(editing.savedSoundId)
        assertEquals(1, soundRepository.allSounds.size)
        assertEquals(listOf(fileStorage.uriOf(audioEditor.exports.single().target)), fileStorage.deletedUris)

        viewModel.onErrorShown()
        assertFalse(viewModel.editing().hasError)
    }

    @Test
    fun `a too short selection or a blank name cannot be saved`() = runTest {
        val viewModel = createViewModel()

        viewModel.onSelectionChange(1_000, 1_300)
        assertFalse(viewModel.editing().canSave)
        viewModel.onSave()
        assertTrue(audioEditor.exports.isEmpty())

        viewModel.onSelectionChange(0, 4_000)
        viewModel.onNameChange("   ")
        assertFalse(viewModel.editing().canSave)
    }

    @Test
    fun `an unreadable sound can still be edited, without waveform`() = runTest {
        waveformReader.error = IllegalStateException("Unsupported format")

        val editing = createViewModel().editing()

        assertTrue(editing.waveform.isEmpty())
        assertEquals(4_000L, editing.endMs)
    }
}
