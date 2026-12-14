package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.local.dao.SearchCacheDao
import com.esgi.sounddeck.data.local.mapper.toCacheEntity
import com.esgi.sounddeck.data.local.mapper.toDomain
import com.esgi.sounddeck.data.remote.FreesoundRemoteDataSource
import com.esgi.sounddeck.domain.model.SearchError
import com.esgi.sounddeck.domain.model.SearchResult
import com.esgi.sounddeck.domain.repository.FreesoundRepository
import kotlinx.coroutines.flow.Flow

/**
 * Network first, cache as a fallback: every successful search is kept in Room, and its results
 * are returned when the same search is made without network. Other errors (invalid key, server)
 * are not hidden behind the cache.
 */
class CachedFreesoundRepository(
    private val remote: FreesoundRemoteDataSource,
    private val cacheDao: SearchCacheDao,
    private val now: () -> Long = System::currentTimeMillis,
) : FreesoundRepository {

    override suspend fun search(query: String): SearchResult {
        val searchText = query.trim().lowercase()
        if (searchText.isEmpty()) return SearchResult.Success(emptyList())

        val result = remote.search(query)
        return when {
            result is SearchResult.Success && result.sounds.isNotEmpty() -> {
                val cachedAt = now()
                val entities = result.sounds.mapIndexed { position, sound ->
                    sound.toCacheEntity(searchText, position, cachedAt)
                }
                cacheDao.replaceResults(searchText, entities, keep = MAX_CACHED_SEARCHES)
                result
            }
            result is SearchResult.Failure && result.error == SearchError.NO_CONNECTION -> {
                val cached = cacheDao.getResults(searchText)
                if (cached.isEmpty()) result else SearchResult.Success(cached.map { it.toDomain() }, isFromCache = true)
            }
            else -> result
        }
    }

    override fun observeRecentSearches(): Flow<List<String>> = cacheDao.observeRecentSearches(MAX_CACHED_SEARCHES)

    override suspend fun clearCache() {
        cacheDao.clearAll()
    }

    companion object {
        const val MAX_CACHED_SEARCHES = 10
    }
}
