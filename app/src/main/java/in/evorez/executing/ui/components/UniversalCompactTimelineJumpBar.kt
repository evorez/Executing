package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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

internal val TimelineDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
internal val TimelineDowFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
internal val TimelineMonthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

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
            Text(stringResource(R.string.a11y_today),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = style.accent
            )
        }
    }
}
