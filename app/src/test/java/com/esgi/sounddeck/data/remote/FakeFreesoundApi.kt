package com.esgi.sounddeck.data.remote

import com.esgi.sounddeck.data.remote.dto.SearchResponseDto
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * Returns [response], or throws [error] when set, and records the queries it receives.
 * Downloads return [downloadContent], or throw [downloadError] when set.
 */
class FakeFreesoundApi(
    var response: SearchResponseDto = searchResponse(),
    var error: Throwable? = null,
) : FreesoundApi {

    var downloadContent: ByteArray = "audio".toByteArray()
    var downloadError: Throwable? = null

    val queries = mutableListOf<String>()
    val downloadedUrls = mutableListOf<String>()

    override suspend fun search(query: String, fields: String, pageSize: Int): SearchResponseDto {
        queries += query
        error?.let { throw it }
        return response
    }

    override suspend fun download(url: String): ResponseBody {
        downloadedUrls += url
        downloadError?.let { throw it }
        return downloadContent.toResponseBody()
    }
}
