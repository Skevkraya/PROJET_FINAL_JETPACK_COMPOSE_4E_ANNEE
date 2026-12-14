package com.esgi.sounddeck.ui.search

import com.esgi.sounddeck.audio.FakeAudioPlayer
import com.esgi.sounddeck.domain.model.FreesoundSound
import com.esgi.sounddeck.domain.model.ImportError
import com.esgi.sounddeck.domain.model.ImportResult
import com.esgi.sounddeck.domain.model.SearchError
import com.esgi.sounddeck.domain.model.SearchResult
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.FakeFreesoundRepository
import com.esgi.sounddeck.domain.repository.FakeSoundImporter
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import com.esgi.sounddeck.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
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
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val applause = freesoundSound(1, "Applause small room", durationMs = 3_000, author = "alice")
    private val cheer = freesoundSound(2, "Crowd applause cheer", durationMs = 5_000, author = "bob")

    private val freesoundRepository = FakeFreesoundRepository(SearchResult.Success(listOf(applause, cheer)))
    private val soundRepository = FakeSoundRepository()
    private val soundImporter = FakeSoundImporter(soundRepository)
    private val audioPlayer = FakeAudioPlayer()

    private fun freesoundSound(id: Long, name: String, durationMs: Long, author: String) = FreesoundSound(
        freesoundId = id,
        name = name,
        durationMs = durationMs,
        author = author,
        previewUrl = "https://cdn.freesound.org/previews/$id-hq.mp3",
    )

    private fun TestScope.createViewModel(): SearchViewModel {
        val viewModel = SearchViewModel(freesoundRepository, soundRepository, soundImporter, audioPlayer)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    /** Types [query] and waits for the debounce, as a user who stops typing. */
    private fun TestScope.search(viewModel: SearchViewModel, query: String) {
        viewModel.onQueryChange(query)
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
    }

    private fun SearchViewModel.results(): List<SearchResultUi> =
        (uiState.value.content as SearchContent.Results).items

    @Test
    fun `nothing typed shows the idle state without calling Freesound`() = runTest {
        val viewModel = createViewModel()
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)

        assertEquals(SearchContent.Idle, viewModel.uiState.value.content)
        assertTrue(freesoundRepository.queries.isEmpty())
    }

    @Test
    fun `typing quickly sends a single request once the user stops`() = runTest {
        val viewModel = createViewModel()

        viewModel.onQueryChange("a")
        advanceTimeBy(100)
        viewModel.onQueryChange("ap")
        advanceTimeBy(100)
        viewModel.onQueryChange("app")
        assertTrue(freesoundRepository.queries.isEmpty())

        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        assertEquals(listOf("app"), freesoundRepository.queries)
    }

    @Test
    fun `shows loading, then the results with duration and author`() = runTest {
        freesoundRepository.responseDelayMs = 1_000
        val viewModel = createViewModel()

        search(viewModel, "applause")
        assertEquals(SearchContent.Loading, viewModel.uiState.value.content)

        advanceTimeBy(1_000)
        assertEquals(listOf("Applause small room", "Crowd applause cheer"), viewModel.results().map { it.name })
        assertEquals(listOf("0:03 · alice", "0:05 · bob"), viewModel.results().map { it.details })
    }

    @Test
    fun `a search without result shows the no result state`() = runTest {
        freesoundRepository.defaultResult = SearchResult.Success(emptyList())
        val viewModel = createViewModel()

        search(viewModel, "zzzz")

        assertEquals(SearchContent.NoResult, viewModel.uiState.value.content)
        assertEquals("zzzz", viewModel.uiState.value.query)
    }

    @Test
    fun `a failure shows its error`() = runTest {
        freesoundRepository.defaultResult = SearchResult.Failure(SearchError.NO_CONNECTION)
        val viewModel = createViewModel()

        search(viewModel, "applause")

        assertEquals(SearchContent.Error(SearchError.NO_CONNECTION), viewModel.uiState.value.content)
    }

    @Test
    fun `retry sends the same search again`() = runTest {
        freesoundRepository.defaultResult = SearchResult.Failure(SearchError.SERVER)
        val viewModel = createViewModel()
        search(viewModel, "applause")

        freesoundRepository.defaultResult = SearchResult.Success(listOf(applause))
        viewModel.onRetry()

        assertEquals(listOf("applause", "applause"), freesoundRepository.queries)
        assertEquals(listOf("Applause small room"), viewModel.results().map { it.name })
    }

    @Test
    fun `a new search replaces a slower one still running`() = runTest {
        freesoundRepository.responseDelayMs = 1_000
        freesoundRepository.setResult("app", SearchResult.Success(listOf(cheer)))
        freesoundRepository.setResult("applause", SearchResult.Success(listOf(applause)))
        val viewModel = createViewModel()

        search(viewModel, "app")
        search(viewModel, "applause")
        advanceTimeBy(2_000)

        assertEquals(listOf("app", "applause"), freesoundRepository.queries)
        assertEquals(listOf("Applause small room"), viewModel.results().map { it.name })
    }

    @Test
    fun `playing a preview streams its url, and only one preview plays at a time`() = runTest {
        val viewModel = createViewModel()
        search(viewModel, "applause")

        viewModel.onTogglePreview(viewModel.results()[0])
        assertEquals(listOf(applause.previewUrl), audioPlayer.playedUris)
        assertTrue(viewModel.results()[0].isPlaying)

        viewModel.onTogglePreview(viewModel.results()[1])
        assertFalse(viewModel.results()[0].isPlaying)
        assertTrue(viewModel.results()[1].isPlaying)
    }

    @Test
    fun `tapping a playing preview stops it`() = runTest {
        val viewModel = createViewModel()
        search(viewModel, "applause")
        viewModel.onTogglePreview(viewModel.results()[0])

        viewModel.onTogglePreview(viewModel.results()[0])

        assertFalse(viewModel.results()[0].isPlaying)
    }

    @Test
    fun `a failed preview is reported on its row`() = runTest {
        val viewModel = createViewModel()
        search(viewModel, "applause")
        viewModel.onTogglePreview(viewModel.results()[0])

        audioPlayer.failPlayback(viewModel.results()[0].playbackId)

        assertTrue(viewModel.results()[0].hasFailed)
    }

    @Test
    fun `a new search stops the preview`() = runTest {
        val viewModel = createViewModel()
        search(viewModel, "applause")
        viewModel.onTogglePreview(viewModel.results()[0])

        search(viewModel, "cheer")

        assertTrue(audioPlayer.state.value.playingIds.isEmpty())
    }

    @Test
    fun `results kept from an earlier search are shown as offline`() = runTest {
        freesoundRepository.defaultResult = SearchResult.Success(listOf(applause), isFromCache = true)
        val viewModel = createViewModel()

        search(viewModel, "applause")

        val content = viewModel.uiState.value.content as SearchContent.Results
        assertTrue(content.isOffline)
        assertEquals(listOf("Applause small room"), content.items.map { it.name })
    }

    @Test
    fun `recent searches are exposed to the screen`() = runTest {
        val viewModel = createViewModel()
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)

        freesoundRepository.recentSearches.value = listOf("horn", "applause")

        assertEquals(listOf("horn", "applause"), viewModel.uiState.value.recentSearches)
    }

    @Test
    fun `importing shows progress, then the row is marked as imported`() = runTest {
        soundImporter.pendingImport = CompletableDeferred()
        val viewModel = createViewModel()
        search(viewModel, "applause")

        viewModel.onImport(viewModel.results()[0])
        assertEquals(ImportState.IMPORTING, viewModel.results()[0].importState)

        soundImporter.pendingImport?.complete(Unit)
        assertEquals(ImportState.IMPORTED, viewModel.results()[0].importState)
        assertEquals(ImportState.NOT_IMPORTED, viewModel.results()[1].importState)
        assertEquals(listOf(applause), soundImporter.importedSounds)
    }

    @Test
    fun `an import shows a message once`() = runTest {
        val viewModel = createViewModel()
        search(viewModel, "applause")

        viewModel.onImport(viewModel.results()[0])
        assertEquals(SearchMessage.Imported("Applause small room"), viewModel.uiState.value.message)

        viewModel.onMessageShown()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `a sound already in the library shows as imported`() = runTest {
        soundRepository.addSound(
            Sound(
                name = "Crowd applause cheer",
                uri = "file:///sounds/2.mp3",
                durationMs = 5_000,
                origin = SoundOrigin.IMPORTED,
                createdAt = 0,
                freesoundId = cheer.freesoundId,
            ),
        )
        val viewModel = createViewModel()

        search(viewModel, "applause")

        assertEquals(ImportState.NOT_IMPORTED, viewModel.results()[0].importState)
        assertEquals(ImportState.IMPORTED, viewModel.results()[1].importState)
    }

    @Test
    fun `a failed import offline is reported and the row can be imported again`() = runTest {
        soundImporter.failure = ImportResult.Failure(ImportError.NO_CONNECTION)
        val viewModel = createViewModel()
        search(viewModel, "applause")

        viewModel.onImport(viewModel.results()[0])

        assertEquals(SearchMessage.ImportFailed(isOffline = true), viewModel.uiState.value.message)
        assertEquals(ImportState.NOT_IMPORTED, viewModel.results()[0].importState)
    }
}
