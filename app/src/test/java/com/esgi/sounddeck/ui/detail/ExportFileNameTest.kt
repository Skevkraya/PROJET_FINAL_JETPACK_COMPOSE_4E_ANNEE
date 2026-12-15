package com.esgi.sounddeck.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportFileNameTest {

    @Test
    fun `the file keeps the extension of the sound`() {
        assertEquals("Klaxon.mp3", exportFileName("Klaxon", "file:///data/sounds/1b2c.mp3"))
        assertEquals("Mon rire.m4a", exportFileName("Mon rire", "file:///data/sounds/9f8e.m4a"))
    }

    @Test
    fun `characters refused by file systems are replaced`() {
        assertEquals("Ah_ Oh_.m4a", exportFileName("Ah? Oh/", "file:///sounds/a.m4a"))
    }

    @Test
    fun `a demo sound from the app resources is exported as wav`() {
        assertEquals("Bip.wav", exportFileName("Bip", "android.resource://com.esgi.sounddeck/raw/demo_beep"))
    }

    @Test
    fun `a blank name gets a default one`() {
        assertEquals("son.m4a", exportFileName("  ", "file:///sounds/a.m4a"))
    }
}
