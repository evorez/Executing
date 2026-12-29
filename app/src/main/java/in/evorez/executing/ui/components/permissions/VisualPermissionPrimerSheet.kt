package `in`.evorez.executing.ui.components.permissions

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

enum class VisualPermissionKind {
    NOTIFICATIONS,
    USAGE_ACCESS,
    SHIELD_OVERLAY,
    MICROPHONE,
    BACKUP_DIRECTORY
}

/**
 * Visual-first contextual permission primer shown strictly when a user initiates an action
 * requiring a system permission. The Focus Shield uses the overlay grant, never Accessibility.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualPermissionPrimerSheet(
    kind: VisualPermissionKind,
    onConfirmContinue: () -> Unit,
    onDecline: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    val spec = when (kind) {
        VisualPermissionKind.NOTIFICATIONS -> PrimerSpec(
            icon = Icons.Outlined.Notifications,
            title = "Habit & Focus Reminders",
            subtitle = "Get gentle local alerts for scheduled habits and Focus countdown timers.",
            previewCaption = "Example local reminder",
            previewTitle = "Morning Hydration · 08:00",
            previewBody = "Tap to mark done or snooze 15m. Zero cloud push servers.",
            bullets = listOf(
                "Scheduled strictly on-device via local alarms",
                "Optional — all habits and timers still work without it",
                "Revoke or customize channels anytime in Settings"
            ),
            confirmLabel = "Enable Notifications",
            declineLabel = "Not Now"
        )
        VisualPermissionKind.USAGE_ACCESS -> PrimerSpec(
            icon = Icons.Outlined.Apps,
            title = "App Usage Insights",
            subtitle = "Checks local app usage totals so Focus daily limits and reminder prompts stay accurate.",
            previewCaption = "Local screen-time check",
            previewTitle = "Daily Limit · 22 / 30 min",
            previewBody = "Usage stats are read locally on your phone and never leave the device.",
            bullets = listOf(
                "Detects time spent in apps you choose to track",
                "Usage Access alone never locks apps natively",
                "Works offline with zero analytics or telemetry"
            ),
            confirmLabel = "Open Usage Access",
            declineLabel = "Skip"
        )
        VisualPermissionKind.SHIELD_OVERLAY -> PrimerSpec(
            icon = Icons.Outlined.Shield,
            title = "Display over other apps",
            subtitle = "Lets the Focus Shield cover a distracting app you blocked, instead of reading your screen.",
            previewCaption = "Overlay permission · no Accessibility grant",
            previewTitle = "Shield Overlay",
            previewBody = "A full-screen cover appears only for apps on your blocklist while a Focus session runs.",
            bullets = listOf(
                "Android tells us which app is in front via Usage Access — the same signal the screen-time screen uses",
                "The overlay draws a cover and a way back; it never reads, types into, or closes another app",
                "Accessibility permission is NOT requested anywhere in this app — banking apps keep working",
                "100% offline — zero data collected or transmitted; revoke anytime in Android Settings"
            ),
            confirmLabel = "Open Display-over-apps settings",
            declineLabel = "Use Reminder Mode Instead"
        )
        VisualPermissionKind.MICROPHONE -> PrimerSpec(
            icon = Icons.Outlined.Mic,
            title = "Encrypted Voice Journal",
            subtitle = "Record short voice reflections stored exclusively inside Executing's encrypted private vault.",
            previewCaption = "Local encrypted recording",
            previewTitle = "Voice Note · 00:18",
            previewBody = "Encrypted with Android Keystore on your device — never uploaded anywhere.",
            bullets = listOf(
                "Microphone activates only while you press Record",
                "Audio files are encrypted at rest inside app storage",
                "Text & mood journaling work without microphone access"
            ),
            confirmLabel = "Allow Microphone",
            declineLabel = "Not Now"
        )
        VisualPermissionKind.BACKUP_DIRECTORY -> PrimerSpec(
            icon = Icons.Outlined.Backup,
            title = "Automatic Backup Folder",
            subtitle = "Choose a folder on your device or synced drive where encrypted backup snapshots are saved.",
            previewCaption = "Local SAF folder access",
            previewTitle = "Executing_Backups / auto_snapshot.execbak",
            previewBody = "Executing only accesses the single folder you pick.",
            bullets = listOf(
                "Uses Android Storage Access Framework — no broad file permission needed",
                "Supports password-encrypted backup archives",
                "You can disconnect or change folders anytime"
            ),
            confirmLabel = "Choose Folder",
            declineLabel = "Not Now"
        )
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDecline,
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Headline block
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(stringResource(R.string.ui_private_by_design),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                }
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            // Connected step timeline
            Column {
                PrimitiveStepPin(
                    number = 1,
                    title = timelineStepOneTitle(spec),
                    subtitle = timelineStepOneSubtitle(spec),
                    colors = colors,
                    showConnector = true
                )
                PrimitiveStepPin(
                    number = 2,
                    title = "Stays on your device",
                    subtitle = "Nothing is uploaded, sold, or shared — no accounts, no analytics, no trackers.",
                    colors = colors,
                    showConnector = false
                )
            }

            // Preview of what the permission enables
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.cardLarge),
                color = colors.surfaceRecessed,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = spec.previewCaption,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                    Text(
                        text = spec.previewTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = spec.previewBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            // Prominent disclosure bullets (kept verbatim for Play compliance)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                spec.bullets.forEach { bullet ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    haptics.buttonPress()
                    onConfirmContinue()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(spec.confirmLabel, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = {
                    haptics.buttonPress()
                    onDecline()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(bottom = 6.dp)
            ) {
                Text(
                    text = spec.declineLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
            }
        }
    }
}

/** Numbered pin on the connected permission timeline. */
@Composable
private fun PrimitiveStepPin(
    number: Int,
    title: String,
    subtitle: String,
    colors: `in`.evorez.executing.ui.theme.ExecutingColors,
    showConnector: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onAccent
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(44.dp)
                        .background(colors.accent.copy(alpha = 0.28f))
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showConnector) 8.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

private fun timelineStepOneTitle(spec: PrimerSpec): String = when {
    spec.confirmLabel.startsWith("Continue to") -> "System settings grant access"
    spec.confirmLabel.startsWith("Open") -> spec.confirmLabel
    spec.confirmLabel.startsWith("Enable") -> spec.confirmLabel
    else -> "You approve every permission"
}

private fun timelineStepOneSubtitle(spec: PrimerSpec): String =
    if (spec.bullets.isNotEmpty()) spec.bullets.first()
    else "Only the access described above is requested, and you can revoke it anytime."

private data class PrimerSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val previewCaption: String,
    val previewTitle: String,
    val previewBody: String,
    val bullets: List<String>,
    val confirmLabel: String,
    val declineLabel: String
)
