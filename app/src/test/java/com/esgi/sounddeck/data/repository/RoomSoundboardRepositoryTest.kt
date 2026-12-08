package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.local.dao.FakeSoundDao
import com.esgi.sounddeck.data.local.dao.FakeSoundboardButtonDao
import com.esgi.sounddeck.data.local.dao.FakeSoundboardDao
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import com.esgi.sounddeck.data.local.entity.SoundboardEntity
import com.esgi.sounddeck.data.local.soundEntity
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomSoundboardRepositoryTest {

    private val soundDao = FakeSoundDao(
        soundEntity(id = 1, name = "Bip", createdAt = 100),
        soundEntity(id = 2, name = "Ding", createdAt = 200),
        soundEntity(id = 3, name = "Buzz", createdAt = 300),
    )
    private val buttonDao = FakeSoundboardButtonDao(
        soundDao,
        SoundboardButtonEntity(id = 1, soundboardId = HOME_SOUNDBOARD_ID, soundId = 2, position = 1),
        SoundboardButtonEntity(id = 2, soundboardId = HOME_SOUNDBOARD_ID, soundId = 1, position = 0),
    )
    private val repository = RoomSoundboardRepository(
        soundboardDao = FakeSoundboardDao(SoundboardEntity(id = HOME_SOUNDBOARD_ID, name = "Accueil", createdAt = 0)),
        buttonDao = buttonDao,
    )

    @Test
    fun `observeSoundboard returns the soundboard`() = runTest {
        assertEquals("Accueil", repository.observeSoundboard(HOME_SOUNDBOARD_ID).first()?.name)
    }

    @Test
    fun `observeButtons returns the buttons with their sound in grid order`() = runTest {
        val buttons = repository.observeButtons(HOME_SOUNDBOARD_ID).first()

        assertEquals(listOf("Bip", "Ding"), buttons.map { it.sound.name })
    }

    @Test
    fun `addSoundToSoundboard places the sound after the last button`() = runTest {
        val added = repository.addSoundToSoundboard(soundId = 3, soundboardId = HOME_SOUNDBOARD_ID)

        val last = repository.observeButtons(HOME_SOUNDBOARD_ID).first().last()
        assertTrue(added)
        assertEquals("Buzz", last.sound.name)
        assertEquals(2, last.position)
    }

    @Test
    fun `addSoundToSoundboard returns false when the sound is already there`() = runTest {
        val added = repository.addSoundToSoundboard(soundId = 1, soundboardId = HOME_SOUNDBOARD_ID)

        assertFalse(added)
        assertEquals(2, repository.observeButtons(HOME_SOUNDBOARD_ID).first().size)
    }

    @Test
    fun `removeButton removes only that button`() = runTest {
        repository.removeButton(buttonId = 1)

        val buttons = repository.observeButtons(HOME_SOUNDBOARD_ID).first()
        assertEquals(listOf("Bip"), buttons.map { it.sound.name })
    }
}
