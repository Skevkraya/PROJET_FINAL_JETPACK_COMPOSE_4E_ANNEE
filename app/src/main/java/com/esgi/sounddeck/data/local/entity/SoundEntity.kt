package com.esgi.sounddeck.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.esgi.sounddeck.domain.model.SoundOrigin

/**
 * A sound of the library.
 *
 * @property uri playable location: `file://` for recorded or imported sounds, `android.resource://` for demo sounds.
 * @property freesoundId set for sounds imported from Freesound; unique to prevent importing the same sound twice.
 */
@Entity(
    tableName = "sounds",
    indices = [Index(value = ["freesoundId"], unique = true)],
)
data class SoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val uri: String,
    val durationMs: Long,
    val origin: SoundOrigin,
    val createdAt: Long,
    val isFavorite: Boolean = false,
    val freesoundId: Long? = null,
    val author: String? = null,
    val license: String? = null,
)
