package com.esgi.sounddeck.data.local.mapper

import com.esgi.sounddeck.data.local.entity.ButtonWithSound
import com.esgi.sounddeck.data.local.entity.CachedSearchResultEntity
import com.esgi.sounddeck.data.local.entity.SoundEntity
import com.esgi.sounddeck.data.local.entity.SoundboardEntity
import com.esgi.sounddeck.domain.model.FreesoundSound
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

fun CachedSearchResultEntity.toDomain(): FreesoundSound = FreesoundSound(
    freesoundId = freesoundId,
    name = name,
    durationMs = durationMs,
    author = author,
    previewUrl = previewUrl,
    license = license,
)

fun FreesoundSound.toCacheEntity(searchText: String, position: Int, cachedAt: Long) = CachedSearchResultEntity(
    searchText = searchText,
    position = position,
    freesoundId = freesoundId,
    name = name,
    durationMs = durationMs,
    author = author,
    previewUrl = previewUrl,
    license = license,
    cachedAt = cachedAt,
)
