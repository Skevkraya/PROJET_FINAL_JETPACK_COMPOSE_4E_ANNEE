package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.SearchResult

interface FreesoundRepository {
    /** Never throws on network or server errors: they are returned as [SearchResult.Failure]. */
    suspend fun search(query: String): SearchResult
}
