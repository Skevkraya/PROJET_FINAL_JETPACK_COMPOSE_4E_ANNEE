package com.esgi.sounddeck.ui.record

import androidx.compose.runtime.Composable
import com.esgi.sounddeck.ui.components.PlaceholderScreen
import com.esgi.sounddeck.ui.permission.MicPermissionRequired
import com.esgi.sounddeck.ui.permission.rememberMicPermissionState

@Composable
fun RecordScreen() {
    val micPermission = rememberMicPermissionState()

    if (micPermission.isGranted) {
        // TODO(T13): replace with the recorder screen.
        PlaceholderScreen(title = "Enregistrement")
    } else {
        MicPermissionRequired(
            status = micPermission.status,
            onRequest = micPermission::request,
            onOpenSettings = micPermission::openAppSettings,
        )
    }
}
