package com.esgi.sounddeck.audio

import java.io.File

/**
 * Records the microphone into a file, one recording at a time.
 *
 * The caller must hold the `RECORD_AUDIO` permission and call [release] when done.
 */
interface AudioRecorder {

    /** Starts recording into [file], overwriting it. Throws if the microphone cannot be opened. */
    fun start(file: File)

    /** Stops the current recording. Returns false if nothing usable was written. */
    fun stop(): Boolean

    /** Highest amplitude (0 to 32767) captured since the previous call; 0 when not recording. */
    fun maxAmplitude(): Int

    /** Stops any recording in progress and frees the microphone. */
    fun release()
}
