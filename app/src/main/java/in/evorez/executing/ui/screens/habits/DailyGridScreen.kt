package `in`.evorez.executing.ui.screens.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private enum class GridMode { WEEKLY, MONTHLY }

/**
 * Signature spreadsheet-inspired Daily Grid with sticky habit-name column,
 * sticky date headers, synchronized horizontal scroll, density support,
 * accessible state symbols, and inline boolean/numeric editing.
 */
@Composable
fun DailyGridScreen(
    habits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onBack: () -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onLogNumericOnDate: (HabitEntity, String, Double) -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val colors = ExecutingTheme.colors
    val density = ExecutingTheme.settings.cardDensity
    val today = remember { LocalDate.now() }

    var mode by remember { mutableStateOf(GridMode.WEEKLY) }
    var anchorDate by remember { mutableStateOf(today) }
    var numericTarget by remember { mutableStateOf<Pair<HabitEntity, LocalDate>?>(null) }

    val dates: List<LocalDate> = remember(mode, anchorDate) {
        when (mode) {
            GridMode.WEEKLY -> {
                val start = anchorDate.minusDays((anchorDate.dayOfWeek.value - 1).toLong())
                (0..6).map { start.plusDays(it.toLong()) }
            }
            GridMode.MONTHLY -> {
                val ym = YearMonth.from(anchorDate)
                (1..ym.lengthOfMonth()).map { ym.atDay(it) }
            }
        }
    }

    val logsIndex = remember(allLogs) {
        allLogs.associateBy { it.habitId to it.dateIso }
    }

    val sharedHScroll = rememberScrollState()
    val nameColWidth = if (density == CardDensity.COMPACT) 128.dp else 148.dp
    val cellSize = if (density == CardDensity.COMPACT) 38.dp else 44.dp
    val rowHeight = if (density == CardDensity.COMPACT) 46.dp else 54.dp

    val periodTitle = remember(mode, anchorDate, dates) {
        if (mode == GridMode.MONTHLY) {
            YearMonth.from(anchorDate).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        } else {
            val f = dates.first()
            val l = dates.last()
            "${f.format(DateTimeFormatter.ofPattern("MMM d"))} – ${l.format(DateTimeFormatter.ofPattern("MMM d"))}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Daily Grid",
            subtitle = periodTitle,
            onBack = onBack,
            actions = {
                TextButton(onClick = { anchorDate = today }) {
                    Icon(Icons.Outlined.Today, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Today", color = colors.accent)
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExecutingPillChip(label = "Week", selected = mode == GridMode.WEEKLY, onClick = { mode = GridMode.WEEKLY })
                ExecutingPillChip(label = "Month", selected = mode == GridMode.MONTHLY, onClick = { mode = GridMode.MONTHLY })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    anchorDate = if (mode == GridMode.WEEKLY) anchorDate.minusWeeks(1) else anchorDate.minusMonths(1)
                }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous period", tint = colors.textPrimary)
                }
                IconButton(onClick = {
                    anchorDate = if (mode == GridMode.WEEKLY) anchorDate.plusWeeks(1) else anchorDate.plusMonths(1)
                }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next period", tint = colors.textPrimary)
                }
            }
        }

        if (habits.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                ExecutingEmptyState(
                    icon = Icons.Outlined.GridOn,
                    title = "Grid is ready",
                    message = "Add habits in the Habits tab to track daily, weekly, and monthly consistency here."
                )
            }
        } else {
            // Sticky Date Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .border(1.dp, colors.borderSubtle)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Habit",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .width(nameColWidth)
                        .padding(start = 16.dp, end = 8.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(sharedHScroll),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dates.forEach { d ->
                        val isToday = d == today
                        Column(
                            modifier = Modifier
                                .width(cellSize)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isToday) colors.accentSoft else colors.surface),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = d.dayOfWeek.name.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) colors.accent else colors.textTertiary
                            )
                            Text(
                                text = d.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isToday) colors.accent else colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }

            // Sticky Habit Name Column + Horizontally Scrollable Cells
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = ExecutingSpacing.navClearance)
            ) {
                items(habits, key = { it.id }) { habit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .border(0.5.dp, colors.borderSubtle),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(nameColWidth)
                                .clickable { onOpenHabitDetail(habit.id) }
                                .padding(start = 16.dp, end = 8.dp)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(sharedHScroll),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dates.forEach { d ->
                                val dIso = d.toString()
                                val log = logsIndex[habit.id to dIso]
                                val state = HabitScheduleEngine.resolveDayState(habit, d, log, today)
                                val isFuture = d.isAfter(today)

                                val (bg, fg, symbol) = when (state) {
                                    HabitDayState.COMPLETED -> Triple(colors.successSoft, colors.success, "✓")
                                    HabitDayState.PARTIALLY_COMPLETED -> Triple(colors.accentSoft, colors.accent, "◐")
                                    HabitDayState.INTENTIONALLY_SKIPPED -> Triple(colors.surfaceMuted, colors.skipped, "–")
                                    HabitDayState.MISSED -> Triple(colors.dangerSoft, colors.danger, "✕")
                                    HabitDayState.NOT_SCHEDULED -> Triple(colors.background, colors.textTertiary, "·")
                                    HabitDayState.PENDING -> Triple(colors.surfaceElevated, colors.textSecondary, "○")
                                }

                                Box(
                                    modifier = Modifier
                                        .size(cellSize)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(
                                            width = if (d == today) 1.2.dp else 0.75.dp,
                                            color = if (d == today) colors.accentBorder else colors.borderSubtle,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .semantics {
                                            contentDescription = "${habit.name} on $dIso: ${state.name}"
                                        }
                                        .clickable(enabled = !isFuture) {
                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                numericTarget = habit to d
                                            } else {
                                                onToggleHabitOnDate(habit, dIso)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = symbol,
                                        color = fg,
                                        style = MaterialTheme.typography.labelLarge,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    }
                }
            }
        }
    }

    numericTarget?.let { (habit, date) ->
        val iso = date.toString()
        val existing = logsIndex[habit.id to iso]?.recordedValue ?: 0.0
        NumericHabitLogDialog(
            habit = habit,
            currentValue = existing,
            onDismiss = { numericTarget = null },
            onSave = { valNum ->
                onLogNumericOnDate(habit, iso, valNum)
                numericTarget = null
            }
        )
    }
}
