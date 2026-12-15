package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.SearchResult
import kotlinx.coroutines.flow.Flow

interface FreesoundRepository {
    /**
     * Never throws on network or server errors: they are returned as [SearchResult.Failure].
     * Without network, the results of the same earlier search are returned if they were kept.
     */
    suspend fun search(query: String): SearchResult

    /** Searches available offline, most recent first. */
    fun observeRecentSearches(): Flow<List<String>>

    /** Deletes every search kept for offline use. */
    suspend fun clearCache()
}
