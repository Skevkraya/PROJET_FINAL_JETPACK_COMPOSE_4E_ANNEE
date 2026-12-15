package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.file.InternalSoundFileStorage
import com.esgi.sounddeck.data.remote.FakeFreesoundApi
import com.esgi.sounddeck.data.remote.FreesoundAudioDownloader
import com.esgi.sounddeck.domain.model.FreesoundSound
import com.esgi.sounddeck.domain.model.ImportError
import com.esgi.sounddeck.domain.model.ImportResult
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.FakeSoundRepository
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import retrofit2.Response

class FreesoundSoundImporterTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory by lazy { File(temporaryFolder.root, "sounds") }
    private val api = FakeFreesoundApi()
    private val soundRepository = FakeSoundRepository()
    private val importer by lazy {
        FreesoundSoundImporter(
            downloader = FreesoundAudioDownloader(api, Dispatchers.Unconfined),
            fileStorage = InternalSoundFileStorage(directory),
            soundRepository = soundRepository,
            now = { 1_234L },
        )
    }

    private val applause = FreesoundSound(
        freesoundId = 324187,
        name = "Applause small room",
        durationMs = 3_000,
        author = "alice",
        previewUrl = "https://cdn.freesound.org/previews/324/324187-hq.mp3",
        license = "https://creativecommons.org/licenses/by/4.0/",
    )

    private fun savedFiles(): List<File> = directory.listFiles()?.toList().orEmpty()

    @Test
    fun `importing downloads the preview into a new mp3 file and adds the sound to the library`() = runTest {
        api.downloadContent = byteArrayOf(1, 2, 3)

        val result = importer.import(applause)

        val sound = soundRepository.allSounds.single()
        assertEquals(ImportResult.Imported(sound.id), result)
        assertEquals(listOf(applause.previewUrl), api.downloadedUrls)
        assertEquals("Applause small room", sound.name)
        assertEquals(SoundOrigin.IMPORTED, sound.origin)
        assertEquals(3_000L, sound.durationMs)
        assertEquals(1_234L, sound.createdAt)
        assertEquals(324187L, sound.freesoundId)
        assertEquals("alice", sound.author)
        assertEquals(applause.license, sound.license)

        val file = savedFiles().single()
        assertEquals("mp3", file.extension)
        assertEquals("file://${file.absolutePath}", sound.uri)
        assertEquals(listOf<Byte>(1, 2, 3), file.readBytes().toList())
    }

    @Test
    fun `a sound imported before is not downloaded again`() = runTest {
        soundRepository.addSound(
            Sound(
                name = "Applause small room",
                uri = "file:///sounds/a.mp3",
                durationMs = 3_000,
                origin = SoundOrigin.IMPORTED,
                createdAt = 0,
                freesoundId = 324187,
            ),
        )

        val result = importer.import(applause)

        assertEquals(ImportResult.AlreadyImported(1), result)
        assertTrue(api.downloadedUrls.isEmpty())
        assertEquals(1, soundRepository.allSounds.size)
    }

    @Test
    fun `without network nothing is left behind`() = runTest {
        api.downloadError = IOException("Unable to resolve host")

        assertEquals(ImportResult.Failure(ImportError.NO_CONNECTION), importer.import(applause))
        assertTrue(soundRepository.allSounds.isEmpty())
        assertTrue(savedFiles().isEmpty())
    }

    @Test
    fun `a server error is a failed import and leaves nothing behind`() = runTest {
        api.downloadError = HttpException(Response.error<Any>(404, "".toResponseBody()))

        assertEquals(ImportResult.Failure(ImportError.FAILED), importer.import(applause))
        assertTrue(soundRepository.allSounds.isEmpty())
        assertTrue(savedFiles().isEmpty())
    }

    @Test
    fun `a failure while saving the sound deletes the downloaded file`() = runTest {
        soundRepository.failOnAdd = true

        val result = importer.import(applause)

        assertEquals(ImportResult.Failure(ImportError.FAILED), result)
        assertTrue(savedFiles().isEmpty())
    }

    @Test
    fun `a cancelled import deletes its file and is not turned into a failure`() = runTest {
        api.downloadError = CancellationException("Screen closed")

        val thrown = runCatching { importer.import(applause) }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
        assertTrue(savedFiles().isEmpty())
    }
}
