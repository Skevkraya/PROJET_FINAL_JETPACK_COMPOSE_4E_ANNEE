package com.esgi.sounddeck.ui.record

import com.esgi.sounddeck.domain.model.SoundOrigin
import com.esgi.sounddeck.domain.repository.SoundRepository
import kotlinx.coroutines.flow.first

/** Default name of a new recording: "Enregistrement N", where N follows the recordings already in the library. */
suspend fun SoundRepository.nextRecordingName(): String {
    val recordedCount = observeSounds().first().count { it.origin == SoundOrigin.RECORDED }
    return "Enregistrement ${recordedCount + 1}"
}
