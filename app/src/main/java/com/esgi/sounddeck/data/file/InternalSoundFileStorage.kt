package com.esgi.sounddeck.data.file

import java.io.File
import java.util.UUID

/** Stores sounds in a private directory of the app's internal storage. */
class InternalSoundFileStorage(private val directory: File) : SoundFileStorage {

    override fun newSoundFile(): File {
        directory.mkdirs()
        return File(directory, "${UUID.randomUUID()}.$EXTENSION")
    }

    override fun uriOf(file: File): String = FILE_SCHEME + file.absolutePath

    override fun delete(uri: String) {
        ownedFileOrNull(uri)?.delete()
    }

    private fun ownedFileOrNull(uri: String): File? {
        if (!uri.startsWith(FILE_SCHEME)) return null
        val file = File(uri.removePrefix(FILE_SCHEME)).canonicalFile
        return file.takeIf { it.parentFile == directory.canonicalFile }
    }

    private companion object {
        const val EXTENSION = "m4a"
        const val FILE_SCHEME = "file://"
    }
}
