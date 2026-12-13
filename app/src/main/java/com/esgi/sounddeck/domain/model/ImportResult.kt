package com.esgi.sounddeck.domain.model

sealed interface ImportResult {
    /** The sound was downloaded and added to the library under [soundId]. */
    data class Imported(val soundId: Long) : ImportResult

    /** The sound was imported before: nothing is downloaded again. */
    data class AlreadyImported(val soundId: Long) : ImportResult

    data class Failure(val error: ImportError) : ImportResult
}

enum class ImportError {
    NO_CONNECTION,

    /** Any other failure: the file could not be downloaded or saved. */
    FAILED,
}
