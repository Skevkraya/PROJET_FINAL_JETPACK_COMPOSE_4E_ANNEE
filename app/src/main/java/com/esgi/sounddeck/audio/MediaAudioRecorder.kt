package com.esgi.sounddeck.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** [AudioRecorder] writing M4A (AAC) files with the platform [MediaRecorder]. */
class MediaAudioRecorder(private val context: Context) : AudioRecorder {

    private var recorder: MediaRecorder? = null

    override fun start(file: File) {
        release()
        val newRecorder = createRecorder()
        try {
            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(SAMPLING_RATE_HZ)
                setAudioEncodingBitRate(BIT_RATE)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            newRecorder.release()
            throw e
        }
        recorder = newRecorder
    }

    override fun stop(): Boolean {
        val current = recorder ?: return false
        recorder = null
        return try {
            current.stop()
            true
        } catch (e: RuntimeException) {
            // MediaRecorder.stop() throws when no valid audio was captured (e.g. stopped right after start).
            false
        } finally {
            current.release()
        }
    }

    override fun maxAmplitude(): Int = try {
        recorder?.maxAmplitude ?: 0
    } catch (e: IllegalStateException) {
        0
    }

    override fun release() {
        recorder?.release()
        recorder = null
    }

    private fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

    private companion object {
        const val SAMPLING_RATE_HZ = 44_100
        const val BIT_RATE = 128_000
    }
}
