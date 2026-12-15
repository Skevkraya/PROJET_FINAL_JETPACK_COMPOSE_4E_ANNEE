package com.esgi.sounddeck.data.file

import java.io.File

class FakeSoundFileStorage : SoundFileStorage {

    val deletedUris = mutableListOf<String>()
    private var createdFiles = 0

    override fun newSoundFile(extension: String): File = File("sounds/${++createdFiles}.$extension")

    /** Same URI on every system: `File.path` would use `\` on Windows. */
    override fun uriOf(file: File): String = "file://${file.invariantSeparatorsPath}"

    override fun delete(uri: String) {
        deletedUris += uri
    }
}
