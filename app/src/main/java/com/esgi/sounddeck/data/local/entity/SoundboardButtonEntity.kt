package com.esgi.sounddeck.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Places a sound on a soundboard. Deleting the sound or the soundboard deletes the button.
 * A sound can appear only once on a given soundboard.
 */
@Entity(
    tableName = "soundboard_buttons",
    foreignKeys = [
        ForeignKey(
            entity = SoundboardEntity::class,
            parentColumns = ["id"],
            childColumns = ["soundboardId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SoundEntity::class,
            parentColumns = ["id"],
            childColumns = ["soundId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["soundboardId", "soundId"], unique = true),
        Index(value = ["soundId"]),
    ],
)
data class SoundboardButtonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val soundboardId: Long,
    val soundId: Long,
    val position: Int,
)
