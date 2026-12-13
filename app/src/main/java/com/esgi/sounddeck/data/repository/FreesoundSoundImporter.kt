package com.esgi.sounddeck.data.repository

import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.data.remote.AudioDownloader
import com.esgi.sounddeck.domain.model.FreesoundSound
import com.esgi.sounddeck.domain.model.ImportError
import com.esgi.sounddeck.domain.model.ImportResult
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.SoundImporter
import com.esgi.sounddeck.domain.repository.SoundRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException

/**
 * Downloads the high quality MP3 preview (the original file would require OAuth2)
 * and adds it to the library. A failed import leaves neither a file nor a sound behind.
 */
class FreesoundSoundImporter(
    private val downloader: AudioDownloader,
    private val fileStorage: SoundFileStorage,
    private val soundRepository: SoundRepository,
    private val now: () -> Long = System::currentTimeMillis,
) : SoundImporter {

    override suspend fun import(sound: FreesoundSound): ImportResult {
        soundRepository.findByFreesoundId(sound.freesoundId)?.let { return ImportResult.AlreadyImported(it.id) }

        val file = fileStorage.newSoundFile(extension = PREVIEW_EXTENSION)
        val uri = fileStorage.uriOf(file)
        var isDownloaded = false
        return try {
            downloader.download(sound.previewUrl, file)
            isDownloaded = true
            val soundId = soundRepository.addSound(
                Sound(
                    name = sound.name,
                    uri = uri,
                    durationMs = sound.durationMs,
                    origin = SoundOrigin.IMPORTED,
                    createdAt = now(),
                    freesoundId = sound.freesoundId,
                    author = sound.author,
                    license = sound.license,
                ),
            )
            ImportResult.Imported(soundId)
        } catch (e: CancellationException) {
            fileStorage.delete(uri)
            throw e
        } catch (e: Exception) {
            fileStorage.delete(uri)
            // Only a download failure means no network: an I/O error while saving is a failed import.
            val error = if (e is IOException && !isDownloaded) ImportError.NO_CONNECTION else ImportError.FAILED
            ImportResult.Failure(error)
        }
    }

    private companion object {
        const val PREVIEW_EXTENSION = "mp3"
    }
}
