package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import `in`.evorez.executing.domain.model.AppEdition
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.PremiumPlanCatalog
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTourSheet
import `in`.evorez.executing.ui.components.premium.ExecutingMonogramMark
import `in`.evorez.executing.ui.components.pressScale
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAccountCloudBackup: () -> Unit = {},
    onOpenPrivacySecurity: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenTemplates: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {},
    onOpenHomescreenWidgets: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    onOpenMarkdownExport: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val bottomClearance = LocalExecutingBottomClearance.current
    var showFeatureTourSheet by remember { mutableStateOf(false) }
    var showInterfacePrefs by remember { mutableStateOf(false) }
    var showMoreBehaviorPrefs by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Settings",
            onBack = onBack
        )

        val densityTokens = ExecutingTheme.density
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = densityTokens.horizontalMargin,
                end = densityTokens.horizontalMargin,
                top = 8.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
        ) {
            item(key = "profile_rank_badge_strip") {
                val p4 = LocalPhase4Actions.current
                ProfileFeaturedBadgeStrip(
                    highestRank = p4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = p4?.featuredBadgeRank,
                    maxAuraActive = p4?.isMaxAuraActive == true,
                    onClick = onOpenRanksAndRewards
                )
            }

            item(key = "account_membership_group") {
                val summary = remember {
                    PremiumPlanCatalog.resolveMembershipSummary(
                        entitlementState = EntitlementState(),
                        billingAvailable = false
                    )
                }
                SettingsGroupLabel("ACCOUNT & MEMBERSHIP")
                Spacer(modifier = Modifier.height(6.dp))
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.AutoAwesome,
                        leadingContent = { ExecutingMonogramMark(size = 22.dp) },
                        title = "Executing Premium",
                        value = summary.commercialTier.displayName,
                        onClick = {
                            haptics.buttonPress()
                            onOpenPremiumPlans()
                        }
                    )
                }
            }

            item(key = "appearance_group") {
                SettingsGroupLabel("APPEARANCE")
                Spacer(modifier = Modifier.height(6.dp))
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance",
                        value = if (settings.widgetCustomizationEnabled) "Widgets On" else "Widgets Off",
                        onClick = {
                            haptics.buttonPress()
                            onOpenAppearance()
                        }
                    )
                    ExecutingHairlineDivider(indentStart = 34.dp)
                    SettingsNavRow(
                        icon = Icons.Outlined.FontDownload,
                        title = "Fonts",
                        onClick = {
                            haptics.buttonPress()
                            onOpenFontStudio()
                        }
                    )
                    ExecutingHairlineDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Widgets,
                        title = "Homescreen Widgets",
                        value = "Gallery & Pins",
                        onClick = {
                            haptics.buttonPress()
                            onOpenHomescreenWidgets()
                        }
                    )
                    ExecutingHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                haptics.buttonPress()
                                showInterfacePrefs = !showInterfacePrefs
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_interface_smart_prompts),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (settings.liteMode) "Lite Mode on" else "Tab labels, greetings & evening prompt",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = if (showInterfacePrefs) "Hide" else "Customize",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                    AnimatedVisibility(visible = showInterfacePrefs) {
                        Column {
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Lite Mode",
                                checked = settings.liteMode
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(liteMode = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Tab Labels",
                                checked = settings.showNavLabels
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showNavLabels = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Auto-hide Bar on Scroll",
                                checked = settings.autoHideNavOnScroll
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(autoHideNavOnScroll = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Home Greetings",
                                checked = settings.showGreetings
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showGreetings = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Smart Next Action",
                                checked = settings.showSmartNextAction
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showSmartNextAction = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Day Closing Suggestions",
                                checked = settings.showDayClosingPrompt
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showDayClosingPrompt = v) }
                            }
                            if (settings.showDayClosingPrompt) {
                                ExecutingHairlineDivider()
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(stringResource(R.string.ui_day_closing_prompt_time),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            18 * 60 to "6 PM",
                                            19 * 60 to "7 PM",
                                            20 * 60 to "8 PM",
                                            21 * 60 to "9 PM",
                                            22 * 60 to "10 PM"
                                        ).forEach { (mins, label) ->
                                            `in`.evorez.executing.ui.components.ExecutingPillChip(
                                                label = label,
                                                selected = settings.dayClosingReminderMinutes == mins,
                                                onClick = {
                                                    haptics.segmentSwitch()
                                                    onUpdateSettings { it.copy(dayClosingReminderMinutes = mins) }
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

            item(key = "notifications_group") {
                SettingsGroupLabel("NOTIFICATIONS")
                Spacer(modifier = Modifier.height(6.dp))
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications & Reminders",
                        value = if (settings.notificationsEnabled) "On" else "Off",
                        onClick = {
                            haptics.buttonPress()
                            onOpenNotifications()
                        }
                    )
                }
            }

            item(key = "focus_and_behavior_group") {
                var pomoDraft by remember(settings.defaultPomodoroWorkMin) {
                    mutableFloatStateOf(settings.defaultPomodoroWorkMin.toFloat())
                }
                SettingsGroupLabel("FOCUS & BEHAVIOR")
                Spacer(modifier = Modifier.height(6.dp))
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    SliderRowHeader("Focus Block", "${pomoDraft.roundToInt()} min")
                    Slider(
                        value = pomoDraft,
                        onValueChange = { v ->
                            if (v.roundToInt() != pomoDraft.roundToInt()) {
                                haptics.sliderDetent()
                            }
                            pomoDraft = v
                        },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(defaultPomodoroWorkMin = pomoDraft.roundToInt()) }
                        },
                        valueRange = 15f..60f,
                        steps = 8,
                        modifier = Modifier.height(34.dp)
                    )
                    ExecutingHairlineDivider()
                    SettingsSwitchRow(
                        title = "Discipline Mode",
                        checked = settings.disciplineModeEnabled
                    ) { v ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(disciplineModeEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow(
                        title = "Sound Effects",
                        checked = settings.focusSoundEnabled
                    ) { v ->
                        if (v) haptics.updateConfig(settings.hapticsEnabled, if (settings.hapticsEnabled) HapticIntensity.STANDARD else HapticIntensity.OFF, true)
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(focusSoundEnabled = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsSwitchRow(
                        title = "Show Focus Tab in Navbar",
                        checked = settings.focusShowInNavbar
                    ) { v ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(focusShowInNavbar = v) }
                    }
                    ExecutingHairlineDivider()
                    var dailyGoalDraft by remember(settings.focusDailyGoalMinutes) {
                        mutableFloatStateOf(settings.focusDailyGoalMinutes.toFloat())
                    }
                    SliderRowHeader("Daily Focus Target", "${dailyGoalDraft.roundToInt()} min")
                    Slider(
                        value = dailyGoalDraft,
                        onValueChange = { v ->
                            if (v.roundToInt() != dailyGoalDraft.roundToInt()) {
                                haptics.sliderDetent()
                            }
                            dailyGoalDraft = v
                        },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(focusDailyGoalMinutes = dailyGoalDraft.roundToInt()) }
                        },
                        valueRange = 30f..240f,
                        steps = 6,
                        modifier = Modifier.height(34.dp)
                    )
                    ExecutingHairlineDivider()
                    SettingsSwitchRow(
                        title = "Hide Focus Target on Lockscreen",
                        checked = settings.hideNotificationContent
                    ) { v ->
                        haptics.buttonPress()
                        onUpdateSettings { it.copy(hideNotificationContent = v) }
                    }
                    ExecutingHairlineDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.Timer,
                        title = "Focus & Distraction Shield",
                        value = if (settings.activeFocusRunning) "Active" else "Open",
                        onClick = {
                            haptics.buttonPress()
                            onOpenFocus()
                        }
                    )
                    ExecutingHairlineDivider()
                    SettingsNavRow(
                        icon = Icons.Outlined.ViewModule,
                        title = "Templates",
                        onClick = {
                            haptics.buttonPress()
                            onOpenTemplates()
                        }
                    )
                    ExecutingHairlineDivider()
                    val settingsPhase4 = LocalPhase4Actions.current
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "EXECUTING Library",
                        value = "Books",
                        onClick = {
                            haptics.buttonPress()
                            settingsPhase4?.openLibrary?.invoke()
                        }
                    )
                    ExecutingHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                haptics.buttonPress()
                                showMoreBehaviorPrefs = !showMoreBehaviorPrefs
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_more_behavior_defaults),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_haptics_quotes_week_start_water_cup_feed_guard),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = if (showMoreBehaviorPrefs) "Hide" else "Expand",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                    AnimatedVisibility(visible = showMoreBehaviorPrefs) {
                        Column {
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Experimental Short-Form Feed Guard",
                                checked = settings.focusShortFormGuardEnabled
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(focusShortFormGuardEnabled = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Haptics",
                                checked = settings.hapticsEnabled
                            ) { enabled ->
                                onUpdateSettings {
                                    it.copy(
                                        hapticsEnabled = enabled,
                                        hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                                    )
                                }
                                if (enabled) {
                                    haptics.updateConfig(true, HapticIntensity.STANDARD)
                                    haptics.buttonPress()
                                }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Welcome Back Check-in",
                                checked = settings.welcomeBackEnabled
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(welcomeBackEnabled = v) }
                            }
                            ExecutingHairlineDivider()
                            SettingsSwitchRow(
                                title = "Daily Motivational Quotes",
                                checked = settings.showDailyQuotes
                            ) { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(showDailyQuotes = v) }
                            }
                            ExecutingHairlineDivider()
                            var showSavedQuotesSheet by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.buttonPress()
                                        showSavedQuotesSheet = true
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ui_saved_quotes),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${`in`.evorez.executing.domain.engine.DailyQuoteCatalog.resolveFavoriteQuotes(settings.favoriteQuoteIds).size} saved",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.textTertiary
                                )
                            }
                            if (showSavedQuotesSheet) {
                                `in`.evorez.executing.ui.components.SavedQuotesSheet(
                                    favoriteQuoteIds = settings.favoriteQuoteIds,
                                    onRemoveFavorite = { quoteId ->
                                        onUpdateSettings { cur ->
                                            cur.copy(favoriteQuoteIds = `in`.evorez.executing.domain.engine.DailyQuoteCatalog.removeFavoriteIds(cur.favoriteQuoteIds, quoteId))
                                        }
                                    },
                                    onDismiss = { showSavedQuotesSheet = false }
                                )
                            }
                            ExecutingHairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.ui_week_starts_on),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1 to "Mon", 7 to "Sun", 0 to "Auto").forEach { (dayVal, label) ->
                                        val selected = settings.weekStartDay == dayVal
                                        `in`.evorez.executing.ui.components.ExecutingPillChip(
                                            label = label,
                                            selected = selected,
                                            onClick = {
                                                haptics.segmentSwitch()
                                                onUpdateSettings { it.copy(weekStartDay = dayVal) }
                                            }
                                        )
                                    }
                                }
                            }
                            ExecutingHairlineDivider()
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(stringResource(R.string.ui_water_cup_size),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(200, 250, 300, 350, 500).forEach { ml ->
                                        `in`.evorez.executing.ui.components.ExecutingPillChip(
                                            label = "${ml}ml",
                                            selected = settings.waterCupSizeMl == ml,
                                            onClick = {
                                                haptics.segmentSwitch()
                                                onUpdateSettings { it.copy(waterCupSizeMl = ml) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "data_and_backup_group") {
                SettingsGroupLabel("ACCOUNT, DATA & BACKUP")
                Spacer(modifier = Modifier.height(6.dp))
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.CloudQueue,
                        title = "Account & Cloud Backup",
                        value = settings.cloudAccountV1.signedInEmail.ifBlank { "Sign in" },
                        onClick = {
                            haptics.buttonPress()
                            onOpenAccountCloudBackup()
                        }
                    )
                    ExecutingHairlineDivider(indentStart = 34.dp)
                    SettingsNavRow(
                        icon = Icons.Outlined.Backup,
                        title = "Backup & Restore",
                        onClick = {
                            haptics.buttonPress()
                            onOpenBackupRestore()
                        }
                    )
                    ExecutingHairlineDivider(indentStart = 34.dp)
                    SettingsNavRow(
                        icon = Icons.Outlined.Description,
                        title = "Markdown & Obsidian Export",
                        value = if (settings.markdownAutoExportEnabled) "Auto" else null,
                        onClick = {
                            haptics.buttonPress()
                            onOpenMarkdownExport()
                        }
                    )
                    ExecutingHairlineDivider(indentStart = 34.dp)
                    SettingsNavRow(
                        icon = Icons.Outlined.Lock,
                        title = "Privacy & Security",
                        onClick = {
                            haptics.buttonPress()
                            onOpenPrivacySecurity()
                        }
                    )
                }
            }

            item(key = "about_and_extras_group") {
                SettingsGroupLabel("ABOUT")
                Spacer(modifier = Modifier.height(6.dp))
                ExecutingCard(customPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = "About",
                        onClick = {
                            haptics.buttonPress()
                            onOpenAbout()
                        }
                    )
                    ExecutingHairlineDivider(indentStart = 34.dp)
                    SettingsNavRow(
                        icon = Icons.Outlined.EmojiEvents,
                        title = "Ranks & Rewards",
                        onClick = {
                            haptics.buttonPress()
                            onOpenRanksAndRewards()
                        }
                    )
                    ExecutingHairlineDivider(indentStart = 34.dp)
                    SettingsNavRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Feature Tour & Interactive Demos",
                        value = "10 demos",
                        onClick = {
                            haptics.buttonPress()
                            showFeatureTourSheet = true
                        }
                    )
                }
            }
        }
    }

    if (showFeatureTourSheet) {
        FeatureDiscoveryTourSheet(
            onDismiss = { showFeatureTourSheet = false }
        )
    }
}

/**
 * Group heading, and the one place Settings can carry an edition's identity without rearranging a
 * single row. Four structural treatments, not four colours:
 *
 *  CLASSIC  a small accent dot, then quiet uppercase — a section break, not a title
 *  VERTEX   a solid accent bar with the label, then the rule continues to the edge (instrument panel)
 *  NEON     a tinted pill chip that glows in the accent
 *  AURA     wide-tracked light uppercase sitting on a hairline rule (editorial masthead)
 *
 * Every edition that is not one of those four falls through to the original treatment, untouched.
 */
@Composable
private fun SettingsGroupLabel(title: String) {
    val colors = ExecutingTheme.colors
    val base = MaterialTheme.typography.labelSmall
    when (ExecutingTheme.settings.appEdition) {
        AppEdition.CLASSIC -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(4.dp)
                    .background(colors.accent, RoundedCornerShape(999.dp))
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = title.uppercase(),
                style = base.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp),
                color = colors.textTertiary
            )
        }

        AppEdition.VERTEX -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(12.dp)
                    .background(colors.accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = base.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
                color = colors.textPrimary
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(colors.borderSubtle)
            )
        }

        AppEdition.NEON -> Row(modifier = Modifier.padding(horizontal = 4.dp)) {
            Box(
                Modifier
                    .background(colors.accent.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = title.uppercase(),
                    style = base.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp),
                    color = colors.accent
                )
            }
        }

        AppEdition.AURA -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = base.copy(fontWeight = FontWeight.Light, letterSpacing = 2.4.sp),
                color = colors.textSecondary
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.borderSubtle)
            )
        }

        else -> Text(
            text = title,
            style = base.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.9.sp),
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun SliderRowHeader(title: String, value: String) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = colors.accent
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    value: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingBadge: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val edition = ExecutingTheme.settings.appEdition
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // Icon treatment is where a settings row shows which theme it belongs to. Vertex frames the
    // glyph in a square hairline cell, Neon floats it in an accent-tinted capsule, Aura drops the
    // container entirely and lets the glyph sit light on the surface. Everything else keeps the
    // original icon.
    val iconFrame: Modifier? = when (edition) {
        AppEdition.VERTEX -> Modifier
            .size(30.dp)
            .background(colors.surfaceMuted)
            .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(0.dp))
        AppEdition.NEON -> Modifier
            .size(30.dp)
            .background(colors.accent.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
        else -> null
    }
    val glyphTint = when (edition) {
        AppEdition.VERTEX, AppEdition.NEON, AppEdition.AURA -> colors.accent
        else -> colors.textSecondary
    }
    val glyphSize = when (edition) {
        AppEdition.AURA -> 18.dp
        else -> 20.dp
    }
    val leadingGap = when (edition) {
        AppEdition.VERTEX -> 12.dp
        AppEdition.AURA -> 16.dp
        else -> 14.dp
    }
    val rowVerticalPad = when (edition) {
        AppEdition.AURA -> 12.dp
        else -> 10.dp
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, targetScale = 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(vertical = rowVerticalPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingContent != null) {
            leadingContent()
        } else {
            val glyph = @Composable {
                Icon(icon, contentDescription = null, tint = glyphTint, modifier = Modifier.size(glyphSize))
            }
            if (iconFrame != null) {
                Box(modifier = iconFrame, contentAlignment = Alignment.Center) { glyph() }
            } else {
                glyph()
            }
        }
        Spacer(modifier = Modifier.width(leadingGap))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = if (edition == AppEdition.AURA) 0.3.sp else 0.sp
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingBadge != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingBadge()
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (edition == AppEdition.NEON || edition == AppEdition.VERTEX) {
                colors.accent.copy(alpha = 0.8f)
            } else {
                colors.textSecondary
            },
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = if (subtitle.isNullOrBlank()) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceRecessed,
                uncheckedBorderColor = colors.border
            )
        )
    }
}
