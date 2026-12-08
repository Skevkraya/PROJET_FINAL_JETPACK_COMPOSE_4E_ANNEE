package com.esgi.sounddeck.data.local

import com.esgi.sounddeck.data.local.entity.SoundEntity
import com.esgi.sounddeck.domain.model.SoundOrigin

fun soundEntity(id: Long, name: String, createdAt: Long, freesoundId: Long? = null) = SoundEntity(
    id = id,
    name = name,
    uri = "file:///sounds/$id.m4a",
    durationMs = 1_000,
    origin = if (freesoundId == null) SoundOrigin.RECORDED else SoundOrigin.IMPORTED,
    createdAt = createdAt,
    freesoundId = freesoundId,
)
