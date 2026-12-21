package `in`.evorez.executing.ui.components.inbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.screens.inbox.EveningInboxReviewPromptCard
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Compact, edition-agnostic quick-access strip for Quick Capture, Brain Dump Inbox,
 * Timetable Import, and the conditional Evening Inbox Review card.
 * Inherited across all 6 editions via [LocalPhase4Actions].
 */
@Composable
fun SmartProductivityActionStrip(
    modifier: Modifier = Modifier
) {
    val actions = LocalPhase4Actions.current ?: return
    val haptics = LocalExecutingHaptics.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (actions.shouldPromptEveningInboxReview && actions.inboxCount > 0) {
            EveningInboxReviewPromptCard(
                pendingCount = actions.inboxCount,
                onReviewNow = {
                    haptics.buttonPress()
                    actions.openEveningInboxReview()
                },
                onDismissToday = {
                    haptics.tabSelect()
                    actions.dismissEveningInboxReviewToday()
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StripActionChip(
                icon = Icons.Outlined.Add,
                label = "Quick Capture",
                highlighted = true,
                onClick = {
                    haptics.buttonPress()
                    actions.openQuickCapture()
                }
            )
            StripActionChip(
                icon = Icons.Outlined.Inbox,
                label = if (actions.inboxCount > 0) "Inbox (${actions.inboxCount})" else "Inbox",
                highlighted = actions.inboxCount > 0,
                onClick = {
                    haptics.buttonPress()
                    actions.openInbox()
                }
            )
            StripActionChip(
                icon = Icons.Outlined.CalendarMonth,
                label = "Timetable",
                highlighted = false,
                onClick = {
                    haptics.buttonPress()
                    actions.openTimetableImport()
                }
            )
        }
    }
}

@Composable
private fun StripActionChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = if (highlighted) colors.accentSoft.copy(alpha = 0.72f) else colors.surfaceRecessed,
        border = BorderStroke(
            ExecutingBorders.hairline,
            if (highlighted) colors.accent.copy(alpha = 0.42f) else colors.borderSubtle
        ),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) colors.accent else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
