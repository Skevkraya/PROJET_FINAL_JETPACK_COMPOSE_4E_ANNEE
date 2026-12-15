package com.esgi.sounddeck.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveformTest {

    @Test
    fun `amplitude is normalized between 0 and 1 and lifts quiet sounds`() {
        assertEquals(0f, normalizeAmplitude(0), 0.001f)
        assertEquals(1f, normalizeAmplitude(32_767), 0.001f)
        assertEquals(0.5f, normalizeAmplitude(32_767 / 4), 0.01f)
        assertEquals(1f, normalizeAmplitude(50_000), 0.001f)
        assertEquals(0f, normalizeAmplitude(-10), 0.001f)
    }

    @Test
    fun `peaks are grouped by keeping the loudest one, then scaled to the loudest bar`() {
        val peaks = listOf(0.1f, 0.4f, 0.2f, 0.2f, 0.8f, 0.3f)

        assertEquals(listOf(0.5f, 0.25f, 1f), downsamplePeaks(peaks, bars = 3))
    }

    @Test
    fun `fewer peaks than bars are only scaled`() {
        assertEquals(listOf(0.5f, 1f), downsamplePeaks(listOf(0.2f, 0.4f), bars = 10))
    }

    @Test
    fun `silence gives flat bars and no peak gives no bar`() {
        assertEquals(listOf(0f, 0f), downsamplePeaks(listOf(0f, 0f), bars = 2))
        assertTrue(downsamplePeaks(emptyList(), bars = 10).isEmpty())
    }

    @Test
    fun `the collector keeps the loudest sample of each window, negative ones included`() {
        val collector = PeakCollector(windowSize = 2)
        listOf<Short>(100, -32_767, 0, 16_384, 50).forEach(collector::add)

        val peaks = collector.peaks()

        assertEquals(3, peaks.size)
        assertEquals(1f, peaks[0], 0.001f)
        assertEquals(0.5f, peaks[1], 0.001f)
        assertEquals(50 / 32_767f, peaks[2], 0.0001f)
    }
}
