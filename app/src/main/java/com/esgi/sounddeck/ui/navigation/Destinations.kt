package com.esgi.sounddeck.ui.navigation

import androidx.annotation.DrawableRes
import com.esgi.sounddeck.R

object Routes {
    const val SOUNDBOARD = "soundboard"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val RECORD = "record"
    const val SETTINGS = "settings"

    const val SOUND_ID_ARG = "soundId"
    const val DETAIL = "detail/{$SOUND_ID_ARG}"
    const val EDIT = "edit/{$SOUND_ID_ARG}"

    fun detail(soundId: Long) = "detail/$soundId"
    fun edit(soundId: Long) = "edit/$soundId"
}

enum class TopLevelDestination(
    val route: String,
    val label: String,
    @DrawableRes val icon: Int,
) {
    SOUNDBOARD(Routes.SOUNDBOARD, "Soundboard", R.drawable.ic_grid_view),
    LIBRARY(Routes.LIBRARY, "Bibliothèque", R.drawable.ic_library_music),
    SEARCH(Routes.SEARCH, "Recherche", R.drawable.ic_search),
    RECORD(Routes.RECORD, "Enregistrer", R.drawable.ic_mic),
}