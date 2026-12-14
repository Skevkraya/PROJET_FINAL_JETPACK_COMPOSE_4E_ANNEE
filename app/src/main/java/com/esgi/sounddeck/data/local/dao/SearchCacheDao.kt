package com.esgi.sounddeck.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.esgi.sounddeck.data.local.entity.CachedSearchResultEntity
import kotlinx.coroutines.flow.Flow

/** An abstract class rather than an interface, so that [replaceResults] can run several queries in a transaction. */
@Dao
abstract class SearchCacheDao {

    @Query("SELECT * FROM cached_search_results WHERE searchText = :searchText ORDER BY position")
    abstract suspend fun getResults(searchText: String): List<CachedSearchResultEntity>

    /** Cached searches, most recent first. */
    @Query(
        "SELECT searchText FROM cached_search_results GROUP BY searchText ORDER BY MAX(cachedAt) DESC LIMIT :limit",
    )
    abstract fun observeRecentSearches(limit: Int): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(results: List<CachedSearchResultEntity>)

    @Query("DELETE FROM cached_search_results")
    abstract suspend fun clearAll()

    @Query("DELETE FROM cached_search_results WHERE searchText = :searchText")
    abstract suspend fun deleteSearch(searchText: String)

    @Query(
        """
        DELETE FROM cached_search_results WHERE searchText NOT IN (
            SELECT searchText FROM cached_search_results
            GROUP BY searchText ORDER BY MAX(cachedAt) DESC LIMIT :keep
        )
        """,
    )
    abstract suspend fun deleteOldSearches(keep: Int)

    /** Replaces the results of a search, then drops the oldest searches beyond [keep]. */
    @Transaction
    open suspend fun replaceResults(searchText: String, results: List<CachedSearchResultEntity>, keep: Int) {
        deleteSearch(searchText)
        insertAll(results)
        deleteOldSearches(keep)
    }
}
