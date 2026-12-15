package com.esgi.sounddeck.audio

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * [AudioPlayer] backed by one [ExoPlayer] per sound currently playing.
 * Must be used from the main thread.
 */
class ExoAudioPlayer(private val context: Context) : AudioPlayer {

    private val players = mutableMapOf<String, ExoPlayer>()

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
        .build()

    override fun play(id: String, uri: String, clipMs: LongRange?) {
        stop(id)
        val player = ExoPlayer.Builder(context).build()
        // Audio focus is not handled: requesting it would pause the other sounds of the soundboard.
        player.setAudioAttributes(audioAttributes, false)
        player.addListener(PlayerListener(id, player))
        player.setMediaItem(mediaItem(uri, clipMs))
        player.prepare()
        player.play()
        players[id] = player
        _state.update { if (it.failedId == id) it.copy(failedId = null) else it }
        publish()
    }

    private fun mediaItem(uri: String, clipMs: LongRange?): MediaItem {
        val builder = MediaItem.Builder().setUri(uri)
        if (clipMs != null) {
            builder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clipMs.first)
                    .setEndPositionMs(clipMs.last)
                    .build(),
            )
        }
        return builder.build()
    }

    override fun positionMs(id: String): Long? = players[id]?.currentPosition

    override fun stop(id: String) {
        players.remove(id)?.release()
        publish()
    }

    override fun stopAll() {
        players.values.forEach { it.release() }
        players.clear()
        publish()
    }

    override fun release() = stopAll()

    private fun publish() {
        val loading = players.filterValues { it.playbackState != Player.STATE_READY }.keys.toSet()
        val playing = players.filterValues { it.playbackState == Player.STATE_READY }.keys.toSet()
        _state.update { it.copy(loadingIds = loading, playingIds = playing) }
    }

    private fun finish(id: String, player: ExoPlayer) {
        if (players[id] === player) stop(id)
    }

    private inner class PlayerListener(
        private val id: String,
        private val player: ExoPlayer,
    ) : Player.Listener {

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) finish(id, player) else publish()
        }

        override fun onPlayerError(error: PlaybackException) {
            finish(id, player)
            _state.update { it.copy(failedId = id) }
        }
    }
}
