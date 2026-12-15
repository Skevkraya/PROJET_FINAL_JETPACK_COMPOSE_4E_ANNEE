package com.esgi.sounddeck.ui.permission

enum class MicPermissionStatus {
    GRANTED,

    /** Not granted yet, and the system dialog can still be shown. */
    DENIED,

    /** Refused in a way that the system no longer shows the dialog: only the app settings can grant it. */
    PERMANENTLY_DENIED,
}

/**
 * Android reports "never asked" and "permanently denied" the same way
 * (not granted, no rationale), so [hasBeenRequested] is what tells them apart.
 */
internal fun resolveMicPermissionStatus(
    isGranted: Boolean,
    shouldShowRationale: Boolean,
    hasBeenRequested: Boolean,
): MicPermissionStatus = when {
    isGranted -> MicPermissionStatus.GRANTED
    hasBeenRequested && !shouldShowRationale -> MicPermissionStatus.PERMANENTLY_DENIED
    else -> MicPermissionStatus.DENIED
}
