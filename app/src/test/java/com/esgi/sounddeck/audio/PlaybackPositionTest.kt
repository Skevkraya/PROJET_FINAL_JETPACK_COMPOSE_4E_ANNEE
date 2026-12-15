package com.esgi.sounddeck.audio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackPositionTest {

    private val player = FakeAudioPlayer()

    @Test
    fun `the position is read while the sound plays, and null otherwise`() = runTest {
        val positions = mutableListOf<Long?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            player.observePosition("a", intervalMs = 100).collect { positions += it }
        }

        player.play("a", "file:///a.m4a")
        player.positions["a"] = 300
        advanceTimeBy(101)
        player.positions["a"] = 400
        advanceTimeBy(100)
        player.stop("a")

        assertEquals(listOf(null, 0L, 300L, 400L, null), positions)
    }

    @Test
    fun `another sound playing does not start reading the position`() = runTest {
        val positions = mutableListOf<Long?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            player.observePosition("a", intervalMs = 100).collect { positions += it }
        }

        player.play("b", "file:///b.m4a")
        advanceTimeBy(500)

        assertEquals(listOf<Long?>(null), positions)
    }
}
