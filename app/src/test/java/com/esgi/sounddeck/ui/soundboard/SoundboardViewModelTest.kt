package com.esgi.sounddeck.ui.soundboard

import com.esgi.sounddeck.audio.FakeAudioPlayer
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.SoundboardButton
import com.esgi.sounddeck.domain.repository.FakeSoundboardRepository
import com.esgi.sounddeck.domain.sound
import com.esgi.sounddeck.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SoundboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val bip = sound(id = 1, name = "Bip", durationMs = 600)
    private val ding = sound(id = 2, name = "Ding", durationMs = 1_500)
    private val repository = FakeSoundboardRepository(
        SoundboardButton(id = 11, soundboardId = HOME_SOUNDBOARD_ID, position = 1, sound = ding),
        SoundboardButton(id = 10, soundboardId = HOME_SOUNDBOARD_ID, position = 0, sound = bip),
    )
    private val audioPlayer = FakeAudioPlayer()

    private fun TestScope.createViewModel(
        soundboardRepository: FakeSoundboardRepository = repository,
    ): SoundboardViewModel {
        val viewModel = SoundboardViewModel(soundboardRepository, audioPlayer)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `shows the buttons of the soundboard in grid order`() = runTest {
        val state = createViewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(listOf("Bip", "Ding"), state.tiles.map { it.name })
        assertEquals(listOf("0:01", "0:02"), state.tiles.map { it.duration })
    }

    @Test
    fun `tapping a tile plays its sound`() = runTest {
        val viewModel = createViewModel()

        viewModel.onTileClick(viewModel.uiState.value.tiles.first())

        assertEquals(listOf(bip.uri), audioPlayer.playedUris)
        assertTrue(viewModel.uiState.value.tiles.first().isPlaying)
        assertEquals(1, viewModel.uiState.value.playingCount)
    }

    @Test
    fun `tapping a playing tile stops it`() = runTest {
        val viewModel = createViewModel()
        viewModel.onTileClick(viewModel.uiState.value.tiles.first())

        viewModel.onTileClick(viewModel.uiState.value.tiles.first())

        assertFalse(viewModel.uiState.value.tiles.first().isPlaying)
    }

    @Test
    fun `several tiles can play at the same time`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.value.tiles.forEach(viewModel::onTileClick)

        assertEquals(2, viewModel.uiState.value.playingCount)
    }

    @Test
    fun `stop all stops every sound`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.value.tiles.forEach(viewModel::onTileClick)

        viewModel.onStopAll()

        assertEquals(0, viewModel.uiState.value.playingCount)
    }

    @Test
    fun `removing a tile removes its button and stops its sound`() = runTest {
        val viewModel = createViewModel()
        val bipTile = viewModel.uiState.value.tiles.first()
        viewModel.onTileClick(bipTile)

        viewModel.onRemoveTile(bipTile)

        assertEquals(listOf(10L), repository.removedButtonIds)
        assertEquals(listOf("Ding"), viewModel.uiState.value.tiles.map { it.name })
        assertEquals(0, viewModel.uiState.value.playingCount)
    }

    @Test
    fun `an empty soundboard shows the empty state`() = runTest {
        val state = createViewModel(soundboardRepository = FakeSoundboardRepository()).uiState.value

        assertTrue(state.isEmpty)
    }

    @Test
    fun `a button keeps the same color`() = runTest {
        val first = createViewModel().uiState.value.tiles.map { it.colorIndex }
        val second = createViewModel().uiState.value.tiles.map { it.colorIndex }

        assertEquals(first, second)
        assertTrue(first.all { it in 0 until TILE_COLOR_COUNT })
    }
}
