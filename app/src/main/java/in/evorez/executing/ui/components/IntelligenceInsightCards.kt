package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.AtRiskHabitEngine
import `in`.evorez.executing.domain.engine.HabitRiskAssessment
import `in`.evorez.executing.domain.engine.MetricDeltaDirection
import `in`.evorez.executing.domain.engine.RiskTier
import `in`.evorez.executing.domain.engine.VsPastYouEngine
import `in`.evorez.executing.domain.engine.VsPastYouPeriod
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalTime

@Composable
fun VsPastYouInsightCard(
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    routines: List<RoutineWithHabits>,
    modifier: Modifier = Modifier,
    tasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    weights: ExecutionScoreWeights = ExecutionScoreWeights(),
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
) {
    val colors = ExecutingTheme.colors
    val today = rememberCurrentLocalDate()
    var selectedPeriod by rememberSaveable { mutableStateOf(VsPastYouPeriod.ROLLING_7_DAYS) }

    val comparison = remember(
        selectedPeriod,
        allHabits,
        allLogs,
        focusSessions,
        routines,
        tasks,
        journalEntries,
        trackerLogs,
        weights,
        firstDayOfWeek,
        today
    ) {
        VsPastYouEngine.compare(
            period = selectedPeriod,
            allHabits = allHabits,
            allLogs = allLogs,
            focusSessions = focusSessions,
            routines = routines,
            tasks = tasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = weights,
            firstDayOfWeek = firstDayOfWeek,
            today = today
        )
    }

    ExecutingCard(modifier = modifier, customPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VS PAST YOU",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Personal Trajectory",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
            val actions = LocalPhase4Actions.current
            if (actions != null) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = colors.accent.copy(alpha = 0.14f),
                    modifier = Modifier.clickable {
                        actions.openFlexCard(`in`.evorez.executing.data.backup.FlexCardCategory.VS_PAST_YOU)
                    }
                ) {
                    Text(
                        text = "Flex Card",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VsPastYouPeriod.entries.forEach { period ->
                ExecutingPillChip(
                    label = period.label,
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!comparison.hasSufficientData) {
            Text(
                text = comparison.insufficientMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comparison.metrics.forEach { metric ->
                    val deltaColor = when (metric.direction) {
                        MetricDeltaDirection.UP -> colors.success
                        MetricDeltaDirection.DOWN -> colors.danger
                        MetricDeltaDirection.FLAT, MetricDeltaDirection.NO_BASELINE -> colors.textSecondary
                    }
                    val deltaIcon = when (metric.direction) {
                        MetricDeltaDirection.UP -> Icons.AutoMirrored.Outlined.TrendingUp
                        MetricDeltaDirection.DOWN -> Icons.AutoMirrored.Outlined.TrendingDown
                        MetricDeltaDirection.FLAT, MetricDeltaDirection.NO_BASELINE -> Icons.AutoMirrored.Outlined.TrendingFlat
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(metric.label, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Text(
                                text = "Prev: ${metric.previousFormatted}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textTertiary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = metric.currentFormatted,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = deltaColor.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(deltaIcon, contentDescription = null, tint = deltaColor, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = metric.deltaLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = deltaColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AtRiskHabitsInsightCard(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    dismissedKeys: Set<String>,
    onOpenHabitDetail: (Long) -> Unit,
    onDismissRisk: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val today = rememberCurrentLocalDate()
    val nowMinutes = remember { val t = LocalTime.now(); t.hour * 60 + t.minute }

    val assessments = remember(habits, logs, today, nowMinutes, dismissedKeys) {
        AtRiskHabitEngine.evaluate(
            habits = habits,
            logs = logs,
            today = today,
            nowMinutesOfDay = nowMinutes,
            dismissedRiskHabitKeys = dismissedKeys
        )
    }
    val highlighted = remember(assessments) { assessments.filter { it.tier != RiskTier.STABLE } }

    ExecutingCard(modifier = modifier, customPadding = PaddingValues(16.dp)) {
        Text(
            text = "AT-RISK PREDICTOR",
            style = MaterialTheme.typography.labelSmall,
            color = colors.warning
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Habit Stability Check",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(8.dp))
        when {
            assessments.isEmpty() -> {
                Text(
                    text = "No open habits with enough history are flagged today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            highlighted.isEmpty() -> {
                Text(
                    text = "All ${assessments.size} scheduled habits look Stable today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.success
                )
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    highlighted.take(5).forEach { item ->
                        AtRiskHabitRow(
                            assessment = item,
                            onOpen = { onOpenHabitDetail(item.habit.id) },
                            onDismiss = { onDismissRisk(item.dismissKey) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AtRiskHomeBanner(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    dismissedKeys: Set<String>,
    onOpenHabitDetail: (Long) -> Unit,
    onDismissRisk: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val today = rememberCurrentLocalDate()
    val nowMinutes = remember { val t = LocalTime.now(); t.hour * 60 + t.minute }

    val topRisk = remember(habits, logs, today, nowMinutes, dismissedKeys) {
        AtRiskHabitEngine.evaluate(
            habits = habits,
            logs = logs,
            today = today,
            nowMinutesOfDay = nowMinutes,
            dismissedRiskHabitKeys = dismissedKeys
        ).firstOrNull { it.tier == RiskTier.AT_RISK }
    } ?: return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surfaceElevated,
        border = BorderStroke(ExecutingBorders.hairline, colors.warning.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenHabitDetail(topRisk.habit.id) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${topRisk.habit.name} · At Risk (${topRisk.score})",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = topRisk.primaryReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { onDismissRisk(topRisk.dismissKey) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_snooze_today), tint = colors.textTertiary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AtRiskHabitRow(
    assessment: HabitRiskAssessment,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val tierColor = when (assessment.tier) {
        RiskTier.AT_RISK -> colors.danger
        RiskTier.WATCH -> colors.warning
        RiskTier.STABLE -> colors.success
    }
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.sm),
        color = colors.surface,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TaskIconTile(
                iconKey = assessment.habit.iconKey,
                category = assessment.habit.category,
                habitName = assessment.habit.name,
                emoji = assessment.habit.emoji,
                colorKey = assessment.habit.colorKey,
                customColorHex = assessment.habit.customColorHex,
                size = 30.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = assessment.habit.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = tierColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${assessment.tier.label} · ${assessment.score}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tierColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = assessment.primaryReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_dismiss_for_today), tint = colors.textTertiary, modifier = Modifier.size(16.dp))
            }
        }
    }
}
