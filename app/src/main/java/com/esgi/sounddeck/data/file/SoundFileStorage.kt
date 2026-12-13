package com.esgi.sounddeck.data.file

import java.io.File

const val DEFAULT_SOUND_EXTENSION = "m4a"

/** Location of the audio files recorded or imported by the app. */
interface SoundFileStorage {

    /** Returns a new, not yet existing file in the sound directory. */
    fun newSoundFile(extension: String = DEFAULT_SOUND_EXTENSION): File

    fun uriOf(file: File): String

    /** Deletes the file behind [uri] if it belongs to the sound directory; any other URI is ignored. */
    fun delete(uri: String)
}
