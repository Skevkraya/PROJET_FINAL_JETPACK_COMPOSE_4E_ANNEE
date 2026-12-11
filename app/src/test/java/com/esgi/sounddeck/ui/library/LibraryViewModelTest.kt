package com.esgi.sounddeck.ui.library

import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import com.esgi.sounddeck.testing.MainDispatcherRule
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LibraryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val klaxon = librarySound(1, "Klaxon", SoundOrigin.IMPORTED, "2026-11-10T12:00:00", durationMs = 1_000)
    private val salut = librarySound(2, "Salut", SoundOrigin.RECORDED, "2026-11-17T12:00:00", isFavorite = true)
    private val applause = librarySound(3, "Applaudissements", SoundOrigin.IMPORTED, "2026-11-18T12:00:00", durationMs = 4_000)

    private fun librarySound(
        id: Long,
        name: String,
        origin: SoundOrigin,
        createdAt: String,
        durationMs: Long = 2_000,
        isFavorite: Boolean = false,
    ) = Sound(
        id = id,
        name = name,
        uri = "file:///sounds/$id.m4a",
        durationMs = durationMs,
        origin = origin,
        createdAt = LocalDateTime.parse(createdAt).toInstant(ZoneOffset.UTC).toEpochMilli(),
        isFavorite = isFavorite,
    )

    private fun TestScope.createViewModel(
        repository: FakeSoundRepository = FakeSoundRepository(klaxon, salut, applause),
    ): LibraryViewModel {
        val viewModel = LibraryViewModel(repository, zoneId = ZoneOffset.UTC)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun LibraryViewModel.names() = uiState.value.sounds.map { it.name }

    @Test
    fun `shows every sound, newest first, with its details`() = runTest {
        val state = createViewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(LibraryFilter.ALL, state.filter)
        assertEquals(listOf("Applaudissements", "Salut", "Klaxon"), state.sounds.map { it.name })
        assertEquals(
            listOf("Importé · 0:04 · 18 nov.", "Enregistré · 0:02 · 17 nov.", "Importé · 0:01 · 10 nov."),
            state.sounds.map { it.details },
        )
    }

    @Test
    fun `the recorded filter keeps only recorded sounds`() = runTest {
        val viewModel = createViewModel()

        viewModel.onFilterSelected(LibraryFilter.RECORDED)

        assertEquals(LibraryFilter.RECORDED, viewModel.uiState.value.filter)
        assertEquals(listOf("Salut"), viewModel.names())
    }

    @Test
    fun `the imported filter keeps only imported sounds`() = runTest {
        val viewModel = createViewModel()

        viewModel.onFilterSelected(LibraryFilter.IMPORTED)

        assertEquals(listOf("Applaudissements", "Klaxon"), viewModel.names())
    }

    @Test
    fun `the favorites filter keeps only favorite sounds`() = runTest {
        val viewModel = createViewModel()

        viewModel.onFilterSelected(LibraryFilter.FAVORITES)

        assertEquals(listOf("Salut"), viewModel.names())
    }

    @Test
    fun `search ignores case and combines with the filter`() = runTest {
        val viewModel = createViewModel()

        viewModel.onQueryChange("KLA")
        assertEquals(listOf("Klaxon"), viewModel.names())

        viewModel.onFilterSelected(LibraryFilter.RECORDED)
        assertTrue(viewModel.uiState.value.sounds.isEmpty())
        assertTrue(viewModel.uiState.value.hasNoMatch)
    }

    @Test
    fun `a blank search shows every sound`() = runTest {
        val viewModel = createViewModel()

        viewModel.onQueryChange("   ")

        assertEquals(3, viewModel.uiState.value.sounds.size)
    }

    @Test
    fun `toggling the favorite updates the sound`() = runTest {
        val viewModel = createViewModel()
        val klaxonItem = viewModel.uiState.value.sounds.first { it.id == klaxon.id }

        viewModel.onToggleFavorite(klaxonItem)
        assertTrue(viewModel.uiState.value.sounds.first { it.id == klaxon.id }.isFavorite)

        viewModel.onToggleFavorite(viewModel.uiState.value.sounds.first { it.id == klaxon.id })
        assertFalse(viewModel.uiState.value.sounds.first { it.id == klaxon.id }.isFavorite)
    }

    @Test
    fun `a new favorite appears in the favorites filter`() = runTest {
        val viewModel = createViewModel()
        viewModel.onFilterSelected(LibraryFilter.FAVORITES)

        viewModel.onToggleFavorite(SoundItemUi(klaxon.id, klaxon.name, klaxon.origin, "", isFavorite = false))

        assertEquals(listOf("Salut", "Klaxon"), viewModel.names())
    }

    @Test
    fun `deleting a sound removes it from the library`() = runTest {
        val repository = FakeSoundRepository(klaxon, salut, applause)
        val viewModel = createViewModel(repository)

        viewModel.onDelete(viewModel.uiState.value.sounds.first { it.id == salut.id })

        assertEquals(listOf("Applaudissements", "Klaxon"), viewModel.names())
        assertEquals(listOf(klaxon.id, applause.id), repository.allSounds.map { it.id })
    }

    @Test
    fun `an empty library shows the empty state, not the no match state`() = runTest {
        val state = createViewModel(FakeSoundRepository()).uiState.value

        assertTrue(state.isLibraryEmpty)
        assertFalse(state.hasNoMatch)
        assertTrue(state.sounds.isEmpty())
    }
}
