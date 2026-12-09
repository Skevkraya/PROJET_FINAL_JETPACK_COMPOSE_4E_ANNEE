package com.esgi.sounddeck.ui.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** Microphone permission status, with the actions to request it or open the app settings. */
@Stable
class MicPermissionState internal constructor(
    private val context: Context,
    private val launcher: ManagedActivityResultLauncher<String, Boolean>,
    private val statusState: MutableState<MicPermissionStatus>,
) {
    val status: MicPermissionStatus get() = statusState.value

    val isGranted: Boolean get() = status == MicPermissionStatus.GRANTED

    fun request() {
        launcher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        context.startActivity(intent)
    }
}

/**
 * Remembers the microphone permission state. The status is refreshed on every resume,
 * so a permission granted from the system settings is picked up when the user comes back.
 */
@Composable
fun rememberMicPermissionState(): MicPermissionState {
    val context = LocalContext.current
    var hasBeenRequested by rememberSaveable { mutableStateOf(false) }
    val status = remember { mutableStateOf(readMicPermissionStatus(context, hasBeenRequested)) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasBeenRequested = true
        status.value = readMicPermissionStatus(context, hasBeenRequested = true)
    }

    LifecycleResumeEffect(hasBeenRequested) {
        status.value = readMicPermissionStatus(context, hasBeenRequested)
        onPauseOrDispose { }
    }

    return remember(context, launcher) { MicPermissionState(context, launcher, status) }
}

private fun readMicPermissionStatus(context: Context, hasBeenRequested: Boolean): MicPermissionStatus {
    val permission = Manifest.permission.RECORD_AUDIO
    val isGranted =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    val shouldShowRationale = context.findActivity()
        ?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, permission) }
        ?: false
    return resolveMicPermissionStatus(isGranted, shouldShowRationale, hasBeenRequested)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
