package com.esgi.sounddeck.ui.detail

sealed interface SoundDetailUiState {
    data object Loading : SoundDetailUiState

    /** The id does not match any sound, for instance a sound deleted elsewhere. */
    data object NotFound : SoundDetailUiState

    /** The sound has just been deleted from this screen, which should now close. */
    data object Deleted : SoundDetailUiState

    /**
     * @property homeButtonId button of this sound on the home soundboard, null if it is not on it.
     */
    data class Loaded(
        val sound: SoundDetailUi,
        val homeButtonId: Long?,
        val isPlaying: Boolean,
        /** Empty while the file is read, or if it cannot be read. */
        val waveform: List<Float> = emptyList(),
        /** One-shot feedback, cleared with `onMessageShown` once displayed. */
        val message: DetailMessage? = null,
    ) : SoundDetailUiState {
        val isOnSoundboard: Boolean get() = homeButtonId != null
    }
}

/**
 * @property author and [license] are only set for sounds imported from Freesound.
 */
data class SoundDetailUi(
    val name: String,
    val uri: String,
    val origin: String,
    val duration: String,
    val durationMs: Long,
    val addedOn: String,
    val author: String?,
    val license: String?,
    val isFavorite: Boolean,
    /** Name proposed by the system file picker when exporting. */
    val exportFileName: String,
)

enum class DetailMessage {
    EXPORTED,
    EXPORT_FAILED,
}
