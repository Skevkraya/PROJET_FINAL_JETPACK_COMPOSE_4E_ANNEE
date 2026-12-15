package com.esgi.sounddeck.audio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** About 30 updates per second: smooth for the eye, and cheap since only the waveform is redrawn. */
const val POSITION_INTERVAL_MS = 33L

/**
 * Position of [id] in milliseconds while it plays, read every [intervalMs]; null when it does not play.
 * The player is only read while the sound plays: nothing runs the rest of the time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun AudioPlayer.observePosition(id: String, intervalMs: Long = POSITION_INTERVAL_MS): Flow<Long?> =
    state
        .map { id in it.playingIds }
        .distinctUntilChanged()
        .flatMapLatest { isPlaying ->
            if (isPlaying) {
                flow {
                    while (true) {
                        emit(positionMs(id) ?: 0L)
                        delay(intervalMs)
                    }
                }
            } else {
                flowOf(null)
            }
        }
