package com.esgi.sounddeck.data.local.dao

import com.esgi.sounddeck.data.local.entity.SoundEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [SoundDao] behaving like the Room one. */
class FakeSoundDao(vararg initial: SoundEntity) : SoundDao {

    private val sounds = MutableStateFlow(initial.toList())
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    val current: List<SoundEntity> get() = sounds.value

    override fun observeAll(): Flow<List<SoundEntity>> =
        sounds.map { list -> list.sortedByDescending { it.createdAt } }

    override fun observeById(id: Long): Flow<SoundEntity?> =
        sounds.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: Long): SoundEntity? = sounds.value.firstOrNull { it.id == id }

    override suspend fun findByFreesoundId(freesoundId: Long): SoundEntity? =
        sounds.value.firstOrNull { it.freesoundId == freesoundId }

    override suspend fun insert(sound: SoundEntity): Long {
        val id = nextId++
        sounds.update { it + sound.copy(id = id) }
        return id
    }

    override suspend fun update(sound: SoundEntity) {
        sounds.update { list -> list.map { if (it.id == sound.id) sound else it } }
    }

    override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        sounds.update { list -> list.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it } }
    }

    override suspend fun deleteById(id: Long) {
        sounds.update { list -> list.filterNot { it.id == id } }
    }
}
