package com.esgi.sounddeck.data.file

import java.io.File

class FakeSoundFileStorage : SoundFileStorage {

    val deletedUris = mutableListOf<String>()
    private var createdFiles = 0

    override fun newSoundFile(): File = File("sounds/${++createdFiles}.m4a")

    override fun uriOf(file: File): String = "file://${file.path}"

    override fun delete(uri: String) {
        deletedUris += uri
    }
}
