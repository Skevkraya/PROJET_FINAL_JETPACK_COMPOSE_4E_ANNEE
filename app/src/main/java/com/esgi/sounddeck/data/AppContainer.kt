package com.esgi.sounddeck.data

import android.content.Context
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.ExoAudioPlayer

interface AppContainer {
    // T10 : val soundRepository: SoundRepository
    // T11 : val freesoundRepository: FreesoundRepository

    /** Creates a new player; the caller owns it and must release it. */
    fun createAudioPlayer(): AudioPlayer
}

/**
 * @param context le Context de l'Application (jamais celui d'une Activity, qui meurt à chaque rotation)
 */
class DefaultAppContainer(private val context: Context) : AppContainer {
    // T09 : private val database by lazy { SoundDeckDatabase.create(context) }
    // T10 : override val soundRepository by lazy { RoomSoundRepository(database.soundDao()) }

    override fun createAudioPlayer(): AudioPlayer = ExoAudioPlayer(context)
}
