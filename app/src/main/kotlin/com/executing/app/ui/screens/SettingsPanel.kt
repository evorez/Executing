@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.executing.app.core.AppFontStyle
import com.executing.app.core.AppTextSize
import com.executing.app.core.GlassQuality
import com.executing.app.core.ThemeMode
import com.executing.app.core.TimeLedger
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.security.PinHasher
import com.executing.app.ui.components.Chip
import com.executing.app.ui.components.EvoButton
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.components.EvoLogoMark
import com.executing.app.ui.components.SectionTitle
import com.executing.app.ui.theme.LocalAppFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsPanel(
    settings: Settings,
    container: AppContainer,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tokens = LocalExecutingTokens.current
    var morningText by rememberSaveable(settings.morningHour, settings.morningMinute) {
        mutableStateOf(formatReminderTime(settings.morningHour, settings.morningMinute))
    }
    var nightText by rememberSaveable(settings.nightHour, settings.nightMinute) {
        mutableStateOf(formatReminderTime(settings.nightHour, settings.nightMinute))
    }
    var waterGoalText by rememberSaveable(settings.waterGoal) { mutableStateOf(settings.waterGoal.toString()) }
    var sleepTargetText by rememberSaveable(settings.sleepTarget) { mutableStateOf(settings.sleepTarget.toString()) }
    var showPinDialog by remember { mutableStateOf(false) }
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    EvoCard(modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EvoLogoMark(Modifier.size(42.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary,
                    )
                    Text(
                        "Tracker defaults, reminders, privacy and local data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            AppearanceFolder(settings = settings, container = container)
            SettingsDivider()

            SectionTitle("Tracker defaults")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = waterGoalText,
                    onValueChange = { waterGoalText = it.filter(Char::isDigit) },
                    label = { Text("Water goal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = sleepTargetText,
                    onValueChange = { sleepTargetText = it },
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
                onCheckedChange = { scope.launch { container.settings.setAutoMarkWaterHabit(it) } },
            )
            Spacer(Modifier.height(10.dp))
            EvoButton(
                text = "Save tracker defaults",
                onClick = {
                    val goal = waterGoalText.toIntOrNull()
                    val target = sleepTargetText.toDoubleOrNull()
                    if (goal == null || target == null) {
                        toast("Enter a whole-number water goal and a numeric sleep target.")
                    } else scope.launch {
                        container.settings.setWaterGoal(goal)
                        container.settings.setSleepTarget(target)
                        toast("Tracker defaults saved.")
                    }
                },
                primary = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SettingsDivider()

            SectionTitle("Local reminders")
            Spacer(Modifier.height(10.dp))
            SettingsSwitchRow(
                title = "Morning plan",
                subtitle = "A local reminder to set the day's plan.",
                checked = settings.morningReminderEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        val (hour, minute) = parseReminderTime(morningText, settings.morningHour, settings.morningMinute)
                        container.settings.setMorningReminder(enabled, hour, minute)
                        container.reminderScheduler.schedule(container.settings.current())
                        if (enabled) onRequestNotificationPermission()
                    }
                },
            )
            SettingsSwitchRow(
                title = "Night check-in",
                subtitle = "A local reminder to close the day.",
                checked = settings.nightReminderEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        val (hour, minute) = parseReminderTime(nightText, settings.nightHour, settings.nightMinute)
                        container.settings.setNightReminder(enabled, hour, minute)
                        container.reminderScheduler.schedule(container.settings.current())
                        if (enabled) onRequestNotificationPermission()
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = morningText,
                    onValueChange = { morningText = it },
                    label = { Text("Morning HH:mm") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = nightText,
                    onValueChange = { nightText = it },
                    label = { Text("Night HH:mm") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            EvoButton(
                text = "Save reminder times",
                onClick = {
                    val morning = TimeLedger.parseMinutes(morningText)
                    val night = TimeLedger.parseMinutes(nightText)
                    if (morning == null || night == null) {
                        toast("Reminder times must be 24-hour HH:mm.")
                    } else scope.launch {
                        container.settings.setMorningReminder(settings.morningReminderEnabled, morning / 60, morning % 60)
                        container.settings.setNightReminder(settings.nightReminderEnabled, night / 60, night % 60)
                        container.reminderScheduler.schedule(container.settings.current())
                        toast("Reminder times saved.")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            SettingsDivider()

            SectionTitle("Privacy lock")
            Spacer(Modifier.height(10.dp))
            SettingsSwitchRow(
                title = "App lock",
                subtitle = "Require a 4-digit PIN or device credential.",
                checked = settings.appLockEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && settings.pinHash.isBlank()) {
                        showPinDialog = true
                        toast("Set a 4-digit PIN first.")
                    } else scope.launch { container.settings.setAppLockEnabled(enabled) }
                },
            )
            SettingsSwitchRow(
                title = "Hide from screenshots",
                subtitle = "FLAG_SECURE also hides the app from recents.",
                checked = settings.secureFlag,
                onCheckedChange = { scope.launch { container.settings.setSecureFlag(it) } },
            )
            Spacer(Modifier.height(10.dp))
            EvoButton(
                text = "Set / change 4-digit PIN",
                onClick = { showPinDialog = true },
                modifier = Modifier.fillMaxWidth(),
            )
            SettingsDivider()

            SectionTitle("Your data")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EvoButton(
                    text = "Export JSON",
                    onClick = onExport,
                    modifier = Modifier.weight(1f),
                )
                EvoButton(
                    text = "Import JSON",
                    onClick = onImport,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "100% offline: Room + DataStore only. No account, no network permission, no ads, no analytics. Storage Access Framework keeps every backup under your control.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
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
private fun SettingsSwitchRow(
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
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppearanceFolder(
    settings: Settings,
    container: AppContainer,
) {
    val scope = rememberCoroutineScope()
    val tokens = LocalExecutingTokens.current
    val storedUi by container.uiSettings.settings.collectAsState(initial = null)
    val ui = storedUi ?: UiSettings(
        theme = when (settings.themeMode) {
            ThemeMode.MIDNIGHT -> UiTheme.MIDNIGHT
            ThemeMode.SYSTEM -> UiTheme.AUTO
            else -> UiTheme.LIGHT
        },
        fontFamily = settings.fontStyle,
        fontScale = AppTextSize.factor(settings.textSize),
    )
    var expanded by rememberSaveable { mutableStateOf(true) }
    val activeGlassQuality = when {
        !ui.glassEffectsEnabled -> GlassQuality.OFF
        ui.glassQuality != GlassQuality.AUTO -> ui.glassQuality
        ui.autoQualityMeasured -> ui.autoResolvedQuality
        else -> GlassQuality.FULL
    }
    val summary = listOf(
        UiTheme.label(ui.theme),
        if (ui.glassEffectsEnabled) "${GlassQuality.label(activeGlassQuality)} glass" else "Glass off",
        "Modern typography",
        "${(ui.fontScale.coerceIn(0.5f, 2f) * 100).roundToInt()}% text",
    ).joinToString(" · ")

    fun updateUi(transform: (UiSettings) -> UiSettings) {
        scope.launch { container.uiSettings.update(transform) }
    }

    Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (expanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                    contentDescription = null,
                    tint = tokens.accentText,
                )
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2,
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse appearance" else "Expand appearance",
                        tint = tokens.textPrimary,
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 15.dp)) {
                    AppearanceLabel("Theme")
                    SettingsChoiceRows(
                        values = UiTheme.choicesFor(ui.theme),
                        selected = ui.theme,
                        label = UiTheme::label,
                        onSelect = { theme -> updateUi { it.copy(theme = theme) } },
                    )

                    Spacer(Modifier.height(14.dp))
                    TextSizeSlider(
                        scale = ui.fontScale,
                        onScaleChange = { scale -> updateUi { it.copy(fontScale = scale) } },
                    )

                    Spacer(Modifier.height(14.dp))
                    SettingsSwitchRow(
                        title = "Glass / blur",
                        subtitle = if (ui.glassEffectsEnabled) {
                            "On — translucent surfaces and optional real blur."
                        } else {
                            "Off — solid surfaces. Your style is preserved."
                        },
                        checked = ui.glassEffectsEnabled,
                        onCheckedChange = { enabled ->
                            updateUi {
                                it.copy(
                                    glassEffectsEnabled = enabled,
                                    glassQuality = if (enabled && it.glassQuality == GlassQuality.OFF) {
                                        GlassQuality.AUTO
                                    } else {
                                        it.glassQuality
                                    },
                                )
                            }
                        },
                    )

                    Spacer(Modifier.height(10.dp))
                    AppearanceLabel("Glass style")
                    SettingsChoiceRows(
                        values = GlassQuality.choices,
                        selected = if (!ui.glassEffectsEnabled) GlassQuality.OFF else ui.glassQuality,
                        label = GlassQuality::label,
                        onSelect = { quality ->
                            updateUi {
                                it.copy(
                                    glassEffectsEnabled = quality != GlassQuality.OFF,
                                    glassQuality = if (quality == GlassQuality.OFF) {
                                        if (it.glassQuality == GlassQuality.OFF) GlassQuality.AUTO else it.glassQuality
                                    } else {
                                        quality
                                    },
                                    autoQualityMeasured = if (quality == GlassQuality.AUTO) {
                                        it.autoQualityMeasured
                                    } else {
                                        false
                                    },
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            !ui.glassEffectsEnabled || activeGlassQuality == GlassQuality.OFF ->
                                "Glass is off. Surfaces use the opaque fallback."
                            activeGlassQuality == GlassQuality.LITE ->
                                "Old glass is active: the original translucent gradient and rim, with no real backdrop blur."
                            Build.VERSION.SDK_INT < 31 ->
                                "Blur is selected, but this Android version uses the Old glass fallback. Real blur needs Android 12+."
                            ui.glassQuality == GlassQuality.AUTO && ui.autoQualityMeasured ->
                                "Auto selected Blur for this device. Backdrop blur is enabled."
                            else -> "Blur is active on floating surfaces. Cards keep the lightweight Old glass treatment."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted,
                    )

                    Spacer(Modifier.height(14.dp))
                    SettingsSwitchRow(
                        title = "Two-page spread",
                        subtitle = "Side-by-side pages on landscape and tablets.",
                        checked = settings.spreadMode,
                        onCheckedChange = { scope.launch { container.settings.setSpreadMode(it) } },
                    )

                    Spacer(Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        color = tokens.cardElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.hairline),
                    ) {
                        Column(Modifier.padding(13.dp)) {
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
            }
        }
}

@Composable
private fun SettingsChoiceRows(
    values: List<String>,
    selected: String,
    label: (String) -> String,
    onSelect: (String) -> Unit,
) {
    values.chunked(2).forEachIndexed { index, row ->
        if (index > 0) Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { value ->
                Chip(
                    text = label(value),
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun AppearanceLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalExecutingTokens.current.textSecondary,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun SettingsDivider() {
    Spacer(Modifier.height(16.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalExecutingTokens.current.hairline),
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun PinSetupDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var first by rememberSaveable { mutableStateOf("") }
    var second by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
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
