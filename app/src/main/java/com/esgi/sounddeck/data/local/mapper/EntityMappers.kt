package com.esgi.sounddeck.data.local.mapper

import com.esgi.sounddeck.data.local.entity.ButtonWithSound
import com.esgi.sounddeck.data.local.entity.SoundEntity
import com.esgi.sounddeck.data.local.entity.SoundboardEntity
import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.Soundboard
import com.esgi.sounddeck.domain.model.SoundboardButton

fun SoundEntity.toDomain(): Sound = Sound(
    id = id,
    name = name,
    uri = uri,
    durationMs = durationMs,
    origin = origin,
    createdAt = createdAt,
    isFavorite = isFavorite,
    freesoundId = freesoundId,
    author = author,
    license = license,
)

fun Sound.toEntity(): SoundEntity = SoundEntity(
    id = id,
    name = name,
    uri = uri,
    durationMs = durationMs,
    origin = origin,
    createdAt = createdAt,
    isFavorite = isFavorite,
    freesoundId = freesoundId,
    author = author,
    license = license,
)

fun SoundboardEntity.toDomain(): Soundboard = Soundboard(id = id, name = name)

fun ButtonWithSound.toDomain(): SoundboardButton = SoundboardButton(
    id = button.id,
    soundboardId = button.soundboardId,
    position = button.position,
    sound = sound.toDomain(),
)
