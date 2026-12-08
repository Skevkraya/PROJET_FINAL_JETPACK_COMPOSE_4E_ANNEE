package com.esgi.sounddeck.domain.model

/**
 * A sound of the library.
 *
 * @property uri playable location, passed as is to the audio player.
 * @property freesoundId author and license are only set for sounds imported from Freesound.
 */
data class Sound(
    val id: Long = 0,
    val name: String,
    val uri: String,
    val durationMs: Long,
    val origin: SoundOrigin,
    val createdAt: Long,
    val isFavorite: Boolean = false,
    val freesoundId: Long? = null,
    val author: String? = null,
    val license: String? = null,
)
