package `in`.evorez.executing

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.platform.security.AppLockAuthErrorKind
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DeviceCredentialStatus
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.navigation.ExecutingAppShell
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

class MainActivity : FragmentActivity() {

    private val viewModel: ExecutingViewModel by viewModels()
    private var lockError by mutableStateOf<String?>(null)
    private var deepLinkRouteState by mutableStateOf<String?>(null)
    private var credentialStatus by mutableStateOf(DeviceCredentialStatus.AVAILABLE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        requestHighestRefreshRate()
        credentialStatus = AppLockManager.checkDeviceCredentialStatus(this)

        deepLinkRouteState = intent?.getStringExtra("navigate_to")
        intent?.getStringExtra(EXTRA_LOCK_PROMPT_REASON)?.takeIf { it.isNotBlank() }?.let {
            lockError = it
        }

        setContent {
            val loadedSettings by viewModel.loadedSettings.collectAsStateWithLifecycle()
            val isUnlocked by AppLockManager.isUnlocked.collectAsStateWithLifecycle()

            val settings = loadedSettings
            if (settings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ComposeColor(0xFF0A0B0E))
                )
                return@setContent
            }

            LaunchedEffect(settings.appLockEnabled) {
                AppLockManager.applySecureWindowFlag(window, settings.appLockEnabled)
            }

            LaunchedEffect(settings.appLockEnabled, isUnlocked, credentialStatus) {
                if (!settings.appLockEnabled) {
                    AppLockManager.unlock()
                    lockError = null
                } else if (!isUnlocked) {
                    if (credentialStatus != DeviceCredentialStatus.CREDENTIAL_REMOVED) {
                        promptUnlock()
                    } else {
                        lockError = "No screen lock is configured on this device. Set up a screen lock in Android Settings or disable App Lock to recover access."
                    }
                }
            }

            ExecutingTheme(settings = settings) {
                val colors = ExecutingTheme.colors

                LaunchedEffect(colors.isDark) {
                    val style = if (colors.isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !colors.isDark
                    controller.isAppearanceLightNavigationBars = !colors.isDark
                }

                if (settings.appLockEnabled && !isUnlocked) {
                    val credentialRemoved = credentialStatus == DeviceCredentialStatus.CREDENTIAL_REMOVED
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = executingWordmark("EXECUTING Locked"),
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = lockError ?: "Authenticate to access your workspace.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (!credentialRemoved) {
                                Button(
                                    onClick = { promptUnlock() },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) {
                                    Text("Unlock")
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            AppLockManager.suppressNextRelockForSystemActivity()
                                            runCatching {
                                                startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                                            }.onFailure {
                                                AppLockManager.clearSuppressRelock()
                                            }
                                        },
                                        shape = RoundedCornerShape(ExecutingRadii.pill)
                                    ) {
                                        Text("Screen Lock Settings")
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.updateSettings { it.copy(appLockEnabled = false) }
                                            AppLockManager.unlock()
                                            lockError = null
                                        },
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                    ) {
                                        Text("Disable App Lock")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    ExecutingAppShell(
                        viewModel = viewModel,
                        initialDeepLinkRoute = deepLinkRouteState,
                        onConsumeDeepLinkRoute = { deepLinkRouteState = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra("navigate_to")
        if (!route.isNullOrBlank()) {
            deepLinkRouteState = route
        }
        val reason = intent.getStringExtra(EXTRA_LOCK_PROMPT_REASON)
        if (!reason.isNullOrBlank() && !AppLockManager.isUnlocked.value) {
            lockError = reason
        }
    }

    override fun onStart() {
        super.onStart()
        AppLockManager.clearSuppressRelock()
        requestHighestRefreshRate()
    }

    override fun onResume() {
        super.onResume()
        credentialStatus = AppLockManager.checkDeviceCredentialStatus(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppLockManager.onActivityWindowFocusGained()
        }
    }

    override fun onStop() {
        super.onStop()
        AppLockManager.onActivityStopped(
            isChangingConfigurations = isChangingConfigurations,
            appLockEnabled = viewModel.loadedSettings.value?.appLockEnabled == true
        )
    }

    private fun promptUnlock() {
        AppLockManager.authenticate(
            activity = this,
            onSuccess = {
                lockError = null
            },
            onError = { msg ->
                lockError = msg
            },
            onErrorDetailed = { kind, msg ->
                lockError = msg
                if (kind == AppLockAuthErrorKind.CREDENTIAL_REMOVED) {
                    credentialStatus = DeviceCredentialStatus.CREDENTIAL_REMOVED
                }
            }
        )
    }

    companion object {
        const val EXTRA_LOCK_PROMPT_REASON = "lock_prompt_reason"
    }

    @Suppress("DEPRECATION")
    private fun requestHighestRefreshRate() {
        val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display ?: windowManager.defaultDisplay
        } else {
            windowManager.defaultDisplay
        }
        val attrs = window.attributes
        attrs.flags = attrs.flags or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        if (currentDisplay != null) {
            val currentMode = currentDisplay.mode
            val sameResModes = currentDisplay.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight
            }
            val highestMode = sameResModes.maxByOrNull { it.refreshRate }
                ?: currentDisplay.supportedModes.maxByOrNull { it.refreshRate }
            if (highestMode != null) {
                attrs.preferredDisplayModeId = highestMode.modeId
                attrs.preferredRefreshRate = highestMode.refreshRate
            }
        }
        window.attributes = attrs
    }
}
