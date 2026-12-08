package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.data.local.dao.SoundDao
import com.esgi.sounddeck.data.local.mapper.toDomain
import com.esgi.sounddeck.data.local.mapper.toEntity
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.repository.SoundRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomSoundRepository(
    private val soundDao: SoundDao,
    private val fileStorage: SoundFileStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SoundRepository {

    override fun observeSounds(): Flow<List<Sound>> =
        soundDao.observeAll().map { sounds -> sounds.map { it.toDomain() } }

    override fun observeSound(id: Long): Flow<Sound?> =
        soundDao.observeById(id).map { it?.toDomain() }

    override suspend fun addSound(sound: Sound): Long =
        soundDao.insert(sound.toEntity().copy(id = 0))

    override suspend fun setFavorite(id: Long, isFavorite: Boolean) =
        soundDao.setFavorite(id, isFavorite)

    override suspend fun deleteSound(id: Long) {
        val sound = soundDao.getById(id) ?: return
        // The row is deleted first: a leftover file is harmless, a row without its file is not.
        soundDao.deleteById(id)
        withContext(ioDispatcher) { fileStorage.delete(sound.uri) }
    }

    override suspend fun findByFreesoundId(freesoundId: Long): Sound? =
        soundDao.findByFreesoundId(freesoundId)?.toDomain()
}
