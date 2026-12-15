package com.esgi.sounddeck.audio

interface WaveformReader {
    /**
     * Reads the sound at [uri] and returns at most [bars] heights between 0 and 1.
     * Throws if the file cannot be decoded.
     */
    suspend fun read(uri: String, bars: Int): List<Float>
}
