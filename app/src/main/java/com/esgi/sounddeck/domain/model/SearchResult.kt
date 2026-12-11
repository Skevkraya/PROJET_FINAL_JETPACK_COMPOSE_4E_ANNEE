package com.esgi.sounddeck.domain.model

sealed interface SearchResult {
    data class Success(val sounds: List<FreesoundSound>) : SearchResult
    data class Failure(val error: SearchError) : SearchResult
}

enum class SearchError {
    /** The device could not reach Freesound: no network, timeout, DNS failure. */
    NO_CONNECTION,

    /** Freesound rejected the API key (missing or wrong key in `local.properties`). */
    INVALID_API_KEY,

    /** Freesound answered with an error. */
    SERVER,

    /** Any other failure, such as an unreadable response. */
    UNKNOWN,
}
