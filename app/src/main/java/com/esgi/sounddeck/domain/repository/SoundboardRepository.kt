package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.Soundboard
import com.esgi.sounddeck.domain.model.SoundboardButton
import kotlinx.coroutines.flow.Flow

interface SoundboardRepository {

    fun observeSoundboard(id: Long): Flow<Soundboard?>

    /** Buttons of the soundboard with their sound, in grid order. */
    fun observeButtons(soundboardId: Long): Flow<List<SoundboardButton>>

    /** Adds a button at the end of the soundboard. Returns false if the sound is already on it. */
    suspend fun addSoundToSoundboard(soundId: Long, soundboardId: Long): Boolean

    suspend fun removeButton(buttonId: Long)
}
