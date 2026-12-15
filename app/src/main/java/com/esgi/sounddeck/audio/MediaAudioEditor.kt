package com.esgi.sounddeck.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Decodes the selection to raw 16-bit PCM ([MediaExtractor], [MediaCodec]), applies the gain,
 * then encodes it again to AAC and writes an MP4 container ([MediaCodec], [MediaMuxer]).
 */
class MediaAudioEditor(private val context: Context) : AudioEditor {

    override suspend fun export(sourceUri: String, startMs: Long, endMs: Long, gain: Float, target: File) {
        withContext(Dispatchers.Default) {
            val pcm = decode(sourceUri, startUs = startMs * 1_000, endUs = endMs * 1_000)
            check(pcm.samples.isNotEmpty()) { "Empty selection" }
            encode(applyGain(pcm.samples, gain), pcm.sampleRate, pcm.channelCount, target)
        }
    }

    private class Pcm(val samples: ShortArray, val sampleRate: Int, val channelCount: Int)

    private suspend fun decode(uri: String, startUs: Long, endUs: Long): Pcm {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, Uri.parse(uri), null)
            val track = (0 until extractor.trackCount).first { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val samples = ShortArrayBuilder()
            val codec = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                val info = MediaCodec.BufferInfo()
                var isInputDone = false
                var isOutputDone = false
                while (!isOutputDone) {
                    currentCoroutineContext().ensureActive()
                    if (!isInputDone) isInputDone = feedDecoder(extractor, codec, endUs)
                    val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                    if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        sampleRate = codec.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channelCount = codec.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    } else if (outputIndex >= 0) {
                        val output = checkNotNull(codec.getOutputBuffer(outputIndex))
                        output.position(info.offset)
                        output.limit(info.offset + info.size)
                        val buffer = output.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        var frame = 0L
                        while (buffer.remaining() >= channelCount) {
                            val timeUs = info.presentationTimeUs + frameTimeUs(frame++, sampleRate)
                            val isSelected = timeUs in startUs until endUs
                            repeat(channelCount) {
                                val sample = buffer.get()
                                if (isSelected) samples.add(sample)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        isOutputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0 ||
                            info.presentationTimeUs > endUs
                    }
                }
            } finally {
                codec.stop()
                codec.release()
            }
            return Pcm(samples.toArray(), sampleRate, channelCount)
        } finally {
            extractor.release()
        }
    }

    /** Gives the next compressed chunk to the decoder. Returns true once past the selection or the end of the file. */
    private fun feedDecoder(extractor: MediaExtractor, codec: MediaCodec, endUs: Long): Boolean {
        val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
        if (inputIndex < 0) return false
        val input = checkNotNull(codec.getInputBuffer(inputIndex))
        val size = extractor.readSampleData(input, 0)
        return if (size < 0 || extractor.sampleTime > endUs) {
            codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            true
        } else {
            codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
            extractor.advance()
            false
        }
    }

    private suspend fun encode(samples: ShortArray, sampleRate: Int, channelCount: Int, target: File) {
        val bytes = ByteArray(samples.size * 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)
        val bytesPerFrame = 2 * channelCount

        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, MAX_INPUT_SIZE)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerTrack = -1
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val info = MediaCodec.BufferInfo()
            var offset = 0
            var isInputDone = false
            var isOutputDone = false
            while (!isOutputDone) {
                currentCoroutineContext().ensureActive()
                if (!isInputDone) {
                    val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val input = checkNotNull(codec.getInputBuffer(inputIndex))
                        input.clear()
                        val available = minOf(input.remaining(), bytes.size - offset)
                        val chunk = available - available % bytesPerFrame
                        val timeUs = frameTimeUs((offset / bytesPerFrame).toLong(), sampleRate)
                        if (chunk <= 0) {
                            codec.queueInputBuffer(inputIndex, 0, 0, timeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        } else {
                            input.put(bytes, offset, chunk)
                            codec.queueInputBuffer(inputIndex, 0, chunk, timeUs, 0)
                            offset += chunk
                        }
                    }
                }
                val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    muxerTrack = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                } else if (outputIndex >= 0) {
                    val output = checkNotNull(codec.getOutputBuffer(outputIndex))
                    // The codec configuration is already in the track format given to the muxer.
                    val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                    if (!isConfig && info.size > 0 && muxerTrack >= 0) {
                        output.position(info.offset)
                        output.limit(info.offset + info.size)
                        muxer.writeSampleData(muxerTrack, output, info)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    isOutputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                }
            }
            check(muxerTrack >= 0) { "Encoder produced no audio" }
            muxer.stop()
        } finally {
            codec.stop()
            codec.release()
            muxer.release()
        }
    }

    /** Growable array of samples, without boxing each one as a List<Short> would. */
    private class ShortArrayBuilder {
        private var data = ShortArray(INITIAL_CAPACITY)
        private var size = 0

        fun add(sample: Short) {
            if (size == data.size) data = data.copyOf(size * 2)
            data[size++] = sample
        }

        fun toArray(): ShortArray = data.copyOf(size)
    }

    private companion object {
        const val TIMEOUT_US = 10_000L
        const val BIT_RATE = 128_000
        const val MAX_INPUT_SIZE = 16_384
        const val INITIAL_CAPACITY = 65_536
    }
}
