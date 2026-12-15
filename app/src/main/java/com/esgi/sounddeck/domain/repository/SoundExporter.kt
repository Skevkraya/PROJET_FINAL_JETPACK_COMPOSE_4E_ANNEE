package com.esgi.sounddeck.domain.repository

/** Copies a sound of the library out of the app, to a place chosen by the user. */
interface SoundExporter {
    /** Copies the sound at [sourceUri] to [targetUri]. Throws if either cannot be opened. */
    suspend fun export(sourceUri: String, targetUri: String)
}
