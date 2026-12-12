package `in`.evorez.executing

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.navigation.ExecutingAppShell
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

class MainActivity : FragmentActivity() {

    private val viewModel: ExecutingViewModel by viewModels()
    private var isUnlocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val deepLinkRoute = intent?.getStringExtra("navigate_to")

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.highRefreshRatePreferred) {
                applyRefreshRatePreference(settings.highRefreshRatePreferred)
            }

            LaunchedEffect(settings.appLockEnabled) {
                if (!settings.appLockEnabled) {
                    isUnlocked = true
                } else if (!isUnlocked) {
                    promptUnlock()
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
                }

                if (settings.appLockEnabled && !isUnlocked) {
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
                            Text("EXECUTING Locked", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                            Text(
                                text = lockError ?: "Authenticate to access your workspace.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { promptUnlock() },
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                            ) {
                                Text("Unlock")
                            }
                        }
                    }
                } else {
                    ExecutingAppShell(
                        viewModel = viewModel,
                        initialDeepLinkRoute = deepLinkRoute
                    )
                }
            }
        }
    }

    private fun promptUnlock() {
        AppLockManager.authenticate(
            activity = this,
            onSuccess = {
                isUnlocked = true
                lockError = null
            },
            onError = { msg ->
                lockError = msg
            }
        )
    }

    private fun applyRefreshRatePreference(preferHigh: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val currentDisplay = display ?: return
            val modes = currentDisplay.supportedModes
            val currentMode = currentDisplay.mode
            val sameResModes = modes.filter {
                it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight
            }
            val targetMode = if (preferHigh) {
                sameResModes
                    .filter { it.refreshRate <= 120.5f }
                    .maxByOrNull { it.refreshRate }
                    ?: sameResModes.maxByOrNull { it.refreshRate }
            } else {
                sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
            }
            if (targetMode != null) {
                val attrs = window.attributes
                if (attrs.preferredDisplayModeId != targetMode.modeId) {
                    attrs.preferredDisplayModeId = targetMode.modeId
                    window.attributes = attrs
                }
            }
        } else {
            val attrs = window.attributes
            if (preferHigh) {
                attrs.flags = attrs.flags or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            }
            window.attributes = attrs
        }
    }
}
