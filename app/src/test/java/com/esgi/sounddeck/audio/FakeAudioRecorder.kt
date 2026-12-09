package com.esgi.sounddeck.audio

import java.io.File

/** In-memory [AudioRecorder] for unit tests: records requests and lets tests simulate failures. */
class FakeAudioRecorder : AudioRecorder {

    val startedFiles = mutableListOf<File>()
    var isRecording = false
        private set
    var isReleased = false
        private set

    var failOnStart = false
    var capturesAudio = true

    override fun start(file: File) {
        if (failOnStart) throw IllegalStateException("Microphone unavailable")
        startedFiles += file
        isRecording = true
    }

    override fun stop(): Boolean {
        val wasRecording = isRecording
        isRecording = false
        return wasRecording && capturesAudio
    }

    override fun release() {
        isRecording = false
        isReleased = true
    }
}
