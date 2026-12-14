package com.evorez.executing.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager

@Stable
class NotificationPermissionController internal constructor(
    hasSystemPermissionInitial: Boolean,
    private val requestPermissionAction: () -> Unit,
    private val onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    var hasSystemPermission by mutableStateOf(hasSystemPermissionInitial)
        internal set

    fun isChecked(settings: AppSettings): Boolean =
        settings.notificationsEnabled && hasSystemPermission

    fun requestEnable() {
        requestPermissionAction()
    }

    fun setEnabled(enable: Boolean) {
        if (!enable) {
            onUpdateSettings { it.copy(notificationsEnabled = false) }
        } else {
            requestPermissionAction()
        }
    }
}

@Composable
fun rememberNotificationPermissionController(
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
): NotificationPermissionController {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var controllerRef by remember { mutableStateOf<NotificationPermissionController?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        controllerRef?.hasSystemPermission = granted
        onUpdateSettings { it.copy(notificationsEnabled = granted) }
    }

    val controller = remember(context, onUpdateSettings) {
        NotificationPermissionController(
            hasSystemPermissionInitial = NotificationChannels.hasPostNotificationsPermission(context),
            requestPermissionAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationChannels.hasPostNotificationsPermission(context)
                ) {
                    AppLockManager.suppressNextRelockForSystemActivity()
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    controllerRef?.hasSystemPermission = true
                    onUpdateSettings { it.copy(notificationsEnabled = true) }
                }
            },
            onUpdateSettings = onUpdateSettings
        )
    }.also { controllerRef = it }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                controller.hasSystemPermission = NotificationChannels.hasPostNotificationsPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return controller
}
