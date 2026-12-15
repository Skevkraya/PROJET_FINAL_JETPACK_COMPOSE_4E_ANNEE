package com.esgi.sounddeck.data.repository

import app.cash.turbine.test
import com.esgi.sounddeck.data.file.FakeSoundFileStorage
import com.esgi.sounddeck.data.local.dao.FakeSoundDao
import com.esgi.sounddeck.data.local.soundEntity
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomSoundRepositoryTest {

    private val bip = soundEntity(id = 1, name = "Bip", createdAt = 100)
    private val ding = soundEntity(id = 2, name = "Ding", createdAt = 200)
    private val dao = FakeSoundDao(bip, ding)
    private val fileStorage = FakeSoundFileStorage()

    private fun repository() = RoomSoundRepository(dao, fileStorage, Dispatchers.Unconfined)

    @Test
    fun `observeSounds returns domain sounds, newest first`() = runTest {
        val sounds = repository().observeSounds().first()

        assertEquals(listOf("Ding", "Bip"), sounds.map { it.name })
    }

    @Test
    fun `observeSounds emits again when a sound becomes favorite`() = runTest {
        val repository = repository()

        repository.observeSounds().test {
            assertFalse(awaitItem().first { it.id == 1L }.isFavorite)

            repository.setFavorite(id = 1, isFavorite = true)

            assertTrue(awaitItem().first { it.id == 1L }.isFavorite)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addSound stores the sound and returns its new id`() = runTest {
        val repository = repository()
        val klaxon = Sound(
            id = 99,
            name = "Klaxon",
            uri = "file:///sounds/klaxon.m4a",
            durationMs = 1_200,
            origin = SoundOrigin.RECORDED,
            createdAt = 300,
        )

        val id = repository.addSound(klaxon)

        assertEquals(3L, id)
        assertEquals("Klaxon", repository.observeSound(id).first()?.name)
    }

    @Test
    fun `deleteSound removes the sound and then its file`() = runTest {
        repository().deleteSound(1)

        assertNull(dao.getById(1))
        assertEquals(listOf(bip.uri), fileStorage.deletedUris)
    }

    @Test
    fun `deleteSound ignores an unknown id`() = runTest {
        repository().deleteSound(42)

        assertEquals(2, dao.current.size)
        assertTrue(fileStorage.deletedUris.isEmpty())
    }

    @Test
    fun `findByFreesoundId returns the imported sound only`() = runTest {
        val applause = soundEntity(id = 3, name = "Applause", createdAt = 300, freesoundId = 361552)
        val repository = RoomSoundRepository(FakeSoundDao(applause), fileStorage, Dispatchers.Unconfined)

        assertEquals("Applause", repository.findByFreesoundId(361552)?.name)
        assertNull(repository.findByFreesoundId(1))
    }
}
