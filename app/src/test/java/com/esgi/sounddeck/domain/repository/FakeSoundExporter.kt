package com.esgi.sounddeck.domain.repository

/** Records the exports it is asked for, or throws [error] when set. */
class FakeSoundExporter(var error: Throwable? = null) : SoundExporter {

    val exports = mutableListOf<Pair<String, String>>()

    override suspend fun export(sourceUri: String, targetUri: String) {
        exports += sourceUri to targetUri
        error?.let { throw it }
    }
}
