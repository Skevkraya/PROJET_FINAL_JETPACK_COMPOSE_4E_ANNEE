package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.local.dao.SoundboardButtonDao
import com.esgi.sounddeck.data.local.dao.SoundboardDao
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import com.esgi.sounddeck.data.local.mapper.toDomain
import com.esgi.sounddeck.domain.model.Soundboard
import com.esgi.sounddeck.domain.model.SoundboardButton
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomSoundboardRepository(
    private val soundboardDao: SoundboardDao,
    private val buttonDao: SoundboardButtonDao,
) : SoundboardRepository {

    override fun observeSoundboard(id: Long): Flow<Soundboard?> =
        soundboardDao.observeById(id).map { it?.toDomain() }

    override fun observeButtons(soundboardId: Long): Flow<List<SoundboardButton>> =
        buttonDao.observeButtonsWithSounds(soundboardId).map { buttons -> buttons.map { it.toDomain() } }

    override suspend fun addSoundToSoundboard(soundId: Long, soundboardId: Long): Boolean {
        val button = SoundboardButtonEntity(
            soundboardId = soundboardId,
            soundId = soundId,
            position = buttonDao.nextPosition(soundboardId),
        )
        return buttonDao.insert(button) != NOT_INSERTED
    }

    override suspend fun removeButton(buttonId: Long) = buttonDao.deleteById(buttonId)

    private companion object {
        const val NOT_INSERTED = -1L
    }
}
