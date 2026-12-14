package com.esgi.sounddeck.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Freesound search response, as received. Gson ignores Kotlin nullability and leaves
 * missing fields to null, so every field is nullable and checked when mapping.
 */
data class SearchResponseDto(
    @SerializedName("count") val count: Int?,
    @SerializedName("results") val results: List<FreesoundSoundDto>?,
)

data class FreesoundSoundDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
    /** In seconds, with decimals. */
    @SerializedName("duration") val duration: Double?,
    @SerializedName("username") val username: String?,
    @SerializedName("license") val license: String?,
    @SerializedName("previews") val previews: PreviewsDto?,
)

data class PreviewsDto(
    @SerializedName("preview-hq-mp3") val highQualityMp3: String?,
)
