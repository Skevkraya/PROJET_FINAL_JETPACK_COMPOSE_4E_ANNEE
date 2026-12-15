package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.SearchResult
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Answers [defaultResult], or the result set for a given query, after [responseDelayMs]
 * of virtual time. Records the queries it receives.
 */
class FakeFreesoundRepository(
    var defaultResult: SearchResult = SearchResult.Success(emptyList()),
    var responseDelayMs: Long = 0,
) : FreesoundRepository {

    val queries = mutableListOf<String>()
    val recentSearches = MutableStateFlow<List<String>>(emptyList())
    private val resultsByQuery = mutableMapOf<String, SearchResult>()

    fun setResult(query: String, result: SearchResult) {
        resultsByQuery[query] = result
    }

    override suspend fun search(query: String): SearchResult {
        queries += query
        if (responseDelayMs > 0) delay(responseDelayMs)
        return resultsByQuery[query] ?: defaultResult
    }

    override fun observeRecentSearches(): Flow<List<String>> = recentSearches

    var failOnClear = false

    override suspend fun clearCache() {
        if (failOnClear) throw IOException("Database unavailable")
        recentSearches.value = emptyList()
    }
}
