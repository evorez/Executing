package `in`.evorez.executing.ui.screens.focus

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.model.FocusAppLimitRule
import `in`.evorez.executing.domain.model.FocusAppRestrictionConfig
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusCapabilitySnapshot
import `in`.evorez.executing.domain.model.FocusDistractionCategory
import `in`.evorez.executing.domain.model.FocusInstalledAppInfo
import `in`.evorez.executing.domain.model.FocusLimitScope
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusScreenTimeInsights
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@Composable
fun FocusAppIconBox(
    packageName: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 32.dp
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    val iconBitmap = remember(packageName) {
        FocusCapabilities.loadAppIconBitmap(context, packageName)
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceMuted),
        contentAlignment = Alignment.Center
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = null,
                modifier = Modifier.size(sizeDp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Apps,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(sizeDp * 0.62f)
            )
        }
    }
}

@Composable
fun FocusProtectionReadinessBadge(
    readiness: FocusProtectionReadiness,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val tint = when (readiness) {
        FocusProtectionReadiness.ACTIVE_PROTECTION -> colors.success
        FocusProtectionReadiness.REMINDER_ONLY -> colors.accent
        FocusProtectionReadiness.PERMISSION_REQUIRED -> colors.warning
        FocusProtectionReadiness.INTERRUPTED -> colors.danger
        FocusProtectionReadiness.UNSUPPORTED -> colors.danger
        FocusProtectionReadiness.DISABLED -> colors.textTertiary
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = readiness.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private enum class ProtectionSubDestination {
    ROOT,
    DAILY_LIMITS,
    INTENTIONAL_OPENING,
    SHORT_FORM,
    ALLOWED_APPS,
    STRENGTH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusProtectionSettingsSheet(
    settings: AppSettings,
    activeProfile: FocusProfile,
    capabilities: FocusCapabilitySnapshot,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSaveProfile: (FocusProfile) -> Unit,
    onOpenBlockedApps: () -> Unit,
    onOpenSchedules: () -> Unit,
    onOpenPermissions: () -> Unit,
    onTriggerEmergencyExit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var subDestination by remember { mutableStateOf(ProtectionSubDestination.ROOT) }
    var infoTopic by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingLimit by remember { mutableStateOf<FocusAppLimitRule?>(null) }
    var showCreateLimit by remember { mutableStateOf(false) }
    var editingAppRestrictionPkg by remember { mutableStateOf<Pair<String, String>?>(null) }

    val limits = remember(settings.focusAppLimitsJson) {
        FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
    }
    val restrictions = remember(settings.focusAppRestrictionsJson) {
        FocusStoreCodec.decodeAppRestrictions(settings.focusAppRestrictionsJson)
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceElevated
    ) {
        when (subDestination) {
            ProtectionSubDestination.ROOT -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Protection Settings",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FocusProtectionReadinessBadge(
                                readiness = capabilities.protectionReadiness,
                                onClick = {
                                    infoTopic = capabilities.protectionReadiness.label to capabilities.protectionReadinessReason
                                }
                            )
                            IconButton(
                                onClick = {
                                    infoTopic = "How Protection Works" to
                                        "${capabilities.protectionReadinessReason}\n\n" +
                                        "Usage Access alone never suspends apps natively; when Accessibility Guard is off, " +
                                        "Executing uses compliant user-visible notifications instead of background launch workarounds."
                                }
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.a11y_protection_info), tint = colors.textSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Enable Focus Protection",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary
                        )
                        Switch(
                            checked = settings.focusProtectionEnabled,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(focusProtectionEnabled = on) } }
                        )
                    }

                    ExecutingHairlineDivider()

                    ProtectionNavRow(
                        icon = Icons.Outlined.Apps,
                        title = "Blocked Apps",
                        trailing = "${activeProfile.blockedPackages.size}",
                        onClick = {
                            onDismiss()
                            onOpenBlockedApps()
                        }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.HourglassEmpty,
                        title = "Daily Limits",
                        trailing = "${limits.count { it.enabled && !it.paused }}",
                        onClick = { subDestination = ProtectionSubDestination.DAILY_LIMITS }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.AccessTime,
                        title = "Intentional Opening",
                        trailing = "${settings.focusIntentionalDelaySeconds}s · ${settings.focusIntentionalAllowMinutes}m",
                        onClick = { subDestination = ProtectionSubDestination.INTENTIONAL_OPENING }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.SlowMotionVideo,
                        title = "Short-Form Protection",
                        trailing = if (settings.focusShortFormGuardEnabled) "Experimental" else "Off",
                        onClick = { subDestination = ProtectionSubDestination.SHORT_FORM }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.Schedule,
                        title = "Scheduled Protection",
                        trailing = "${FocusStoreCodec.decodeSchedules(settings.focusSchedulesJson).count { it.enabled }}",
                        onClick = {
                            onDismiss()
                            onOpenSchedules()
                        }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.Shield,
                        title = "Protection Strength",
                        trailing = activeProfile.blockerMode.label,
                        onClick = { subDestination = ProtectionSubDestination.STRENGTH }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.VerifiedUser,
                        title = "Allowed Apps",
                        trailing = "${settings.focusAllowedPackages.size}",
                        onClick = { subDestination = ProtectionSubDestination.ALLOWED_APPS }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.WarningAmber,
                        title = "Emergency Exit",
                        trailing = if (settings.activeFocusRunning) "Active" else "Ready",
                        onClick = {
                            if (settings.activeFocusRunning) {
                                onTriggerEmergencyExit()
                                onDismiss()
                            } else {
                                infoTopic = "Emergency Exit" to
                                    "You can end any Focus session immediately from the timer, the ongoing notification, or the 4-second hold control in Strict Mode. Essential calling, Settings, permissions, and uninstallation are never blocked."
                            }
                        }
                    )
                    ProtectionNavRow(
                        icon = Icons.Outlined.Security,
                        title = "Permission Status",
                        trailing = capabilities.protectionReadiness.label,
                        onClick = {
                            onDismiss()
                            onOpenPermissions()
                        }
                    )

                    Spacer(Modifier.height(12.dp))
                }
            }

            ProtectionSubDestination.DAILY_LIMITS -> {
                FocusDailyLimitsPanel(
                    settings = settings,
                    limits = limits,
                    onBack = { subDestination = ProtectionSubDestination.ROOT },
                    onUpdateSettings = onUpdateSettings,
                    onAddLimit = { showCreateLimit = true },
                    onEditLimit = { editingLimit = it },
                    onTogglePause = { rule ->
                        val updated = limits.map { if (it.packageName == rule.packageName) it.copy(paused = !it.paused) else it }
                        onUpdateSettings { it.copy(focusAppLimitsJson = FocusStoreCodec.encodeAppLimits(updated)) }
                    },
                    onDeleteLimit = { pkg ->
                        val updated = limits.filterNot { it.packageName == pkg }
                        onUpdateSettings { it.copy(focusAppLimitsJson = FocusStoreCodec.encodeAppLimits(updated)) }
                    },
                    onInfo = { title, body -> infoTopic = title to body }
                )
            }

            ProtectionSubDestination.INTENTIONAL_OPENING -> {
                FocusIntentionalOpeningPanel(
                    settings = settings,
                    restrictions = restrictions,
                    onBack = { subDestination = ProtectionSubDestination.ROOT },
                    onUpdateSettings = onUpdateSettings,
                    onEditAppRestriction = { pkg, lbl -> editingAppRestrictionPkg = pkg to lbl }
                )
            }

            ProtectionSubDestination.SHORT_FORM -> {
                FocusShortFormPanel(
                    settings = settings,
                    activeProfile = activeProfile,
                    capabilities = capabilities,
                    onBack = { subDestination = ProtectionSubDestination.ROOT },
                    onUpdateSettings = onUpdateSettings,
                    onEnableFullAppFallback = { pkg ->
                        val updated = activeProfile.copy(
                            blockedPackages = (activeProfile.blockedPackages + pkg).distinct()
                        )
                        onSaveProfile(updated)
                    }
                )
            }

            ProtectionSubDestination.ALLOWED_APPS -> {
                FocusAllowedAppsPanel(
                    settings = settings,
                    onBack = { subDestination = ProtectionSubDestination.ROOT },
                    onUpdateSettings = onUpdateSettings
                )
            }

            ProtectionSubDestination.STRENGTH -> {
                FocusStrengthPanel(
                    activeProfile = activeProfile,
                    capabilities = capabilities,
                    onBack = { subDestination = ProtectionSubDestination.ROOT },
                    onSaveProfile = onSaveProfile,
                    onUpdateSettings = onUpdateSettings
                )
            }
        }
    }

    if (showCreateLimit || editingLimit != null) {
        FocusAppLimitEditorDialog(
            initial = editingLimit,
            existingPackages = limits.map { it.packageName }.toSet(),
            onSave = { rule ->
                val updated = limits.filterNot { it.packageName == rule.packageName } + rule
                onUpdateSettings { s ->
                    s.copy(
                        focusAppLimitsJson = FocusStoreCodec.encodeAppLimits(updated),
                        focusLimitAllDayEnabled = if (rule.scope == FocusLimitScope.ALWAYS) true else s.focusLimitAllDayEnabled
                    )
                }
                showCreateLimit = false
                editingLimit = null
            },
            onDismiss = {
                showCreateLimit = false
                editingLimit = null
            }
        )
    }

    editingAppRestrictionPkg?.let { (pkg, lbl) ->
        val existingCfg = restrictions.firstOrNull { it.packageName == pkg }
            ?: FocusAppRestrictionConfig(packageName = pkg, category = FocusUsageEngine.categorizePackage(pkg, lbl))
        FocusAppRestrictionDialog(
            appLabel = lbl,
            initial = existingCfg,
            onSave = { cfg ->
                val updated = restrictions.filterNot { it.packageName == cfg.packageName } + cfg
                onUpdateSettings { it.copy(focusAppRestrictionsJson = FocusStoreCodec.encodeAppRestrictions(updated)) }
                editingAppRestrictionPkg = null
            },
            onDismiss = { editingAppRestrictionPkg = null }
        )
    }

    infoTopic?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoTopic = null },
            containerColor = colors.surfaceElevated,
            title = { Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
            text = { Text(body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { infoTopic = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ProtectionNavRow(
    icon: ImageVector,
    title: String,
    trailing: String,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(ExecutingRadii.md))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary, modifier = Modifier.weight(1f))
        Text(trailing, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SubSheetHeader(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack) {
            Text("<- Back", color = colors.accent)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing()
    }
}

@Composable
private fun FocusDailyLimitsPanel(
    settings: AppSettings,
    limits: List<FocusAppLimitRule>,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAddLimit: () -> Unit,
    onEditLimit: (FocusAppLimitRule) -> Unit,
    onTogglePause: (FocusAppLimitRule) -> Unit,
    onDeleteLimit: (String) -> Unit,
    onInfo: (String, String) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SubSheetHeader(
            title = "Daily Limits",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onAddLimit) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_add_limit), tint = colors.accent)
                }
            }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Apply during Focus sessions", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Switch(checked = settings.focusLimitDuringFocus, onCheckedChange = { on -> onUpdateSettings { it.copy(focusLimitDuringFocus = on) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Apply during Focus schedules", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Switch(checked = settings.focusLimitDuringSchedules, onCheckedChange = { on -> onUpdateSettings { it.copy(focusLimitDuringSchedules = on) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text("Apply all-day limits", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                IconButton(onClick = {
                    onInfo("All-Day Limits", "Only rules set to All Day apply outside Focus or Schedules when this toggle is on. Limits reset automatically at local midnight.")
                }) {
                    Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.a11y_all_day_limits_info), tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                }
            }
            Switch(checked = settings.focusLimitAllDayEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(focusLimitAllDayEnabled = on) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Approaching-limit warning", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Switch(checked = settings.focusLimitWarningEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(focusLimitWarningEnabled = on) } })
        }

        ExecutingHairlineDivider()

        if (limits.isEmpty()) {
            ExecutingCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No app limits configured", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Button(onClick = onAddLimit, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                        Text("Add App Limit")
                    }
                }
            }
        } else {
            limits.forEach { rule ->
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FocusAppIconBox(rule.packageName, sizeDp = 34.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rule.appLabel.ifBlank { rule.packageName }, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            val opensStr = if (rule.maxDailyOpenings > 0) " · ${rule.maxDailyOpenings} opens" else ""
                            val pauseStr = if (rule.paused) " · Paused" else ""
                            Text(
                                "${rule.weekdayLimitMinutes}m/${rule.weekendLimitMinutes}m wknd$opensStr · ${rule.scope.label}$pauseStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onTogglePause(rule) }) {
                            Icon(
                                imageVector = if (rule.paused) Icons.Outlined.PlayArrow else Icons.Outlined.PauseCircle,
                                contentDescription = if (rule.paused) "Resume limit" else "Pause limit",
                                tint = if (rule.paused) colors.accent else colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onEditLimit(rule) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_limit), tint = colors.textSecondary)
                        }
                        IconButton(onClick = { onDeleteLimit(rule.packageName) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_remove_limit), tint = colors.danger)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusIntentionalOpeningPanel(
    settings: AppSettings,
    restrictions: List<FocusAppRestrictionConfig>,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onEditAppRestriction: (String, String) -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    var search by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf<List<FocusInstalledAppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        installed = FocusCapabilities.queryLaunchableApps(context)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SubSheetHeader(title = "Intentional Opening", onBack = onBack)

        Text(
            text = if (settings.focusIntentionalDelaySeconds == 0) "Breathing Delay: Off"
            else "Breathing Delay: ${settings.focusIntentionalDelaySeconds}s",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
        Slider(
            value = settings.focusIntentionalDelaySeconds.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(focusIntentionalDelaySeconds = v.roundToInt().coerceIn(0, 30)) } },
            valueRange = 0f..20f
        )

        Text(
            text = "Default Temporary Access: ${settings.focusIntentionalAllowMinutes}m",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
        Slider(
            value = settings.focusIntentionalAllowMinutes.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(focusIntentionalAllowMinutes = v.roundToInt().coerceIn(1, 60)) } },
            valueRange = 1f..30f
        )

        Text(
            text = if (settings.focusOpenCooldownSeconds == 0) "Global Re-Open Cooldown: Off"
            else "Global Re-Open Cooldown: ${settings.focusOpenCooldownSeconds / 60}m",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Off", 120 to "2m", 300 to "5m", 600 to "10m", 900 to "15m").forEach { (sec, lbl) ->
                ExecutingPillChip(
                    label = lbl,
                    selected = settings.focusOpenCooldownSeconds == sec,
                    onClick = { onUpdateSettings { it.copy(focusOpenCooldownSeconds = sec) } }
                )
            }
        }

        ExecutingHairlineDivider()
        Text("Per-App Overrides", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search apps") },
            singleLine = true,
            colors = executingTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        val filtered = remember(installed, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) installed.take(15)
            else installed.filter { it.appLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q) }.take(20)
        }
        filtered.forEach { app ->
            val cfg = restrictions.firstOrNull { it.packageName == app.packageName }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onEditAppRestriction(app.packageName, app.appLabel) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusAppIconBox(app.packageName, sizeDp = 30.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.appLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    if (cfg != null) {
                        Text(
                            buildString {
                                if (!cfg.allowIntentionalOpening) append("No intentional open")
                                else append("${cfg.customDelaySeconds ?: settings.focusIntentionalDelaySeconds}s / ${cfg.customAllowMinutes ?: settings.focusIntentionalAllowMinutes}m")
                                if (cfg.shortFormOnly) append(" · Short-form only")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                    }
                }
                Text(if (cfg != null) "Custom" else "Default", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FocusShortFormPanel(
    settings: AppSettings,
    activeProfile: FocusProfile,
    capabilities: FocusCapabilitySnapshot,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onEnableFullAppFallback: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SubSheetHeader(title = "Short-Form Protection", onBack = onBack)

        ExecutingCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Experimental · ${capabilities.shortFormFeedStatus.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                Text(
                    "Inspects view container IDs only when Accessibility Guard is consented. Never reads messages, typed text, or normal video playback. Compatibility varies by app version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Enable Short-Form Guard", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
            Switch(checked = settings.focusShortFormGuardEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(focusShortFormGuardEnabled = on) } })
        }

        if (settings.focusShortFormGuardEnabled) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("YouTube Shorts", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Switch(checked = settings.focusShortFormYouTubeEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(focusShortFormYouTubeEnabled = on) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Instagram Reels", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Switch(checked = settings.focusShortFormInstagramEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(focusShortFormInstagramEnabled = on) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Other Short-Form Feeds", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Switch(checked = settings.focusShortFormOtherEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(focusShortFormOtherEnabled = on) } })
            }
        }

        if (settings.focusUnverifiedShortFormPackages.isNotEmpty()) {
            ExecutingHairlineDivider()
            Text("Unverified App UI Detected", style = MaterialTheme.typography.labelLarge, color = colors.warning)
            settings.focusUnverifiedShortFormPackages.forEach { pkg ->
                val label = remember(pkg) { FocusCapabilities.resolveAppLabel(context, pkg) }
                val alreadyBlocked = pkg in activeProfile.blockedPackages
                ExecutingCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FocusAppIconBox(pkg, sizeDp = 30.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("Short-form feed selectors could not be verified on this version.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        if (!alreadyBlocked) {
                            OutlinedButton(onClick = { onEnableFullAppFallback(pkg) }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                                Text("Block App")
                            }
                        } else {
                            Text("Blocked", style = MaterialTheme.typography.labelSmall, color = colors.success)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FocusAllowedAppsPanel(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    var search by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf<List<FocusInstalledAppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        installed = FocusCapabilities.queryLaunchableApps(context)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SubSheetHeader(title = "Allowed Apps", onBack = onBack)
        Text(
            "Essential system safety (Emergency calling, Dialer, Settings, Permissions, Accessibility, Uninstaller, Biometrics) is always allowed.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search apps to allowlist") },
            singleLine = true,
            colors = executingTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        val filtered = remember(installed, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) installed.take(35)
            else installed.filter { it.appLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q) }.take(35)
        }
        filtered.forEach { app ->
            val allowed = app.packageName in settings.focusAllowedPackages
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        onUpdateSettings { s ->
                            val next = if (allowed) s.focusAllowedPackages - app.packageName else s.focusAllowedPackages + app.packageName
                            s.copy(focusAllowedPackages = next)
                        }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Checkbox(
                    checked = allowed,
                    onCheckedChange = { on ->
                        onUpdateSettings { s ->
                            val next = if (on) s.focusAllowedPackages + app.packageName else s.focusAllowedPackages - app.packageName
                            s.copy(focusAllowedPackages = next)
                        }
                    }
                )
                FocusAppIconBox(app.packageName, sizeDp = 30.dp)
                Text(app.appLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FocusStrengthPanel(
    activeProfile: FocusProfile,
    capabilities: FocusCapabilitySnapshot,
    onBack: () -> Unit,
    onSaveProfile: (FocusProfile) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SubSheetHeader(title = "Protection Strength", onBack = onBack)
        FocusProtectionReadinessBadge(readiness = capabilities.protectionReadiness)
        FocusBlockerMode.entries.forEach { bm ->
            val selected = activeProfile.blockerMode == bm
            ExecutingCard(
                accentBorder = selected,
                onClick = {
                    onSaveProfile(activeProfile.copy(blockerMode = bm))
                    onUpdateSettings { it.copy(activeFocusBlockerMode = bm.name) }
                }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(bm.label, style = MaterialTheme.typography.titleSmall, color = if (selected) colors.accent else colors.textPrimary)
                        Text(bm.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (selected) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.accent)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusAppLimitEditorDialog(
    initial: FocusAppLimitRule?,
    existingPackages: Set<String>,
    onSave: (FocusAppLimitRule) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    var selectedApp by remember {
        mutableStateOf(
            initial?.let {
                FocusInstalledAppInfo(
                    packageName = it.packageName,
                    appLabel = it.appLabel.ifBlank { FocusCapabilities.resolveAppLabel(context, it.packageName) },
                    category = it.category
                )
            }
        )
    }
    var search by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf<List<FocusInstalledAppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        if (initial == null) {
            installed = FocusCapabilities.queryLaunchableApps(context)
                .filterNot { it.packageName in existingPackages }
        }
    }

    var weekdayMin by remember { mutableIntStateOf(initial?.weekdayLimitMinutes ?: 30) }
    var weekendMin by remember { mutableIntStateOf(initial?.weekendLimitMinutes ?: 45) }
    var maxOpens by remember { mutableIntStateOf(initial?.maxDailyOpenings ?: 0) }
    var cooldownMin by remember { mutableIntStateOf(initial?.openingCooldownMinutes ?: 0) }
    var scope by remember { mutableStateOf(initial?.scope ?: FocusLimitScope.ALWAYS) }
    var category by remember { mutableStateOf(initial?.category ?: selectedApp?.category ?: FocusDistractionCategory.OTHER) }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = onDismiss, containerColor = colors.surfaceElevated) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initial == null) "New Daily App Limit" else "Edit ${selectedApp?.appLabel ?: "App Limit"}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )

            if (selectedApp == null) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search installed apps") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val filtered = remember(installed, search) {
                    val q = search.trim().lowercase()
                    if (q.isEmpty()) installed.take(30)
                    else installed.filter { it.appLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q) }.take(30)
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedApp = app
                                    category = app.category
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FocusAppIconBox(app.packageName, sizeDp = 30.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(app.category.label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            } else {
                val app = selectedApp!!
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusAppIconBox(app.packageName, sizeDp = 36.dp)
                    Column {
                        Text(app.appLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(category.label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }

                Text("Weekday Daily Limit: ${weekdayMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                Slider(value = weekdayMin.toFloat(), onValueChange = { weekdayMin = it.roundToInt().coerceIn(5, 240) }, valueRange = 5f..180f)

                Text("Weekend Daily Limit: ${weekendMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                Slider(value = weekendMin.toFloat(), onValueChange = { weekendMin = it.roundToInt().coerceIn(5, 240) }, valueRange = 5f..180f)

                Text(
                    if (maxOpens == 0) "Max Daily Openings: Unlimited" else "Max Daily Openings: $maxOpens",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 3, 5, 10, 15, 20).forEach { count ->
                        ExecutingPillChip(
                            label = if (count == 0) "Unlimited" else "$count",
                            selected = maxOpens == count,
                            onClick = { maxOpens = count }
                        )
                    }
                }

                Text(
                    if (cooldownMin == 0) "Opening Cooldown: Off" else "Opening Cooldown: ${cooldownMin}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 2, 5, 10, 15, 30).forEach { m ->
                        ExecutingPillChip(
                            label = if (m == 0) "Off" else "${m}m",
                            selected = cooldownMin == m,
                            onClick = { cooldownMin = m }
                        )
                    }
                }

                Text("When Limit Applies", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusLimitScope.entries.forEach { sc ->
                        ExecutingPillChip(
                            label = sc.label,
                            selected = scope == sc,
                            onClick = { scope = sc }
                        )
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusDistractionCategory.entries.forEach { cat ->
                        ExecutingPillChip(
                            label = cat.label,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            FocusAppLimitRule(
                                packageName = app.packageName,
                                appLabel = app.appLabel,
                                category = category,
                                weekdayLimitMinutes = weekdayMin,
                                weekendLimitMinutes = weekendMin,
                                maxDailyOpenings = maxOpens,
                                openingCooldownMinutes = cooldownMin,
                                warningThresholdPercent = initial?.warningThresholdPercent ?: 80,
                                scope = scope,
                                paused = initial?.paused ?: false,
                                enabled = true
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save Limit")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusAppRestrictionDialog(
    appLabel: String,
    initial: FocusAppRestrictionConfig,
    onSave: (FocusAppRestrictionConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var allowIntentional by remember { mutableStateOf(initial.allowIntentionalOpening) }
    var shortFormOnly by remember { mutableStateOf(initial.shortFormOnly) }
    var delaySec by remember { mutableIntStateOf(initial.customDelaySeconds ?: 5) }
    var allowMin by remember { mutableIntStateOf(initial.customAllowMinutes ?: 10) }
    var cooldownMin by remember { mutableIntStateOf(initial.cooldownMinutes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        title = { Text(appLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Allow intentional opening", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = allowIntentional, onCheckedChange = { allowIntentional = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Short-form feed only", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = shortFormOnly, onCheckedChange = { shortFormOnly = it })
                }
                Text("Breathing pause: ${delaySec}s", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Slider(value = delaySec.toFloat(), onValueChange = { delaySec = it.roundToInt().coerceIn(0, 20) }, valueRange = 0f..20f)
                Text("Allow duration: ${allowMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Slider(value = allowMin.toFloat(), onValueChange = { allowMin = it.roundToInt().coerceIn(1, 30) }, valueRange = 1f..30f)
                Text("Cooldown: ${cooldownMin}m", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 2, 5, 10, 15).forEach { m ->
                        ExecutingPillChip(label = if (m == 0) "Off" else "${m}m", selected = cooldownMin == m, onClick = { cooldownMin = m })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            allowIntentionalOpening = allowIntentional,
                            shortFormOnly = shortFormOnly,
                            customDelaySeconds = delaySec,
                            customAllowMinutes = allowMin,
                            cooldownMinutes = cooldownMin
                        )
                    )
                },
                shape = RoundedCornerShape(ExecutingRadii.pill)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreenTimeSection(
    insights: FocusScreenTimeInsights,
    onGrantUsageAccess: () -> Unit,
    onClearLocalStats: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var confirmClear by remember { mutableStateOf(false) }

    ExecutingCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Screen Time & App Limits",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                if (insights.hasUsageAccess || insights.mostUsedApps.isNotEmpty() || insights.totalInterventionsWeek > 0) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Clear Stats", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }

            if (!insights.hasUsageAccess) {
                Text(
                    text = "Usage Access is not granted. Enable Usage Access to read local foreground app duration and enforce daily limits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedButton(
                    onClick = onGrantUsageAccess,
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text("Grant Usage Access")
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScreenTimeStatTile("Screen Today", "${insights.todayScreenTimeMinutes}m", Modifier.weight(1f))
                    ScreenTimeStatTile("Focus Today", "${insights.todayFocusMinutes}m", Modifier.weight(1f))
                    val vsWeekText = when {
                        insights.weeklyDeltaPercent != null -> {
                            val sign = if (insights.weeklyDeltaPercent > 0) "+" else ""
                            "$sign${insights.weeklyDeltaPercent}%"
                        }
                        insights.yesterdayMinutes != null -> "${insights.yesterdayMinutes}m yest"
                        else -> "—"
                    }
                    ScreenTimeStatTile("vs 7d Avg", vsWeekText, Modifier.weight(1f))
                    ScreenTimeStatTile("Shield (7d)", "${insights.totalInterventionsWeek}", Modifier.weight(1f))
                }

                if (insights.categoryBreakdown.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        insights.categoryBreakdown.forEach { (cat, mins) ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.surfaceMuted
                            ) {
                                Text(
                                    text = "${cat.label} · ${mins}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (insights.mostUsedApps.isNotEmpty()) {
                    ExecutingHairlineDivider()
                    insights.mostUsedApps.take(6).forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FocusAppIconBox(item.packageName, sizeDp = 28.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.appLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val openMeta = if (item.maxDailyOpenings != null) {
                                        "${item.openCount}/${item.maxDailyOpenings} opens"
                                    } else {
                                        "${item.openCount} opens"
                                    }
                                    val limitMeta = if (item.limitMinutes != null) {
                                        " · ${item.remainingMinutes ?: 0}m left"
                                    } else {
                                        ""
                                    }
                                    val pausedMeta = if (item.isPaused) " · Paused" else ""
                                    Text(
                                        text = "$openMeta$limitMeta$pausedMeta",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.isOverLimit) colors.danger else colors.textSecondary
                                    )
                                }
                                Text(
                                    text = "${item.usedMinutes}m",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (item.isOverLimit) colors.danger else colors.textPrimary
                                )
                            }
                            if (item.limitMinutes != null) {
                                LinearProgressIndicator(
                                    progress = { item.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (item.isOverLimit) colors.danger else colors.accent,
                                    trackColor = colors.surfaceMuted
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No foreground app usage recorded yet today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Clear Distraction Statistics?", color = colors.textPrimary) },
            text = {
                Text(
                    "Clears locally stored daily usage logs and intervention history. Your Focus sessions and app limits are kept.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearLocalStats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ScreenTimeStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surfaceMuted
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
