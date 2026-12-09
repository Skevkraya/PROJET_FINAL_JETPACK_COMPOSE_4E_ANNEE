package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.Sound
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [SoundRepository]; ids are assigned in insertion order. */
class FakeSoundRepository(vararg initial: Sound) : SoundRepository {

    private val sounds = MutableStateFlow(initial.toList())

    val allSounds: List<Sound> get() = sounds.value
    var failOnAdd = false

    override fun observeSounds(): Flow<List<Sound>> = sounds.map { list -> list.sortedByDescending { it.createdAt } }

    override fun observeSound(id: Long): Flow<Sound?> = sounds.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun addSound(sound: Sound): Long {
        if (failOnAdd) throw IOException("Database unavailable")
        val id = (sounds.value.maxOfOrNull { it.id } ?: 0L) + 1
        sounds.update { it + sound.copy(id = id) }
        return id
    }

    override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        sounds.update { list -> list.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it } }
    }

    override suspend fun deleteSound(id: Long) {
        sounds.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun findByFreesoundId(freesoundId: Long): Sound? =
        sounds.value.firstOrNull { it.freesoundId == freesoundId }
}
