package com.esgi.sounddeck.domain.model

/**
 * A sound found in the Freesound catalog. It is not part of the library yet:
 * it only becomes a [Sound] once imported and downloaded.
 *
 * @property previewUrl public MP3 preview, streamed to listen before importing.
 * @property license URL of the Creative Commons license, when Freesound provides it.
 */
data class FreesoundSound(
    val freesoundId: Long,
    val name: String,
    val durationMs: Long,
    val author: String,
    val previewUrl: String,
    val license: String? = null,
)
