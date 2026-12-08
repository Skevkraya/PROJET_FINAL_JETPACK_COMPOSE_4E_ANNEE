package com.esgi.sounddeck.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ButtonWithSound(
    @Embedded val button: SoundboardButtonEntity,
    @Relation(parentColumn = "soundId", entityColumn = "id")
    val sound: SoundEntity,
)
