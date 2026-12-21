package `in`.evorez.executing.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.permissions.VisualPermissionKind
import `in`.evorez.executing.ui.components.permissions.VisualPermissionPrimerSheet

@Stable
class NotificationPermissionController internal constructor(
    hasSystemPermissionInitial: Boolean,
    private val requestPermissionAction: () -> Unit,
    private val applySettingsUpdate: (((AppSettings) -> AppSettings) -> Unit)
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
            applySettingsUpdate { it.copy(notificationsEnabled = false) }
        } else {
            requestPermissionAction()
        }
    }
}

/**
 * Preview 117 notification permission flow:
 * - Checks NotificationChannels.hasNotificationPermission(context) (POST_NOTIFICATIONS + OS channel toggle)
 * - Uses SharedPreferences("executing_perm_prefs") + shouldShowRequestPermissionRationale
 * - Falls back cleanly to Android's app notification settings when permanently denied / blocked,
 *   and automatically enables reminders on ON_RESUME once granted.
 */
@Composable
fun rememberNotificationPermissionController(
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
): NotificationPermissionController {
    val context = LocalContext.current
    val activity = remember(context) { context.findPermissionActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnUpdateSettings by rememberUpdatedState(onUpdateSettings)
    val permPrefs = remember(context) {
        context.getSharedPreferences("executing_perm_prefs", Context.MODE_PRIVATE)
    }

    var pendingEnableAfterSettings by remember { mutableStateOf(false) }
    var showNotifPrimer by remember { mutableStateOf(false) }

    lateinit var controller: NotificationPermissionController
    lateinit var requestActionState: androidx.compose.runtime.State<() -> Unit>
    lateinit var launchSystemRequestState: androidx.compose.runtime.State<() -> Unit>

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        AppLockManager.clearSuppressRelock()
        val fullAccess = granted && NotificationChannels.hasNotificationPermission(context)
        controller.hasSystemPermission = fullAccess
        if (fullAccess) {
            pendingEnableAfterSettings = false
            latestOnUpdateSettings { it.copy(notificationsEnabled = true) }
        } else {
            pendingEnableAfterSettings = true
            latestOnUpdateSettings { it.copy(notificationsEnabled = false) }
        }
    }

    launchSystemRequestState = rememberUpdatedState<() -> Unit>({
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationChannels.hasPostNotificationsPermission(context)
        ) {
            val wasRequested = permPrefs.getBoolean("notif_perm_requested", false)
            val shouldShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
            if (!wasRequested || shouldShowRationale) {
                permPrefs.edit().putBoolean("notif_perm_requested", true).apply()
                runCatching {
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure {
                    pendingEnableAfterSettings = true
                    openAppNotificationSettings(context)
                }
            } else {
                pendingEnableAfterSettings = true
                openAppNotificationSettings(context)
            }
        } else if (!NotificationChannels.hasNotificationPermission(context)) {
            pendingEnableAfterSettings = true
            openAppNotificationSettings(context)
        } else {
            pendingEnableAfterSettings = false
            controller.hasSystemPermission = true
            latestOnUpdateSettings { it.copy(notificationsEnabled = true) }
        }
    })

    requestActionState = rememberUpdatedState<() -> Unit>({
        if (!NotificationChannels.hasNotificationPermission(context)) {
            showNotifPrimer = true
        } else {
            pendingEnableAfterSettings = false
            controller.hasSystemPermission = true
            latestOnUpdateSettings { it.copy(notificationsEnabled = true) }
        }
    })

    if (showNotifPrimer) {
        VisualPermissionPrimerSheet(
            kind = VisualPermissionKind.NOTIFICATIONS,
            onConfirmContinue = {
                showNotifPrimer = false
                launchSystemRequestState.value()
            },
            onDecline = {
                showNotifPrimer = false
                latestOnUpdateSettings { it.copy(notificationsEnabled = false) }
            }
        )
    }

    controller = remember(context) {
        NotificationPermissionController(
            hasSystemPermissionInitial = NotificationChannels.hasNotificationPermission(context),
            requestPermissionAction = { requestActionState.value() },
            applySettingsUpdate = { transform -> latestOnUpdateSettings(transform) }
        )
    }

    DisposableEffect(lifecycleOwner, context, controller) {
        controller.hasSystemPermission = NotificationChannels.hasNotificationPermission(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = NotificationChannels.hasNotificationPermission(context)
                controller.hasSystemPermission = nowGranted
                if (nowGranted && pendingEnableAfterSettings) {
                    pendingEnableAfterSettings = false
                    latestOnUpdateSettings { it.copy(notificationsEnabled = true) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return controller
}

private fun Context.findPermissionActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun openAppNotificationSettings(context: Context) {
    AppLockManager.suppressNextRelockForSystemActivity()
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }.onFailure {
            AppLockManager.clearSuppressRelock()
        }
    }
}
