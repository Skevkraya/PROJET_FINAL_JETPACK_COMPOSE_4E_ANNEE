package com.esgi.sounddeck.data.remote

import com.esgi.sounddeck.data.remote.dto.SearchResponseDto

/** Returns [response], or throws [error] when set, and records the queries it receives. */
class FakeFreesoundApi(
    var response: SearchResponseDto = searchResponse(),
    var error: Throwable? = null,
) : FreesoundApi {

    val queries = mutableListOf<String>()

    override suspend fun search(query: String, fields: String, pageSize: Int): SearchResponseDto {
        queries += query
        error?.let { throw it }
        return response
    }
}
