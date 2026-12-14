package com.esgi.sounddeck.data.remote

import com.esgi.sounddeck.data.remote.dto.FreesoundSoundDto
import com.esgi.sounddeck.data.remote.dto.PreviewsDto
import com.esgi.sounddeck.data.remote.dto.SearchResponseDto

fun freesoundSoundDto(
    id: Long? = 1,
    name: String? = "Klaxon",
    duration: Double? = 1.5,
    username: String? = "alice",
    license: String? = "http://creativecommons.org/publicdomain/zero/1.0/",
    previewUrl: String? = "https://cdn.freesound.org/previews/1/1-hq.mp3",
) = FreesoundSoundDto(
    id = id,
    name = name,
    duration = duration,
    username = username,
    license = license,
    previews = PreviewsDto(highQualityMp3 = previewUrl),
)

fun searchResponse(vararg sounds: FreesoundSoundDto) =
    SearchResponseDto(count = sounds.size, results = sounds.toList())
