package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.remote.FakeFreesoundApi
import com.esgi.sounddeck.data.remote.freesoundSoundDto
import com.esgi.sounddeck.data.remote.searchResponse
import com.esgi.sounddeck.domain.model.SearchError
import com.esgi.sounddeck.domain.model.SearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class RemoteFreesoundRepositoryTest {

    private val api = FakeFreesoundApi()
    private val repository = RemoteFreesoundRepository(api)

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    @Test
    fun `search returns the valid results of the api`() = runTest {
        api.response = searchResponse(
            freesoundSoundDto(id = 1, name = "Klaxon"),
            freesoundSoundDto(id = 2, previewUrl = null),
        )

        val result = repository.search("klaxon")

        assertTrue(result is SearchResult.Success)
        assertEquals(listOf(1L), (result as SearchResult.Success).sounds.map { it.freesoundId })
    }

    @Test
    fun `search sends the trimmed query to the api`() = runTest {
        repository.search("  car horn ")

        assertEquals(listOf("car horn"), api.queries)
    }

    @Test
    fun `a blank query returns no result without calling the api`() = runTest {
        val result = repository.search("   ")

        assertEquals(SearchResult.Success(emptyList()), result)
        assertTrue(api.queries.isEmpty())
    }

    @Test
    fun `no network gives a no connection failure`() = runTest {
        api.error = IOException("Unable to resolve host")

        assertEquals(SearchResult.Failure(SearchError.NO_CONNECTION), repository.search("klaxon"))
    }

    @Test
    fun `a rejected api key gives an invalid key failure`() = runTest {
        api.error = httpError(401)
        assertEquals(SearchResult.Failure(SearchError.INVALID_API_KEY), repository.search("klaxon"))

        api.error = httpError(403)
        assertEquals(SearchResult.Failure(SearchError.INVALID_API_KEY), repository.search("klaxon"))
    }

    @Test
    fun `another http error gives a server failure`() = runTest {
        api.error = httpError(500)

        assertEquals(SearchResult.Failure(SearchError.SERVER), repository.search("klaxon"))
    }

    @Test
    fun `an unexpected error gives an unknown failure`() = runTest {
        api.error = IllegalStateException("Malformed JSON")

        assertEquals(SearchResult.Failure(SearchError.UNKNOWN), repository.search("klaxon"))
    }

    @Test
    fun `cancellation is not turned into a failure`() = runTest {
        api.error = CancellationException("Search replaced by a newer one")

        val thrown = runCatching { repository.search("klaxon") }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }
}
