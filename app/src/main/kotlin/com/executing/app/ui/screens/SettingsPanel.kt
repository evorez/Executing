@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.executing.app.ui.components.Chip
import com.executing.app.ui.components.EvoSheetDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.executing.app.core.AccentPresets
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.LocalDiagnostics
import com.executing.app.core.GlassIntensity
import com.executing.app.core.HomeWidgets
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.TimeLedger
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.security.PinHasher
import com.executing.app.ui.components.EvoButton
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.components.EvoLogoMark
import com.executing.app.ui.components.ExecutingWordmark
import com.executing.app.ui.components.SettingsChoiceRows
import com.executing.app.ui.components.SettingsLabel
import com.executing.app.ui.components.TextSizeControl
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalAppFontFamily
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

internal enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance & Themes"),
    FONT_STUDIO("Font Studio"),
    TEXT("Text size"),
    LAYOUT("Home & Layout"),
    NAVIGATION("Navigation & Effects"),
    TRACKER("Tracker defaults"),
    REMINDERS("Local reminders"),
    PRIVACY("Privacy & Security"),
    DATA("Your data"),
    ADVANCED("Advanced"),
    ABOUT("About EXECUTING"),
}

@Composable
fun SettingsPanel(
    settings: Settings,
    container: AppContainer,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    standalone: Boolean = false,
    initialPage: Int = SettingsPage.ROOT.ordinal,
    onPageChange: (Int) -> Unit = {},
    onTitleChange: (String?) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tokens = LocalExecutingTokens.current
    var page by rememberSaveable(initialPage) { mutableStateOf(initialPage) }
    val currentPage = SettingsPage.entries.getOrElse(page) { SettingsPage.ROOT }
    androidx.compose.runtime.LaunchedEffect(currentPage) {
        onTitleChange(currentPage.title)
    }
    val storedUi by container.uiSettings.settings.collectAsState(initial = null)
    val ui = storedUi ?: UiSettings()

    var morningText by rememberSaveable(settings.morningHour, settings.morningMinute) {
        mutableStateOf(formatReminderTime(settings.morningHour, settings.morningMinute))
    }
    var nightText by rememberSaveable(settings.nightHour, settings.nightMinute) {
        mutableStateOf(formatReminderTime(settings.nightHour, settings.nightMinute))
    }
    // Reminder times save themselves once they parse as a 24-hour time.
    LaunchedEffect(morningText) {
        val minutes = TimeLedger.parseMinutes(morningText) ?: return@LaunchedEffect
        val hour = minutes / 60
        val minute = minutes % 60
        if (hour != settings.morningHour || minute != settings.morningMinute) {
            container.settings.setMorningReminder(settings.morningReminderEnabled, hour, minute)
            container.reminderScheduler.schedule(container.settings.current())
        }
    }
    LaunchedEffect(nightText) {
        val minutes = TimeLedger.parseMinutes(nightText) ?: return@LaunchedEffect
        val hour = minutes / 60
        val minute = minutes % 60
        if (hour != settings.nightHour || minute != settings.nightMinute) {
            container.settings.setNightReminder(settings.nightReminderEnabled, hour, minute)
            container.reminderScheduler.schedule(container.settings.current())
        }
    }
    var waterGoalText by rememberSaveable(settings.waterGoal) { mutableStateOf(settings.waterGoal.toString()) }
    var sleepTargetText by rememberSaveable(settings.sleepTarget) { mutableStateOf(settings.sleepTarget.toString()) }
    // Auto-save: a valid number is written as soon as it is typed, so no Save button is needed.
    LaunchedEffect(waterGoalText) {
        waterGoalText.toIntOrNull()?.let { goal ->
            if (goal != settings.waterGoal) container.settings.setWaterGoal(goal)
        }
    }
    LaunchedEffect(sleepTargetText) {
        sleepTargetText.toDoubleOrNull()?.let { target ->
            if (target != settings.sleepTarget) container.settings.setSleepTarget(target)
        }
    }
    var showPinDialog by remember { mutableStateOf(false) }
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    fun updateUi(transform: (UiSettings) -> UiSettings) {
        scope.launch { container.uiSettings.update(transform) }
    }

    BackHandler(enabled = currentPage != SettingsPage.ROOT) {
        onPageChange(SettingsPage.ROOT.ordinal)
    }

    val contentModifier = if (standalone) {
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EvoTokens.ScreenPadding)
            .padding(top = EvoTokens.Space8, bottom = 120.dp)
    } else {
        modifier.fillMaxWidth()
    }

    Column(contentModifier) {
        if (!standalone) {
            Text(
                "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Personalization, tracker defaults, reminders, privacy and local data.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(16.dp))
        }

        when (currentPage) {
            SettingsPage.ROOT -> SettingsRoot(
                ui = ui,
                settings = settings,
                onOpen = { onPageChange(it.ordinal) },
                standalone = standalone,
                context = context,
            )
            SettingsPage.APPEARANCE -> SettingsDetailCard {
                SettingsLabel("Theme")
                SettingsChoiceRows(
                    values = UiTheme.choicesFor(ui.theme),
                    selected = ui.theme,
                    label = UiTheme::label,
                    onSelect = { theme -> updateUi { it.copy(theme = theme) } },
                )
                Spacer(Modifier.height(16.dp))
                AccentPicker(ui = ui, onUpdate = { next -> updateUi { next } })
                Spacer(Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(EvoTokens.ControlRadius),
                    color = tokens.cardElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, tokens.hairline),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "Make today count.",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = LocalAppFontFamily.current,
                            color = tokens.textPrimary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "A clear plan, consistently executed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                }
            }
            SettingsPage.FONT_STUDIO -> SettingsDetailCard {
                FontStudioContent(
                    ui = ui,
                    onUpdate = { next -> updateUi { next } },
                )
            }
            SettingsPage.TEXT -> SettingsDetailCard {
                TextSizeControl(
                    scale = ui.fontScale,
                    onScaleChange = { value -> updateUi { it.copy(fontScale = value) } },
                )
            }
            SettingsPage.LAYOUT -> SettingsDetailCard {
                SettingsSwitchRow(
                    title = "Two-page spread",
                    subtitle = "Side-by-side pages on landscape and tablets.",
                    checked = settings.spreadMode,
                    onCheckedChange = { scope.launch { container.settings.setSpreadMode(it) } },
                )
                Spacer(Modifier.height(16.dp))
                HomeLayoutContent(
                    ui = ui,
                    onUpdate = { next -> updateUi { next } },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "The habit list, mood row and mantra stay on Home so the core loop is never hidden. " +
                        "Floating navigation stays enabled on every main screen, including Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                )
            }
            SettingsPage.NAVIGATION -> SettingsDetailCard {
                NavigationEffectsContent(
                    ui = ui,
                    onUpdate = { next -> updateUi { next } },
                )
            }
            SettingsPage.TRACKER -> SettingsDetailCard {
                TrackerDefaultsContent(
                    settings = settings,
                    waterGoalText = waterGoalText,
                    onWaterGoalChange = { waterGoalText = it },
                    sleepTargetText = sleepTargetText,
                    onSleepTargetChange = { sleepTargetText = it },
                    onAutoMarkChange = { enabled ->
                        scope.launch { container.settings.setAutoMarkWaterHabit(enabled) }
                    },
                )
            }
            SettingsPage.REMINDERS -> SettingsDetailCard {
                ReminderSettingsContent(
                    settings = settings,
                    morningText = morningText,
                    onMorningChange = { morningText = it },
                    nightText = nightText,
                    onNightChange = { nightText = it },
                    onMorningToggle = { enabled ->
                        scope.launch {
                            val (hour, minute) = parseReminderTime(morningText, settings.morningHour, settings.morningMinute)
                            container.settings.setMorningReminder(enabled, hour, minute)
                            container.reminderScheduler.schedule(container.settings.current())
                            if (enabled) onRequestNotificationPermission()
                        }
                    },
                    onNightToggle = { enabled ->
                        scope.launch {
                            val (hour, minute) = parseReminderTime(nightText, settings.nightHour, settings.nightMinute)
                            container.settings.setNightReminder(enabled, hour, minute)
                            container.reminderScheduler.schedule(container.settings.current())
                            if (enabled) onRequestNotificationPermission()
                        }
                    },
                )
            }
            SettingsPage.PRIVACY -> SettingsDetailCard {
                PrivacySettingsContent(
                    settings = settings,
                    onAppLockChange = { enabled ->
                        if (enabled && settings.pinHash.isBlank()) {
                            showPinDialog = true
                            toast("Set a 4-digit PIN first.")
                        } else scope.launch { container.settings.setAppLockEnabled(enabled) }
                    },
                    onSecureFlagChange = { scope.launch { container.settings.setSecureFlag(it) } },
                    onSetPin = { showPinDialog = true },
                )
            }
            SettingsPage.DATA -> SettingsDetailCard {
                DataSettingsContent(onExport = onExport, onImport = onImport)
            }
            SettingsPage.ADVANCED -> AdvancedSettingsContent(
                settings = settings,
                onScaleChange = { scale -> scope.launch { container.settings.setMoodScale(scale) } },
                onLabelsChange = { labels ->
                    scope.launch { container.settings.setMoodLabelsJson(MoodLabels.encode(labels)) }
                },
            )
            SettingsPage.ABOUT -> AboutContent(context = context, showTitle = !standalone)
        }
    }

    if (showPinDialog) {
        PinSetupDialog(
            onDismiss = { showPinDialog = false },
            onSave = { pin ->
                scope.launch {
                    val (salt, hash) = withContext(Dispatchers.Default) { PinHasher.newCredentials(pin) }
                    container.settings.setPinCredentials(salt, hash)
                    container.settings.setAppLockEnabled(true)
                    showPinDialog = false
                    toast("PIN saved; app lock enabled.")
                }
            },
        )
    }
}

@Composable
private fun SettingsRoot(
    ui: UiSettings,
    settings: Settings,
    onOpen: (SettingsPage) -> Unit,
    standalone: Boolean,
    context: android.content.Context,
) {
    val reminderSummary = buildList {
        if (settings.morningReminderEnabled) add("Morning")
        if (settings.nightReminderEnabled) add("Night")
    }.ifEmpty { listOf("Off") }.joinToString(" · ")

    if (standalone) {
        Text(
            "Settings",
            style = MaterialTheme.typography.displaySmall,
            color = LocalExecutingTokens.current.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Make EXECUTING yours",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalExecutingTokens.current.textSecondary,
        )
        Spacer(Modifier.height(22.dp))
    }

    SettingsGroup("Personalization") {
        SettingsNavigationRow(
            icon = LucideIcons.Palette,
            title = "Appearance & Themes",
            subtitle = "${UiTheme.label(ui.theme)} · Red",
            onClick = { onOpen(SettingsPage.APPEARANCE) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.Type,
            title = "Font Studio",
            subtitle = "${AppFontStyle.shortLabel(ui.fontFamily)} · 5 bundled families",
            onClick = { onOpen(SettingsPage.FONT_STUDIO) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.Text,
            title = "Text size",
            subtitle = "${AppTextSize.percent(ui.fontScale)}% · ${AppFontStyle.shortLabel(ui.fontFamily)}",
            onClick = { onOpen(SettingsPage.TEXT) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.SlidersHorizontal,
            title = "Advanced",
            subtitle = "Mood scale · ${if (settings.moodScale == MoodScale.RAW_6) "6 levels" else "5 levels"}",
            onClick = { onOpen(SettingsPage.ADVANCED) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.Monitor,
            title = "Home & Layout",
            subtitle = "Floating tabs · " + if (settings.spreadMode) "Two-page spread" else "Single page",
            onClick = { onOpen(SettingsPage.LAYOUT) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.Sparkles,
            title = "Navigation & Effects",
            subtitle = "${GlassIntensity.label(ui.glassIntensity)} glass · " +
                if (ui.reduceMotion) "Reduced motion" else "Full motion",
            onClick = { onOpen(SettingsPage.NAVIGATION) },
        )
    }

    SettingsGroup("Tracker & Planning") {
        SettingsNavigationRow(
            icon = LucideIcons.Droplets,
            title = "Tracker defaults",
            subtitle = "Water ${settings.waterGoal} · Sleep ${settings.sleepTarget}h",
            onClick = { onOpen(SettingsPage.TRACKER) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.Timer,
            title = "Local reminders",
            subtitle = "$reminderSummary · ${formatReminderTime(settings.morningHour, settings.morningMinute)} / ${formatReminderTime(settings.nightHour, settings.nightMinute)}",
            onClick = { onOpen(SettingsPage.REMINDERS) },
        )
    }

    SettingsGroup("Privacy & Data") {
        SettingsNavigationRow(
            icon = LucideIcons.Shield,
            title = "Privacy & Security",
            subtitle = "${if (settings.appLockEnabled) "App lock on" else "App lock off"} · ${if (settings.secureFlag) "Screenshots blocked" else "Accept all"}",
            onClick = { onOpen(SettingsPage.PRIVACY) },
        )
        SettingsRowDivider()
        SettingsNavigationRow(
            icon = LucideIcons.Folder,
            title = "Your data",
            subtitle = "Backup file · Export or import",
            onClick = { onOpen(SettingsPage.DATA) },
        )
    }

    SettingsGroup("Info") {
        SettingsNavigationRow(
            icon = LucideIcons.Info,
            title = "About EXECUTING",
            subtitle = "Version ${appVersion(context)} · @Evorez",
            onClick = { onOpen(SettingsPage.ABOUT) },
        )
    }
}

/**
 * FONT-01: a live specimen for the five bundled families. The preview reads the same
 * CompositionLocals every screen reads, so what it shows is exactly what the app renders.
 */
@Composable
private fun FontStudioContent(
    ui: UiSettings,
    onUpdate: (UiSettings) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    SettingsLabel("Typeface")
    AppFontStyle.choices.chunked(2).forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { style ->
                Chip(
                    text = AppFontStyle.shortLabel(style),
                    selected = AppFontStyle.normalize(ui.fontFamily) == style,
                    onClick = { onUpdate(ui.copy(fontFamily = style)) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(16.dp))
    EvoCard {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Execute the day.",
                style = MaterialTheme.typography.displaySmall,
                fontFamily = LocalDisplayFontFamily.current,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "A clear plan, consistently executed. The quick brown fox jumps over the lazy dog.",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = LocalAppFontFamily.current,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "78% · 12 habits · 0123456789",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = LocalNumericFontFamily.current,
                color = tokens.accentText,
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Text(
        "All five families ship inside the APK under the SIL Open Font License 1.1. " +
            "Nothing is downloaded, and the choice is saved on this device.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )
}

/** THEME-01: the five 2.0 accents plus the classic swatches older installs may still use. */
@Composable
private fun AccentPicker(
    ui: UiSettings,
    onUpdate: (UiSettings) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    SettingsLabel("Accent")
    if (ui.theme == UiTheme.EVOREZ_DARK) {
        Text(
            "Evorez Dark keeps its signature red. Pick another theme to use an accent.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(8.dp))
    }
    AccentSwatchRow(
        accents = AccentPresets.featured,
        selectedArgb = ui.accentArgb,
        onSelect = { argb -> onUpdate(ui.copy(accentArgb = argb)) },
    )
    Spacer(Modifier.height(14.dp))
    SettingsLabel("Classic accents")
    AccentSwatchRow(
        accents = AccentPresets.classic,
        selectedArgb = ui.accentArgb,
        onSelect = { argb -> onUpdate(ui.copy(accentArgb = argb)) },
    )
}

@Composable
private fun AccentSwatchRow(
    accents: List<Pair<String, Long>>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    accents.chunked(6).forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { (name, argb) ->
                val selected = argb == selectedArgb
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(androidx.compose.ui.graphics.Color(argb))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) tokens.textPrimary else tokens.hairline,
                            shape = CircleShape,
                        )
                        .clickable(role = Role.Button) { onSelect(argb) }
                        .semantics { contentDescription = "Accent $name" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            LucideIcons.Check,
                            contentDescription = null,
                            tint = if (argb == 0xFFE7EAEE) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** HOME-01: reorder and hide the dashboard widgets; order and visibility are the only writes. */
@Composable
private fun HomeLayoutContent(
    ui: UiSettings,
    onUpdate: (UiSettings) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val order = HomeWidgets.decodeOrder(ui.homeWidgetOrder)
    val hidden = HomeWidgets.decodeHidden(ui.homeHiddenWidgets)
    SettingsLabel("Home widgets")
    order.forEachIndexed { index, id ->
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                HomeWidgets.label(id),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    onUpdate(
                        ui.copy(
                            homeWidgetOrder = HomeWidgets.encodeOrder(
                                HomeWidgets.moved(order, index, index - 1),
                            ),
                        ),
                    )
                },
                enabled = index > 0,
            ) {
                Icon(
                    LucideIcons.ChevronLeft,
                    contentDescription = "Move ${HomeWidgets.label(id)} up",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = {
                    onUpdate(
                        ui.copy(
                            homeWidgetOrder = HomeWidgets.encodeOrder(
                                HomeWidgets.moved(order, index, index + 1),
                            ),
                        ),
                    )
                },
                enabled = index < order.lastIndex,
            ) {
                Icon(
                    LucideIcons.ChevronRight,
                    contentDescription = "Move ${HomeWidgets.label(id)} down",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Switch(
                checked = id !in hidden,
                onCheckedChange = { visible ->
                    val next = if (visible) hidden - id else hidden + id
                    onUpdate(ui.copy(homeHiddenWidgets = HomeWidgets.encodeHidden(next)))
                },
            )
        }
    }
}

/** NAV-01 + PERF-01: the user-facing switches for the glass, motion and refresh behaviour. */
@Composable
private fun NavigationEffectsContent(
    ui: UiSettings,
    onUpdate: (UiSettings) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    SettingsLabel("Glass intensity")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassIntensity.choices.forEach { intensity ->
            Chip(
                text = GlassIntensity.label(intensity),
                selected = ui.glassIntensity == intensity,
                onClick = { onUpdate(ui.copy(glassIntensity = intensity)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "Full samples and blurs the page behind the floating navigation. Subtle halves the blur; " +
            "Off draws a quiet opaque capsule and skips sampling entirely.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )
    Spacer(Modifier.height(12.dp))
    SettingsSwitchRow(
        title = "Haptic ticks",
        subtitle = "A light tick when a tab selection commits.",
        checked = ui.navHaptics,
        onCheckedChange = { enabled -> onUpdate(ui.copy(navHaptics = enabled)) },
    )
    SettingsSwitchRow(
        title = "Reduce motion",
        subtitle = "Minimise non-essential animation, on top of the system setting.",
        checked = ui.reduceMotion,
        onCheckedChange = { enabled -> onUpdate(ui.copy(reduceMotion = enabled)) },
    )
    SettingsSwitchRow(
        title = "High refresh rate",
        subtitle = "Use 90/120Hz displays while the navigation lens is moving.",
        checked = ui.highRefreshRate,
        onCheckedChange = { enabled -> onUpdate(ui.copy(highRefreshRate = enabled)) },
    )
    Spacer(Modifier.height(10.dp))
    Text(
        "Drag the lens to preview: the selection commits once, when you let go.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Text(
        title.uppercase(Locale.US),
        style = MaterialTheme.typography.labelMedium,
        color = tokens.textMuted,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
    EvoCard(contentPadding = 0.dp) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 70.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(tokens.cardElevated, androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            LucideIcons.ChevronRight,
            contentDescription = null,
            tint = tokens.textMuted,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 67.dp)
            .height(1.dp)
            .background(LocalExecutingTokens.current.hairline),
    )
}

@Composable
private fun SettingsDetailCard(content: @Composable ColumnScope.() -> Unit) {
    EvoCard {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * The mood scale is a raw configuration, so it lives only here, under Advanced: five levels by
 * default, six when the extra level is wanted, with its own editable labels.
 */
@Composable
private fun AdvancedSettingsContent(
    settings: Settings,
    onScaleChange: (String) -> Unit,
    onLabelsChange: (com.executing.app.core.MoodLabelSet) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    var showLabels by rememberSaveable { mutableStateOf(false) }
    SettingsLabel("Mood scale")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(
            text = "5 levels",
            selected = settings.moodScale != MoodScale.RAW_6,
            onClick = { onScaleChange(MoodScale.CLEAN_5) },
            modifier = Modifier.weight(1f),
        )
        Chip(
            text = "6 levels",
            selected = settings.moodScale == MoodScale.RAW_6,
            onClick = { onScaleChange(MoodScale.RAW_6) },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "Saved immediately. The Today mood row, the charts and the calendar all follow this choice.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )
    Spacer(Modifier.height(12.dp))
    EvoButton(
        text = "Edit mood labels",
        onClick = { showLabels = true },
        modifier = Modifier.fillMaxWidth(),
    )
    if (showLabels) {
        MoodLabelsDialog(
            initial = MoodLabels.decode(settings.moodLabelsJson),
            onDismiss = { showLabels = false },
            onSave = { labels ->
                onLabelsChange(labels)
                showLabels = false
            },
        )
    }
}

@Composable
private fun TrackerDefaultsContent(
    settings: Settings,
    waterGoalText: String,
    onWaterGoalChange: (String) -> Unit,
    sleepTargetText: String,
    onSleepTargetChange: (String) -> Unit,
    onAutoMarkChange: (Boolean) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = waterGoalText,
            onValueChange = { onWaterGoalChange(it.filter(Char::isDigit)) },
            label = { Text("Water goal") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = sleepTargetText,
            onValueChange = onSleepTargetChange,
            label = { Text("Sleep target h") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(8.dp))
    SettingsSwitchRow(
        title = "Auto-mark Drink Water habit",
        subtitle = "Marks the habit when the daily goal is reached.",
        checked = settings.autoMarkWaterHabit,
        onCheckedChange = onAutoMarkChange,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        "Every change here saves immediately.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )
}

@Composable
private fun ReminderSettingsContent(
    settings: Settings,
    morningText: String,
    onMorningChange: (String) -> Unit,
    nightText: String,
    onNightChange: (String) -> Unit,
    onMorningToggle: (Boolean) -> Unit,
    onNightToggle: (Boolean) -> Unit,
) {
    SettingsSwitchRow(
        title = "Morning plan",
        subtitle = "A local reminder to set the day's plan.",
        checked = settings.morningReminderEnabled,
        onCheckedChange = onMorningToggle,
    )
    SettingsSwitchRow(
        title = "Night check-in",
        subtitle = "A local reminder to close the day.",
        checked = settings.nightReminderEnabled,
        onCheckedChange = onNightToggle,
    )
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = morningText,
            onValueChange = onMorningChange,
            label = { Text("Morning HH:mm") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = nightText,
            onValueChange = onNightChange,
            label = { Text("Night HH:mm") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Times save as soon as they are a valid 24-hour HH:mm.",
        style = MaterialTheme.typography.bodySmall,
        color = LocalExecutingTokens.current.textMuted,
    )
}

@Composable
private fun PrivacySettingsContent(
    settings: Settings,
    onAppLockChange: (Boolean) -> Unit,
    onSecureFlagChange: (Boolean) -> Unit,
    onSetPin: () -> Unit,
) {
    SettingsSwitchRow(
        title = "App lock",
        subtitle = "Require a 4-digit PIN or device credential. It re-locks when the app leaves the foreground.",
        checked = settings.appLockEnabled,
        onCheckedChange = onAppLockChange,
    )
    SettingsSwitchRow(
        title = "Hide from screenshots",
        subtitle = "Also hides the app from the recent-apps screen.",
        checked = settings.secureFlag,
        onCheckedChange = onSecureFlagChange,
    )
    Spacer(Modifier.height(10.dp))
    EvoButton(text = "Set / change 4-digit PIN", onClick = onSetPin, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun DataSettingsContent(onExport: () -> Unit, onImport: () -> Unit) {
    val tokens = LocalExecutingTokens.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EvoButton(text = "Export backup", onClick = onExport, modifier = Modifier.weight(1f))
        EvoButton(text = "Import backup", onClick = onImport, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Everything stays on this device. No account, no network, no ads, no analytics, and your backups stay under your control.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textSecondary,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Backup format v${com.executing.app.core.BackupCodec.SCHEMA_VERSION}. Importing never overwrites silently: " +
            "the whole ledger is replaced by the file, and a file from a newer app version is refused.",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textMuted,
    )
}

@Composable
private fun AboutContent(
    context: android.content.Context,
    showTitle: Boolean,
) {
    val tokens = LocalExecutingTokens.current
    var diagnostics by remember { mutableStateOf(LocalDiagnostics.snapshot()) }
    val versionName = remember(context) { appVersion(context) }
    val versionCode = remember(context) { appVersionCode(context) }

    Column(Modifier.fillMaxWidth()) {
        if (showTitle) {
            Text(
                "About EXECUTING",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(16.dp))
        }
        EvoLogoMark(Modifier.size(88.dp, 62.dp))
        Spacer(Modifier.height(12.dp))
        ExecutingWordmark()
        Spacer(Modifier.height(8.dp))
        Text(
            "Version $versionName ($versionCode)",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "${context.packageName} · @Evorez",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
        )

        Spacer(Modifier.height(24.dp))
        EvoCard(contentPadding = 0.dp) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        openReleases(context)
                    }
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(
                            tokens.cardElevated,
                            androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        LucideIcons.RotateCcw,
                        contentDescription = null,
                        tint = tokens.accentText,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Check for updates",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Installed v$versionName ($versionCode) · GitHub Releases",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    LucideIcons.ChevronRight,
                    contentDescription = null,
                    tint = tokens.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Diagnostics",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(10.dp))
        EvoCard {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Error log · ${diagnostics.caughtCount} caught " +
                        "${if (diagnostics.caughtCount == 1) "exception" else "exceptions"} (last 50)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (diagnostics.latestFatal == null) {
                        "No fatal crashes recorded"
                    } else {
                        "Latest crash: ${diagnostics.latestFatal?.message}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (diagnostics.latestFatal == null) tokens.success else tokens.danger,
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(tokens.hairline),
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EvoButton(
                        text = "Copy log",
                        onClick = {
                            copyDiagnostic(context, "EXECUTING log", diagnostics.logText)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    EvoButton(
                        text = "Copy crash",
                        onClick = {
                            copyDiagnostic(context, "EXECUTING crash", diagnostics.crashText)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    EvoButton(
                        text = "Clear",
                        onClick = {
                            LocalDiagnostics.clear()
                            diagnostics = LocalDiagnostics.snapshot()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Type: Space Grotesk, Inter, Patrick Hand, Source Serif 4, IBM Plex Mono and Manrope " +
                "(SIL Open Font License 1.1); Lucide icons (ISC).",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "No account, no network, no ads and no analytics. " +
                "Update checks open GitHub Releases in your browser.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
        )
    }
}

private fun openReleases(context: android.content.Context) {
    val result = runCatching {
        context.startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/evorez/Executing/releases/latest"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
    if (result.isFailure) {
        LocalDiagnostics.caught("Could not open GitHub Releases", result.exceptionOrNull())
        Toast.makeText(context, "No browser is available to open GitHub Releases.", Toast.LENGTH_LONG).show()
    }
}

private fun copyDiagnostic(context: android.content.Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(
        context,
        if (clipboard == null) "Clipboard unavailable" else "$label copied",
        Toast.LENGTH_SHORT,
    ).show()
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun appVersion(context: android.content.Context): String =
    runCatching {
        val manager = context.packageManager
        if (Build.VERSION.SDK_INT >= 33) {
            manager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0)).versionName
        } else {
            @Suppress("DEPRECATION")
            manager.getPackageInfo(context.packageName, 0).versionName
        }
    }.getOrNull() ?: "unknown"

private fun appVersionCode(context: android.content.Context): Long =
    runCatching {
        val manager = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            manager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            manager.getPackageInfo(context.packageName, 0)
        }
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }.getOrDefault(0L)

@Composable
private fun PinSetupDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var first by rememberSaveable { mutableStateOf("") }
    var second by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set 4-digit PIN") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = first,
                    onValueChange = { first = it.filter(Char::isDigit).take(4) },
                    label = { Text("PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = second,
                    onValueChange = { second = it.filter(Char::isDigit).take(4) },
                    label = { Text("Confirm PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error.isNotBlank()) {
                    Text(
                        error,
                        color = LocalExecutingTokens.current.danger,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    !PinHasher.isValidPin(first) -> error = "Enter exactly four digits."
                    first != second -> error = "PINs do not match."
                    else -> onSave(first)
                }
            }) { Text("Save PIN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatReminderTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

private fun parseReminderTime(value: String, fallbackHour: Int, fallbackMinute: Int): Pair<Int, Int> {
    val minutes = TimeLedger.parseMinutes(value) ?: return fallbackHour to fallbackMinute
    return minutes / 60 to minutes % 60
}
