package com.esgi.sounddeck.data.local.dao

import com.esgi.sounddeck.data.local.entity.ButtonWithSound
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/** In-memory [SoundboardButtonDao]; reads sounds from [soundDao] and ignores duplicates like the Room one. */
class FakeSoundboardButtonDao(
    private val soundDao: FakeSoundDao,
    vararg initial: SoundboardButtonEntity,
) : SoundboardButtonDao {

    private val buttons = MutableStateFlow(initial.toList())
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeButtonsWithSounds(soundboardId: Long): Flow<List<ButtonWithSound>> =
        combine(buttons, soundDao.observeAll()) { allButtons, sounds ->
            allButtons
                .filter { it.soundboardId == soundboardId }
                .sortedBy { it.position }
                .mapNotNull { button ->
                    sounds.firstOrNull { it.id == button.soundId }?.let { ButtonWithSound(button, it) }
                }
        }

    override suspend fun nextPosition(soundboardId: Long): Int =
        buttons.value.filter { it.soundboardId == soundboardId }.maxOfOrNull { it.position }?.plus(1) ?: 0

    override suspend fun insert(button: SoundboardButtonEntity): Long {
        val alreadyThere = buttons.value.any {
            it.soundboardId == button.soundboardId && it.soundId == button.soundId
        }
        if (alreadyThere) return -1
        val id = nextId++
        buttons.update { it + button.copy(id = id) }
        return id
    }

    override suspend fun deleteById(id: Long) {
        buttons.update { list -> list.filterNot { it.id == id } }
    }
}
