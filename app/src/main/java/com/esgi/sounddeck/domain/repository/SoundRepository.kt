package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.Sound
import kotlinx.coroutines.flow.Flow

interface SoundRepository {

    /** All sounds of the library, newest first. */
    fun observeSounds(): Flow<List<Sound>>

    fun observeSound(id: Long): Flow<Sound?>

    /** Stores [sound] and returns its new id; [Sound.id] is ignored. */
    suspend fun addSound(sound: Sound): Long

    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    /** Deletes the sound, its buttons on every soundboard and its audio file. */
    suspend fun deleteSound(id: Long)

    suspend fun findByFreesoundId(freesoundId: Long): Sound?
}
