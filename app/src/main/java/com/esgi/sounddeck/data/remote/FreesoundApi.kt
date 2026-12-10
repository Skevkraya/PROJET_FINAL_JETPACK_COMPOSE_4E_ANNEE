package com.esgi.sounddeck.data.remote

import com.esgi.sounddeck.data.remote.dto.SearchResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface FreesoundApi {

    @GET("search/")
    suspend fun search(
        @Query("query") query: String,
        @Query("fields") fields: String = SEARCH_FIELDS,
        @Query("page_size") pageSize: Int = PAGE_SIZE,
    ): SearchResponseDto

    companion object {
        const val BASE_URL = "https://freesound.org/apiv2/"

        /** Only the fields the app uses, to keep responses small. */
        const val SEARCH_FIELDS = "id,name,duration,username,license,previews"
        const val PAGE_SIZE = 30
    }
}
