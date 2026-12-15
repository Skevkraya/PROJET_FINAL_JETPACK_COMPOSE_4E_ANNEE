package com.esgi.sounddeck.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [AudioPlayer] for unit tests: records requests and lets tests drive playback events. */
class FakeAudioPlayer : AudioPlayer {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    val playedUris = mutableListOf<String>()
    val playedClips = mutableListOf<LongRange?>()
    var isReleased = false
        private set

    /** Position returned by [positionMs] for each sound while it plays. */
    val positions = mutableMapOf<String, Long>()

    override fun play(id: String, uri: String, clipMs: LongRange?) {
        playedUris += uri
        playedClips += clipMs
        _state.update { it.copy(playingIds = it.playingIds + id, failedId = null) }
    }

    override fun positionMs(id: String): Long? =
        if (state.value.isActive(id)) positions[id] ?: 0L else null

    override fun stop(id: String) {
        _state.update { it.copy(loadingIds = it.loadingIds - id, playingIds = it.playingIds - id) }
    }

    override fun stopAll() {
        _state.update { it.copy(loadingIds = emptySet(), playingIds = emptySet()) }
    }

    override fun release() {
        stopAll()
        isReleased = true
    }

    fun completePlayback(id: String) = stop(id)

    fun failPlayback(id: String) {
        stop(id)
        _state.update { it.copy(failedId = id) }
    }
}
