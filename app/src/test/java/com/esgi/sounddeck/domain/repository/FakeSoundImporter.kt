package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.FreesoundSound
import com.esgi.sounddeck.domain.model.ImportResult
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin
import kotlinx.coroutines.CompletableDeferred

/**
 * Adds the sound to [soundRepository] like the real importer, or returns [failure] when set.
 * When [pendingImport] is set, imports wait for it to complete, so that tests can see an import in progress.
 */
class FakeSoundImporter(private val soundRepository: SoundRepository) : SoundImporter {

    var failure: ImportResult.Failure? = null
    var pendingImport: CompletableDeferred<Unit>? = null
    val importedSounds = mutableListOf<FreesoundSound>()

    override suspend fun import(sound: FreesoundSound): ImportResult {
        importedSounds += sound
        pendingImport?.await()
        failure?.let { return it }
        val id = soundRepository.addSound(
            Sound(
                name = sound.name,
                uri = "file:///sounds/${sound.freesoundId}.mp3",
                durationMs = sound.durationMs,
                origin = SoundOrigin.IMPORTED,
                createdAt = 0,
                freesoundId = sound.freesoundId,
                author = sound.author,
            ),
        )
        return ImportResult.Imported(id)
    }
}
