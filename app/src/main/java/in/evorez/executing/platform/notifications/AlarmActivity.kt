package `in`.evorez.executing.platform.notifications

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.screens.mochi.LocalMochiColors
import `in`.evorez.executing.ui.screens.mochi.MochiBackdrop
import `in`.evorez.executing.ui.screens.mochi.MochiClayAlarmClock3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayButton
import `in`.evorez.executing.ui.screens.mochi.MochiClayCard
import `in`.evorez.executing.ui.screens.mochi.MochiClayIcon3D
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import java.time.LocalDate

class AlarmActivity : FragmentActivity() {

    private var latestAppLockEnabled: Boolean? = null

    override fun onStop() {
        super.onStop()
        AppLockManager.onActivityStopped(
            isChangingConfigurations = isChangingConfigurations,
            appLockEnabled = latestAppLockEnabled ?: true
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val initialHabitId = intent.getLongExtra(AlarmRingingService.EXTRA_HABIT_ID, -1L)
        val initialTitle = intent.getStringExtra(AlarmRingingService.EXTRA_TITLE) ?: "Scheduled Task"
        val initialTime = intent.getStringExtra(AlarmRingingService.EXTRA_TIME_LABEL).orEmpty()
        val initialDateIso = intent.getStringExtra(AlarmRingingService.EXTRA_DATE_ISO) ?: LocalDate.now().toString()

        val app = application as? ExecutingApplication

        setContent {
            val settings by (app?.preferences?.settingsFlow?.collectAsState(initial = AppSettings())
                ?: remember { mutableStateOf(AppSettings()) })
            val activeAlarm by AlarmRingingService.activeAlarm.collectAsStateWithLifecycle()
            val isUnlocked by AppLockManager.isUnlocked.collectAsStateWithLifecycle()
            var authError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(settings.appLockEnabled, settings.hideNotificationContent) {
                latestAppLockEnabled = settings.appLockEnabled
                AppLockManager.applySecureWindowFlag(
                    window,
                    settings.appLockEnabled || settings.hideNotificationContent
                )
            }

            LaunchedEffect(activeAlarm) {
                if (activeAlarm == null && isFinishing.not()) {
                    // Wait briefly on launch in case service state hasn't posted yet; finish once cleared
                    kotlinx.coroutines.delay(500)
                    if (AlarmRingingService.activeAlarm.value == null) finish()
                }
            }

            ExecutingTheme(settings = settings) {
                val colors = ExecutingTheme.colors
                val title = activeAlarm?.title ?: initialTitle
                val timeLabel = activeAlarm?.timeLabel ?: initialTime
                val habitId = activeAlarm?.habitId ?: initialHabitId
                val dateIso = activeAlarm?.dateIso ?: initialDateIso
                val hideTaskDetails = settings.hideNotificationContent || (settings.appLockEnabled && !isUnlocked)
                val displayTitle = if (hideTaskDetails) "Scheduled Task" else title

                fun dispatchCompleteAndFinish(grantToken: String) {
                    startService(
                        Intent(this@AlarmActivity, AlarmRingingService::class.java).apply {
                            action = AlarmRingingService.ACTION_COMPLETE_ALARM
                            putExtra(AlarmRingingService.EXTRA_HABIT_ID, habitId)
                            putExtra(AlarmRingingService.EXTRA_TITLE, title)
                            putExtra(AlarmRingingService.EXTRA_TIME_LABEL, timeLabel)
                            putExtra(AlarmRingingService.EXTRA_DATE_ISO, dateIso)
                            putExtra(AlarmRingingService.EXTRA_AUTH_GRANT, grantToken)
                        }
                    )
                    finish()
                }

                fun handleCompleteAction() {
                    if (!settings.appLockEnabled || isUnlocked) {
                        authError = null
                        val token = AppLockManager.issueOneTimeAlarmGrant(habitId, dateIso)
                        dispatchCompleteAndFinish(token)
                    } else {
                        AppLockManager.authenticate(
                            activity = this@AlarmActivity,
                            title = "Complete Scheduled Task",
                            subtitle = "Verify your identity to mark this task done",
                            onSuccess = {
                                authError = null
                                val token = AppLockManager.issueOneTimeAlarmGrant(habitId, dateIso)
                                dispatchCompleteAndFinish(token)
                            },
                            onError = { msg ->
                                authError = msg
                            }
                        )
                    }
                }

                fun handleSnoozeAction() {
                    startService(
                        Intent(this@AlarmActivity, AlarmRingingService::class.java).apply {
                            action = AlarmRingingService.ACTION_SNOOZE_ALARM
                            putExtra(AlarmRingingService.EXTRA_HABIT_ID, habitId)
                            putExtra(AlarmRingingService.EXTRA_TITLE, title)
                            putExtra(AlarmRingingService.EXTRA_TIME_LABEL, timeLabel)
                            putExtra(AlarmRingingService.EXTRA_DATE_ISO, dateIso)
                        }
                    )
                    finish()
                }

                fun handleStopAction() {
                    startService(
                        Intent(this@AlarmActivity, AlarmRingingService::class.java).apply {
                            action = AlarmRingingService.ACTION_STOP_ALARM
                        }
                    )
                    finish()
                }

                if (settings.appEdition == AppEdition.MOCHI) {
                    val mochiPalette = remember(colors.isDark, settings.editionAccentIds, settings.editionVibrancies, settings.accentIntensity) {
                        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
                            edition = AppEdition.MOCHI,
                            isDark = colors.isDark,
                            selectedId = settings.selectedAccentIdFor(AppEdition.MOCHI),
                            accentIntensity = settings.vibrancyFor(AppEdition.MOCHI)
                        )
                        buildMochiPalette(colors.isDark, accentOverride = accentOverride)
                    }
                    CompositionLocalProvider(LocalMochiColors provides mochiPalette) {
                        MochiBackdrop(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    MochiClayAlarmClock3D(size = 116.dp, animate = !ExecutingTheme.reduceMotion)
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Text(stringResource(R.string.ui_time_to_execute),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mochiPalette.inkPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (hideTaskDetails) {
                                            "Task details hidden until unlocked."
                                        } else {
                                            "Don't break the streak. Complete your habits."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mochiPalette.inkSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            MochiClayIcon3D(iconKey = "book", size = 44.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = mochiPalette.inkPrimary
                                                )
                                                if (timeLabel.isNotBlank()) {
                                                    Text(
                                                        text = timeLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = mochiPalette.inkSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (authError != null) {
                                        Text(
                                            text = authError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.warning,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    MochiClayButton(
                                        text = if (settings.appLockEnabled && !isUnlocked) "Unlock & Mark Done" else "Mark as Done",
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { handleCompleteAction() }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        MochiClayButton(
                                            text = "Snooze 10m",
                                            secondary = true,
                                            height = 48.dp,
                                            modifier = Modifier.weight(1f),
                                            onClick = { handleSnoozeAction() }
                                        )
                                        MochiClayButton(
                                            text = "Later",
                                            secondary = true,
                                            height = 48.dp,
                                            modifier = Modifier.weight(1f),
                                            onClick = { handleStopAction() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    return@ExecutingTheme
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(horizontal = 24.dp, vertical = 48.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Surface(
                                shape = CircleShape,
                                color = colors.accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(stringResource(R.string.ui_task_alarm),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.6.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.accent
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            if (timeLabel.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (authError != null) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.warning,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Button(
                                onClick = { handleCompleteAction() },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                )
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (settings.appLockEnabled && !isUnlocked) "Unlock & Mark Done" else "Mark Done",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { handleSnoozeAction() },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Icon(Icons.Rounded.Snooze, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.ui_snooze_10m), color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                }

                                OutlinedButton(
                                    onClick = { handleStopAction() },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.ui_stop), color = colors.textSecondary, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
