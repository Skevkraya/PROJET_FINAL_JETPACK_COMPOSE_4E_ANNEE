package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.remote.FreesoundApi
import com.esgi.sounddeck.data.remote.mapper.toDomain
import com.esgi.sounddeck.domain.model.SearchError
import com.esgi.sounddeck.domain.model.SearchResult
import com.esgi.sounddeck.domain.repository.FreesoundRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class RemoteFreesoundRepository(private val api: FreesoundApi) : FreesoundRepository {

    override suspend fun search(query: String): SearchResult {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) return SearchResult.Success(emptyList())

        return try {
            SearchResult.Success(api.search(trimmedQuery).toDomain())
        } catch (e: CancellationException) {
            // Cancellation must reach the caller, otherwise the coroutine keeps running.
            throw e
        } catch (e: IOException) {
            SearchResult.Failure(SearchError.NO_CONNECTION)
        } catch (e: HttpException) {
            val error = if (e.code() in AUTH_ERROR_CODES) SearchError.INVALID_API_KEY else SearchError.SERVER
            SearchResult.Failure(error)
        } catch (e: Exception) {
            SearchResult.Failure(SearchError.UNKNOWN)
        }
    }

    private companion object {
        val AUTH_ERROR_CODES = setOf(401, 403)
    }
}
