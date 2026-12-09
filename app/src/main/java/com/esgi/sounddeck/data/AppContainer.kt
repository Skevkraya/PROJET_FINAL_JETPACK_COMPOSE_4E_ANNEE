package com.esgi.sounddeck.data

import android.content.Context
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.AudioRecorder
import com.esgi.sounddeck.audio.ExoAudioPlayer
import com.esgi.sounddeck.audio.MediaAudioRecorder
import com.esgi.sounddeck.data.file.InternalSoundFileStorage
import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.data.local.SoundDeckDatabase
import com.esgi.sounddeck.data.repository.RoomSoundRepository
import com.esgi.sounddeck.data.repository.RoomSoundboardRepository
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import java.io.File

interface AppContainer {
    val soundRepository: SoundRepository
    val soundboardRepository: SoundboardRepository
    val soundFileStorage: SoundFileStorage
    // T11 : val freesoundRepository: FreesoundRepository

    /** Creates a new player; the caller owns it and must release it. */
    fun createAudioPlayer(): AudioPlayer

    /** Creates a new recorder; the caller owns it and must release it. */
    fun createAudioRecorder(): AudioRecorder
}

/**
 * @param context application context, safe to keep for the whole app lifetime.
 */
class DefaultAppContainer(private val context: Context) : AppContainer {

    private val database: SoundDeckDatabase by lazy { SoundDeckDatabase.create(context) }

    override val soundFileStorage: SoundFileStorage by lazy {
        InternalSoundFileStorage(File(context.filesDir, SOUNDS_DIRECTORY))
    }

    override val soundRepository: SoundRepository by lazy {
        RoomSoundRepository(database.soundDao(), soundFileStorage)
    }

    override val soundboardRepository: SoundboardRepository by lazy {
        RoomSoundboardRepository(database.soundboardDao(), database.soundboardButtonDao())
    }

    override fun createAudioPlayer(): AudioPlayer = ExoAudioPlayer(context)

    override fun createAudioRecorder(): AudioRecorder = MediaAudioRecorder(context)

    private companion object {
        const val SOUNDS_DIRECTORY = "sounds"
    }
}
