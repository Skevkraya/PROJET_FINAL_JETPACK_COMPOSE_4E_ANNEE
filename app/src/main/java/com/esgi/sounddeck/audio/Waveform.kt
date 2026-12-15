package com.esgi.sounddeck.audio

import kotlin.math.abs
import kotlin.math.sqrt

/** Highest value of a 16-bit sample, and of [AudioRecorder.maxAmplitude]. */
private const val MAX_SAMPLE = 32_767f

/**
 * Turns a microphone amplitude into a bar height between 0 and 1.
 * The square root lifts quiet sounds, so that normal speech gives visible bars.
 */
fun normalizeAmplitude(amplitude: Int): Float = sqrt(amplitude.coerceIn(0, MAX_SAMPLE.toInt()) / MAX_SAMPLE)

/**
 * Reduces [peaks] to at most [bars] values, each the loudest peak of its group,
 * scaled so that the loudest bar is 1. A silent sound gives bars at 0.
 */
fun downsamplePeaks(peaks: List<Float>, bars: Int): List<Float> {
    if (peaks.isEmpty() || bars <= 0) return emptyList()
    val grouped = if (peaks.size <= bars) {
        peaks
    } else {
        List(bars) { bar ->
            val from = bar * peaks.size / bars
            val to = maxOf(from + 1, (bar + 1) * peaks.size / bars)
            peaks.subList(from, to).max()
        }
    }
    val loudest = grouped.max()
    return if (loudest == 0f) grouped.map { 0f } else grouped.map { it / loudest }
}

/** Keeps the loudest sample of every window of [windowSize] PCM samples, as a value between 0 and 1. */
class PeakCollector(private val windowSize: Int) {

    private val peaks = mutableListOf<Float>()
    private var windowPeak = 0
    private var windowCount = 0

    fun add(sample: Short) {
        val level = abs(sample.toInt())
        if (level > windowPeak) windowPeak = level
        if (++windowCount == windowSize) flushWindow()
    }

    /** Peaks of all the windows, the last one included even if it is incomplete. */
    fun peaks(): List<Float> {
        if (windowCount > 0) flushWindow()
        return peaks.toList()
    }

    private fun flushWindow() {
        peaks += (windowPeak / MAX_SAMPLE).coerceAtMost(1f)
        windowPeak = 0
        windowCount = 0
    }
}
