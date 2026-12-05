package com.esgi.sounddeck.audio

import kotlinx.coroutines.flow.StateFlow

/**
 * Plays sounds identified by a caller-defined [id]. Several sounds can play at the same time.
 *
 * Implementations must be released with [release] when no longer needed.
 */
interface AudioPlayer {

    val state: StateFlow<PlaybackState>

    /** Starts playing [uri] (local file, raw resource or URL). Restarts it if [id] is already playing. */
    fun play(id: String, uri: String)

    fun stop(id: String)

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
