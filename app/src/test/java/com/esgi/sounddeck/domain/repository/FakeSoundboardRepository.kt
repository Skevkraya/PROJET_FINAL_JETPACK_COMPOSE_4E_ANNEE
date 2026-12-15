package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.Soundboard
import com.esgi.sounddeck.domain.model.SoundboardButton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [SoundboardRepository]; records what the code under test asked for. */
class FakeSoundboardRepository(vararg initial: SoundboardButton) : SoundboardRepository {

    private val buttons = MutableStateFlow(initial.toList())

    val removedButtonIds = mutableListOf<Long>()
    val addedSounds = mutableListOf<Pair<Long, Long>>()

    override fun observeSoundboard(id: Long): Flow<Soundboard?> = flowOf(Soundboard(id = id, name = "Accueil"))

    override fun observeButtons(soundboardId: Long): Flow<List<SoundboardButton>> =
        buttons.map { list -> list.filter { it.soundboardId == soundboardId }.sortedBy { it.position } }

    override suspend fun addSoundToSoundboard(soundId: Long, soundboardId: Long): Boolean {
        val alreadyThere = buttons.value.any { it.soundboardId == soundboardId && it.sound.id == soundId } ||
            (soundId to soundboardId) in addedSounds
        if (!alreadyThere) addedSounds += soundId to soundboardId
        return !alreadyThere
    }

    override suspend fun removeButton(buttonId: Long) {
        removedButtonIds += buttonId
        buttons.update { list -> list.filterNot { it.id == buttonId } }
    }
}
