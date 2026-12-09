package com.esgi.sounddeck.domain

import com.esgi.sounddeck.domain.model.Sound
import com.esgi.sounddeck.domain.model.SoundOrigin

fun sound(id: Long, name: String, durationMs: Long = 1_000) = Sound(
    id = id,
    name = name,
    uri = "file:///sounds/$id.m4a",
    durationMs = durationMs,
    origin = SoundOrigin.RECORDED,
    createdAt = id,
)
