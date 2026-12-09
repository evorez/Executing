@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.executing.app.core.ThemeMode
import com.executing.app.core.TimeLedger
import com.executing.app.data.AppContainer
import com.executing.app.data.Settings
import com.executing.app.security.PinHasher
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SectionTitle
import com.executing.app.ui.components.SmallAction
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

    PaperCard("Settings • privacy & ownership", PillTone.LAVENDER, modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            SectionTitle("Theme")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(ThemeMode.PAPER to "Paper", ThemeMode.MIDNIGHT to "Midnight", ThemeMode.SYSTEM to "System").forEach { (mode, label) ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { scope.launch { container.settings.setThemeMode(mode) } },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            SettingsDivider()

            SectionTitle("Two-page spread")
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Use side-by-side notebook pages on landscape / tablet (>720dp)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = settings.spreadMode,
                    onCheckedChange = { scope.launch { container.settings.setSpreadMode(it) } },
                )
            }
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
