package com.esgi.sounddeck.audio

import java.io.File

interface AudioEditor {
    /**
     * Writes the part of [sourceUri] between [startMs] and [endMs] into [target] as an M4A (AAC) file,
     * with its volume multiplied by [gain]. Throws if the sound cannot be decoded or encoded.
     */
    suspend fun export(sourceUri: String, startMs: Long, endMs: Long, gain: Float, target: File)
}
