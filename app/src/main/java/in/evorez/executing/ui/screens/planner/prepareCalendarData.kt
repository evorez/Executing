package `in`.evorez.executing.ui.screens.planner

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.ResolvedTimetableOccurrence
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.ExecutionScoreBreakdown
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Immutable
internal data class CalendarDayCellData(
    val dayNum: Int,
    val date: LocalDate,
    val iso: String,
    val scheduledCount: Int,
    val doneCount: Int,
    val missedCount: Int,
    val hasTasksOrBlocks: Boolean,
    val hasExtraRecords: Boolean
)

@Immutable
internal data class CalendarHabitItemState(
    val habit: HabitEntity,
    val log: HabitLogEntity?,
    val displayState: HabitDayState
)

@Immutable
internal data class CalendarSelectedDayData(
    val selectedDate: LocalDate,
    val selIso: String,
    val isFutureDate: Boolean,
    val selHabits: List<CalendarHabitItemState>,
    val selDone: Int,
    val selPartial: Int,
    val selSkipped: Int,
    val selMissed: Int,
    val selPending: Int,
    val selRate: Int,
    val selTasks: List<TaskEntity>,
    val selBlocks: List<PlannerBlockEntity>,
    val selJournals: List<JournalEntryEntity>,
    val selTrackerLogsById: Map<Long, TrackerLogEntity>,
    val selFocus: List<FocusSessionEntity>,
    val enabledTrackers: List<PersonalTrackerEntity>,
    val scoreBreakdown: ExecutionScoreBreakdown
)

@Immutable
internal data class CalendarPreparedData(
    val month: YearMonth,
    val cellsByDay: Map<Int, CalendarDayCellData>,
    val selectedDay: CalendarSelectedDayData
)

internal class ParsedHabitSchedule(
    val habit: HabitEntity,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val customDates: Set<String>
) {
    fun isScheduledOn(date: LocalDate, iso: String): Boolean {
        val effectiveStart = startDate ?: date
        if (date.isBefore(effectiveStart)) return false
        if (endDate != null && date.isAfter(endDate)) return false

        if (habit.scheduleType != ScheduleType.CUSTOM &&
            HabitScheduleEngine.isDayInMask(habit.restDaysMask, date.dayOfWeek)
        ) {
            return false
        }

        return when (habit.scheduleType) {
            ScheduleType.ONCE -> date == effectiveStart
            ScheduleType.HOURLY -> true
            ScheduleType.DAILY -> true
            ScheduleType.SELECTED_WEEKDAYS -> HabitScheduleEngine.isDayInMask(habit.scheduleDaysMask, date.dayOfWeek)
            ScheduleType.WEEKLY_FREQUENCY -> true
            ScheduleType.MONTHLY_FREQUENCY -> true
            ScheduleType.YEARLY -> {
                date.month == effectiveStart.month &&
                    date.dayOfMonth == minOf(effectiveStart.dayOfMonth, date.lengthOfMonth())
            }
            ScheduleType.EVERY_N_DAYS -> {
                val interval = habit.intervalDays.coerceAtLeast(1)
                val diff = ChronoUnit.DAYS.between(effectiveStart, date)
                diff >= 0 && (diff % interval == 0L)
            }
            ScheduleType.CUSTOM -> iso in customDates
        }
    }

    fun resolveDayState(
        date: LocalDate,
        iso: String,
        log: HabitLogEntity?,
        today: LocalDate
    ): HabitDayState {
        if (!isScheduledOn(date, iso)) {
            return when (log?.state) {
                HabitDayState.COMPLETED -> HabitDayState.COMPLETED
                HabitDayState.PARTIALLY_COMPLETED -> HabitDayState.PARTIALLY_COMPLETED
                HabitDayState.INTENTIONALLY_SKIPPED -> HabitDayState.INTENTIONALLY_SKIPPED
                else -> HabitDayState.NOT_SCHEDULED
            }
        }
        if (log != null) {
            return when (log.state) {
                HabitDayState.INTENTIONALLY_SKIPPED -> HabitDayState.INTENTIONALLY_SKIPPED
                HabitDayState.COMPLETED -> HabitDayState.COMPLETED
                HabitDayState.PARTIALLY_COMPLETED -> HabitDayState.PARTIALLY_COMPLETED
                HabitDayState.MISSED -> HabitDayState.MISSED
                HabitDayState.PENDING -> if (date.isBefore(today)) HabitDayState.MISSED else HabitDayState.PENDING
                HabitDayState.NOT_SCHEDULED -> HabitDayState.NOT_SCHEDULED
            }
        }
        return if (date.isBefore(today)) HabitDayState.MISSED else HabitDayState.PENDING
    }
}

internal fun prepareCalendarData(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    blocks: List<PlannerBlockEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    scoreWeights: ExecutionScoreWeights
): CalendarPreparedData {
    val monthPrefix = month.toString() // e.g. "2026-12"
    val selIso = selectedDate.toString()

    // Single-pass filtering scoped strictly to the visible month and selected date
    val logsByDate = HashMap<String, MutableList<HabitLogEntity>>(36)
    for (log in logs) {
        val d = log.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            logsByDate.getOrPut(d) { ArrayList() }.add(log)
        }
    }

    val tasksByDate = HashMap<String, MutableList<TaskEntity>>(36)
    for (t in tasks) {
        val d = t.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            tasksByDate.getOrPut(d) { ArrayList() }.add(t)
        }
    }

    val blocksByDate = HashMap<String, MutableList<PlannerBlockEntity>>(36)
    for (b in blocks) {
        val d = b.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            blocksByDate.getOrPut(d) { ArrayList() }.add(b)
        }
    }

    val journalByDate = HashMap<String, MutableList<JournalEntryEntity>>(36)
    for (j in journalEntries) {
        val d = j.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            journalByDate.getOrPut(d) { ArrayList() }.add(j)
        }
    }

    val trackerLogsByDate = HashMap<String, MutableList<TrackerLogEntity>>(36)
    for (tl in trackerLogs) {
        val d = tl.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            trackerLogsByDate.getOrPut(d) { ArrayList() }.add(tl)
        }
    }

    val focusByDate = HashMap<String, MutableList<FocusSessionEntity>>(36)
    for (f in focusSessions) {
        val d = f.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            focusByDate.getOrPut(d) { ArrayList() }.add(f)
        }
    }

    // Parse habit dates once instead of 42x per habit
    val parsedHabits = habits.map { h ->
        ParsedHabitSchedule(
            habit = h,
            startDate = runCatching { LocalDate.parse(h.startDateIso) }.getOrNull(),
            endDate = h.endDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            customDates = if (h.scheduleType == ScheduleType.CUSTOM && h.customDatesCsv.isNotBlank()) {
                h.customDatesCsv.split(",").mapTo(HashSet()) { it.trim() }
            } else {
                emptySet()
            }
        )
    }

    val daysInMonth = month.lengthOfMonth()
    val cellsByDay = HashMap<Int, CalendarDayCellData>(daysInMonth)
    for (dayNum in 1..daysInMonth) {
        val date = month.atDay(dayNum)
        val iso = date.toString()
        val dLogs = logsByDate[iso].orEmpty()
        val dLogMap = if (dLogs.isEmpty()) emptyMap() else dLogs.associateBy { it.habitId }
        val isAfterToday = date.isAfter(today)

        var scheduledCount = 0
        var doneCount = 0
        var missedCount = 0

        for (ph in parsedHabits) {
            val h = ph.habit
            val log = dLogMap[h.id]
            val hasRecord = HabitScheduleEngine.hasHistoricalRecord(log)
            if ((!h.isArchived || hasRecord) && (ph.isScheduledOn(date, iso) || hasRecord)) {
                val state = ph.resolveDayState(date, iso, log, today)
                if (state != HabitDayState.INTENTIONALLY_SKIPPED && state != HabitDayState.NOT_SCHEDULED) {
                    scheduledCount++
                }
                if (state == HabitDayState.COMPLETED) {
                    doneCount++
                } else if (!isAfterToday && state == HabitDayState.MISSED) {
                    missedCount++
                }
            }
        }

        val hasTasksOrBlocks = !tasksByDate[iso].isNullOrEmpty() || !blocksByDate[iso].isNullOrEmpty()
        val hasExtraRecords = !journalByDate[iso].isNullOrEmpty() ||
            !trackerLogsByDate[iso].isNullOrEmpty() ||
            !focusByDate[iso].isNullOrEmpty()

        cellsByDay[dayNum] = CalendarDayCellData(
            dayNum = dayNum,
            date = date,
            iso = iso,
            scheduledCount = scheduledCount,
            doneCount = doneCount,
            missedCount = missedCount,
            hasTasksOrBlocks = hasTasksOrBlocks,
            hasExtraRecords = hasExtraRecords
        )
    }

    // Selected date details
    val isFutureDate = selectedDate.isAfter(today)
    val selLogs = logsByDate[selIso].orEmpty()
    val selLogMap = if (selLogs.isEmpty()) emptyMap() else selLogs.associateBy { it.habitId }
    val selTasks = tasksByDate[selIso].orEmpty()
    val selBlocks = blocksByDate[selIso].orEmpty().sortedBy { it.startMinutes }
    val selJournals = journalByDate[selIso].orEmpty()
    val selTrackerLogs = trackerLogsByDate[selIso].orEmpty()
    val selTrackerLogMap = if (selTrackerLogs.isEmpty()) emptyMap() else selTrackerLogs.associateBy { it.trackerId }
    val selFocus = focusByDate[selIso].orEmpty()
    val enabledTrackers = trackers.filter { it.isEnabled }.sortedBy { it.sortOrder }

    val selHabitStates = ArrayList<CalendarHabitItemState>()
    var selDone = 0
    var selPartial = 0
    var selSkipped = 0
    var selMissed = 0
    var selPending = 0

    for (ph in parsedHabits) {
        val h = ph.habit
        val log = selLogMap[h.id]
        val hasRecord = HabitScheduleEngine.hasHistoricalRecord(log)
        if ((!h.isArchived || hasRecord) && (ph.isScheduledOn(selectedDate, selIso) || hasRecord)) {
            val rawState = ph.resolveDayState(selectedDate, selIso, log, today)
            val displayState = if (isFutureDate && rawState == HabitDayState.MISSED) {
                HabitDayState.PENDING
            } else {
                rawState
            }
            selHabitStates.add(CalendarHabitItemState(habit = h, log = log, displayState = displayState))
            when (rawState) {
                HabitDayState.COMPLETED -> selDone++
                HabitDayState.PARTIALLY_COMPLETED -> selPartial++
                HabitDayState.INTENTIONALLY_SKIPPED -> selSkipped++
                HabitDayState.MISSED -> if (!isFutureDate) selMissed++
                HabitDayState.PENDING -> selPending++
                HabitDayState.NOT_SCHEDULED -> Unit
            }
        }
    }

    val selRate = if (isFutureDate) {
        0
    } else {
        AnalyticsCalculator.completionRateForRange(habits, selLogs, selectedDate, selectedDate, today) ?: 0
    }
    val scoreBreakdown = ExecutionScoreCalculator.calculateForDate(
        date = selectedDate,
        habits = habits,
        logsForDate = selLogs,
        tasksForDate = selTasks,
        journalEntriesForDate = selJournals,
        trackerLogsForDate = selTrackerLogs,
        weights = scoreWeights,
        today = today
    )

    return CalendarPreparedData(
        month = month,
        cellsByDay = cellsByDay,
        selectedDay = CalendarSelectedDayData(
            selectedDate = selectedDate,
            selIso = selIso,
            isFutureDate = isFutureDate,
            selHabits = selHabitStates,
            selDone = selDone,
            selPartial = selPartial,
            selSkipped = selSkipped,
            selMissed = selMissed,
            selPending = selPending,
            selRate = selRate,
            selTasks = selTasks,
            selBlocks = selBlocks,
            selJournals = selJournals,
            selTrackerLogsById = selTrackerLogMap,
            selFocus = selFocus,
            enabledTrackers = enabledTrackers,
            scoreBreakdown = scoreBreakdown
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
