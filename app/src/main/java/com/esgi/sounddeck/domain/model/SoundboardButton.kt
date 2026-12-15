package com.esgi.sounddeck.domain.model

data class SoundboardButton(
    val id: Long,
    val soundboardId: Long,
    val position: Int,
    val sound: Sound,
)
