package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.SmartNextKind
import `in`.evorez.executing.domain.engine.SmartNextRecommendation
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Composable
fun SmartNextActionCard(
    recommendation: SmartNextRecommendation,
    onPrimaryAction: (SmartNextRecommendation) -> Unit,
    onOpenDetails: (SmartNextRecommendation) -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ExecutingTheme.colors.surfaceElevated,
    borderColor: Color = ExecutingTheme.colors.accentBorder,
    accentColor: Color = ExecutingTheme.colors.accent,
    onAccentColor: Color = ExecutingTheme.colors.onAccent,
    titleColor: Color = ExecutingTheme.colors.textPrimary,
    subtitleColor: Color = ExecutingTheme.colors.textSecondary,
    cornerRadius: Dp = ExecutingRadii.lg
) {
    val haptics = LocalExecutingHaptics.current
    val leadIcon = when (recommendation.kind) {
        SmartNextKind.FOCUS_SESSION -> Icons.Outlined.PlayArrow
        SmartNextKind.DAY_CLOSING -> Icons.Outlined.NightsStay
        SmartNextKind.PLANNER_BLOCK -> Icons.Outlined.Schedule
        SmartNextKind.TASK -> Icons.Outlined.Bolt
        SmartNextKind.HABIT -> Icons.Outlined.PlayArrow
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .clickable {
                haptics.buttonPress()
                onOpenDetails(recommendation)
            },
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(ExecutingBorders.hairline, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = leadIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "NEXT UP · ${recommendation.reasonTag.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = recommendation.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accentColor,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        haptics.habitCheck(true)
                        onPrimaryAction(recommendation)
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = recommendation.primaryActionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = onAccentColor,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptics.buttonPress()
                        onDismiss(recommendation.key)
                    }
                    .semantics { contentDescription = "Skip recommendation" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = subtitleColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
