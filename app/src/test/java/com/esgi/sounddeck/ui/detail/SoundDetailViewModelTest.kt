package com.esgi.sounddeck.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.esgi.sounddeck.audio.FakeAudioPlayer
import com.esgi.sounddeck.audio.FakeWaveformReader
import com.esgi.sounddeck.audio.POSITION_INTERVAL_MS
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.model.SoundboardButton
import com.esgi.sounddeck.domain.repository.FakeSoundExporter
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import com.esgi.sounddeck.domain.repository.FakeSoundboardRepository
import com.esgi.sounddeck.testing.MainDispatcherRule
import com.esgi.sounddeck.ui.navigation.Routes
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneOffset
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
class SoundDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val applause = Sound(
        id = 1,
        name = "Applaudissements",
        uri = "file:///sounds/1.m4a",
        durationMs = 4_000,
        origin = SoundOrigin.IMPORTED,
        createdAt = LocalDateTime.parse("2026-11-18T12:00:00").toInstant(ZoneOffset.UTC).toEpochMilli(),
        freesoundId = 324187,
        author = "alice",
        license = "https://creativecommons.org/licenses/by/4.0/",
    )
    private val laugh = Sound(
        id = 2,
        name = "Mon rire",
        uri = "file:///sounds/2.m4a",
        durationMs = 2_000,
        origin = SoundOrigin.RECORDED,
        createdAt = 0,
    )

    private val soundRepository = FakeSoundRepository(applause, laugh)
    private val soundboardRepository = FakeSoundboardRepository(
        SoundboardButton(id = 10, soundboardId = HOME_SOUNDBOARD_ID, position = 0, sound = laugh),
    )
    private val audioPlayer = FakeAudioPlayer()
    private val waveformReader = FakeWaveformReader()
    private val soundExporter = FakeSoundExporter()

    private fun TestScope.createViewModel(soundId: Long): SoundDetailViewModel {
        val viewModel = SoundDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.SOUND_ID_ARG to soundId)),
            soundRepository = soundRepository,
            soundboardRepository = soundboardRepository,
            audioPlayer = audioPlayer,
            waveformReader = waveformReader,
            soundExporter = soundExporter,
            zoneId = ZoneOffset.UTC,
        )
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun SoundDetailViewModel.loaded() = uiState.value as SoundDetailUiState.Loaded

    @Test
    fun `shows the sound given by the navigation argument`() = runTest {
        val sound = createViewModel(soundId = 1).loaded().sound

        assertEquals("Applaudissements", sound.name)
        assertEquals("Importé du catalogue Freesound", sound.origin)
        assertEquals("0:04", sound.duration)
        assertEquals("18 nov. 2026", sound.addedOn)
        assertEquals("alice", sound.author)
        assertEquals("CC BY 4.0", sound.license)
    }

    @Test
    fun `a recorded sound has no author nor license`() = runTest {
        val sound = createViewModel(soundId = 2).loaded().sound

        assertEquals("Enregistré au micro", sound.origin)
        assertNull(sound.author)
        assertNull(sound.license)
    }

    @Test
    fun `an unknown id shows the not found state`() = runTest {
        assertEquals(SoundDetailUiState.NotFound, createViewModel(soundId = 99).uiState.value)
    }

    @Test
    fun `toggling the favorite updates the sound`() = runTest {
        val viewModel = createViewModel(soundId = 1)

        viewModel.onToggleFavorite()
        assertTrue(viewModel.loaded().sound.isFavorite)

        viewModel.onToggleFavorite()
        assertFalse(viewModel.loaded().sound.isFavorite)
    }

    @Test
    fun `a sound not on the soundboard can be added to it`() = runTest {
        val viewModel = createViewModel(soundId = 1)
        assertFalse(viewModel.loaded().isOnSoundboard)

        viewModel.onToggleSoundboard()

        assertEquals(listOf(1L to HOME_SOUNDBOARD_ID), soundboardRepository.addedSounds)
    }

    @Test
    fun `a sound on the soundboard can be removed from it`() = runTest {
        val viewModel = createViewModel(soundId = 2)
        assertTrue(viewModel.loaded().isOnSoundboard)

        viewModel.onToggleSoundboard()

        assertEquals(listOf(10L), soundboardRepository.removedButtonIds)
        assertFalse(viewModel.loaded().isOnSoundboard)
    }

    @Test
    fun `play plays the sound, and a second tap stops it`() = runTest {
        val viewModel = createViewModel(soundId = 1)

        viewModel.onTogglePlay()
        assertEquals(listOf(applause.uri), audioPlayer.playedUris)
        assertTrue(viewModel.loaded().isPlaying)

        viewModel.onTogglePlay()
        assertFalse(viewModel.loaded().isPlaying)
    }

    @Test
    fun `deleting the sound stops it, deletes it and closes the screen`() = runTest {
        val viewModel = createViewModel(soundId = 1)
        viewModel.onTogglePlay()

        viewModel.onDelete()

        assertTrue(audioPlayer.state.value.playingIds.isEmpty())
        assertEquals(listOf(laugh.id), soundRepository.allSounds.map { it.id })
        assertEquals(SoundDetailUiState.Deleted, viewModel.uiState.value)
    }

    @Test
    fun `leaving the screen stops the sound`() = runTest {
        val viewModel = createViewModel(soundId = 1)
        viewModel.onTogglePlay()

        viewModel.onStopPlayback()

        assertFalse(viewModel.loaded().isPlaying)
    }

    @Test
    fun `the waveform of the sound file is shown`() = runTest {
        val viewModel = createViewModel(soundId = 1)

        assertEquals(listOf(applause.uri), waveformReader.readUris)
        assertEquals(listOf(0.2f, 1f, 0.5f), viewModel.loaded().waveform)
    }

    @Test
    fun `an unreadable file shows the sound without waveform`() = runTest {
        waveformReader.error = IllegalStateException("Unsupported format")

        val viewModel = createViewModel(soundId = 1)

        assertEquals("Applaudissements", viewModel.loaded().sound.name)
        assertTrue(viewModel.loaded().waveform.isEmpty())
    }

    @Test
    fun `the export file name uses the sound name and extension`() = runTest {
        assertEquals("Mon rire.m4a", createViewModel(soundId = 2).loaded().sound.exportFileName)
    }

    @Test
    fun `exporting copies the sound to the chosen document`() = runTest {
        val viewModel = createViewModel(soundId = 1)

        viewModel.onExport("content://downloads/42")

        assertEquals(listOf(applause.uri to "content://downloads/42"), soundExporter.exports)
        assertEquals(DetailMessage.EXPORTED, viewModel.loaded().message)

        viewModel.onMessageShown()
        assertNull(viewModel.loaded().message)
    }

    @Test
    fun `a failed export is reported`() = runTest {
        soundExporter.error = IOException("Document deleted")
        val viewModel = createViewModel(soundId = 1)

        viewModel.onExport("content://downloads/42")

        assertEquals(DetailMessage.EXPORT_FAILED, viewModel.loaded().message)
    }

    @Test
    fun `while the sound plays, its position is exposed, and cleared when it stops`() = runTest {
        val viewModel = createViewModel(soundId = 1)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.playbackPositionMs.collect {} }
        assertNull(viewModel.playbackPositionMs.value)

        viewModel.onTogglePlay()
        audioPlayer.positions["detail-1"] = 1_200
        advanceTimeBy(POSITION_INTERVAL_MS + 1)
        assertEquals(1_200L, viewModel.playbackPositionMs.value)

        viewModel.onTogglePlay()
        assertNull(viewModel.playbackPositionMs.value)
    }
}
