package `in`.evorez.executing.ui.screens.settings

import androidx.annotation.StringRes

import androidx.compose.ui.res.stringResource
import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import `in`.evorez.executing.domain.engine.formatTime12Hour
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.BuildConfig
import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.findFragmentActivity
import `in`.evorez.executing.platform.security.findHostActivity
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.outwardGlassShadow
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val notifController = `in`.evorez.executing.ui.components.rememberNotificationPermissionController(onUpdateSettings)
    val hasSystemPermission = notifController.hasSystemPermission

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Notifications", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    SettingsSwitchRow(
                        title = "Enable Reminders",
                        checked = notifController.isChecked(settings)
                    ) { enable ->
                        notifController.setEnabled(enable)
                    }

                    if (!hasSystemPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = executingWordmark(
                                "Grant Android notification permission so EXECUTING can deliver scheduled reminders.",
                                baseColor = colors.textSecondary
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { notifController.requestEnable() },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            border = BorderStroke(ExecutingBorders.standard, colors.border)
                        ) {
                            Text(stringResource(R.string.ui_allow_notification_permission),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(stringResource(R.string.ui_reminder_types),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow("Recurring Task Reminders", settings.habitRemindersEnabled) { v ->
                        onUpdateSettings { it.copy(habitRemindersEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("One-Time Task Reminders", settings.plannerRemindersEnabled) { v ->
                        onUpdateSettings { it.copy(plannerRemindersEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Focus Completion Alerts", settings.focusCompletionAlertEnabled) { v ->
                        onUpdateSettings { it.copy(focusCompletionAlertEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Morning Planning (${fmtTime(settings.morningPlanningTimeMinutes)})", settings.morningPlanningReminderEnabled) { v ->
                        onUpdateSettings { it.copy(morningPlanningReminderEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    val summaryMin = settings.morningSummaryTimeMinutes.coerceIn(0, 1439)
                    SettingsSwitchRow("Morning Summary (${fmtTime(summaryMin)})", settings.morningSummaryEnabled) { v ->
                        onUpdateSettings { it.copy(morningSummaryEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("At-Risk Habit Alerts", settings.atRiskPredictorAlertsEnabled) { v ->
                        onUpdateSettings { it.copy(atRiskPredictorAlertsEnabled = v) }
                    }
                    if (settings.morningSummaryEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val nextMin = (summaryMin + 30) % 1440
                                onUpdateSettings { it.copy(morningSummaryTimeMinutes = nextMin) }
                            },
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text("Morning Summary Time: ${fmtTime(summaryMin)}", color = colors.textPrimary)
                        }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Daily Debrief (${fmtTime(settings.dailyDebriefTimeMinutes)})", settings.dailyDebriefReminderEnabled) { v ->
                        onUpdateSettings { it.copy(dailyDebriefReminderEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow("Weekly Review (${fmtTime(settings.weeklyReviewTimeMinutes)})", settings.weeklyReviewReminderEnabled) { v ->
                        onUpdateSettings { it.copy(weeklyReviewReminderEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    val eveningMin = settings.eveningInboxReviewTimeMinutes.coerceIn(0, 1439)
                    SettingsSwitchRow("Evening Inbox Review (${fmtTime(eveningMin)})", settings.eveningInboxReviewEnabled) { v ->
                        onUpdateSettings { it.copy(eveningInboxReviewEnabled = v) }
                    }
                    if (settings.eveningInboxReviewEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val nextMin = (eveningMin + 30) % 1440
                                onUpdateSettings {
                                    it.copy(eveningInboxReviewTimeMinutes = nextMin)
                                }
                            },
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text("Inbox Review Time: ${fmtTime(eveningMin)}", color = colors.textPrimary)
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    SettingsSwitchRow("Quiet Hours", settings.quietHoursEnabled) { v ->
                        onUpdateSettings { it.copy(quietHoursEnabled = v) }
                    }
                    if (settings.quietHoursEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings { it.copy(quietHoursStartMinutes = (it.quietHoursStartMinutes + 30) % 1440) }
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Start: ${fmtTime(settings.quietHoursStartMinutes)}", color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings { it.copy(quietHoursEndMinutes = (it.quietHoursEndMinutes + 30) % 1440) }
                                },
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("End: ${fmtTime(settings.quietHoursEndMinutes)}", color = colors.textPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
                            dayLabels.forEachIndexed { idx, lbl ->
                                val bit = 1 shl idx
                                val active = (settings.quietHoursWeekdaysMask and bit) != 0
                                `in`.evorez.executing.ui.components.ExecutingPillChip(
                                    label = lbl,
                                    selected = active,
                                    onClick = {
                                        onUpdateSettings { cur ->
                                            val toggled = if (active) cur.quietHoursWeekdaysMask and bit.inv() else cur.quietHoursWeekdaysMask or bit
                                            cur.copy(quietHoursWeekdaysMask = if (toggled == 0) bit else toggled)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySecurityScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var lockStatusMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Privacy & Security", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Text(stringResource(R.string.ui_privacy_guarantees),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Google Sign-In & private Google Drive appDataFolder backup only — zero ads, third-party tracking, telemetry, or analytics.\n• Core features work offline after initial sign-in.\n• Journal entries never appear in notifications or automatic uploads without your cloud-backup consent.\n• Journal text previews stay hidden outside the journal unless you enable them below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            item {
                ExecutingCard {
                    SettingsSwitchRow(
                        title = "Require Device Lock on Launch",
                        checked = settings.appLockEnabled
                    ) { enable ->
                        AppLockManager.requestAppLockToggle(
                            context = context,
                            activity = activity,
                            desiredEnabled = enable,
                            onUpdateSettings = onUpdateSettings,
                            onStatusMessage = { lockStatusMessage = it }
                        )
                    }
                    if (lockStatusMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lockStatusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning
                        )
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingsSwitchRow("Hide Details on Home Widgets", settings.hideSensitiveWidgets) { v ->
                        onUpdateSettings { it.copy(hideSensitiveWidgets = v) }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsSwitchRow(
                        title = "Hide Reminder Details on Lockscreen",
                        checked = settings.hideNotificationContent
                    ) { v ->
                        onUpdateSettings { it.copy(hideNotificationContent = v) }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SettingsSwitchRow(
                        title = "Show Journal Previews",
                        checked = settings.showJournalPreviews && !settings.appLockEnabled,
                        subtitle = if (settings.appLockEnabled) {
                            "Disabled automatically while App Lock is enabled"
                        } else {
                            "Allow short entry previews on calendar, timeline, and widgets"
                        }
                    ) { v ->
                        if (!settings.appLockEnabled) {
                            onUpdateSettings { it.copy(showJournalPreviews = v) }
                        }
                    }
                }
            }
        }
    }
}

private data class AboutLinkItem(
    @DrawableRes val iconRes: Int,
    @StringRes val contentDescriptionRes: Int,
    val url: String
)

private val aboutLinks = listOf(
    AboutLinkItem(
        iconRes = R.drawable.ic_brand_telegram,
        contentDescriptionRes = R.string.a11y_telegram,
        url = "https://t.me/evorezlabs"
    ),
    AboutLinkItem(
        iconRes = R.drawable.ic_brand_website,
        contentDescriptionRes = R.string.a11y_website,
        url = "https://evorez.in"
    )
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val bottomClearance = LocalExecutingBottomClearance.current

    // P13.1 support: the owner can read (and copy) the last crash / billing notes from the device,
    // which is the only way to diagnose a release-only crash without logcat.
    var diagnosticsText by remember { mutableStateOf<String?>(null) }

    val heroProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val linkProgress = remember { List(aboutLinks.size) { Animatable(if (reducedMotion) 1f else 0f) } }
    val ideasProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            heroProgress.snapTo(1f)
            linkProgress.forEach { it.snapTo(1f) }
            ideasProgress.snapTo(1f)
        } else {
            launch {
                heroProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 360,
                        easing = ExecutingMotion.StandardEasing
                    )
                )
            }
            linkProgress.forEachIndexed { index, anim ->
                launch {
                    delay(120L + index * 80L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.62f,
                            stiffness = 420f
                        )
                    )
                }
            }
            launch {
                delay(260L)
                ideasProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 280,
                        easing = ExecutingMotion.StandardEasing
                    )
                )
            }
        }
    }

    val shouldAnimateGlow = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(
        reduceMotion = reducedMotion
    )
    val glowPulse = if (!shouldAnimateGlow) {
        0.4f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "aboutAvatarGlow")
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aboutGlowPulse"
        )
        pulse
    }

    val slideOffsetPx = with(density) { 18.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(title = "About", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ExecutingSpacing.md,
                end = ExecutingSpacing.md,
                top = ExecutingSpacing.md,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(ExecutingSpacing.lg)
        ) {
            item(key = "about_hero") {
                val heroVal = heroProgress.value
                ExecutingCard(
                    elevated = true,
                    customPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = heroVal.coerceIn(0f, 1f)
                        translationY = (1f - heroVal) * slideOffsetPx
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(116.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val maxRadius = size.minDimension / 2f
                                val glowAlpha = 0.14f + 0.12f * glowPulse
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            colors.accent.copy(alpha = glowAlpha),
                                            colors.accent.copy(alpha = glowAlpha * 0.35f),
                                            colors.accent.copy(alpha = 0f)
                                        ),
                                        radius = maxRadius
                                    ),
                                    radius = maxRadius
                                )
                                val ringRadius = 47.dp.toPx() + 2.5.dp.toPx() * glowPulse
                                drawCircle(
                                    color = colors.accent.copy(alpha = 0.22f + 0.18f * glowPulse),
                                    radius = ringRadius,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.evorez_profile),
                                contentDescription = stringResource(R.string.a11y_evorez_avatar),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .border(ExecutingBorders.focused, colors.accentBorder, CircleShape)
                            )
                        }

                        Text(stringResource(R.string.ui_evorez),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp
                            ),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.surfaceRecessed,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
                        ) {
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            item(key = "about_links") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    aboutLinks.forEachIndexed { index, item ->
                        AboutClayIconButton(
                            iconRes = item.iconRes,
                            contentDescription = stringResource(item.contentDescriptionRes),
                            entranceProgress = linkProgress[index].value,
                            onClick = {
                                haptics.buttonPress()
                                openExternalUrl(context, item.url)
                            }
                        )
                    }
                }
            }

            item(key = "about_ideas") {
                val ideasVal = ideasProgress.value
                ExecutingCard(
                    elevated = true,
                    customPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = ideasVal.coerceIn(0f, 1f)
                        translationY = (1f - ideasVal) * (slideOffsetPx * 0.7f)
                    },
                    onClick = {
                        haptics.buttonPress()
                        openExternalUrl(context, "https://t.me/evorezlabs")
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Any new ideas? \uD83D\uDCA1",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.accentSoft,
                            border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
                        ) {
                            Text(stringResource(R.string.ui_dm_me),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // P13.1: device-side diagnostics (crash log + Google Play Billing notes).
            item(key = "about_diagnostics") {
                ExecutingCard(
                    elevated = false,
                    customPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    onClick = {
                        haptics.buttonPress()
                        diagnosticsText = collectDiagnostics(context)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_diagnostics),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_crash_google_play_billing_notes_from_this_device),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(stringResource(R.string.ui_view),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }
            }
        }

        diagnosticsText?.let { text ->
            AlertDialog(
                onDismissRequest = { diagnosticsText = null },
                title = {
                    Text(stringResource(R.string.ui_diagnostics),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 16,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        haptics.buttonPress()
                        copyToClipboard(context, text)
                    }) {
                        Text(stringResource(R.string.ui_copy), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { diagnosticsText = null }) {
                        Text(stringResource(R.string.a11y_close))
                    }
                }
            )
        }
    }
}

/** Reads the device-side crash/billing notes. Never throws, always returns something readable. */
private fun collectDiagnostics(context: Context): String {
    fun read(name: String): String? = runCatching {
        val file = java.io.File(context.filesDir, name)
        if (!file.exists()) null else file.readText()
    }.getOrNull()

    val crash = read("last_crash.txt")
    val billing = read("billing_diagnostics.txt")
    return buildString {
        appendLine("Executing ${runCatching { BuildConfig.VERSION_NAME }.getOrDefault("?")} " +
            "(${runCatching { BuildConfig.VERSION_CODE }.getOrDefault(0)})")
        appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine()
        appendLine("--- last_crash.txt ---")
        appendLine(crash?.trim()?.takeLast(4000) ?: "none")
        appendLine()
        appendLine("--- billing_diagnostics.txt ---")
        appendLine(billing?.trim()?.takeLast(4000) ?: "none")
    }
}

/** Copies [text] to the clipboard. Never throws (a missing clipboard service is not a crash). */
private fun copyToClipboard(context: Context, text: String) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Executing diagnostics", text))
    }
}

@Composable
private fun AboutClayIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    entranceProgress: Float,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val reducedMotion = ExecutingTheme.reduceMotion
    val lite = resolved.liteMode

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.90f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = 0.58f,
            stiffness = 520f
        ),
        label = "aboutClayBtnScale"
    )
    val pressSinkDp by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 2.5f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = 0.58f,
            stiffness = 520f
        ),
        label = "aboutClayBtnSink"
    )

    val popScale = 0.70f + 0.30f * entranceProgress
    val totalScale = popScale * pressScale

    val shadowElev = if (!lite && resolved.shadowsEnabled) 10.dp else 0.dp
    val shadowColor = if (colors.isDark) {
        Color.Black.copy(alpha = 0.48f)
    } else {
        colors.accent.copy(alpha = 0.20f)
    }

    val fillBrush = if (lite) {
        Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surfaceElevated))
    } else {
        Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surface))
    }
    val rimBrush = if (lite) {
        Brush.verticalGradient(listOf(colors.border, colors.border))
    } else {
        Brush.verticalGradient(
            listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.96f),
                colors.border.copy(alpha = 0.65f)
            )
        )
    }

    Box(
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                alpha = entranceProgress.coerceIn(0f, 1f)
                scaleX = totalScale
                scaleY = totalScale
                translationY = pressSinkDp.dp.toPx()
            }
            .outwardGlassShadow(
                cornerRadius = 999.dp,
                elevation = shadowElev,
                shadowColor = shadowColor
            )
            .clip(CircleShape)
            .background(fillBrush)
            .then(
                if (!lite) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.90f),
                                    Color.White.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = size.height * 0.48f
                            )
                        )
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    colors.border.copy(alpha = if (colors.isDark) 0.30f else 0.42f)
                                ),
                                startY = size.height * 0.62f,
                                endY = size.height
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .border(width = 1.2.dp, brush = rimBrush, shape = CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }
}

private fun Context.findActivity(): Activity? = findHostActivity()

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val colors = ExecutingTheme.colors
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Licenses", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = ExecutingSpacing.navClearance)
        ) {
            item {
                ExecutingCard {
                    Text("Version ${BuildConfig.VERSION_NAME}", color = colors.textPrimary)
                }
            }
        }
    }
}

private fun fmtTime(minutes: Int): String = formatTime12Hour(minutes)
