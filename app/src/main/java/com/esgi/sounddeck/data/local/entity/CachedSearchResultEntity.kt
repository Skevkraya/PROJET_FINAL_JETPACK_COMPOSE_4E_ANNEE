package com.esgi.sounddeck.data.local.entity

import androidx.room.Entity

/**
 * One result of a Freesound search kept for offline use.
 *
 * @property searchText normalized search (trimmed, lower case), shared by all the results of a search.
 * @property position rank of the result in the search, to restore the original order.
 * @property cachedAt when the search was made, to keep only the most recent ones.
 */
@Entity(
    tableName = "cached_search_results",
    primaryKeys = ["searchText", "position"],
)
data class CachedSearchResultEntity(
    val searchText: String,
    val position: Int,
    val freesoundId: Long,
    val name: String,
    val durationMs: Long,
    val author: String,
    val previewUrl: String,
    val license: String?,
    val cachedAt: Long,
)
