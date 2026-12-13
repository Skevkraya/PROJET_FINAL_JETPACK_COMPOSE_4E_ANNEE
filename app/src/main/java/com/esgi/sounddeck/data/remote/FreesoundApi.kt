package com.esgi.sounddeck.data.remote

import com.esgi.sounddeck.data.remote.dto.SearchResponseDto
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface FreesoundApi {

    @GET("search/")
    suspend fun search(
        @Query("query") query: String,
        @Query("fields") fields: String = SEARCH_FIELDS,
        @Query("page_size") pageSize: Int = PAGE_SIZE,
    ): SearchResponseDto

    /** Downloads a file, such as a preview, from its full [url]. Streamed: the body is not loaded in memory. */
    @Streaming
    @GET
    suspend fun download(@Url url: String): ResponseBody

    companion object {
        const val BASE_URL = "https://freesound.org/apiv2/"

        /** Only the fields the app uses, to keep responses small. */
        const val SEARCH_FIELDS = "id,name,duration,username,license,previews"
        const val PAGE_SIZE = 30
    }
}
