package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    /** The saved theme, [ThemeMode.SYSTEM] until the user picks one. */
    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}
