package com.esgi.sounddeck.domain.model

/** Theme chosen in the settings; [SYSTEM] follows the phone's light or dark setting. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    fun isDark(isSystemInDarkTheme: Boolean): Boolean = when (this) {
        SYSTEM -> isSystemInDarkTheme
        LIGHT -> false
        DARK -> true
    }
}
