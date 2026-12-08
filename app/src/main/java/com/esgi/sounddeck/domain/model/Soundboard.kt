package com.esgi.sounddeck.domain.model

/** Id of the "Accueil" soundboard, created with the database and never deleted. */
const val HOME_SOUNDBOARD_ID = 1L

data class Soundboard(
    val id: Long,
    val name: String,
)
