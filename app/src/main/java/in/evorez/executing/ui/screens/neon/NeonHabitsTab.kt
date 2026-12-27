package `in`.evorez.executing.ui.screens.neon

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.HabitRhythmPulsePill
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

internal fun NeonHabitsTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: NeonWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onArchiveHabit: (Long, Boolean) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val habitsListState = rememberLazyListState()
    val todayIso = remember(today) { today.toString() }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    var filter by rememberSaveable { mutableStateOf(NeonHabitsFilter.ACTIVE) }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    var manageMode by rememberSaveable { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }

    longPressedHabit?.let { targetHabit ->
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = targetHabit,
            onDismiss = { longPressedHabit = null },
            onEdit = { onEditHabit(targetHabit) },
            onDetails = { onOpenHabitDetail(targetHabit.id) },
            onDelete = { onDeleteHabit(targetHabit.id) }
        )
    }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }

    val completedHabits = remember(activeHabits, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        activeHabits.filter { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, logByHabitAndDate[h.id to selectedDateIso], today) == HabitDayState.COMPLETED
        }
    }
    val activeRemainingHabits = remember(activeHabits, completedHabits) {
        val completedIds = completedHabits.map { it.id }.toSet()
        activeHabits.filter { it.id !in completedIds }
    }
    val pausedHabits = remember(allHabits) {
        allHabits.filter { it.isArchived }
    }

    val baseList = when (filter) {
        NeonHabitsFilter.ACTIVE -> activeRemainingHabits
        NeonHabitsFilter.COMPLETED -> completedHabits
        NeonHabitsFilter.PAUSED -> pausedHabits
    }

    val categories = remember(allHabits) {
        listOf("All") + allHabits.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val filteredList = remember(baseList, selectedCategory) {
        if (selectedCategory == "All") baseList
        else baseList.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val neonTimelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.cyan,
            onAccent = resolveAccentOnColor(palette.cyan),
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.cardSoft,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val timelineHabits = remember(activeHabits, selectedCategory) {
        if (selectedCategory == "All") activeHabits
        else activeHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }
    val neonMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val neonMoodByDate = remember(trackerLogs, neonMoodTrackerId) {
        if (neonMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == neonMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val neonJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val neonTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = habitsListState,
        timelineStartIndex = 1,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                UniversalJournalPillChip(style = neonTimelineStyle, onClick = onOpenJournal)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonCircleIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = if (manageMode) "Done managing" else "Manage habits",
                        onClick = {
                            haptics.buttonPress()
                            manageMode = !manageMode
                        }
                    )
                    val addShape = CyberChamferShape(cutDp = 8.dp)
                    Row(
                        modifier = Modifier
                            .clip(addShape)
                            .background(Brush.horizontalGradient(listOf(palette.magenta, palette.violet)))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), addShape)
                            .clickable {
                                haptics.buttonPress()
                                onOpenAdd()
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.ui_add_habit),
                            fontFamily = ExecutingFonts.ManropeFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }

            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = neonTimelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )

            if (categories.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        val chipShape = CyberChamferShape(cutDp = 6.dp)
                        Row(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(
                                    if (selected) palette.lime.copy(alpha = 0.18f) else palette.cardSoft
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.lime else palette.cardBorder,
                                    shape = chipShape
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    selectedCategory = cat
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (cat != "All") {
                                Icon(
                                    imageVector = neonIconForKey("", cat),
                                    contentDescription = null,
                                    tint = if (selected) palette.lime else palette.cyan,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = cat,
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (selected) palette.lime else palette.inkSecondary
                            )
                        }
                    }
                }
            }

            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = neonTimelineState,
                    style = neonTimelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()

        LazyColumn(
            state = habitsListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            item(key = "neon_habits_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    NeonWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "HABITS WIDGETS",
                        lazyListState = habitsListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = neonTimelineState,
                style = neonTimelineStyle,
                habits = timelineHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    haptics.habitCheck(true)
                    onToggleHabitOnDate(h, d.toString())
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onOpenAddForDate,
                keyPrefix = "neon_tl",
                moodByDate = neonMoodByDate,
                journalsByDate = neonJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {
        // Active (N) | Completed (N) | Paused (N) Filter Strip
        item(key = "neon_habits_status_tabs") {
            NeonGlassCard(cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val counts = mapOf(
                        NeonHabitsFilter.ACTIVE to activeRemainingHabits.size,
                        NeonHabitsFilter.COMPLETED to completedHabits.size,
                        NeonHabitsFilter.PAUSED to pausedHabits.size
                    )
                    NeonHabitsFilter.entries.forEach { tab ->
                        val selected = filter == tab
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .then(
                                    if (selected) {
                                        Modifier
                                            .background(Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.25f), palette.violet.copy(alpha = 0.30f))))
                                            .border(1.dp, palette.cyan, shape)
                                    } else Modifier
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    filter = tab
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tab.label} (${counts[tab] ?: 0})",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (selected) palette.cyan else palette.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (filteredList.isEmpty()) {
            item(key = "neon_habits_empty") {
                NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenAdd) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (filter) {
                                NeonHabitsFilter.ACTIVE -> "All quests completed for today"
                                NeonHabitsFilter.COMPLETED -> "No completed quests yet"
                                NeonHabitsFilter.PAUSED -> "No paused habits"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.ui_tap_add_habit_to_create_a_new_quest),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.cyan
                        )
                    }
                }
            }
        } else {
            items(filteredList, key = { it.id }) { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                val done = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                val rescuedDates = ExecutingTheme.settings
                val hStreak = remember(habit, allLogs, today, rescuedDates) {
                    StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                }
                val leadColor = when (habit.colorKey) {
                    "magenta" -> palette.magenta
                    "violet", "amethyst" -> palette.violet
                    "lime" -> palette.lime
                    else -> palette.cyan
                }

                val targetIso = if (selectedDateIso.isNotBlank()) selectedDateIso else todayIso
                val canCompleteTarget = HabitScheduleEngine.isCompletionAllowedForDateIso(targetIso)
                val targetLog = logByHabitAndDate[habit.id to targetIso]
                val isSkipped = targetLog?.state == HabitDayState.INTENTIONALLY_SKIPPED
                val phase4Actions = LocalPhase4Actions.current

                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                    enabled = !habit.isArchived && canCompleteTarget && phase4Actions != null,
                    isCompleted = done,
                    isSkipped = isSkipped,
                    shape = RoundedCornerShape(18.dp),
                    liteMode = ExecutingTheme.settings.liteMode,
                    reduceMotion = ExecutingTheme.reduceMotion,
                    onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, targetIso) },
                    onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, targetIso) },
                    onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, targetIso) }
                ) {
                    NeonGlassCard(
                        cornerRadius = 18.dp,
                        borderBrush = Brush.horizontalGradient(
                            listOf(leadColor.copy(alpha = 0.55f), palette.cardBorder)
                        ),
                        onClick = {
                            haptics.buttonPress()
                            onOpenHabitDetail(habit.id)
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            longPressedHabit = habit
                        }
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val customLead = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                            colorKey = habit.colorKey,
                            customColorHex = habit.customColorHex,
                            isDark = palette.isDark
                        ) ?: leadColor
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CyberChamferShape(cutDp = 7.dp))
                                .background(customLead.copy(alpha = 0.14f))
                                .border(1.dp, customLead.copy(alpha = 0.5f), CyberChamferShape(cutDp = 7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (habit.emoji.isNotBlank()) {
                                Text(text = habit.emoji, fontSize = 20.sp)
                            } else {
                                Image(
                                    painter = painterResource(id = fluentHabitIconRes(habit.iconKey, habit.category, habit.name)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = habit.name,
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val targetStr = when (habit.type) {
                                HabitType.DURATION -> "${habit.targetValue.toInt()} min"
                                HabitType.NUMERICAL -> "${habit.targetValue.toInt()} ${habit.unit}".trim()
                                else -> habit.category
                            }
                            val schedStr = when (habit.scheduleType) {
                                ScheduleType.DAILY -> "Daily"
                                ScheduleType.HOURLY -> "Every ${habit.intervalDays}h"
                                ScheduleType.ONCE -> "One-time"
                                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> "Weekly"
                                ScheduleType.MONTHLY_FREQUENCY -> "Monthly"
                                ScheduleType.YEARLY -> "Yearly"
                                else -> "Scheduled"
                            }
                            Text(
                                text = "$targetStr · $schedStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary,
                                maxLines = 1
                            )
                        }

                        if (!manageMode) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isSkipped && canCompleteTarget && phase4Actions != null) {
                                    Text(stringResource(R.string.ui_restore),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.cyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.cyan.copy(alpha = 0.14f))
                                            .clickable {
                                                haptics.buttonPress()
                                                phase4Actions.unskipHabit(habit, targetIso)
                                            }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                } else {
                                    val badgeText = when {
                                        habit.isArchived -> "PAUSED"
                                        habit.isTopThree -> "TOP 3"
                                        hStreak > 0 -> "${hStreak}D"
                                        else -> habit.category.take(6).uppercase()
                                    }
                                    val badgeAccent = when {
                                        habit.isArchived -> palette.amber
                                        habit.isTopThree -> palette.magenta
                                        hStreak > 0 -> palette.flameOrange
                                        else -> palette.cyan
                                    }
                                    NeonBadgeChip(text = badgeText, accent = badgeAccent)
                                }
                            }
                        }

                        if (manageMode) {
                            IconButton(onClick = { onEditHabit(habit) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_habit), tint = palette.cyan, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { onArchiveHabit(habit.id, !habit.isArchived) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (habit.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Repeat,
                                    contentDescription = if (habit.isArchived) "Resume habit" else "Pause habit",
                                    tint = palette.amber,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteHabit(habit.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_habit), tint = palette.danger, modifier = Modifier.size(17.dp))
                            }
                        } else if (habit.isArchived) {
                            Surface(
                                shape = CyberChamferShape(cutDp = 5.dp),
                                color = palette.cyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.cyan),
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onArchiveHabit(habit.id, false)
                                }
                            ) {
                                Text(stringResource(R.string.a11y_resume),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.cyan,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            val targetIso = if (selectedDateIso.isNotBlank()) selectedDateIso else todayIso
                            val canCompleteTarget = HabitScheduleEngine.isCompletionAllowedForDateIso(targetIso)
                            if (canCompleteTarget && !done && phase4Actions != null &&
                                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                            ) {
                                HabitSmartQuickActionPill(
                                    habit = habit,
                                    log = targetLog,
                                    linkedTracker = null,
                                    waterCupSizeMl = ExecutingTheme.settings.waterCupSizeMl,
                                    onToggleBoolean = {
                                        haptics.habitCheck(!done)
                                        onToggleHabitOnDate(habit, targetIso)
                                    },
                                    onQuickIncrement = { delta ->
                                        phase4Actions.incrementHabitQuickly(habit, targetIso, delta)
                                    },
                                    onOpenQuickLog = {
                                        phase4Actions.openQuickLogForHabit(habit, targetIso)
                                    },
                                    onLaunchFocus = {
                                        phase4Actions.launchFocusForHabit(habit, targetLog?.recordedValue ?: 0.0)
                                    }
                                )
                            }
                            NeonMissionCheckbox(
                                done = done,
                                enabled = canCompleteTarget,
                                onToggle = {
                                    if (!canCompleteTarget) return@NeonMissionCheckbox
                                    haptics.habitCheck(!done)
                                    onToggleHabitOnDate(habit, targetIso)
                                }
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

// =============================================================================
// TAB 3: PLAN — CALENDAR, TIMELINE, TOP 3, GOALS & ROUTINES
// =============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
