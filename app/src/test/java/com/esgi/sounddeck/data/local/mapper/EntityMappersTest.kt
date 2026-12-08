package com.esgi.sounddeck.data.local.mapper

import com.esgi.sounddeck.data.local.entity.ButtonWithSound
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import com.esgi.sounddeck.data.local.entity.SoundboardEntity
import com.esgi.sounddeck.data.local.soundEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMappersTest {

    @Test
    fun `sound converts to domain and back without loss`() {
        val entity = soundEntity(id = 7, name = "Applause", createdAt = 123, freesoundId = 361552).copy(
            isFavorite = true,
            author = "joedeshon",
            license = "https://creativecommons.org/licenses/by/4.0/",
        )

        assertEquals(entity, entity.toDomain().toEntity())
    }

    @Test
    fun `soundboard keeps its id and name`() {
        val soundboard = SoundboardEntity(id = 1, name = "Accueil", createdAt = 0).toDomain()

        assertEquals(1L, soundboard.id)
        assertEquals("Accueil", soundboard.name)
    }

    @Test
    fun `button with sound becomes a soundboard button carrying its sound`() {
        val sound = soundEntity(id = 2, name = "Ding", createdAt = 0)
        val entity = ButtonWithSound(
            button = SoundboardButtonEntity(id = 5, soundboardId = 1, soundId = 2, position = 3),
            sound = sound,
        )

        val button = entity.toDomain()

        assertEquals(5L, button.id)
        assertEquals(1L, button.soundboardId)
        assertEquals(3, button.position)
        assertEquals(sound.toDomain(), button.sound)
    }
}
