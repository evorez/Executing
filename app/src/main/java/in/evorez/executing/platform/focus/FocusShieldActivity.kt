package `in`.evorez.executing.platform.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen Focus Distraction Shield supporting Gentle, Balanced (Intentional Opening),
 * and Strict (hold-to-unlock emergency exit) protection modes.
 */
class FocusShieldActivity : ComponentActivity() {

    private lateinit var prefsRepo: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefsRepo = PreferencesRepository(applicationContext)

        val blockedPackage = intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE).orEmpty()
        val reason = intent?.getStringExtra(EXTRA_REASON) ?: "blocked"
        val appLabel = FocusCapabilities.resolveAppLabel(this, blockedPackage)

        setContent {
            val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            ExecutingTheme(settings = settings) {
                FocusShieldContent(
                    settings = settings,
                    blockedPackage = blockedPackage,
                    appLabel = appLabel,
                    reason = reason,
                    onReturnToFocus = {
                        val openApp = Intent(this@FocusShieldActivity, MainActivity::class.java).apply {
                            putExtra("navigate_to", "focus")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(openApp)
                        finish()
                    },
                    onIntentionalAllow = { intentionalReason ->
                        val targetKey = if (reason == "short_form_guard") "$blockedPackage#shortform" else blockedPackage
                        FocusProtectionRuntime.grantIntentionalAllowance(
                            packageName = targetKey,
                            durationMinutes = settings.focusIntentionalAllowMinutes
                        )
                        val ev = FocusProtectionRuntime.buildInterruptionEvent(
                            packageName = blockedPackage,
                            appLabel = appLabel,
                            actionTaken = "intentional_open",
                            note = intentionalReason
                        )
                        prefsRepo.update { s ->
                            s.copy(focusInterruptionsJson = FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, ev))
                        }
                        finish()
                    },
                    onEmergencyExit = {
                        val ev = FocusProtectionRuntime.buildInterruptionEvent(
                            packageName = blockedPackage,
                            appLabel = appLabel,
                            actionTaken = "emergency_exit",
                            note = "Strict mode emergency exit"
                        )
                        FocusSessionCoordinator.finalizeSession(
                            context = this@FocusShieldActivity,
                            completed = false,
                            updateLinkedHabit = true,
                            completeLinkedTask = false,
                            emitCompletionAlert = false,
                            cancelScheduledAutoContinue = true,
                            appendInterruption = ev
                        )
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
        const val EXTRA_REASON = "extra_reason"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusShieldContent(
    settings: AppSettings,
    blockedPackage: String,
    appLabel: String,
    reason: String,
    onReturnToFocus: () -> Unit,
    onIntentionalAllow: suspend (String) -> Unit,
    onEmergencyExit: suspend () -> Unit
) {
    val colors = ExecutingTheme.colors
    val scope = rememberCoroutineScope()
    val blockerMode = FocusProtectionRuntime.effectiveBlockerMode(settings)
    val mode = runCatching { FocusModeType.valueOf(settings.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(settings.activeFocusRunning) {
        while (settings.activeFocusRunning) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
    }

    val elapsedMs = FocusTimerEngine.computeElapsedMillis(
        isRunning = settings.activeFocusRunning,
        startEpochMs = settings.activeFocusStartEpochMs,
        accumulatedMs = settings.activeFocusAccumulatedMs,
        nowEpochMs = nowMs
    )
    val remainingSec = FocusTimerEngine.computeRemainingSeconds(mode, settings.activeFocusPlannedSeconds, elapsedMs)
    val formattedTime = FocusTimerEngine.formatMmSs(remainingSec)

    var showIntentionalPrompt by remember { mutableStateOf(false) }
    var countdownLeft by remember(settings.focusIntentionalDelaySeconds) {
        mutableIntStateOf(settings.focusIntentionalDelaySeconds.coerceIn(3, 15))
    }
    var selectedReason by remember { mutableStateOf("Quick check") }

    var emergencyHoldProgress by remember { mutableFloatStateOf(0f) }
    var isHoldingEmergency by remember { mutableStateOf(false) }

    LaunchedEffect(showIntentionalPrompt) {
        if (!showIntentionalPrompt) return@LaunchedEffect
        countdownLeft = settings.focusIntentionalDelaySeconds.coerceIn(3, 15)
        while (countdownLeft > 0) {
            delay(1000L)
            countdownLeft--
        }
    }

    LaunchedEffect(isHoldingEmergency) {
        if (!isHoldingEmergency) {
            emergencyHoldProgress = 0f
            return@LaunchedEffect
        }
        val start = System.currentTimeMillis()
        while (isHoldingEmergency && emergencyHoldProgress < 1f) {
            emergencyHoldProgress = ((System.currentTimeMillis() - start) / 4000f).coerceIn(0f, 1f)
            if (emergencyHoldProgress >= 1f) {
                isHoldingEmergency = false
                onEmergencyExit()
                break
            }
            delay(40L)
        }
    }

    BackHandler {
        onReturnToFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (blockerMode == FocusBlockerMode.STRICT) Icons.Outlined.Lock else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${blockerMode.label.uppercase()} FOCUS GUARD · $formattedTime",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
            }

            Text(
                text = if (reason == "short_form_guard") {
                    "Short-Form Feed Paused"
                } else {
                    "$appLabel is Paused"
                },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (settings.activeFocusLabel.isNotBlank()) {
                    "You're currently locked into \"${settings.activeFocusLabel}\". Protect your momentum."
                } else {
                    "Stay with your Focus session. This pause protects your attention."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onReturnToFocus,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text("Return to Focus", fontWeight = FontWeight.SemiBold)
            }

            val activeProfile = FocusProtectionRuntime.activeProfileFor(settings)
            val allowsIntentionalOpen = when (blockerMode) {
                FocusBlockerMode.STRICT -> false
                FocusBlockerMode.GENTLE -> true
                FocusBlockerMode.BALANCED -> activeProfile.intentionalOpeningPackages.isEmpty() ||
                    blockedPackage in activeProfile.intentionalOpeningPackages
            }
            if (allowsIntentionalOpen) {
                if (!showIntentionalPrompt) {
                    OutlinedButton(
                        onClick = { showIntentionalPrompt = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(
                            text = if (blockerMode == FocusBlockerMode.GENTLE) {
                                "Continue Intentionally (${settings.focusIntentionalAllowMinutes}m)"
                            } else {
                                "Open Intentionally (${settings.focusIntentionalDelaySeconds}s pause)"
                            }
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.lg),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Why do you need $appLabel right now?",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Quick check", "Urgent reply", "Work reference", "Lookup").forEach { item ->
                                    val sel = selectedReason == item
                                    Surface(
                                        onClick = { selectedReason = item },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (sel) colors.accent.copy(alpha = 0.16f) else colors.surfaceMuted,
                                        border = BorderStroke(1.dp, if (sel) colors.accent else colors.borderSubtle)
                                    ) {
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sel) colors.accent else colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { scope.launch { onIntentionalAllow(selectedReason) } },
                                enabled = countdownLeft <= 0,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text(
                                    if (countdownLeft > 0) "Pause & breathe… ${countdownLeft}s"
                                    else "Allow for ${settings.focusIntentionalAllowMinutes}m"
                                )
                            }
                        }
                    }
                }
            } else {
                // Strict Mode: accessible deliberate hold-to-exit emergency path
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.lg),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Strict Mode Lock · Hold 4s for Emergency Exit",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.warning
                            )
                        }
                        if (emergencyHoldProgress > 0f) {
                            LinearProgressIndicator(
                                progress = { emergencyHoldProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.danger,
                                trackColor = colors.surfaceMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(colors.danger.copy(alpha = 0.10f), RoundedCornerShape(ExecutingRadii.pill))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isHoldingEmergency = true
                                            tryAwaitRelease()
                                            isHoldingEmergency = false
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isHoldingEmergency) "Keep holding to end Focus…" else "Hold for Emergency Exit",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.danger
                            )
                        }
                        TextButton(onClick = onReturnToFocus) {
                            Text("Never mind, stay focused", color = colors.textSecondary)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
