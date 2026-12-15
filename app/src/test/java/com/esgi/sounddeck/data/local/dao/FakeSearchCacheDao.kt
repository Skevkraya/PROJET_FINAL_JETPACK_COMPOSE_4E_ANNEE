package com.esgi.sounddeck.data.local.dao

import com.esgi.sounddeck.data.local.entity.CachedSearchResultEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [SearchCacheDao]; [replaceResults] is inherited, so the real replacement sequence is exercised. */
class FakeSearchCacheDao : SearchCacheDao() {

    private val rows = MutableStateFlow<List<CachedSearchResultEntity>>(emptyList())

    override suspend fun getResults(searchText: String): List<CachedSearchResultEntity> =
        rows.value.filter { it.searchText == searchText }.sortedBy { it.position }

    override fun observeRecentSearches(limit: Int): Flow<List<String>> = rows.map { recentSearches(it, limit) }

    override suspend fun insertAll(results: List<CachedSearchResultEntity>) {
        rows.update { existing ->
            existing.filterNot { row ->
                results.any { it.searchText == row.searchText && it.position == row.position }
            } + results
        }
    }

    override suspend fun clearAll() {
        rows.value = emptyList()
    }

    override suspend fun deleteSearch(searchText: String) {
        rows.update { list -> list.filterNot { it.searchText == searchText } }
    }

    override suspend fun deleteOldSearches(keep: Int) {
        rows.update { list ->
            val kept = recentSearches(list, keep)
            list.filter { it.searchText in kept }
        }
    }

    private fun recentSearches(rows: List<CachedSearchResultEntity>, limit: Int): List<String> =
        rows.groupBy { it.searchText }
            .mapValues { (_, results) -> results.maxOf { it.cachedAt } }
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
}
