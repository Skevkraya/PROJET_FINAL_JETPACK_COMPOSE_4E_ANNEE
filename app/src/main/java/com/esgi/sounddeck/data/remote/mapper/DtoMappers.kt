package com.esgi.sounddeck.data.remote.mapper

import com.esgi.sounddeck.data.remote.dto.FreesoundSoundDto
import com.esgi.sounddeck.data.remote.dto.SearchResponseDto
import com.esgi.sounddeck.domain.model.FreesoundSound
import kotlin.math.roundToLong

/** Returns null when a field the app needs is missing, so the result can be filtered out. */
fun FreesoundSoundDto.toDomainOrNull(): FreesoundSound? {
    val soundId = id ?: return null
    val soundName = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val durationSeconds = duration?.takeIf { it >= 0 } ?: return null
    val author = username?.takeIf { it.isNotBlank() } ?: return null
    val previewUrl = previews?.highQualityMp3?.takeIf { it.isNotBlank() } ?: return null

    return FreesoundSound(
        freesoundId = soundId,
        name = soundName,
        durationMs = (durationSeconds * MILLIS_PER_SECOND).roundToLong(),
        author = author,
        previewUrl = previewUrl,
        license = license,
    )
}

fun SearchResponseDto.toDomain(): List<FreesoundSound> =
    results.orEmpty().mapNotNull { it.toDomainOrNull() }

private const val MILLIS_PER_SECOND = 1_000
