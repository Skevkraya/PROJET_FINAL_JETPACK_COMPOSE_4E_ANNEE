package com.esgi.sounddeck.ui.permission

import org.junit.Assert.assertEquals
import org.junit.Test

class MicPermissionStatusTest {

    @Test
    fun `granted wins over every other flag`() {
        assertEquals(
            MicPermissionStatus.GRANTED,
            resolveMicPermissionStatus(isGranted = true, shouldShowRationale = false, hasBeenRequested = true),
        )
    }

    @Test
    fun `never requested is denied, not permanently denied`() {
        assertEquals(
            MicPermissionStatus.DENIED,
            resolveMicPermissionStatus(isGranted = false, shouldShowRationale = false, hasBeenRequested = false),
        )
    }

    @Test
    fun `refused once with rationale can still be requested`() {
        assertEquals(
            MicPermissionStatus.DENIED,
            resolveMicPermissionStatus(isGranted = false, shouldShowRationale = true, hasBeenRequested = true),
        )
    }

    @Test
    fun `refused without rationale after a request is permanently denied`() {
        assertEquals(
            MicPermissionStatus.PERMANENTLY_DENIED,
            resolveMicPermissionStatus(isGranted = false, shouldShowRationale = false, hasBeenRequested = true),
        )
    }
}
