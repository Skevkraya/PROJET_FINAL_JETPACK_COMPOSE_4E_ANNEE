package com.esgi.sounddeck.data.remote.mapper

import com.esgi.sounddeck.data.remote.dto.PreviewsDto
import com.esgi.sounddeck.data.remote.dto.SearchResponseDto
import com.esgi.sounddeck.data.remote.freesoundSoundDto
import com.esgi.sounddeck.data.remote.searchResponse
import com.esgi.sounddeck.domain.model.FreesoundSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DtoMappersTest {

    @Test
    fun `a complete result is mapped, with the duration in milliseconds`() {
        val dto = freesoundSoundDto(id = 42, name = "  Klaxon  ", duration = 2.3456, username = "alice")

        assertEquals(
            FreesoundSound(
                freesoundId = 42,
                name = "Klaxon",
                durationMs = 2_346,
                author = "alice",
                previewUrl = "https://cdn.freesound.org/previews/1/1-hq.mp3",
                license = "http://creativecommons.org/publicdomain/zero/1.0/",
            ),
            dto.toDomainOrNull(),
        )
    }

    @Test
    fun `a missing license is kept as null`() {
        assertNull(freesoundSoundDto(license = null).toDomainOrNull()?.license)
    }

    @Test
    fun `a result without a required field is rejected`() {
        val invalidResults = listOf(
            freesoundSoundDto(id = null),
            freesoundSoundDto(name = null),
            freesoundSoundDto(name = "   "),
            freesoundSoundDto(duration = null),
            freesoundSoundDto(duration = -1.0),
            freesoundSoundDto(username = null),
            freesoundSoundDto(previewUrl = null),
            freesoundSoundDto(previewUrl = ""),
            freesoundSoundDto().copy(previews = null),
        )

        invalidResults.forEach { assertNull("$it should be rejected", it.toDomainOrNull()) }
    }

    @Test
    fun `only valid results are kept, in order`() {
        val response = searchResponse(
            freesoundSoundDto(id = 1, name = "Klaxon"),
            freesoundSoundDto(id = 2, name = null),
            freesoundSoundDto(id = 3, name = "Sirène"),
        )

        assertEquals(listOf("Klaxon", "Sirène"), response.toDomain().map { it.name })
    }

    @Test
    fun `a response without results gives an empty list`() {
        assertTrue(SearchResponseDto(count = null, results = null).toDomain().isEmpty())
    }

    @Test
    fun `previews without the high quality mp3 are rejected`() {
        val dto = freesoundSoundDto().copy(previews = PreviewsDto(highQualityMp3 = null))

        assertNull(dto.toDomainOrNull())
    }
}
