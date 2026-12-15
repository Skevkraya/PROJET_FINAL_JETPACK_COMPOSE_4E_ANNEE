package com.esgi.sounddeck.ui.settings

import com.esgi.sounddeck.domain.model.ThemeMode

/** One-shot feedback, cleared by the screen once shown. */
enum class SettingsMessage {
    CACHE_CLEARED,
    ERROR,
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cachedSearchCount: Int = 0,
    val message: SettingsMessage? = null,
) {
    val canClearCache: Boolean get() = cachedSearchCount > 0
}
