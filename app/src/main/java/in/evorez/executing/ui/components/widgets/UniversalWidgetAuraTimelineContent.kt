package `in`.evorez.executing.ui.components.widgets

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.screens.mochi.MochiClayFlame3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayIcon3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayProgressBar
import `in`.evorez.executing.ui.screens.mochi.MochiClayTarget3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayWeeklyChart
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun UniversalWidgetAuraTimelineContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    swipeEnabled: Boolean,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE -> {
            val daySpan = when {
                expandedTall -> 4
                compact -> 2
                else -> 3
            }
            val timelineDays = remember(metrics.today, daySpan) {
                (daySpan downTo 0).map { metrics.today.plusDays(it.toLong()) }
            }
            val logsByDate = remember(data.allLogs) {
                data.allLogs.groupBy { it.dateIso }.mapValues { (_, l) -> l.associateBy { it.habitId } }
            }
            val moodTrackerId = remember(data.trackers) { data.trackers.firstOrNull { it.key == "mood" }?.id }
            val moodByDate = remember(data.trackerLogs, moodTrackerId) {
                if (moodTrackerId == null) emptyMap()
                else data.trackerLogs.filter { it.trackerId == moodTrackerId }
                    .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
            }
            val journalsByDate = remember(data.journalEntries) { data.journalEntries.groupBy { it.dateIso } }
            var completedExpanded by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_timeline),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.accentSoft)
                                .clickable { onOpenHabits() }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(stringResource(R.string.ui_tasks),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.accent
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                timelineDays.forEachIndexed { dayIndex, day ->
                    val iso = day.toString()
                    val isToday = day == metrics.today
                    val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(day, metrics.today)
                    val dayLogs = logsByDate[iso].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(data.allHabits, dayLogs, day)
                    val doneCount = sched.count {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today) == HabitDayState.COMPLETED
                    }
                    val activeList = sched.filter {
                        val st = HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today)
                        st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                    }
                    val doneList = sched.filter {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today) == HabitDayState.COMPLETED
                    }
                    val dateLabel = day.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
                    val dowLabel = day.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(18.dp).padding(top = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isToday) 10.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) tokens.accent else Color.Transparent)
                                    .border(
                                        width = if (isToday) 0.dp else 1.6.dp,
                                        color = if (sched.isNotEmpty()) tokens.accent else tokens.inkMuted.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                            )
                            if (dayIndex < timelineDays.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .height(if (sched.isEmpty()) 18.dp else 44.dp)
                                        .background(tokens.trackBg)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isToday) tokens.accent else tokens.inkPrimary
                                    )
                                    Text(
                                        text = dowLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkMuted
                                    )
                                }
                                if (sched.isNotEmpty()) {
                                    val dayPct = ((doneCount * 100f) / sched.size).roundToInt()
                                    Text(
                                        text = "$doneCount/${sched.size} · $dayPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.accent
                                    )
                                }
                            }

                            val phase4Actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
                            val reduceMotion = ExecutingTheme.reduceMotion
                            activeList.take(if (compact) 1 else 2).forEach { habit ->
                                val habitSkipped = dayLogs[habit.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = swipeEnabled && dateEditable,
                                    isCompleted = false,
                                    isSkipped = habitSkipped,
                                    shape = RoundedCornerShape(10.dp),
                                    liteMode = data.settings.liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteHabit(habit, iso)
                                        } else {
                                            onToggleHabitToday(habit)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipHabit(habit, iso) }
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.trackBg.copy(alpha = 0.55f))
                                            .clickable { onOpenHabitDetail(habit.id) }
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val habitAccent = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                                            habit = habit,
                                            isDark = ExecutingTheme.resolved.isDark,
                                            themeAccent = tokens.accent
                                        )
                                        if (dateEditable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(17.dp)
                                                    .clip(CircleShape)
                                                    .border(1.5.dp, habitAccent.copy(alpha = 0.78f), CircleShape)
                                                    .clickable { onToggleHabitToday(habit) }
                                            )
                                        }
                                        Text(
                                            text = buildString {
                                                if (habit.emoji.isNotBlank()) append("${habit.emoji} ")
                                                append(habit.name)
                                                if (habitSkipped) append(" · Skipped")
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (habitSkipped) TextDecoration.LineThrough else null
                                            ),
                                            color = if (habitSkipped) tokens.inkMuted else tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (dateEditable && phase4Actions != null &&
                                            (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                        ) {
                                            val curVal = dayLogs[habit.id]?.recordedValue ?: 0.0
                                            val tgtVal = HabitScheduleEngine.effectiveTargetValue(habit)
                                            Text(
                                                text = "${LinkedTrackerEngine.formatQuantity(curVal)}/${LinkedTrackerEngine.formatQuantity(tgtVal)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = tokens.accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(tokens.accent.copy(alpha = 0.14f))
                                                    .clickable { phase4Actions.openQuickLogForHabit(habit, iso) }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (doneList.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { completedExpanded = !completedExpanded }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (completedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = tokens.inkMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Completed ${doneList.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkMuted
                                    )
                                }
                                if (completedExpanded) {
                                    doneList.take(2).forEach { habit ->
                                        val prefix = if (habit.emoji.isNotBlank()) "${habit.emoji} " else ""
                                        Text(
                                            text = "✓ $prefix${habit.name}",
                                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                            color = tokens.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            val dayMood = moodByDate[iso]
                            val dayJournals = journalsByDate[iso].orEmpty()
                            if (dayMood != null || dayJournals.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(tokens.trackBg.copy(alpha = 0.45f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (dayMood != null) {
                                        Text("Mood ${MoodEmojis.emojiFor(dayMood)}", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                                    }
                                    if (dayJournals.isNotEmpty() && data.settings.canShowJournalPreviews() && !data.settings.hideSensitiveWidgets) {
                                        Text(
                                            text = "📝 ${dayJournals.first().content}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.inkPrimary,
                                            maxLines = 1,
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

        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE -> {
            val todayIso = metrics.todayIso
            val blockItems = remember(data.allBlocks, data.activeHabits, data.allLogs, metrics.today) {
                val explicitBlocks = data.allBlocks.filter { b ->
                    b.dateIso == todayIso || (b.recurrenceMask != 0 && (b.recurrenceMask and (1 shl (metrics.today.dayOfWeek.value - 1))) != 0)
                }.map { Triple(it.title, it.startMinutes to it.endMinutes, it.isCompleted) }

                val timedHabits = metrics.scheduledToday.mapNotNull { h ->
                    val start = h.startTimeMinutes ?: h.reminderTimeMinutes ?: return@mapNotNull null
                    val done = HabitScheduleEngine.resolveDayState(h, metrics.today, metrics.todayLogsMap[h.id], metrics.today) == HabitDayState.COMPLETED
                    Triple(h.name, start to (start + h.durationMinutes.coerceAtLeast(30)).coerceAtMost(1439), done)
                }
                (explicitBlocks + timedHabits).sortedBy { it.second.first }
            }
            val nowMinutes = remember { LocalTime.now().hour * 60 + LocalTime.now().minute }
            val shown = blockItems.take(if (expandedTall) 5 else if (compact) 2 else 3)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = metrics.today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = formatTime12Hour(nowMinutes),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accent
                        )
                    }
                }

                if (shown.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.trackBg.copy(alpha = 0.6f))
                            .clickable { onOpenHabits() }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_add_timed_habits_or_planner_blocks_for_capsule_timeline),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    }
                } else {
                    shown.forEach { (title, range, done) ->
                        val (startM, endM) = range
                        val durMin = (endM - startM).coerceAtLeast(15)
                        val durLabel = if (durMin >= 60) "${durMin / 60}h" + (if (durMin % 60 > 0) " ${durMin % 60}m" else "") else "${durMin}m"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatTime12Hour(startM),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!done && startM <= nowMinutes && nowMinutes < endM) tokens.accent else tokens.inkMuted,
                                modifier = Modifier.width(52.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (done) tokens.mintSoft else tokens.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Outlined.Check else Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (done) tokens.mint else tokens.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${formatTime12Hour(startM)} – ${formatTime12Hour(endM)} · $durLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (done) TextDecoration.LineThrough else null
                                    ),
                                    color = if (done) tokens.inkMuted else tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
internal fun UniversalWidgetMochiContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showTitle) {
                        Text(stringResource(R.string.ui_consistency), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                    Text("${metrics.weeklyRatePercent}%", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                    if (!compact) {
                        val deltaTxt = when {
                            metrics.weekDelta > 0 -> "↑ +${metrics.weekDelta}% this week"
                            metrics.weekDelta < 0 -> "↓ ${metrics.weekDelta}% this week"
                            else -> "0% this week"
                        }
                        Text(deltaTxt, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (metrics.weekDelta >= 0) tokens.mint else tokens.flame)
                    }
                }
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayTarget3D(size = if (compact) 52.dp else 66.dp)
                } else {
                    ExecutingProgressRing(
                        progress = metrics.weeklyRatePercent / 100f,
                        centerLabel = "${metrics.weeklyRatePercent}%",
                        size = if (compact) 54.dp else 66.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                }
            }
        }

        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_weekly_activity), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Text("${metrics.weeklyRatePercent}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                    }
                }
                when (widget.style.graphStyle) {
                    WidgetGraphStyle.LINE -> {
                        MomentumWaveCanvas(metrics.weekDayFractions, tokens, heightDp = if (compact) 60 else 86)
                    }
                    WidgetGraphStyle.RING -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${metrics.completedTodayCount}/${metrics.totalTodayCount} today", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary)
                            ExecutingProgressRing(
                                progress = metrics.weeklyRatePercent / 100f,
                                centerLabel = "${metrics.weeklyRatePercent}%",
                                size = if (compact) 56.dp else 72.dp,
                                strokeWidth = 6.dp,
                                progressColor = tokens.accent
                            )
                        }
                    }
                    WidgetGraphStyle.BAR -> {
                        if (renderEdition == AppEdition.MOCHI) {
                            MochiClayWeeklyChart(dayValues = metrics.weekDayFractions, chartHeight = if (compact) 74.dp else 98.dp)
                        } else {
                            val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
                            val labels = remember(firstDayOfWeek) {
                                (0..6).map { offset ->
                                    firstDayOfWeek.plus(offset.toLong())
                                        .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (compact) 70.dp else 94.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                metrics.weekDayFractions.forEachIndexed { idx, frac ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tokens.trackBg),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(frac.coerceIn(0.08f, 1f))
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Brush.verticalGradient(listOf(tokens.accent, tokens.accentDeep)))
                                            )
                                        }
                                        Text(labels.getOrElse(idx) { "" }, style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.MOCHI_STREAK_FLAME -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayFlame3D(size = 24.dp, animate = metrics.bestStreak > 0)
                } else {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tokens.flame, modifier = Modifier.size(22.dp))
                }
                Text("${metrics.bestStreak}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                if (showTitle) {
                    Text(if (compact) "Streak" else "Day Streak", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
            }
        }

        UniversalWidgetKind.MOCHI_QUICK_FOCUS -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (renderEdition == AppEdition.MOCHI) {
                        MochiClayIcon3D(iconKey = "focus", size = 24.dp)
                    } else {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                    }
                    if (showTitle) {
                        Text(stringResource(R.string.shortcut_focus_short), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                }
                Text(
                    text = if (data.settings.activeFocusRunning) "Active" else "${data.settings.defaultPomodoroWorkMin} min",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = tokens.inkPrimary
                )
                if (!compact) {
                    Text(stringResource(R.string.ui_tap_to_start_sprint), style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                }
            }
        }

        UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> {
            val frac = if (metrics.totalTodayCount == 0) 0f else metrics.completedTodayCount.toFloat() / metrics.totalTodayCount.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (showTitle) {
                        Text(stringResource(R.string.ui_today_s_progress), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                    Text("${metrics.completedTodayCount} / ${metrics.totalTodayCount}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
                }
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayProgressBar(progress = frac, height = if (compact) 10.dp else 13.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 10.dp else 13.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.trackBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(tokens.accentDeep, tokens.accent)))
                        )
                    }
                }
            }
        }

        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> {
            val isMoodSource = widget.style.dataSource == WidgetDataSource.MOOD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogHydration() },
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (renderEdition == AppEdition.MOCHI && !isMoodSource) {
                        MochiClayIcon3D(iconKey = "water", size = 24.dp)
                    } else {
                        Icon(
                            if (isMoodSource) Icons.Outlined.Bolt else Icons.Outlined.WaterDrop,
                            contentDescription = null,
                            tint = tokens.sky,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (showTitle) {
                        Text(if (isMoodSource) "Mood" else "Water", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                }
                if (isMoodSource) {
                    val moodTrackerId = remember(data.trackers) { data.trackers.firstOrNull { it.key == "mood" }?.id }
                    val todayMood = remember(moodTrackerId, data.trackerLogs, metrics.todayIso) {
                        moodTrackerId?.let { id ->
                            data.trackerLogs.firstOrNull { it.trackerId == id && it.dateIso == metrics.todayIso }?.value?.roundToInt()?.coerceIn(1, 5)
                        }
                    }
                    Text(
                        text = if (todayMood != null) MoodEmojis.emojiFor(todayMood) else "—",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.inkPrimary
                    )
                    Text(stringResource(R.string.ui_mood_check_in), style = MaterialTheme.typography.labelSmall, color = tokens.sky)
                } else {
                    Text("${metrics.hydrationCount} / ${metrics.hydrationTarget}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                    Text(if (compact) "Hydration" else "Tap to +1 glass", style = MaterialTheme.typography.labelSmall, color = tokens.sky)
                }
            }
        }

        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> {
            val withReminders = remember(data.activeHabits, compact, expandedTall) {
                data.activeHabits
                    .filter { it.reminderMode != ReminderMode.NONE && it.reminderTimeMinutes != null }
                    .sortedBy { it.reminderTimeMinutes }
                    .take(if (expandedTall) 4 else if (compact) 1 else 2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showTitle) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.a11y_reminders), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                }
                if (withReminders.isEmpty()) {
                    Text(stringResource(R.string.ui_no_active_habit_reminders), style = MaterialTheme.typography.bodySmall, color = tokens.inkMuted)
                } else {
                    withReminders.forEach { h ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(h.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(formatTime12Hour(h.reminderTimeMinutes ?: 480), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}
