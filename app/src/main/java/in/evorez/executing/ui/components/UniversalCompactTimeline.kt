package `in`.evorez.executing.ui.components

import `in`.evorez.executing.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

val TIMELINE_EPOCH_2026: LocalDate = LocalDate.of(2026, 1, 1)

private val TimelineDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val TimelineDowFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val TimelineMonthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

@Immutable
data class UniversalTimelineStyle(
    val accent: Color,
    val onAccent: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val chipBg: Color,
    val railColor: Color,
    val isDark: Boolean,
    val isLite: Boolean
)

@Stable
class UniversalCompactTimelineState(
    val today: LocalDate,
    val listState: LazyListState,
    val timelineStartIndex: Int,
    initialDayCount: Int
) {
    var loadedDayCount by mutableIntStateOf(initialDayCount)
    var initialJumpDone by mutableStateOf(false)
    val expandedDays = mutableStateMapOf<String, Boolean>()
    val expandedCompletedDays = mutableStateMapOf<String, Boolean>()

    val visibleYear by derivedStateOf {
        val firstVis = (listState.firstVisibleItemIndex - timelineStartIndex).coerceAtLeast(0)
        val clamped = firstVis.coerceAtMost((loadedDayCount - 1).coerceAtLeast(0))
        TIMELINE_EPOCH_2026.plusDays(clamped.toLong()).year
    }

    val maxLoadedYear: Int
        get() = TIMELINE_EPOCH_2026.plusDays((loadedDayCount - 1).coerceAtLeast(0).toLong()).year

    fun indexForDate(date: LocalDate): Int {
        val days = ChronoUnit.DAYS.between(TIMELINE_EPOCH_2026, date).toInt().coerceAtLeast(0)
        if (days + 60 >= loadedDayCount) {
            loadedDayCount = days + 180
        }
        return timelineStartIndex + days
    }

    suspend fun scrollToDate(date: LocalDate, animate: Boolean = true) {
        val target = indexForDate(date)
        if (animate) listState.animateScrollToItem(target)
        else listState.scrollToItem(target)
    }

    fun ensureLoadedUpTo(lastVisibleIndex: Int) {
        if (lastVisibleIndex >= timelineStartIndex + loadedDayCount - 35) {
            loadedDayCount += 180
        }
    }
}

@Composable
fun rememberUniversalCompactTimelineState(
    today: LocalDate,
    listState: LazyListState,
    timelineStartIndex: Int,
    active: Boolean
): UniversalCompactTimelineState {
    val initialDays = remember(today) {
        val daysSinceEpoch = ChronoUnit.DAYS.between(TIMELINE_EPOCH_2026, today).toInt().coerceAtLeast(0)
        maxOf(daysSinceEpoch + 180, 365)
    }
    var savedDayCount by rememberSaveable { mutableIntStateOf(initialDays) }
    var savedJumpDone by rememberSaveable { mutableStateOf(false) }

    val state = remember(today, listState, timelineStartIndex) {
        UniversalCompactTimelineState(
            today = today,
            listState = listState,
            timelineStartIndex = timelineStartIndex,
            initialDayCount = maxOf(savedDayCount, initialDays)
        ).apply {
            initialJumpDone = savedJumpDone
        }
    }

    LaunchedEffect(state.loadedDayCount) {
        savedDayCount = state.loadedDayCount
    }
    LaunchedEffect(state.initialJumpDone) {
        savedJumpDone = state.initialJumpDone
    }

    LaunchedEffect(active, timelineStartIndex, today) {
        if (active && !state.initialJumpDone) {
            state.initialJumpDone = true
            state.scrollToDate(today, animate = false)
        }
    }

    LaunchedEffect(active, listState, timelineStartIndex) {
        if (!active) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }.collect { lastIdx ->
            state.ensureLoadedUpTo(lastIdx)
        }
    }

    return state
}

@Composable
fun UniversalJournalPillChip(
    style: UniversalTimelineStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Journal"
) {
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(style.accent.copy(alpha = if (style.isDark) 0.16f else 0.10f))
            .border(1.dp, style.accent.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.EditNote,
            contentDescription = label,
            tint = style.accent,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = style.accent,
            maxLines = 1
        )
    }
}

@Composable
fun UniversalTimelineModeToggle(
    showTimeline: Boolean,
    listLabel: String,
    style: UniversalTimelineStyle,
    onSelectTimeline: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    timelineLabel: String = "Timeline",
    trailingContent: (@Composable () -> Unit)? = null
) {
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(style.cardBg.copy(alpha = if (style.isLite) 1f else 0.88f))
            .border(1.dp, style.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    haptics.segmentSwitch()
                    onSelectTimeline(false)
                }
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = listLabel,
                fontSize = 13.5.sp,
                fontWeight = if (!showTimeline) FontWeight.Bold else FontWeight.Medium,
                color = if (!showTimeline) style.inkPrimary else style.inkSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(if (!showTimeline) style.accent else Color.Transparent)
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(style.cardBorder)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    haptics.segmentSwitch()
                    onSelectTimeline(true)
                }
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timelineLabel,
                fontSize = 13.5.sp,
                fontWeight = if (showTimeline) FontWeight.Bold else FontWeight.Medium,
                color = if (showTimeline) style.inkPrimary else style.inkSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(if (showTimeline) style.accent else Color.Transparent)
            )
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailingContent()
        }
    }
}

@Composable
fun UniversalCompactTimelineJumpBar(
    state: UniversalCompactTimelineState,
    style: UniversalTimelineStyle,
    modifier: Modifier = Modifier
) {
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()
    val years = remember(state.maxLoadedYear) {
        val topYear = maxOf(state.maxLoadedYear, 2028)
        (2026..topYear).toList()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            years.forEach { yr ->
                val selected = state.visibleYear == yr
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) style.accent.copy(alpha = if (style.isDark) 0.22f else 0.14f)
                            else style.chipBg
                        )
                        .border(
                            1.dp,
                            if (selected) style.accent.copy(alpha = 0.55f) else style.cardBorder,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptics.calendarSelect()
                            scope.launch { state.scrollToDate(LocalDate.of(yr, 1, 1)) }
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = yr.toString(),
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) style.accent else style.inkSecondary
                    )
                }
            }

            // Infinite "+1Y" extender chip (2026 -> infinity)
            val nextYear = years.last() + 1
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(style.chipBg)
                    .border(1.dp, style.cardBorder, RoundedCornerShape(999.dp))
                    .clickable {
                        haptics.calendarSelect()
                        scope.launch { state.scrollToDate(LocalDate.of(nextYear, 1, 1)) }
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$nextYear →",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = style.inkMuted
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(style.accent.copy(alpha = if (style.isDark) 0.20f else 0.12f))
                .border(1.dp, style.accent.copy(alpha = 0.40f), RoundedCornerShape(999.dp))
                .clickable {
                    haptics.calendarSelect()
                    scope.launch { state.scrollToDate(state.today) }
                }
                .padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            Text(
                text = "Today",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = style.accent
            )
        }
    }
}

fun LazyListScope.universalCompactTimelineItems(
    state: UniversalCompactTimelineState,
    style: UniversalTimelineStyle,
    habits: List<HabitEntity>,
    logsByDateAndHabit: Map<String, Map<Long, HabitLogEntity>>,
    tasksByDate: Map<String, List<TaskEntity>>,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onQuickAddForDate: (LocalDate) -> Unit,
    keyPrefix: String = "tl",
    moodByDate: Map<String, Int> = emptyMap(),
    journalsByDate: Map<String, List<JournalEntryEntity>> = emptyMap(),
    onOpenJournal: (() -> Unit)? = null,
    appLockEnabled: Boolean = false,
    showJournalPreviews: Boolean = false
) {
    items(
        count = state.loadedDayCount,
        key = { idx -> "${keyPrefix}_${TIMELINE_EPOCH_2026.plusDays(idx.toLong())}" }
    ) { idx ->
        val day = TIMELINE_EPOCH_2026.plusDays(idx.toLong())
        val isFirstEpochDay = idx == 0
        val isToday = day == state.today
        val iso = day.toString()
        val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(day, state.today)
        val dayLogs = logsByDateAndHabit[iso].orEmpty()
        val dayHabits = HabitScheduleEngine.habitsForDate(habits, dayLogs, day)
        val dayTasks = tasksByDate[iso].orEmpty()
        val totalCount = dayHabits.size + dayTasks.size
        val dayMood = moodByDate[iso]
        val dayJournals = journalsByDate[iso].orEmpty()
        val hasExtras = dayMood != null || dayJournals.isNotEmpty()
        val hasDayContent = totalCount > 0 || hasExtras

        val phase4Actions = LocalPhase4Actions.current
        val skippedTaskKeys = phase4Actions?.skippedTaskKeys.orEmpty()
        val doneHabits = if (dayHabits.isEmpty()) emptyList() else dayHabits.filter {
            HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], state.today) == HabitDayState.COMPLETED
        }
        val skippedHabits = if (dayHabits.isEmpty()) emptyList() else dayHabits.filter {
            HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], state.today) == HabitDayState.INTENTIONALLY_SKIPPED
        }
        val activeHabits = if (dayHabits.isEmpty()) emptyList() else dayHabits.filter {
            val st = HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], state.today)
            st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
        val doneTasks = if (dayTasks.isEmpty()) emptyList() else dayTasks.filter { it.isCompleted }
        val skippedTasks = if (dayTasks.isEmpty()) emptyList() else dayTasks.filter {
            !it.isCompleted && "${it.id}|${it.dateIso}" in skippedTaskKeys
        }
        val activeTasks = if (dayTasks.isEmpty()) emptyList() else dayTasks.filter {
            !it.isCompleted && "${it.id}|${it.dateIso}" !in skippedTaskKeys
        }
        val completedCount = doneHabits.size + doneTasks.size
        val skippedCount = skippedHabits.size + skippedTasks.size
        val activeCount = activeHabits.size + activeTasks.size
        val completionPercent = if (totalCount > 0 && !day.isAfter(state.today)) ((completedCount * 100f) / totalCount).roundToInt() else null
        val dayExpanded = state.expandedDays[iso] == true
        val completedExpanded = state.expandedCompletedDays[iso] == true

        val dateLabel = day.format(TimelineDateFmt)
        val dowLabel = day.format(TimelineDowFmt)

        Column(modifier = Modifier.fillMaxWidth()) {
            // Inline month header while preserving continuous left spine
            if (day.dayOfMonth == 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .weight(1f)
                                    .background(if (isFirstEpochDay) Color.Transparent else style.railColor)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .weight(1f)
                                    .background(style.railColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = if (isFirstEpochDay) 2.dp else 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = day.format(TimelineMonthYearFmt).uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp,
                            color = style.accent
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(style.railColor.copy(alpha = 0.65f))
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top
            ) {
                // Continuous vertical rail + day marker
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .height(13.dp)
                            .background(
                                if (isFirstEpochDay && day.dayOfMonth != 1) Color.Transparent else style.railColor
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(
                                when {
                                    isToday -> 11.dp
                                    hasDayContent -> 9.dp
                                    else -> 7.dp
                                }
                            )
                            .clip(CircleShape)
                            .background(
                                when {
                                    isToday -> style.accent
                                    hasDayContent -> Color.Transparent
                                    else -> style.railColor
                                }
                            )
                            .then(
                                if (!isToday && hasDayContent) {
                                    Modifier.border(1.8.dp, style.accent, CircleShape)
                                } else Modifier
                            )
                    )
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .weight(1f)
                            .background(style.railColor)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Compact day body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (hasDayContent) 8.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (!hasDayContent) 34.dp else 32.dp)
                            .then(
                                if (hasDayContent) {
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { state.expandedDays[iso] = !dayExpanded }
                                } else Modifier
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = dateLabel,
                                fontSize = if (hasDayContent || isToday) 14.sp else 13.sp,
                                fontWeight = if (hasDayContent || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isToday -> style.accent
                                    hasDayContent -> style.inkPrimary
                                    else -> style.inkSecondary
                                }
                            )
                            Text(
                                text = dowLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = style.inkMuted
                            )
                            if (dayMood != null) {
                                Text(
                                    text = MoodEmojis.emojiFor(dayMood),
                                    fontSize = 12.sp
                                )
                            }
                            if (dayJournals.isNotEmpty()) {
                                Text(
                                    text = "📝${dayJournals.size}",
                                    fontSize = 11.sp,
                                    color = style.inkSecondary
                                )
                            }
                            if (totalCount > 0 && !dayExpanded) {
                                Text(
                                    text = if (activeCount > 0) "$activeCount active" else "All done",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (activeCount > 0) style.accent else style.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasDayContent) {
                                if (completionPercent != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(style.accent.copy(alpha = if (style.isDark) 0.18f else 0.11f))
                                            .border(1.dp, style.accent.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "$completionPercent%",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = style.accent
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(style.chipBg)
                                        .border(1.dp, style.cardBorder, RoundedCornerShape(999.dp))
                                        .clickable { state.expandedDays[iso] = !dayExpanded }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (totalCount > 0) "$completedCount/$totalCount" else "Notes",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.inkSecondary
                                    )
                                    Icon(
                                        imageVector = if (dayExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                        contentDescription = if (dayExpanded) "Collapse tasks" else "Expand tasks",
                                        tint = style.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .then(
                                        if (hasDayContent) {
                                            Modifier
                                                .background(style.accent.copy(alpha = if (style.isDark) 0.18f else 0.12f))
                                                .border(1.dp, style.accent.copy(alpha = 0.30f), RoundedCornerShape(7.dp))
                                        } else Modifier
                                    )
                                    .clickable { onQuickAddForDate(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Add for $dateLabel",
                                    tint = if (totalCount > 0) style.accent else style.inkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    if (dayExpanded && (activeHabits.isNotEmpty() || activeTasks.isNotEmpty())) {
                        val phase4Actions = LocalPhase4Actions.current
                        val reduceMotion = ExecutingTheme.reduceMotion
                        val liteMode = LocalAppSettings.current.liteMode
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(style.cardBg.copy(alpha = if (style.isLite) 1f else 0.88f))
                                .border(1.dp, style.cardBorder, RoundedCornerShape(13.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            activeHabits.forEach { habit ->
                                val habitSkipped = dayLogs[habit.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED
                                ExecutingSwipeActionRow(
                                    enabled = dateEditable,
                                    isCompleted = false,
                                    isSkipped = habitSkipped,
                                    shape = RoundedCornerShape(8.dp),
                                    liteMode = liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteHabit(habit, iso)
                                        } else {
                                            onToggleHabitOnDate(habit, day)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipHabit(habit, iso) }
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenHabitDetail(habit.id) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        if (dateEditable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(19.dp)
                                                    .clip(CircleShape)
                                                    .border(1.6.dp, style.inkMuted.copy(alpha = 0.65f), CircleShape)
                                                    .clickable { onToggleHabitOnDate(habit, day) }
                                            )
                                        }
                                        Text(
                                            text = if (habitSkipped) "${habit.name} · Skipped" else habit.name,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (habitSkipped) style.inkMuted else style.inkPrimary,
                                            textDecoration = if (habitSkipped) TextDecoration.LineThrough else null,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (dateEditable && phase4Actions != null &&
                                            (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                        ) {
                                            val curVal = dayLogs[habit.id]?.recordedValue ?: 0.0
                                            val tgtVal = HabitScheduleEngine.effectiveTargetValue(habit)
                                            val unitTxt = LinkedTrackerEngine.effectiveHabitUnit(habit)
                                            val chipText = "${LinkedTrackerEngine.formatQuantity(curVal)}/${LinkedTrackerEngine.formatQuantity(tgtVal, unitTxt)}"
                                            Text(
                                                text = chipText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(style.accent.copy(alpha = 0.12f))
                                                    .clickable { phase4Actions.openQuickLogForHabit(habit, iso) }
                                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = style.inkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            activeTasks.forEach { task ->
                                val taskSkipped = "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                ExecutingSwipeActionRow(
                                    enabled = dateEditable,
                                    isCompleted = false,
                                    isSkipped = taskSkipped,
                                    shape = RoundedCornerShape(8.dp),
                                    liteMode = liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteTask(task)
                                        } else {
                                            onToggleTask(task)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipTask(task) }
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .then(
                                                if (dateEditable) Modifier.clickable { onToggleTask(task) }
                                                else Modifier
                                            )
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        if (dateEditable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(19.dp)
                                                    .clip(CircleShape)
                                                    .border(1.6.dp, style.accent.copy(alpha = 0.72f), CircleShape)
                                            )
                                        }
                                        Text(
                                            text = if (taskSkipped) "${task.title} · Skipped" else task.title,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (taskSkipped) style.inkMuted else style.inkPrimary,
                                            textDecoration = if (taskSkipped) TextDecoration.LineThrough else null,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!task.isCompleted && !taskSkipped && phase4Actions != null) {
                                            Icon(
                                                imageVector = Icons.Outlined.Timer,
                                                contentDescription = "Focus on ${task.title}",
                                                tint = style.accent,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { phase4Actions.launchFocusForTask(task) }
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = style.inkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (dayExpanded && completedCount > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { state.expandedCompletedDays[iso] = !completedExpanded }
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (completedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = style.inkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Completed  $completedCount",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = style.inkMuted
                            )
                        }

                        if (completedExpanded) {
                            val phase4Actions = LocalPhase4Actions.current
                            val reduceMotion = ExecutingTheme.reduceMotion
                            val liteMode = LocalAppSettings.current.liteMode
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(style.cardBg.copy(alpha = if (style.isLite) 0.9f else 0.7f))
                                    .border(1.dp, style.cardBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                doneHabits.forEach { habit ->
                                    ExecutingSwipeActionRow(
                                        enabled = dateEditable && phase4Actions != null,
                                        isCompleted = true,
                                        isSkipped = false,
                                        shape = RoundedCornerShape(8.dp),
                                        liteMode = liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeSkip = {
                                            phase4Actions?.swipeSkipHabit?.invoke(habit, iso)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 32.dp)
                                                .then(
                                                    if (dateEditable) Modifier.clickable { onToggleHabitOnDate(habit, day) }
                                                    else Modifier
                                                )
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(style.accent.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = style.accent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Text(
                                                text = habit.name,
                                                fontSize = 13.sp,
                                                color = style.inkMuted,
                                                textDecoration = TextDecoration.LineThrough,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                doneTasks.forEach { task ->
                                    ExecutingSwipeActionRow(
                                        enabled = dateEditable && phase4Actions != null,
                                        isCompleted = true,
                                        isSkipped = false,
                                        shape = RoundedCornerShape(8.dp),
                                        liteMode = liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeSkip = {
                                            phase4Actions?.swipeSkipTask?.invoke(task)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 32.dp)
                                                .then(
                                                    if (dateEditable) Modifier.clickable { onToggleTask(task) }
                                                    else Modifier
                                                )
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(style.accent.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = style.accent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Text(
                                                text = task.title,
                                                fontSize = 13.sp,
                                                color = style.inkMuted,
                                                textDecoration = TextDecoration.LineThrough,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (dayExpanded && skippedCount > 0) {
                        var skippedExpanded by rememberSaveable(iso) { mutableStateOf(false) }
                        val reduceMotion = ExecutingTheme.reduceMotion
                        val liteMode = LocalAppSettings.current.liteMode
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { skippedExpanded = !skippedExpanded }
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (skippedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = style.inkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Skipped  $skippedCount",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = style.inkMuted
                            )
                        }
                        if (skippedExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(style.cardBg.copy(alpha = if (style.isLite) 0.9f else 0.7f))
                                    .border(1.dp, style.cardBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                skippedHabits.forEach { habit ->
                                    ExecutingSwipeActionRow(
                                        enabled = dateEditable && phase4Actions != null,
                                        isCompleted = false,
                                        isSkipped = true,
                                        shape = RoundedCornerShape(8.dp),
                                        liteMode = liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, iso) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 32.dp)
                                                .clickable { onOpenHabitDetail(habit.id) }
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = habit.name,
                                                fontSize = 13.sp,
                                                color = style.inkMuted,
                                                textDecoration = TextDecoration.LineThrough,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (dateEditable && phase4Actions != null) {
                                                Text(
                                                    text = "Restore",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = style.accent,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { phase4Actions.unskipHabit(habit, iso) }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                skippedTasks.forEach { task ->
                                    ExecutingSwipeActionRow(
                                        enabled = dateEditable && phase4Actions != null,
                                        isCompleted = false,
                                        isSkipped = true,
                                        shape = RoundedCornerShape(8.dp),
                                        liteMode = liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 32.dp)
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = task.title,
                                                fontSize = 13.sp,
                                                color = style.inkMuted,
                                                textDecoration = TextDecoration.LineThrough,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (dateEditable && phase4Actions != null) {
                                                Text(
                                                    text = "Restore",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = style.accent,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { phase4Actions.unskipTask(task) }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (dayExpanded && (dayMood != null || dayJournals.isNotEmpty())) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(style.cardBg.copy(alpha = if (style.isLite) 0.96f else 0.80f))
                                .border(1.dp, style.cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (dayMood != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mood",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.inkSecondary
                                    )
                                    Text(
                                        text = MoodEmojis.emojiFor(dayMood),
                                        fontSize = 15.sp
                                    )
                                }
                            }
                            if (dayJournals.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "JOURNAL (${dayJournals.size})",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = style.inkMuted
                                    )
                                    if (onOpenJournal != null) {
                                        Text(
                                            text = "Open →",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onOpenJournal() }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (appLockEnabled || !showJournalPreviews) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = style.inkMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (appLockEnabled) {
                                                "${dayJournals.size} private reflection${if (dayJournals.size == 1) "" else "s"}"
                                            } else {
                                                "${dayJournals.size} journal ${if (dayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                            },
                                            fontSize = 12.sp,
                                            color = style.inkSecondary
                                        )
                                    }
                                } else {
                                    dayJournals.forEach { entry ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(style.chipBg.copy(alpha = 0.7f))
                                                .then(if (onOpenJournal != null) Modifier.clickable { onOpenJournal() } else Modifier)
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = entry.style.displayName,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = style.accent
                                                )
                                                entry.moodLevel?.let { lvl ->
                                                    Text(text = MoodEmojis.emojiFor(lvl), fontSize = 12.sp)
                                                }
                                            }
                                            Text(
                                                text = entry.content,
                                                fontSize = 12.5.sp,
                                                color = style.inkPrimary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (dayExpanded && (totalCount > 0 || isToday)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onQuickAddForDate(day) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(style.chipBg)
                                    .border(1.dp, style.cardBorder, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = style.inkMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "Add task",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = style.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
