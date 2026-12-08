package com.esgi.sounddeck.data.local.dao

import com.esgi.sounddeck.data.local.entity.SoundboardEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSoundboardDao(vararg initial: SoundboardEntity) : SoundboardDao {

    private val soundboards = MutableStateFlow(initial.toList())
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeAll(): Flow<List<SoundboardEntity>> =
        soundboards.map { list -> list.sortedBy { it.createdAt } }

    override fun observeById(id: Long): Flow<SoundboardEntity?> =
        soundboards.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun insert(soundboard: SoundboardEntity): Long {
        val id = nextId++
        soundboards.update { it + soundboard.copy(id = id) }
        return id
    }
}
