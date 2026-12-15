package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.FreesoundSound
import com.esgi.sounddeck.domain.model.ImportResult

/** Turns a Freesound result into a sound of the library, stored on the device so that it plays offline. */
interface SoundImporter {
    /** Never throws on network or storage errors: they are returned as [ImportResult.Failure]. */
    suspend fun import(sound: FreesoundSound): ImportResult
}
