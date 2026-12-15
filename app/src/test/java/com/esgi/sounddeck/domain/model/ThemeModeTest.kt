package com.esgi.sounddeck.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `the system mode follows the phone setting`() {
        assertEquals(true, ThemeMode.SYSTEM.isDark(isSystemInDarkTheme = true))
        assertEquals(false, ThemeMode.SYSTEM.isDark(isSystemInDarkTheme = false))
    }

    @Test
    fun `light and dark ignore the phone setting`() {
        assertEquals(false, ThemeMode.LIGHT.isDark(isSystemInDarkTheme = true))
        assertEquals(true, ThemeMode.DARK.isDark(isSystemInDarkTheme = false))
    }
}
