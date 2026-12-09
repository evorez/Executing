@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.executing.app.core.ThemeMode
import com.executing.app.core.TimeLedger
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.security.PinHasher
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SectionTitle
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.theme.LocalAppFontFamily
import com.executing.app.ui.theme.LocalLedgerPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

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
    val palette = LocalLedgerPalette.current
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

    PaperCard("Settings & preferences", PillTone.LAVENDER, modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            AppearanceFolder(settings = settings, container = container)
            SettingsDivider()

            SectionTitle("Tracker defaults")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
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
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-mark Drink Water habit at goal", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = settings.autoMarkWaterHabit,
                    onCheckedChange = { scope.launch { container.settings.setAutoMarkWaterHabit(it) } },
                )
            }
            Spacer(Modifier.height(6.dp))
            Button(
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
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save tracker defaults") }
            SettingsDivider()

            SectionTitle("Local reminders")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Morning plan", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(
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
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Night check-in", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(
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
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(value = morningText, onValueChange = { morningText = it }, label = { Text("Morning HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = nightText, onValueChange = { nightText = it }, label = { Text("Night HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Button(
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
            ) { Text("Save reminder times") }
            SettingsDivider()

            SectionTitle("Privacy lock")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("App lock (PIN / device credential)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.appLockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && settings.pinHash.isBlank()) {
                            showPinDialog = true
                            toast("Set a 4-digit PIN first.")
                        } else scope.launch { container.settings.setAppLockEnabled(enabled) }
                    },
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("FLAG_SECURE (hide from screenshots / recents)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = settings.secureFlag,
                    onCheckedChange = { scope.launch { container.settings.setSecureFlag(it) } },
                )
            }
            Spacer(Modifier.height(6.dp))
            SmallAction("Set / change 4-digit PIN (PBKDF2)", { showPinDialog = true }, tone = PillTone.PINK, modifier = Modifier.fillMaxWidth())
            SettingsDivider()

            SectionTitle("Your data")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Export JSON") }
                Button(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Import JSON") }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                "100% offline: Room + DataStore only. No account, no network permission, no ads, no analytics. Storage Access Framework keeps every backup under your control.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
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
private fun AppearanceFolder(
    settings: Settings,
    container: AppContainer,
) {
    val scope = rememberCoroutineScope()
    val palette = LocalLedgerPalette.current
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
    val summary = listOf(
        UiTheme.label(ui.theme),
        AppFontStyle.label(ui.fontFamily),
        when {
            ui.fontScale <= 0.95f -> AppTextSize.label(AppTextSize.COMPACT)
            ui.fontScale >= 1.075f -> AppTextSize.label(AppTextSize.LARGE)
            else -> AppTextSize.label(AppTextSize.DEFAULT)
        },
    ).joinToString(" · ")

    fun updateUi(transform: (UiSettings) -> UiSettings) {
        scope.launch { container.uiSettings.update(transform) }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.grid),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (expanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                    contentDescription = null,
                    tint = palette.done,
                )
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse appearance" else "Expand appearance",
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 15.dp)) {
                    AppearanceLabel("Theme")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            UiTheme.LIGHT to "Paper",
                            UiTheme.MIDNIGHT to "Midnight",
                            UiTheme.AUTO to "System",
                        ).forEach { (theme, label) ->
                            FilterChip(
                                selected = ui.theme == theme,
                                onClick = { updateUi { it.copy(theme = theme) } },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    AppearanceLabel("Font family")
                    AppFontStyle.choices.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { font ->
                                FilterChip(
                                    selected = ui.fontFamily == font,
                                    onClick = { updateUi { it.copy(fontFamily = font) } },
                                    label = { Text(AppFontStyle.label(font), maxLines = 1) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    Spacer(Modifier.height(8.dp))
                    AppearanceLabel("Text size")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppTextSize.choices.forEach { size ->
                            val selected = when (size) {
                                AppTextSize.COMPACT -> ui.fontScale <= 0.95f
                                AppTextSize.LARGE -> ui.fontScale >= 1.075f
                                else -> ui.fontScale > 0.95f && ui.fontScale < 1.075f
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { updateUi { it.copy(fontScale = AppTextSize.factor(size)) } },
                                label = { Text(AppTextSize.label(size), maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Two-page spread", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                            Text(
                                "Side-by-side pages on landscape and tablets",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                        Switch(
                            checked = settings.spreadMode,
                            onCheckedChange = { scope.launch { container.settings.setSpreadMode(it) } },
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.grid),
                    ) {
                        Column(Modifier.padding(13.dp)) {
                            Text(
                                "Make today count.",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = LocalAppFontFamily.current,
                                color = palette.ink,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "A clear plan, consistently executed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalLedgerPalette.current.muted,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun SettingsDivider() {
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(LocalLedgerPalette.current.grid))
    Spacer(Modifier.height(12.dp))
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
                if (error.isNotBlank()) Text(error, color = LocalLedgerPalette.current.missed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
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
