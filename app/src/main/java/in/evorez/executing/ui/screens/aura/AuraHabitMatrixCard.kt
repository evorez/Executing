package `in`.evorez.executing.ui.screens.aura

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.executePlannerBlockSave
import `in`.evorez.executing.ui.components.executingTopSafePadding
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
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.Year
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

internal fun AuraHabitMatrixCard(
    habit: HabitEntity,
    selectedDate: LocalDate,
    today: LocalDate,
    matrixDays: List<LocalDate>,
    logsByDateAndHabit: Map<String, Map<Long, HabitLogEntity>>,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit
) {
    val palette = LocalAuraColors.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val selectedIso = selectedDate.toString()
    val selectedLog = logsByDateAndHabit[selectedIso]?.get(habit.id)
    val canCompleteSelected = HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    val selectedDayState = HabitScheduleEngine.resolveDayState(habit, selectedDate, selectedLog, today)
    val isSelectedDone = selectedDayState == HabitDayState.COMPLETED
    val isSelectedSkipped = selectedDayState == HabitDayState.INTENTIONALLY_SKIPPED
    val subtitle = remember(habit, selectedLog) {
        val sched = when (habit.scheduleType) {
            ScheduleType.DAILY -> "Daily"
            ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
            ScheduleType.CUSTOM -> "Custom"
            else -> "Scheduled"
        }
        if (habit.type == HabitType.NUMERICAL && habit.targetValue > 0) {
            val valStr = (selectedLog?.recordedValue ?: 0.0).let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
            }
            val targetStr = if (habit.targetValue % 1.0 == 0.0) habit.targetValue.toInt().toString() else habit.targetValue.toString()
            "$sched · $valStr / $targetStr ${habit.unit.ifBlank { "" }}".trim()
        } else {
            "$sched · ${habit.category.ifBlank { "Focus" }}"
        }
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canCompleteSelected && phase4Actions != null,
        isCompleted = isSelectedDone,
        isSkipped = isSelectedSkipped,
        shape = RoundedCornerShape(20.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, selectedIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, selectedIso) }
    ) {
        AuraCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onOpenHabitDetail(habit.id) },
                        onLongClick = { onLongPressHabit(habit) }
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val customAccent = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                        colorKey = habit.colorKey,
                        customColorHex = habit.customColorHex,
                        isDark = palette.isDark
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(customAccent?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        if (habit.emoji.isNotBlank()) {
                            Text(text = habit.emoji, fontSize = 19.sp)
                        } else {
                            Icon(
                                imageVector = auraIconForHabit(habit),
                                contentDescription = null,
                                tint = customAccent ?: palette.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSelectedSkipped) "${habit.name} · Skipped" else habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                textDecoration = if (isSelectedDone || isSelectedSkipped) TextDecoration.LineThrough else null
                            ),
                            color = if (isSelectedDone || isSelectedSkipped) palette.inkMuted else palette.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val p4 = LocalPhase4Actions.current
                    val appSettings = ExecutingTheme.settings
                    val selIso = selectedDate.toString()
                    val selLog = logsByDateAndHabit[selIso]?.get(habit.id)
                    val selDone = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today) == HabitDayState.COMPLETED
                    if (isSelectedSkipped && canCompleteSelected && p4 != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { p4.unskipHabit(habit, selIso) }
                        ) {
                            Text(stringResource(R.string.ui_restore),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else if (!selDone && p4 != null &&
                        HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today) &&
                        (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HabitSmartQuickActionPill(
                            habit = habit,
                            log = selLog,
                            linkedTracker = null,
                            waterCupSizeMl = appSettings.waterCupSizeMl,
                            onToggleBoolean = { onToggleHabitOnDate(habit, selectedDate) },
                            onQuickIncrement = { delta ->
                                p4.incrementHabitQuickly(habit, selIso, delta)
                            },
                            onOpenQuickLog = {
                                p4.openQuickLogForHabit(habit, selIso)
                            },
                            onLaunchFocus = {
                                p4.launchFocusForHabit(habit, selLog?.recordedValue ?: 0.0)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 5-day check strip (checkboxes only for Today and Yesterday)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                matrixDays.forEach { d ->
                    val dLog = logsByDateAndHabit[d.toString()]?.get(habit.id)
                    val state = HabitScheduleEngine.resolveDayState(habit, d, dLog, today)
                    val scheduled = HabitScheduleEngine.isScheduledOn(habit, d)
                    val isTargetDay = d == selectedDate
                    val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(d, today)

                    if (dateEditable) {
                        val boxBg = when {
                            state == HabitDayState.COMPLETED -> if (isTargetDay) palette.accent else palette.accentSoft
                            state == HabitDayState.MISSED || (scheduled && d.isBefore(today) && state != HabitDayState.COMPLETED) -> Color.Transparent
                            else -> palette.chipInactiveBg
                        }
                        val borderColor = when {
                            state == HabitDayState.COMPLETED -> Color.Transparent
                            state == HabitDayState.MISSED || (scheduled && d.isBefore(today) && state != HabitDayState.COMPLETED) -> palette.cardBorder
                            isTargetDay -> palette.accent.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .size(21.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(boxBg)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(1.1.dp, borderColor, RoundedCornerShape(6.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onToggleHabitOnDate(habit, d) },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state == HabitDayState.COMPLETED -> Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = if (isTargetDay) Color.White else palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                state == HabitDayState.MISSED || (scheduled && d.isBefore(today)) -> Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = palette.inkMuted.copy(alpha = 0.7f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.size(21.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state == HabitDayState.COMPLETED -> Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.accent.copy(alpha = 0.7f),
                                    modifier = Modifier.size(12.dp)
                                )
                                state == HabitDayState.MISSED || (scheduled && d.isBefore(today)) -> Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = palette.inkMuted.copy(alpha = 0.55f),
                                    modifier = Modifier.size(10.dp)
                                )
                                else -> Text(
                                    text = "·",
                                    fontSize = 13.sp,
                                    color = palette.inkMuted.copy(alpha = 0.5f)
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

// =========================================================================
// SCREEN 3 — PLANNER (Copy-paste of Image 2 Screen 3: Timeline + Switcher)
// =========================================================================
internal data class AuraTimelineItem(
    val id: String,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val isCompleted: Boolean,
    val isSkipped: Boolean = false,
    val habit: HabitEntity? = null,
    val tintKind: Int,
    val iconKey: String = "check",
    val onToggle: () -> Unit,
    val onOpenDetail: () -> Unit
)

@Composable
