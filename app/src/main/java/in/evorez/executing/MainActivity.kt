package `in`.evorez.executing

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.core.i18n.AppLanguageStore
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy
import `in`.evorez.executing.platform.security.AppLockAuthErrorKind
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DeviceCredentialStatus
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingLaunchRevealOverlay
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.navigation.ExecutingAppShell
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

class MainActivity : FragmentActivity() {

    /**
     * Runs before the first resource lookup, which is the only moment a Chatty app like this can
     * change language without a flash of the previous one. See AppLanguageStore.wrap.
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguageStore.wrap(newBase))
    }

    private val viewModel: ExecutingViewModel by viewModels()
    private var lockError by mutableStateOf<String?>(null)
    private var deepLinkRouteState by mutableStateOf<String?>(null)
    private var credentialStatus by mutableStateOf(DeviceCredentialStatus.AVAILABLE)
    private var powerSaveModeState by mutableStateOf(false)
    private var thermalStatusState by mutableIntStateOf(0)
    private var lastAppliedDisplayModeId: Int = -1
    private var lastAppliedRefreshRateHz: Float = -1f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        syncSystemPowerAndThermalState()
        applyRefreshRatePolicy(viewModel.loadedSettings.value ?: AppSettings())
        credentialStatus = AppLockManager.checkDeviceCredentialStatus(this)

        deepLinkRouteState = intent?.getStringExtra("navigate_to")
        intent?.getStringExtra(EXTRA_LOCK_PROMPT_REASON)?.takeIf { it.isNotBlank() }?.let {
            lockError = it
        }

        setContent {
            val loadedSettings by viewModel.loadedSettings.collectAsStateWithLifecycle()
            val startupLocalDataPresent by viewModel.startupLocalDataPresent.collectAsStateWithLifecycle()
            val isUnlocked by AppLockManager.isUnlocked.collectAsStateWithLifecycle()

            DisposableEffect(this@MainActivity) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        syncSystemPowerAndThermalState()
                    }
                }
                val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                ContextCompat.registerReceiver(
                    this@MainActivity,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                val thermalListener = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
                    PowerManager.OnThermalStatusChangedListener { status ->
                        thermalStatusState = status
                    }.also { pm.addThermalStatusListener(it) }
                } else {
                    null
                }
                onDispose {
                    runCatching { unregisterReceiver(receiver) }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null && thermalListener != null) {
                        runCatching { pm.removeThermalStatusListener(thermalListener) }
                    }
                }
            }

            val settings = loadedSettings
            val hasInitialLocalData = startupLocalDataPresent
            if (settings == null || hasInitialLocalData == null) {
                val systemDark = isSystemInDarkTheme()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (systemDark) ComposeColor(0xFF000000) else ComposeColor(0xFFF8FAFC)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(ComposeColor(0xFF000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.executing_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                        )
                    }
                }
                return@setContent
            }

            LaunchedEffect(
                settings.highRefreshRatePreferred,
                settings.liteMode,
                settings.reducedMotion,
                powerSaveModeState,
                thermalStatusState
            ) {
                applyRefreshRatePolicy(settings)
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

            ExecutingTheme(
                settings = settings,
                isPowerSaveMode = powerSaveModeState,
                thermalStatus = thermalStatusState
            ) {
                val colors = ExecutingTheme.colors

                LaunchedEffect(colors.isDark) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !colors.isDark
                    controller.isAppearanceLightNavigationBars = !colors.isDark
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isStatusBarContrastEnforced = false
                        window.isNavigationBarContrastEnforced = false
                    }
                }

                if (settings.appLockEnabled && !isUnlocked) {
                    val credentialRemoved = credentialStatus == DeviceCredentialStatus.CREDENTIAL_REMOVED
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .safeDrawingPadding()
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
                                    Text(stringResource(R.string.ui_unlock))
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
                                        Text(stringResource(R.string.ui_screen_lock_settings))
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
                                        Text(stringResource(R.string.ui_disable_app_lock))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ExecutingAppShell(
                            viewModel = viewModel,
                            hasInitialLocalData = hasInitialLocalData,
                            initialDeepLinkRoute = deepLinkRouteState,
                            onConsumeDeepLinkRoute = { deepLinkRouteState = null }
                        )
        val launchedFromShortcutOrExternal = intent?.let {
            !it.getStringExtra("navigate_to").isNullOrBlank() ||
                !it.getStringExtra(EXTRA_LOCK_PROMPT_REASON).isNullOrBlank() ||
                it.data != null ||
                (it.action != null && it.action != Intent.ACTION_MAIN)
        } ?: false
        ExecutingLaunchRevealOverlay(
            settings = settings,
            hasDeepLink = !deepLinkRouteState.isNullOrBlank() || launchedFromShortcutOrExternal
        )
                    }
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
        syncSystemPowerAndThermalState()
        applyRefreshRatePolicy(viewModel.loadedSettings.value ?: AppSettings())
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

    private fun syncSystemPowerAndThermalState() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        powerSaveModeState = pm.isPowerSaveMode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            thermalStatusState = pm.currentThermalStatus
        }
    }

    @Suppress("DEPRECATION")
    private fun applyRefreshRatePolicy(settings: AppSettings) {
        val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display ?: windowManager.defaultDisplay
        } else {
            windowManager.defaultDisplay
        }
        val attrs = window.attributes
        val needsHwFlag = (attrs.flags and WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED) == 0
        if (needsHwFlag) {
            attrs.flags = attrs.flags or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        }
        if (currentDisplay != null) {
            val currentMode = currentDisplay.mode
            val candidates = currentDisplay.supportedModes.map { mode ->
                DisplayRefreshRatePolicy.RefreshRateCandidate(
                    modeId = mode.modeId,
                    physicalWidth = mode.physicalWidth,
                    physicalHeight = mode.physicalHeight,
                    refreshRateHz = mode.refreshRate
                )
            }
            val decision = DisplayRefreshRatePolicy.evaluate(
                currentWidth = currentMode.physicalWidth,
                currentHeight = currentMode.physicalHeight,
                supportedModes = candidates,
                environment = DisplayRefreshRatePolicy.RefreshRateEnvironment(
                    highRefreshRatePreferred = settings.highRefreshRatePreferred,
                    liteMode = settings.liteMode,
                    reducedMotion = settings.reducedMotion,
                    isPowerSaveMode = powerSaveModeState,
                    thermalStatus = thermalStatusState
                )
            )
            val chosen = decision.selectedMode
            val targetModeId = chosen?.modeId ?: 0
            val targetHz = chosen?.refreshRateHz ?: 0f
            if (needsHwFlag || targetModeId != lastAppliedDisplayModeId || targetHz != lastAppliedRefreshRateHz) {
                attrs.preferredDisplayModeId = targetModeId
                attrs.preferredRefreshRate = targetHz
                window.attributes = attrs
                lastAppliedDisplayModeId = targetModeId
                lastAppliedRefreshRateHz = targetHz
            }
        } else if (needsHwFlag) {
            window.attributes = attrs
        }
    }
}
