package com.esgi.sounddeck.audio

/** Returns [waveform], or throws [error] when set, and records the sounds it reads. */
class FakeWaveformReader(
    var waveform: List<Float> = listOf(0.2f, 1f, 0.5f),
    var error: Throwable? = null,
) : WaveformReader {

    val readUris = mutableListOf<String>()

    override suspend fun read(uri: String, bars: Int): List<Float> {
        readUris += uri
        error?.let { throw it }
        return waveform
    }
}
