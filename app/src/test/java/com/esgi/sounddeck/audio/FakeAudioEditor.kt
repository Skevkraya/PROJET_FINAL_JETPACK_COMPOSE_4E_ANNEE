package com.esgi.sounddeck.audio

import java.io.File

/** Records the exports it is asked for, or throws [error] when set. */
class FakeAudioEditor(var error: Throwable? = null) : AudioEditor {

    data class Export(val sourceUri: String, val startMs: Long, val endMs: Long, val gain: Float, val target: File)

    val exports = mutableListOf<Export>()

    override suspend fun export(sourceUri: String, startMs: Long, endMs: Long, gain: Float, target: File) {
        exports += Export(sourceUri, startMs, endMs, gain, target)
        error?.let { throw it }
    }
}
