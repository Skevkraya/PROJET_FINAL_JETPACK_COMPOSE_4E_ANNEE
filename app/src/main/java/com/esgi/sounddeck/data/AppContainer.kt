package com.esgi.sounddeck.data

import android.content.Context
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.ExoAudioPlayer
import com.esgi.sounddeck.data.local.SoundDeckDatabase

interface AppContainer {
    // T10 : val soundRepository: SoundRepository
    // T11 : val freesoundRepository: FreesoundRepository

    /** Creates a new player; the caller owns it and must release it. */
    fun createAudioPlayer(): AudioPlayer
}

/**
 * @param context application context, safe to keep for the whole app lifetime.
 */
class DefaultAppContainer(private val context: Context) : AppContainer {

    private val database: SoundDeckDatabase by lazy { SoundDeckDatabase.create(context) }

    // T10 : override val soundRepository by lazy { RoomSoundRepository(database.soundDao()) }

    override fun createAudioPlayer(): AudioPlayer = ExoAudioPlayer(context)
}
