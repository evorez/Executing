package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.platform.notifications.HabitSoundCatalog
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun HabitSoundPickerRow(
    soundUriToken: String,
    vibrationEnabled: Boolean,
    isAlarmMode: Boolean,
    onSoundChanged: (String) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val currentLabel = remember(soundUriToken) {
        HabitSoundCatalog.displayLabel(context, soundUriToken)
    }
    val fallbackNotice = remember(soundUriToken, vibrationEnabled) {
        HabitSoundCatalog.fallbackNoticeOrNull(context, soundUriToken, vibrationEnabled)
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        AppLockManager.clearSuppressRelock()
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri == null) {
                onSoundChanged(HabitSoundCatalog.TOKEN_SILENT)
            } else {
                HabitSoundCatalog.persistUriPermissionIfPossible(context, pickedUri)
                onSoundChanged(pickedUri.toString())
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surface,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_reminder_sound), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Text(currentLabel, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { HabitSoundCatalog.playPreview(context, soundUriToken, vibrationEnabled) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(R.string.a11y_preview_sound), tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                    if (soundUriToken.isNotBlank() || !vibrationEnabled) {
                        IconButton(
                            onClick = {
                                onSoundChanged(HabitSoundCatalog.TOKEN_DEFAULT)
                                onVibrationChanged(true)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = stringResource(R.string.a11y_reset_sound), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HabitSoundCatalog.BUNDLED_SOUNDS.forEach { sound ->
                    val isSelected = soundUriToken == sound.token ||
                        (sound.token == HabitSoundCatalog.TOKEN_DEFAULT && soundUriToken == HabitSoundCatalog.TOKEN_CHIME)
                    ExecutingPillChip(
                        label = sound.label,
                        selected = isSelected,
                        onClick = {
                            onSoundChanged(sound.token)
                            HabitSoundCatalog.playPreview(context, sound.token, false)
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        AppLockManager.suppressNextRelockForSystemActivity()
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(
                                RingtoneManager.EXTRA_RINGTONE_TYPE,
                                if (isAlarmMode) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
                            )
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            val existing = runCatching {
                                soundUriToken.takeIf { it.startsWith("content://") }?.let(Uri::parse)
                            }.getOrNull()
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                        }
                        runCatching { ringtoneLauncher.launch(intent) }.onFailure {
                            AppLockManager.clearSuppressRelock()
                        }
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.ui_system), style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                }
            }

            if (fallbackNotice != null) {
                Text(
                    text = fallbackNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_vibrate_on_reminder), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Switch(checked = vibrationEnabled, onCheckedChange = onVibrationChanged)
            }
        }
    }
}
