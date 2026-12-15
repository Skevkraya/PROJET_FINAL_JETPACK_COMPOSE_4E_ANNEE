package com.esgi.sounddeck.audio

import kotlinx.coroutines.flow.StateFlow

/**
 * Plays sounds identified by a caller-defined [id]. Several sounds can play at the same time.
 *
 * Implementations must be released with [release] when no longer needed.
 */
interface AudioPlayer {

    val state: StateFlow<PlaybackState>

    /**
     * Starts playing [uri] (local file, raw resource or URL). Restarts it if [id] is already playing.
     *
     * @param clipMs when set, only this part of the sound is played, in milliseconds.
     */
    fun play(id: String, uri: String, clipMs: LongRange? = null)

    fun stop(id: String)

    /**
     * Current position of [id] in milliseconds, from the start of its clip if it has one;
     * null when [id] is not playing.
     */
    fun positionMs(id: String): Long?

    fun stopAll()

    fun release()

    fun toggle(id: String, uri: String) {
        if (state.value.isActive(id)) stop(id) else play(id, uri)
    }
}

data class PlaybackState(
    val loadingIds: Set<String> = emptySet(),
    val playingIds: Set<String> = emptySet(),
    val failedId: String? = null,
) {
    fun isActive(id: String): Boolean = id in loadingIds || id in playingIds
}
