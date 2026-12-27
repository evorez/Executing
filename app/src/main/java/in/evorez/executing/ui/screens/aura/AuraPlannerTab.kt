package `in`.evorez.executing.ui.screens.aura

import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.swipeSkipTask
import `in`.evorez.executing.ui.unskipTask
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun AuraPlannerTab(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleBlockCompleted: (PlannerBlockEntity) -> Unit,
    onDeleteBlock: (PlannerBlockEntity) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenCreateBlock: () -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val today = rememberCurrentLocalDate()
    var mode by rememberSaveable { mutableStateOf(AuraPlannerMode.DAY) }
    val plannerListState = rememberLazyListState()

    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH) }
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(selectedDate, firstDayOfWeek) {
        selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    val timelineItems = remember(selectedDate, selectedIso, allHabits, allLogs, allTasks, allBlocks, today) {
        val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
        val dayLogs = allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
        val blocksForDay = allBlocks.filter { b ->
            b.dateIso == selectedIso || (b.recurrenceMask != 0 && (b.recurrenceMask and (1 shl (selectedDate.dayOfWeek.value - 1))) != 0)
        }.mapIndexed { idx, block ->
            AuraTimelineItem(
                id = "blk_${block.id}",
                title = block.title,
                startMinutes = block.startMinutes,
                endMinutes = block.endMinutes,
                isCompleted = block.isCompleted,
                tintKind = idx % 4,
                iconKey = "bolt",
                onToggle = { if (dateEditable) onToggleBlockCompleted(block) },
                onOpenDetail = onOpenFocus
            )
        }
        val habitBlocks = HabitScheduleEngine.habitsForDate(allHabits, dayLogs, selectedDate)
            .mapIndexedNotNull { idx, h ->
                val start = h.startTimeMinutes ?: h.reminderTimeMinutes ?: return@mapIndexedNotNull null
                val dayState = HabitScheduleEngine.resolveDayState(h, selectedDate, dayLogs[h.id], today)
                val done = dayState == HabitDayState.COMPLETED
                val skipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                AuraTimelineItem(
                    id = "hab_${h.id}",
                    title = h.name,
                    startMinutes = start,
                    endMinutes = (start + 45).coerceAtMost(1439),
                    isCompleted = done,
                    isSkipped = skipped,
                    habit = h,
                    tintKind = (idx + 1) % 4,
                    iconKey = h.iconKey,
                    onToggle = { if (dateEditable) onToggleHabitOnDate(h, selectedDate) },
                    onOpenDetail = { onOpenHabitDetail(h.id) }
                )
            }
        (blocksForDay + habitBlocks).sortedBy { it.startMinutes }
    }

    val canCompleteSelectedDate = remember(selectedDate, today) {
        HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    }

    val dayTasks = remember(allTasks, selectedIso) {
        allTasks.filter { it.dateIso == selectedIso }
    }
    val moodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val selectedDayMood = remember(trackerLogs, moodTrackerId, selectedIso) {
        moodTrackerId?.let { id ->
            trackerLogs.firstOrNull { it.trackerId == id && it.dateIso == selectedIso }?.value?.roundToInt()?.coerceIn(1, 5)
        }
    }
    val journalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val selectedDayJournals = remember(journalsByDate, selectedIso) { journalsByDate[selectedIso].orEmpty() }

    val nowMinutes = remember(selectedDate, today) {
        if (selectedDate == today) {
            val now = LocalTime.now()
            now.hour * 60 + now.minute
        } else {
            -1
        }
    }

    LazyColumn(
        state = plannerListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val plannerJournalStyle = remember(palette, resolved.liteMode) {
                UniversalTimelineStyle(
                    accent = palette.accent,
                    onAccent = Color.White,
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    inkMuted = palette.inkMuted,
                    cardBg = palette.cardBg,
                    cardBorder = palette.cardBorder,
                    chipBg = palette.chipInactiveBg,
                    railColor = palette.cardBorder,
                    isDark = palette.isDark,
                    isLite = resolved.liteMode
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_planner),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    ),
                    color = palette.inkPrimary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UniversalJournalPillChip(style = plannerJournalStyle, onClick = onOpenJournal)

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                            .clickable { onOpenCreateBlock() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Text(stringResource(R.string.ui_block),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                }
            }
        }

        // Frosted 7-day calendar strip matching Screenshot 2
        item {
            AuraCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectDate(selectedDate.minusWeeks(1)) },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = stringResource(R.string.a11y_previous_week), tint = palette.inkSecondary)
                    }

                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isSelected -> palette.accent
                                        isToday -> palette.accentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(day) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = DateLabels.weekdayShort(day.dayOfWeek),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White.copy(alpha = 0.88f) else palette.inkMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected -> Color.White
                                    isToday -> palette.accent
                                    else -> palette.inkPrimary
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = { onSelectDate(selectedDate.plusWeeks(1)) },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = stringResource(R.string.a11y_next_week), tint = palette.inkSecondary)
                    }
                }
            }
        }

        item(key = "aura_planner_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                sectionTitle = "Planner Widgets",
                lazyListState = plannerListState,
                showHeaderWhenEmpty = false
            )
        }

        // Day / Week / Month Segmented Switcher + Date subheader
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.chipInactiveBg)
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AuraPlannerMode.entries.forEach { m ->
                            val active = mode == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) palette.cardBg else Color.Transparent)
                                    .clickable { mode = m }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = m.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) palette.inkPrimary else palette.inkSecondary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedDate.format(dateFormatter),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = palette.inkSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val totalDayItems = timelineItems.size + dayTasks.size
                        val doneDayItems = timelineItems.count { it.isCompleted } + dayTasks.count { it.isCompleted }
                        if (totalDayItems > 0) {
                            val dayPct = ((doneDayItems * 100f) / totalDayItems).roundToInt()
                            Text(
                                text = "$dayPct%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        }
                        if (nowMinutes >= 0) {
                            Text(
                                text = "Now · ${formatTime12Hour(nowMinutes)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }
                }
            }
        }

        when (mode) {
            AuraPlannerMode.DAY -> {
                if (timelineItems.isEmpty()) {
                    item {
                        AuraCard(cornerRadius = 22.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No timed blocks for ${selectedDate.format(dateFormatter)}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.inkPrimary
                                )
                                Text(stringResource(R.string.ui_add_a_time_block_or_assign_a_time_to_a_habit_to_build_you),
                                    fontSize = 13.sp,
                                    color = palette.inkSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onOpenCreateBlock,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.ui_schedule_a_block))
                                }
                            }
                        }
                    }
                } else {
                    items(timelineItems.size, key = { idx -> timelineItems[idx].id }) { idx ->
                        val item = timelineItems[idx]
                        val nextItem = timelineItems.getOrNull(idx + 1)
                        val durationMin = (item.endMinutes - item.startMinutes).coerceAtLeast(15)
                        val durationLabel = when {
                            durationMin >= 60 && durationMin % 60 == 0 -> "${durationMin / 60}h"
                            durationMin >= 60 -> "${durationMin / 60}h ${durationMin % 60}m"
                            else -> "${durationMin}m"
                        }
                        val capsuleHeight = (54 + ((durationMin - 15) / 15) * 7).coerceIn(54, 102).dp
                        val glassAlpha = if (resolved.liteMode || !resolved.glassEnabled) 1f else resolved.effectiveTransparency.coerceIn(0.62f, 0.94f)
                        val isActiveNow = nowMinutes in item.startMinutes..item.endMinutes
                        val iconTint = when (item.tintKind) {
                            0 -> palette.mintInk
                            1 -> palette.accent
                            2 -> palette.peachInk
                            else -> palette.skyInk
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { item.onOpenDetail() }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left timestamp column
                                Column(
                                    modifier = Modifier.width(62.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatTime12Hour(item.startMinutes),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isActiveNow) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActiveNow) palette.accent else palette.inkMuted
                                    )
                                    if (isActiveNow) {
                                        Text(stringResource(R.string.ui_live),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.accent
                                        )
                                    }
                                }

                                // Central vertical frosted capsule
                                Box(
                                    modifier = Modifier.width(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val capsuleBrush = if (item.isCompleted) {
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.accentMid.copy(alpha = 0.96f),
                                                palette.accentDeep.copy(alpha = 0.96f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (palette.isDark) 0.16f else (glassAlpha * 0.86f)),
                                                palette.cardBg.copy(alpha = glassAlpha * 0.72f)
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(capsuleHeight)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(capsuleBrush)
                                            .border(
                                                width = if (isActiveNow) 1.5.dp else 1.dp,
                                                color = when {
                                                    item.isCompleted -> palette.accent.copy(alpha = 0.55f)
                                                    isActiveNow -> palette.accent.copy(alpha = 0.8f)
                                                    else -> palette.cardBorder.copy(alpha = 0.88f)
                                                },
                                                shape = RoundedCornerShape(22.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (item.habit?.emoji?.isNotBlank() == true) {
                                            Text(text = item.habit.emoji, fontSize = 19.sp)
                                        } else {
                                            Icon(
                                                imageVector = auraHabitIcon(item.iconKey),
                                                contentDescription = null,
                                                tint = if (item.isCompleted) Color.White else iconTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Right frosted row content + circular check button
                                val timelineHabit = item.habit
                                val phase4Actions = LocalPhase4Actions.current
                                val appSettings = ExecutingTheme.settings
                                val reduceMotion = ExecutingTheme.reduceMotion
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    modifier = Modifier.weight(1f),
                                    enabled = canCompleteSelectedDate && timelineHabit != null && phase4Actions != null,
                                    isCompleted = item.isCompleted,
                                    isSkipped = item.isSkipped,
                                    shape = RoundedCornerShape(18.dp),
                                    liteMode = appSettings.liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        timelineHabit?.let { phase4Actions?.swipeCompleteHabit?.invoke(it, selectedIso) }
                                    },
                                    onSwipeSkip = {
                                        timelineHabit?.let { phase4Actions?.swipeSkipHabit?.invoke(it, selectedIso) }
                                    }
                                ) {
                                    AuraCard(
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "${formatTime12Hour(item.startMinutes)} – ${formatTime12Hour(item.endMinutes)} · $durationLabel",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.inkSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (item.isSkipped) "${item.title} · Skipped" else item.title,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (item.isCompleted || item.isSkipped) palette.inkMuted else palette.inkPrimary,
                                                    textDecoration = if (item.isCompleted || item.isSkipped) TextDecoration.LineThrough else TextDecoration.None,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (canCompleteSelectedDate) {
                                                Spacer(modifier = Modifier.width(8.dp))

                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(if (item.isCompleted) palette.accent else palette.cardSoftBg)
                                                        .border(
                                                            width = if (item.isCompleted) 0.dp else 1.5.dp,
                                                            color = if (item.isCompleted) Color.Transparent else palette.inkMuted.copy(alpha = 0.55f),
                                                            shape = CircleShape
                                                        )
                                                        .clickable { item.onToggle() },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (item.isCompleted) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = stringResource(R.string.a11y_done),
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Dashed timeline connector + gap indicator between consecutive blocks
                            if (nextItem != null) {
                                val gapMin = (nextItem.startMinutes - item.endMinutes).coerceAtLeast(0)
                                val gapLabel = when {
                                    gapMin >= 60 && gapMin % 60 == 0 -> "${gapMin / 60}h gap"
                                    gapMin >= 60 -> "${gapMin / 60}h ${gapMin % 60}m gap"
                                    gapMin >= 5 -> "$gapMin min gap"
                                    else -> null
                                }
                                val spineColor = palette.cardBorder.copy(alpha = 0.9f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(modifier = Modifier.width(62.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .height(if (gapLabel != null) 34.dp else 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxHeight().width(2.dp)) {
                                            drawLine(
                                                color = spineColor,
                                                start = Offset(size.width / 2f, 0f),
                                                end = Offset(size.width / 2f, size.height),
                                                strokeWidth = 3f,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                            )
                                        }
                                    }
                                    if (gapLabel != null) {
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = gapLabel,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (dayTasks.isNotEmpty()) {
                    item {
                        val phase4Actions = LocalPhase4Actions.current
                        val appSettings = ExecutingTheme.settings
                        val reduceMotion = ExecutingTheme.reduceMotion
                        AuraCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.ui_unscheduled_tasks), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.inkPrimary)
                                dayTasks.forEach { task ->
                                    val isSkipped = !task.isCompleted &&
                                        "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                        enabled = canCompleteSelectedDate && phase4Actions != null,
                                        isCompleted = task.isCompleted,
                                        isSkipped = isSkipped,
                                        shape = RoundedCornerShape(10.dp),
                                        liteMode = appSettings.liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                        onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                                        onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (canCompleteSelectedDate) Modifier.clickable { onToggleTask(task) }
                                                    else Modifier
                                                )
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (canCompleteSelectedDate) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    tint = when {
                                                        task.isCompleted -> palette.mintInk
                                                        isSkipped -> palette.inkMuted
                                                        else -> palette.inkMuted
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                                color = if (task.isCompleted || isSkipped) palette.inkMuted else palette.inkPrimary,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSkipped && canCompleteSelectedDate && phase4Actions != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = palette.mintInk.copy(alpha = 0.14f),
                                                    modifier = Modifier.clickable { phase4Actions.unskipTask(task) }
                                                ) {
                                                    Text(stringResource(R.string.ui_restore),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.mintInk,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                if (selectedDayMood != null || selectedDayJournals.isNotEmpty()) {
                    item(key = "aura_day_mood_journal") {
                        AuraCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedDayMood != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(stringResource(R.string.ui_mood),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = MoodEmojis.emojiFor(selectedDayMood),
                                            fontSize = 18.sp
                                        )
                                    }
                                }
                                if (selectedDayJournals.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Journal (${selectedDayJournals.size})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.inkPrimary
                                        )
                                        Text(stringResource(R.string.ui_open),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.accent,
                                            modifier = Modifier.clickable { onOpenJournal() }
                                        )
                                    }
                                    if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = if (appLockEnabled) {
                                                    "${selectedDayJournals.size} private reflection(s)"
                                                } else {
                                                    "${selectedDayJournals.size} journal ${if (selectedDayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                                },
                                                fontSize = 13.sp,
                                                color = palette.inkSecondary
                                            )
                                        }
                                    } else {
                                        selectedDayJournals.forEach { entry ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.cardSoftBg)
                                                    .clickable { onOpenJournal() }
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = entry.style.displayName,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.accent
                                                    )
                                                    entry.moodLevel?.let { lvl ->
                                                        Text(text = MoodEmojis.emojiFor(lvl), fontSize = 12.sp)
                                                    }
                                                }
                                                Text(
                                                    text = entry.content,
                                                    fontSize = 13.sp,
                                                    color = palette.inkPrimary,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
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

            AuraPlannerMode.WEEK -> {
                val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
                items(weekDays, key = { it.toString() }) { day ->
                    val iso = day.toString()
                    val dayLogsMap = allLogs.filter { it.dateIso == iso }.associateBy { it.habitId }
                    val schedHabits = HabitScheduleEngine.habitsForDate(allHabits, dayLogsMap, day)
                    val dayBlocks = allBlocks.filter { it.dateIso == iso }
                    val scheduledCount = schedHabits.size + dayBlocks.size
                    val doneCount = schedHabits.count {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogsMap[it.id], today) == HabitDayState.COMPLETED
                    } + dayBlocks.count { it.isCompleted }
                    val isFuture = day.isAfter(today)
                    val dayPct = if (scheduledCount > 0 && !isFuture) ((doneCount * 100f) / scheduledCount).roundToInt() else null
                    val hasJournal = journalsByDate.containsKey(iso)
                    AuraCard(
                        cornerRadius = 18.dp,
                        onClick = {
                            onSelectDate(day)
                            mode = AuraPlannerMode.DAY
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = DateLabels.weekdayFull(day.dayOfWeek),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (day == selectedDate) palette.accent else palette.inkPrimary
                                )
                                Text(
                                    text = day.format(DateTimeFormatter.ofPattern("d MMM")) + if (hasJournal) " · 📝" else "",
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary
                                )
                            }
                            Text(
                                text = when {
                                    isFuture && scheduledCount > 0 -> "$scheduledCount planned"
                                    dayPct != null -> "$scheduledCount scheduled · $dayPct%"
                                    else -> "$scheduledCount scheduled"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.accent
                            )
                        }
                    }
                }
            }

            AuraPlannerMode.MONTH -> {
                item {
                    val calController = rememberUniversalCalendarController(
                        initialSelectedDate = selectedDate,
                        initialExpanded = true
                    )
                    val baseCalStyle = defaultBasicCalendarStyle()
                    val auraCalStyle = baseCalStyle.copy(
                        containerBg = palette.cardBg,
                        containerBorder = palette.cardBorder,
                        titleColor = palette.inkPrimary,
                        weekdayColor = palette.inkSecondary,
                        navButtonBg = palette.chipInactiveBg,
                        navButtonIcon = palette.inkPrimary,
                        accent = palette.accent,
                        onAccent = resolveAccentOnColor(palette.accent),
                        selectedBg = palette.accent,
                        selectedBorder = palette.accent,
                        selectedText = resolveAccentOnColor(palette.accent),
                        todayBorder = palette.accent,
                        todayText = palette.accent,
                        defaultCellBg = palette.cardSoftBg,
                        defaultCellBorder = palette.cardBorder,
                        defaultCellText = palette.inkPrimary,
                        futureMutedText = palette.inkMuted,
                        allDoneBg = palette.mintBg,
                        allDoneText = palette.mintInk,
                        partialBg = palette.accentSoft,
                        missedBg = palette.peachBg,
                        plannedBg = palette.skyBg,
                        primaryDotColor = palette.accent,
                        secondaryDotColor = palette.mintInk,
                        tertiaryDotColor = palette.peachInk,
                        showContainerCard = false
                    )
                    val auraMonthLogsByDate = remember(allLogs) {
                        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
                    }
                    AuraCard(cornerRadius = 22.dp) {
                        UniversalExpandableCalendar(
                            controller = calController,
                            style = auraCalStyle,
                            visualCacheKey = Triple(allBlocks, allHabits, auraMonthLogsByDate to journalsByDate),
                            dayVisualFor = { d ->
                                val dIso = d.toString()
                                val dLogs = auraMonthLogsByDate[dIso].orEmpty()
                                val dHabits = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                                val dBlocks = allBlocks.filter { it.dateIso == dIso }
                                val totalScheduled = dHabits.size + dBlocks.size
                                val doneCount = dHabits.count {
                                    HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                                } + dBlocks.count { it.isCompleted }
                                val status = when {
                                    totalScheduled == 0 -> CalendarCompletionStatus.NONE
                                    d.isAfter(today) -> CalendarCompletionStatus.PLANNED
                                    doneCount == totalScheduled -> CalendarCompletionStatus.ALL_DONE
                                    doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                                    else -> CalendarCompletionStatus.SCHEDULED
                                }
                                CalendarDayCellVisual(
                                    status = status,
                                    hasPrimaryDot = totalScheduled > 0,
                                    hasSecondaryDot = journalsByDate.containsKey(dIso)
                                )
                            },
                            today = today,
                            onDateSelected = {
                                onSelectDate(it)
                            }
                        )
                    }
                }

                if (selectedDayJournals.isNotEmpty()) {
                    item(key = "aura_month_journals") {
                        AuraCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Journal (${selectedDayJournals.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.inkPrimary
                                    )
                                    Text(stringResource(R.string.ui_open),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent,
                                        modifier = Modifier.clickable { onOpenJournal() }
                                    )
                                }
                                if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (appLockEnabled) {
                                                "${selectedDayJournals.size} private reflection(s)"
                                            } else {
                                                "${selectedDayJournals.size} journal ${if (selectedDayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                            },
                                            fontSize = 13.sp,
                                            color = palette.inkSecondary
                                        )
                                    }
                                } else {
                                    selectedDayJournals.forEach { entry ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoftBg)
                                                .clickable { onOpenJournal() }
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = entry.style.displayName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.accent
                                                )
                                                entry.moodLevel?.let { lvl ->
                                                    Text(text = MoodEmojis.emojiFor(lvl), fontSize = 12.sp)
                                                }
                                            }
                                            Text(
                                                text = entry.content,
                                                fontSize = 13.sp,
                                                color = palette.inkPrimary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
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
    }
}
