package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.local.dao.FakeSearchCacheDao
import com.esgi.sounddeck.data.remote.FakeFreesoundApi
import com.esgi.sounddeck.data.remote.FreesoundRemoteDataSource
import com.esgi.sounddeck.data.remote.freesoundSoundDto
import com.esgi.sounddeck.data.remote.searchResponse
import com.esgi.sounddeck.domain.model.SearchError
import com.esgi.sounddeck.domain.model.SearchResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class CachedFreesoundRepositoryTest {

    private val api = FakeFreesoundApi(
        response = searchResponse(
            freesoundSoundDto(id = 1, name = "Applause small room"),
            freesoundSoundDto(id = 2, name = "Crowd applause cheer"),
        ),
    )
    private val cacheDao = FakeSearchCacheDao()
    private var clock = 0L
    private val repository = CachedFreesoundRepository(
        remote = FreesoundRemoteDataSource(api),
        cacheDao = cacheDao,
        now = { ++clock },
    )

    private fun goOffline() {
        api.error = IOException("Unable to resolve host")
    }

    private fun SearchResult.names(): List<String> = (this as SearchResult.Success).sounds.map { it.name }

    @Test
    fun `online, the results come from the network and are kept`() = runTest {
        val result = repository.search("applause")

        assertFalse((result as SearchResult.Success).isFromCache)
        assertEquals(listOf("Applause small room", "Crowd applause cheer"), result.names())
        assertEquals(2, cacheDao.getResults("applause").size)
    }

    @Test
    fun `offline with a cached search, its results are returned from the cache`() = runTest {
        repository.search("applause")
        goOffline()

        val result = repository.search("applause")

        assertTrue((result as SearchResult.Success).isFromCache)
        assertEquals(listOf("Applause small room", "Crowd applause cheer"), result.names())
    }

    @Test
    fun `offline without a cached search, the connection error is returned`() = runTest {
        goOffline()

        assertEquals(SearchResult.Failure(SearchError.NO_CONNECTION), repository.search("applause"))
    }

    @Test
    fun `the cache ignores case and surrounding spaces`() = runTest {
        repository.search("applause")
        goOffline()

        val result = repository.search("  APPLAUSE ")

        assertTrue((result as SearchResult.Success).isFromCache)
    }

    @Test
    fun `other errors are not hidden behind the cache`() = runTest {
        repository.search("applause")

        api.error = HttpException(Response.error<Any>(401, "".toResponseBody()))
        assertEquals(SearchResult.Failure(SearchError.INVALID_API_KEY), repository.search("applause"))

        api.error = HttpException(Response.error<Any>(500, "".toResponseBody()))
        assertEquals(SearchResult.Failure(SearchError.SERVER), repository.search("applause"))
    }

    @Test
    fun `a new search replaces the kept results of the same search`() = runTest {
        repository.search("applause")
        api.response = searchResponse(freesoundSoundDto(id = 3, name = "Golf clap"))

        repository.search("applause")
        goOffline()

        assertEquals(listOf("Golf clap"), repository.search("applause").names())
    }

    @Test
    fun `a search without result does not erase the kept results`() = runTest {
        repository.search("applause")
        api.response = searchResponse()

        repository.search("applause")
        goOffline()

        assertEquals(2, repository.search("applause").names().size)
    }

    @Test
    fun `recent searches are listed newest first, without duplicates`() = runTest {
        repository.search("applause")
        repository.search("horn")
        repository.search("Applause")

        assertEquals(listOf("applause", "horn"), repository.observeRecentSearches().first())
    }

    @Test
    fun `only the most recent searches are kept`() = runTest {
        repeat(CachedFreesoundRepository.MAX_CACHED_SEARCHES + 2) { index -> repository.search("search $index") }

        val recent = repository.observeRecentSearches().first()

        assertEquals(CachedFreesoundRepository.MAX_CACHED_SEARCHES, recent.size)
        assertEquals("search 11", recent.first())
        assertTrue(cacheDao.getResults("search 0").isEmpty())
    }

    @Test
    fun `a blank query returns no result without calling the network`() = runTest {
        assertEquals(SearchResult.Success(emptyList()), repository.search("   "))
        assertTrue(api.queries.isEmpty())
    }

    @Test
    fun `clearing the cache removes every kept search`() = runTest {
        repository.search("applause")
        repository.search("rain")

        repository.clearCache()

        assertEquals(emptyList<String>(), repository.observeRecentSearches().first())
        goOffline()
        assertEquals(SearchResult.Failure(SearchError.NO_CONNECTION), repository.search("applause"))
    }
}
