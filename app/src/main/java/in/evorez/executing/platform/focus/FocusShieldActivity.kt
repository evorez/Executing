package `in`.evorez.executing.platform.focus

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.material.icons.outlined.HourglassBottom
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
 * Full-screen Focus & Intentional Opening intervention shield supporting:
 * - Minimal Intentional Opening prompts (5m / 10m / custom duration + optional breathing delay)
 * - Per-app daily time & opening limits + cooldowns
 * - Short-Form Guard pauses (without interfering with ordinary messaging/videos)
 * - Strict Mode lock with deliberate hold-to-unlock Emergency Exit
 */
class FocusShieldActivity : ComponentActivity() {

    private lateinit var prefsRepo: PreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefsRepo = PreferencesRepository(applicationContext)

        // P5 entitlement gate: the Shield is a Premium surface. A stale intent (e.g. entitlement
        // revoked mid-session) must dismiss cleanly instead of showing a blocker the workspace is
        // not entitled to.
        if (!`in`.evorez.executing.domain.entitlement.FocusPremiumPolicy.canUseDistractionShield()) {
            finish()
            return
        }

        val blockedPackage = intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE).orEmpty()
        val reason = intent?.getStringExtra(EXTRA_REASON) ?: "blocked"
        val openCount = intent?.getIntExtra(EXTRA_OPEN_COUNT, 0) ?: 0
        val maxOpens = intent?.getIntExtra(EXTRA_MAX_OPENS, 0) ?: 0
        val remainingMinutes = intent?.getIntExtra(EXTRA_REMAINING_MINUTES, -1) ?: -1
        val cooldownSeconds = intent?.getIntExtra(EXTRA_COOLDOWN_SECONDS, 0) ?: 0
        val allowIntentionalExtra = intent?.getBooleanExtra(EXTRA_ALLOW_INTENTIONAL, true) ?: true
        val delaySecondsExtra = intent?.getIntExtra(EXTRA_DELAY_SECONDS, -1) ?: -1
        val allowMinutesExtra = intent?.getIntExtra(EXTRA_ALLOW_MINUTES, -1) ?: -1
        val appLabel = FocusCapabilities.resolveAppLabel(this, blockedPackage)

        setContent {
            val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            ExecutingTheme(settings = settings) {
                FocusShieldContent(
                    settings = settings,
                    blockedPackage = blockedPackage,
                    appLabel = appLabel,
                    reason = reason,
                    openCountToday = openCount,
                    maxOpensToday = maxOpens,
                    remainingMinutes = remainingMinutes,
                    cooldownSeconds = cooldownSeconds,
                    allowIntentionalExtra = allowIntentionalExtra,
                    delaySecondsOverride = delaySecondsExtra,
                    allowMinutesOverride = allowMinutesExtra,
                    onReturnToFocus = {
                        val openApp = Intent(this@FocusShieldActivity, MainActivity::class.java).apply {
                            putExtra("navigate_to", "focus")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(openApp)
                        finish()
                    },
                    onIntentionalAllow = { durationMinutes, intentionalReason ->
                        val targetKey = if (reason == "short_form_guard") "$blockedPackage#shortform" else blockedPackage
                        FocusProtectionRuntime.grantIntentionalAllowance(
                            packageName = targetKey,
                            durationMinutes = durationMinutes,
                            reason = intentionalReason
                        )
                        val ev = FocusProtectionRuntime.buildInterruptionEvent(
                            packageName = blockedPackage,
                            appLabel = appLabel,
                            actionTaken = "intentional_open",
                            note = "$durationMinutes min · $intentionalReason"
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
        const val EXTRA_OPEN_COUNT = "extra_open_count"
        const val EXTRA_MAX_OPENS = "extra_max_opens"
        const val EXTRA_REMAINING_MINUTES = "extra_remaining_minutes"
        const val EXTRA_COOLDOWN_SECONDS = "extra_cooldown_seconds"
        const val EXTRA_ALLOW_INTENTIONAL = "extra_allow_intentional"
        const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"
        const val EXTRA_ALLOW_MINUTES = "extra_allow_minutes"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusShieldContent(
    settings: AppSettings,
    blockedPackage: String,
    appLabel: String,
    reason: String,
    openCountToday: Int,
    maxOpensToday: Int,
    remainingMinutes: Int,
    cooldownSeconds: Int,
    allowIntentionalExtra: Boolean,
    delaySecondsOverride: Int,
    allowMinutesOverride: Int,
    onReturnToFocus: () -> Unit,
    onIntentionalAllow: suspend (Int, String) -> Unit,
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

    val effectiveDelay = (if (delaySecondsOverride >= 0) delaySecondsOverride else settings.focusIntentionalDelaySeconds)
        .coerceIn(0, 30)
    val defaultCustomAllow = (if (allowMinutesOverride > 0) allowMinutesOverride else settings.focusIntentionalAllowMinutes)
        .coerceIn(1, 60)

    var showIntentionalPrompt by remember { mutableStateOf(false) }
    var countdownLeft by remember(effectiveDelay) { mutableIntStateOf(effectiveDelay) }
    var selectedReason by remember { mutableStateOf("Quick check") }
    var customDurationMin by remember(defaultCustomAllow) { mutableIntStateOf(defaultCustomAllow) }

    var emergencyHoldProgress by remember { mutableFloatStateOf(0f) }
    var isHoldingEmergency by remember { mutableStateOf(false) }

    LaunchedEffect(showIntentionalPrompt, effectiveDelay) {
        if (!showIntentionalPrompt) return@LaunchedEffect
        countdownLeft = effectiveDelay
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

    val activeProfile = FocusProtectionRuntime.activeProfileFor(settings)
    val isHardLimitReason = reason in setOf("daily_limit", "daily_openings", "cooldown")
    val allowsIntentionalOpen = allowIntentionalExtra && !isHardLimitReason && when (blockerMode) {
        FocusBlockerMode.STRICT -> false
        FocusBlockerMode.GENTLE -> true
        FocusBlockerMode.BALANCED -> activeProfile.intentionalOpeningPackages.isEmpty() ||
            blockedPackage in activeProfile.intentionalOpeningPackages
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
                        imageVector = when {
                            isHardLimitReason -> Icons.Outlined.HourglassBottom
                            blockerMode == FocusBlockerMode.STRICT -> Icons.Outlined.Lock
                            else -> Icons.Outlined.Shield
                        },
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            reason == "daily_limit" -> "DAILY LIMIT REACHED"
                            reason == "daily_openings" -> "OPENING LIMIT REACHED"
                            reason == "cooldown" -> "COOLDOWN · ${cooldownSeconds}s"
                            settings.activeFocusRunning -> "${blockerMode.label.uppercase()} FOCUS GUARD · $formattedTime"
                            else -> "INTENTIONAL PAUSE"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
            }

            Text(
                text = when (reason) {
                    "short_form_guard" -> "Short-Form Feed Paused"
                    "daily_limit" -> "$appLabel Limit Reached"
                    "daily_openings" -> "$appLabel Opens Used"
                    "cooldown" -> "Pause Before $appLabel"
                    else -> if (allowsIntentionalOpen) "Open $appLabel?" else "$appLabel is Paused"
                },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            // Usage & Remaining Summary Chips
            val statsLines = buildList {
                if (maxOpensToday > 0) {
                    add("$openCountToday / $maxOpensToday opens today")
                } else if (openCountToday > 0) {
                    add("$openCountToday opens today")
                }
                if (remainingMinutes >= 0) {
                    add("$remainingMinutes minutes remaining")
                }
            }
            if (statsLines.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        statsLines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            Text(
                text = when {
                    reason == "cooldown" -> "Take a brief breath. $appLabel opens again in ${cooldownSeconds}s."
                    reason == "daily_limit" -> "You've used your planned allowance for $appLabel today."
                    reason == "daily_openings" -> "You've reached your daily opening goal for $appLabel."
                    settings.activeFocusLabel.isNotBlank() ->
                        "You're currently locked into \"${settings.activeFocusLabel}\". Protect your momentum."
                    else -> "Take a deliberate moment before deciding."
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
                Text(stringResource(R.string.ui_return_to_focus), fontWeight = FontWeight.SemiBold)
            }

            if (allowsIntentionalOpen) {
                if (!showIntentionalPrompt) {
                    OutlinedButton(
                        onClick = { showIntentionalPrompt = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(
                            text = if (effectiveDelay > 0) {
                                "Continue Intentionally (${effectiveDelay}s pause)"
                            } else {
                                "Continue Intentionally"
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
                                text = if (countdownLeft > 0) {
                                    "Take a breath… ${countdownLeft}s"
                                } else {
                                    "Choose intentional duration for $appLabel"
                                },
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { scope.launch { onIntentionalAllow(5, selectedReason) } },
                                    enabled = countdownLeft <= 0,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text(stringResource(R.string.ui_5_min))
                                }
                                OutlinedButton(
                                    onClick = { scope.launch { onIntentionalAllow(10, selectedReason) } },
                                    enabled = countdownLeft <= 0,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text(stringResource(R.string.ui_10_min))
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(2, 3, 15, 20, defaultCustomAllow).distinct().sorted().forEach { mins ->
                                    val sel = customDurationMin == mins
                                    Surface(
                                        onClick = { customDurationMin = mins },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (sel) colors.accent.copy(alpha = 0.14f) else colors.surfaceMuted,
                                        border = BorderStroke(1.dp, if (sel) colors.accent else colors.borderSubtle)
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (sel) colors.accent else colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { scope.launch { onIntentionalAllow(customDurationMin, selectedReason) } },
                                enabled = countdownLeft <= 0,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text(
                                    if (countdownLeft > 0) "Pause & breathe… ${countdownLeft}s"
                                    else "Continue for $customDurationMin min"
                                )
                            }
                        }
                    }
                }
            } else if (blockerMode == FocusBlockerMode.STRICT && settings.activeFocusRunning) {
                // Strict Mode: respects restriction against ordinary temporary allowances; deliberate hold-to-exit emergency path preserved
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
                            Text(stringResource(R.string.ui_strict_mode_lock_hold_4s_for_emergency_exit),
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
                                .height(48.dp)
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
                            Text(stringResource(R.string.ui_never_mind_stay_focused), color = colors.textSecondary)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
