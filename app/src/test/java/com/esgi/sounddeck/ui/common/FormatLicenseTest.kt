package com.esgi.sounddeck.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatLicenseTest {

    @Test
    fun `public domain dedication is shown as CC0`() {
        assertEquals("CC0 (domaine public)", formatLicense("http://creativecommons.org/publicdomain/zero/1.0/"))
    }

    @Test
    fun `attribution licenses show their code and version`() {
        assertEquals("CC BY 4.0", formatLicense("https://creativecommons.org/licenses/by/4.0/"))
        assertEquals("CC BY-NC 3.0", formatLicense("https://creativecommons.org/licenses/by-nc/3.0/"))
    }

    @Test
    fun `a license without version keeps its code`() {
        assertEquals("CC BY", formatLicense("https://creativecommons.org/licenses/by/"))
    }

    @Test
    fun `an unknown url is shown unchanged`() {
        assertEquals("https://example.com/my-license", formatLicense("https://example.com/my-license"))
    }
}
