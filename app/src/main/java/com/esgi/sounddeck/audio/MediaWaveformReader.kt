package com.esgi.sounddeck.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Decodes the sound to raw 16-bit PCM with [MediaExtractor] and [MediaCodec], then keeps its peaks.
 * Works for recorded M4A files, imported MP3 files and the demo sounds of the app's resources.
 */
class MediaWaveformReader(private val context: Context) : WaveformReader {

    override suspend fun read(uri: String, bars: Int): List<Float> = withContext(Dispatchers.Default) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, Uri.parse(uri), null)
            val track = (0 until extractor.trackCount).first { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            val codec = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
            val collector = PeakCollector(WINDOW_SAMPLES)
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                val info = MediaCodec.BufferInfo()
                var isInputDone = false
                var isOutputDone = false
                while (!isOutputDone) {
                    ensureActive()
                    if (!isInputDone) isInputDone = feedInput(extractor, codec)
                    val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                    if (outputIndex >= 0) {
                        val output = checkNotNull(codec.getOutputBuffer(outputIndex))
                        output.position(info.offset)
                        output.limit(info.offset + info.size)
                        val samples = output.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (samples.hasRemaining()) collector.add(samples.get())
                        codec.releaseOutputBuffer(outputIndex, false)
                        isOutputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    }
                }
            } finally {
                codec.stop()
                codec.release()
            }
            downsamplePeaks(collector.peaks(), bars)
        } finally {
            extractor.release()
        }
    }

    /** Gives the next compressed chunk to the decoder. Returns true once the end of the file is reached. */
    private fun feedInput(extractor: MediaExtractor, codec: MediaCodec): Boolean {
        val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
        if (inputIndex < 0) return false
        val input = checkNotNull(codec.getInputBuffer(inputIndex))
        val size = extractor.readSampleData(input, 0)
        return if (size < 0) {
            codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            true
        } else {
            codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
            extractor.advance()
            false
        }
    }

    private companion object {
        const val TIMEOUT_US = 10_000L

        /** About 23 ms of mono audio at 44.1 kHz: fine enough for a few dozen bars. */
        const val WINDOW_SAMPLES = 1_024
    }
}
