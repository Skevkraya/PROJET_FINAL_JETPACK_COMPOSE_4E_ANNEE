package com.esgi.sounddeck.domain.repository

import com.esgi.sounddeck.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [SettingsRepository]. */
class FakeSettingsRepository(initialThemeMode: ThemeMode = ThemeMode.SYSTEM) : SettingsRepository {

    override val themeMode = MutableStateFlow(initialThemeMode)

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }
}
