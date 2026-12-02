package com.esgi.sounddeck.data

import android.content.Context

interface AppContainer {
    // T10 : val soundRepository: SoundRepository
    // T11 : val freesoundRepository: FreesoundRepository
}

/**
 * @param context le Context de l'Application (jamais celui d'une Activity, qui meurt à chaque rotation)
 */
class DefaultAppContainer(private val context: Context) : AppContainer {
    // T09 : private val database by lazy { SoundDeckDatabase.create(context) }
    // T10 : override val soundRepository by lazy { RoomSoundRepository(database.soundDao()) }
}