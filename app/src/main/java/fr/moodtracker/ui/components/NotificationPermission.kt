package fr.moodtracker.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import fr.moodtracker.reminder.Notifications

/** Whether notifications can be shown, refreshed each time the app comes back to the foreground. */
@Composable
fun rememberNotificationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(Notifications.areEnabled(context)) }
    LifecycleResumeEffect(Unit) {
        enabled = Notifications.areEnabled(context)
        onPauseOrDispose { }
    }
    return enabled
}

/**
 * Returns an action that asks for the notification permission (Android 13+), or opens the app's
 * notification settings when Android will no longer show the permission dialog.
 */
@Composable
fun rememberEnableNotifications(onEnabled: () -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val currentOnEnabled by rememberUpdatedState(onEnabled)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            currentOnEnabled()
        } else {
            val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.canAskAgain(Manifest.permission.POST_NOTIFICATIONS)
            if (!canAskAgain) openNotificationSettings(context)
        }
    }
    return {
        when {
            Notifications.areEnabled(context) -> currentOnEnabled()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED -> launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> openNotificationSettings(context)
        }
    }
}

fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

/** After a refusal, whether Android would still show the dialog for [permission]. */
internal fun Context.canAskAgain(permission: String): Boolean =
    findActivity()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, permission) } == true

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
