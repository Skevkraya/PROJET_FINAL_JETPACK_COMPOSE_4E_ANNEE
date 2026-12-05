package com.esgi.sounddeck.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPlayerTest {

    private val player = FakeAudioPlayer()

    @Test
    fun `toggle plays a sound that is not active`() {
        player.toggle("klaxon", "file:///klaxon.m4a")

        assertTrue(player.state.value.isActive("klaxon"))
        assertEquals(listOf("file:///klaxon.m4a"), player.playedUris)
    }

    @Test
    fun `toggle stops a sound that is already active`() {
        player.play("klaxon", "file:///klaxon.m4a")

        player.toggle("klaxon", "file:///klaxon.m4a")

        assertFalse(player.state.value.isActive("klaxon"))
    }

    @Test
    fun `toggling one sound does not stop the others`() {
        player.play("klaxon", "file:///klaxon.m4a")

        player.toggle("applause", "file:///applause.m4a")

        assertEquals(setOf("klaxon", "applause"), player.state.value.playingIds)
    }

    @Test
    fun `a loading sound counts as active`() {
        val state = PlaybackState(loadingIds = setOf("remote"))

        assertTrue(state.isActive("remote"))
        assertFalse(state.isActive("other"))
    }

    @Test
    fun `stopAll stops every sound`() {
        player.play("klaxon", "file:///klaxon.m4a")
        player.play("applause", "file:///applause.m4a")

        player.stopAll()

        assertTrue(player.state.value.playingIds.isEmpty())
    }
}
