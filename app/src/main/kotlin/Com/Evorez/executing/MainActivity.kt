package Com.Evorez.executing

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.LocalDiagnostics
import Com.Evorez.executing.core.ThemeMode
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import Com.Evorez.executing.data.Settings
import Com.Evorez.executing.security.PinHasher
import Com.Evorez.executing.ui.components.EvoLogoMark
import Com.Evorez.executing.ui.screens.AppLockScreen
import Com.Evorez.executing.ui.screens.ExecutingRoot
import Com.Evorez.executing.ui.screens.OnboardingScreen
import Com.Evorez.executing.ui.theme.ExecutingTheme
import Com.Evorez.executing.ui.theme.LocalLedgerPalette
import Com.Evorez.executing.ui.theme.LocalDisplayFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_OPEN_DEBRIEF = "open_debrief"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val activity = this
        val container = (application as ExecutingApplication).container
        setContent {
            val settings: Settings? by container.settings.settings.collectAsState(initial = null)
            val storedUiSettings: UiSettings? by container.uiSettings.settings.collectAsState(initial = null)
            val scope = rememberCoroutineScope()
            var initialized by rememberSaveable { mutableStateOf(false) }
            var unlocked by rememberSaveable { mutableStateOf(false) }
            val current = settings

            LaunchedEffect(current) {
                if (!initialized && current != null) {
                    unlocked = !current.appLockEnabled
                    initialized = true
                }
            }
            LaunchedEffect(current?.secureFlag) {
                val value = current?.secureFlag ?: return@LaunchedEffect
                if (value) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE,
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val result = runCatching { container.backupManager.exportTo(uri) }
                    result.exceptionOrNull()?.let { LocalDiagnostics.caught("Backup export failed", it) }
                    Toast.makeText(
                        activity,
                        result.fold(
                            onSuccess = { "Exported $it ledger records to JSON." },
                            onFailure = { "Export failed: ${it.message}" },
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val result = runCatching { container.backupManager.importFrom(uri) }
                    result.exceptionOrNull()?.let { LocalDiagnostics.caught("Backup import failed", it) }
                    if (result.isSuccess) {
                        container.reminderScheduler.schedule(container.settings.current())
                    }
                    Toast.makeText(
                        activity,
                        result.fold(
                            onSuccess = { "Imported $it ledger records. Your ledger is restored." },
                            onFailure = { "Import failed: ${it.message}" },
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (!granted) {
                    Toast.makeText(activity, "Notifications stay disabled without permission.", Toast.LENGTH_SHORT).show()
                }
            }
            fun requestNotificationPermission() {
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            fun showBiometricPrompt() {
                try {
                    val prompt = BiometricPrompt(
                        activity,
                        ContextCompat.getMainExecutor(activity),
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                unlocked = true
                            }

                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                Toast.makeText(activity, errString, Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                    val info = BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Unlock EXECUTING")
                        .setSubtitle("Use your device credential or biometrics")
                        .setDeviceCredentialAllowed(true)
                        .setConfirmationRequired(false)
                        .build()
                    prompt.authenticate(info)
                } catch (error: Exception) {
                    Toast.makeText(activity, "Device credential unavailable: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            }

            val visualSettings = storedUiSettings ?: current?.let { legacy ->
                UiSettings(
                    theme = when (legacy.themeMode) {
                        ThemeMode.SYSTEM -> UiTheme.AUTO
                        ThemeMode.PAPER -> UiTheme.PAPER_LEDGER
                        else -> UiTheme.AMOLED
                    },
                    fontFamily = legacy.fontStyle,
                    fontScale = AppTextSize.factor(legacy.textSize),
                )
            } ?: UiSettings()
            // DATA-01: re-lock when the app leaves the foreground, so a unlocked ledger never
            // sits open in the recents screen or after a notification jump.
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, current?.appLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP && current?.appLockEnabled == true) {
                        unlocked = false
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val openDebrief = remember {
                activity.intent?.getBooleanExtra(EXTRA_OPEN_DEBRIEF, false) == true
            }
            ExecutingTheme(uiSettings = visualSettings) {
                when {
                    current == null || storedUiSettings == null -> LoadingLedger()
                    !current.onboardingDone -> OnboardingScreen(container, Modifier.fillMaxSize())
                    !unlocked -> AppLockScreen(
                        onPin = { pin ->
                            withContext(Dispatchers.Default) {
                                PinHasher.verify(pin, current.pinSalt, current.pinHash)
                            }
                        },
                        onBiometric = ::showBiometricPrompt,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> ExecutingRoot(
                        container = container,
                        settings = current,
                        initialDebriefOpen = openDebrief,
                        onExport = { exportLauncher.launch("executing-backup.json") },
                        onImport = { importLauncher.launch(arrayOf("application/json")) },
                        onRequestNotificationPermission = ::requestNotificationPermission,
                        modifier = Modifier.fillMaxSize(),
                        uiSettings = visualSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingLedger() {
    val palette = LocalLedgerPalette.current
    Box(
        Modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EvoLogoMark(Modifier.size(92.dp, 66.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                "EXECUTING",
            fontFamily = LocalDisplayFontFamily.current,
                style = MaterialTheme.typography.displaySmall,
                color = palette.ink,
            )
        }
    }
}

