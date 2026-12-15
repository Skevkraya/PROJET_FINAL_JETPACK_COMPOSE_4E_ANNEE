package com.esgi.sounddeck.data.file

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InternalSoundFileStorageTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { File(temporaryFolder.root, "sounds") }
    private val storage by lazy { InternalSoundFileStorage(directory) }

    @Test
    fun `newSoundFile returns a new m4a file in the sound directory`() {
        val first = storage.newSoundFile()
        val second = storage.newSoundFile()

        assertEquals(directory.canonicalFile, first.parentFile?.canonicalFile)
        assertEquals("m4a", first.extension)
        assertNotEquals(first, second)
    }

    @Test
    fun `delete removes a file of the sound directory`() {
        val file = storage.newSoundFile().apply { writeText("audio") }

        storage.delete(storage.uriOf(file))

        assertFalse(file.exists())
    }

    @Test
    fun `delete ignores bundled resources`() {
        val file = storage.newSoundFile().apply { writeText("audio") }

        storage.delete("android.resource://com.esgi.sounddeck/raw/demo_beep")

        assertTrue(file.exists())
    }

    @Test
    fun `delete ignores files outside the sound directory`() {
        val outside = temporaryFolder.newFile("keep.m4a")

        storage.delete(storage.uriOf(outside))

        assertTrue(outside.exists())
    }

    @Test
    fun `newSoundFile can use another extension`() {
        assertTrue(storage.newSoundFile(extension = "mp3").name.endsWith(".mp3"))
    }
}
