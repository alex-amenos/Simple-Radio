package com.alxnophis.simpleradio.radioplayer.ui.composable

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.alxnophis.simpleradio.core.base.crypto.EncryptedValueStore
import com.alxnophis.simpleradio.radioplayer.R

private const val PREFERENCES_NAME = "radio_player_permissions"
private const val KEY_NOTIFICATION_PERMISSION_ASKED = "notification_permission_asked"

/**
 * Asks for `POST_NOTIFICATIONS` (Android 13+) the first time the player screen opens, after a short rationale.
 *
 * Playback works without it, but the media notification and its lock-screen controls can be hidden when it is denied. The question is
 * asked once: the user can still change it in the system settings.
 */
@Composable
internal fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var showRationale by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (!context.hasNotificationPermission() && !context.wasNotificationPermissionAsked()) showRationale = true
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = {
                context.markNotificationPermissionAsked()
                showRationale = false
            },
            title = { Text(text = stringResource(R.string.radioplayer_notification_permission_title)) },
            text = { Text(text = stringResource(R.string.radioplayer_notification_permission_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        context.markNotificationPermissionAsked()
                        showRationale = false
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                ) {
                    Text(text = stringResource(R.string.radioplayer_notification_permission_allow))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        context.markNotificationPermissionAsked()
                        showRationale = false
                    },
                ) {
                    Text(text = stringResource(R.string.radioplayer_notification_permission_later))
                }
            },
        )
    }
}

private fun Context.hasNotificationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun Context.wasNotificationPermissionAsked(): Boolean =
    EncryptedValueStore.create(this, PREFERENCES_NAME).getBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, defaultValue = false)

private fun Context.markNotificationPermissionAsked() {
    EncryptedValueStore.create(this, PREFERENCES_NAME).putBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, true)
}
