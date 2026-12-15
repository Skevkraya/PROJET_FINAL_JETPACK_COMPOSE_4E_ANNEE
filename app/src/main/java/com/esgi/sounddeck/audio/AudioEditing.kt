package com.esgi.sounddeck.audio

import kotlin.math.roundToInt

/**
 * Multiplies every 16-bit sample by [gain]. Values beyond the 16-bit range are clipped,
 * rather than wrapping around, which would sound like loud crackles.
 */
fun applyGain(samples: ShortArray, gain: Float): ShortArray =
    ShortArray(samples.size) { index ->
        (samples[index] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

/** Time of an audio frame (one sample per channel) from the start of the sound, in microseconds. */
fun frameTimeUs(frameIndex: Long, sampleRate: Int): Long = frameIndex * 1_000_000L / sampleRate
