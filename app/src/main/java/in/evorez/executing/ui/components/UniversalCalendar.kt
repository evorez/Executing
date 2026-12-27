package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

enum class CalendarCompletionStatus {
    NONE,
    SCHEDULED,
    PARTIAL,
    ALL_DONE,
    MISSED,
    PLANNED
}

data class CalendarDayCellVisual(
    val status: CalendarCompletionStatus = CalendarCompletionStatus.NONE,
    val hasPrimaryDot: Boolean = false,
    val hasSecondaryDot: Boolean = false,
    val hasTertiaryDot: Boolean = false,
    val showCheckmarkOnAllDone: Boolean = false
)

object CalendarWeekMonthEngine {
    fun localeFirstDayOfWeek(locale: Locale = Locale.getDefault()): DayOfWeek =
        WeekFields.of(locale).firstDayOfWeek

    fun weekStartFor(date: LocalDate, firstDayOfWeek: DayOfWeek = localeFirstDayOfWeek()): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))

    fun weekDaysFor(anchorDate: LocalDate, firstDayOfWeek: DayOfWeek = localeFirstDayOfWeek()): List<LocalDate> {
        val start = weekStartFor(anchorDate, firstDayOfWeek)
        return (0..6).map { start.plusDays(it.toLong()) }
    }

    fun orderedWeekdays(firstDayOfWeek: DayOfWeek = localeFirstDayOfWeek()): List<DayOfWeek> =
        (0..6).map { firstDayOfWeek.plus(it.toLong()) }

    fun monthGridWeeks(
        month: YearMonth,
        firstDayOfWeek: DayOfWeek = localeFirstDayOfWeek()
    ): List<List<LocalDate?>> {
        val firstDay = month.atDay(1)
        val leadingBlanks = ((firstDay.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val daysInMonth = month.lengthOfMonth()
        val cells = ArrayList<LocalDate?>(42)
        repeat(leadingBlanks) { cells.add(null) }
        for (d in 1..daysInMonth) cells.add(month.atDay(d))
        while (cells.size % 7 != 0) cells.add(null)
        return cells.chunked(7)
    }

    fun headerLabelForWeek(
        weekDays: List<LocalDate>,
        locale: Locale = Locale.getDefault()
    ): String {
        if (weekDays.isEmpty()) return ""
        val first = weekDays.first()
        val last = weekDays.last()
        val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
        return if (first.year == last.year && first.month == last.month) {
            first.format(monthYearFmt)
        } else if (first.year == last.year) {
            val shortM = DateTimeFormatter.ofPattern("MMM", locale)
            "${first.format(shortM)} – ${last.format(shortM)} ${first.year}"
        } else {
            val shortMy = DateTimeFormatter.ofPattern("MMM yyyy", locale)
            "${first.format(shortMy)} – ${last.format(shortMy)}"
        }
    }
}

@Stable
class UniversalCalendarController(
    initialSelectedDate: LocalDate = LocalDate.now(),
    initialExpanded: Boolean = false,
    initialWeekAnchor: LocalDate = initialSelectedDate,
    initialVisibleMonth: YearMonth = YearMonth.from(initialSelectedDate)
) {
    var selectedDate by mutableStateOf(initialSelectedDate)
        private set
    var isExpanded by mutableStateOf(initialExpanded)
        private set
    var visibleWeekAnchor by mutableStateOf(initialWeekAnchor)
        private set
    var visibleMonth by mutableStateOf(initialVisibleMonth)
        private set
    var slideDirection by mutableIntStateOf(0)
        private set

    fun selectDate(date: LocalDate) {
        slideDirection = 0
        selectedDate = date
        visibleWeekAnchor = date
        visibleMonth = YearMonth.from(date)
    }

    fun expand() {
        slideDirection = 0
        visibleMonth = YearMonth.from(selectedDate)
        isExpanded = true
    }

    fun collapse() {
        slideDirection = 0
        visibleWeekAnchor = selectedDate
        isExpanded = false
    }

    fun toggleExpanded() {
        if (isExpanded) collapse() else expand()
    }

    fun previousWeek() {
        slideDirection = -1
        visibleWeekAnchor = visibleWeekAnchor.minusWeeks(1)
        visibleMonth = YearMonth.from(visibleWeekAnchor)
    }

    fun nextWeek() {
        slideDirection = 1
        visibleWeekAnchor = visibleWeekAnchor.plusWeeks(1)
        visibleMonth = YearMonth.from(visibleWeekAnchor)
    }

    fun previousMonth() {
        slideDirection = -1
        visibleMonth = visibleMonth.minusMonths(1)
    }

    fun nextMonth() {
        slideDirection = 1
        visibleMonth = visibleMonth.plusMonths(1)
    }

    fun jumpToToday(today: LocalDate = LocalDate.now()) {
        slideDirection = 0
        selectedDate = today
        visibleWeekAnchor = today
        visibleMonth = YearMonth.from(today)
    }

    companion object {
        val Saver: Saver<UniversalCalendarController, List<String>> = Saver(
            save = {
                listOf(
                    it.selectedDate.toString(),
                    it.isExpanded.toString(),
                    it.visibleWeekAnchor.toString(),
                    it.visibleMonth.toString()
                )
            },
            restore = { saved ->
                val sel = runCatching { LocalDate.parse(saved[0]) }.getOrDefault(LocalDate.now())
                val exp = saved.getOrNull(1)?.toBooleanStrictOrNull() ?: false
                val anchor = runCatching { LocalDate.parse(saved.getOrNull(2).orEmpty()) }.getOrDefault(sel)
                val month = runCatching { YearMonth.parse(saved.getOrNull(3).orEmpty()) }.getOrDefault(YearMonth.from(sel))
                UniversalCalendarController(
                    initialSelectedDate = sel,
                    initialExpanded = exp,
                    initialWeekAnchor = anchor,
                    initialVisibleMonth = month
                )
            }
        )
    }
}

@Composable
fun rememberUniversalCalendarController(
    initialSelectedDate: LocalDate = LocalDate.now(),
    initialExpanded: Boolean = false
): UniversalCalendarController = rememberSaveable(saver = UniversalCalendarController.Saver) {
    UniversalCalendarController(
        initialSelectedDate = initialSelectedDate,
        initialExpanded = initialExpanded
    )
}

data class UniversalCalendarStyle(
    val containerBg: Color,
    val containerBorder: Color,
    val containerBorderBrush: Brush? = null,
    val containerCornerRadius: Dp = 20.dp,
    val titleColor: Color,
    val weekdayColor: Color,
    val navButtonBg: Color,
    val navButtonIcon: Color,
    val accent: Color,
    val onAccent: Color,
    val selectedBg: Color,
    val selectedBorder: Color,
    val selectedText: Color,
    val todayBorder: Color,
    val todayText: Color,
    val defaultCellBg: Color,
    val defaultCellBorder: Color,
    val defaultCellText: Color,
    val futureMutedText: Color,
    val allDoneBg: Color,
    val allDoneText: Color,
    val partialBg: Color,
    val missedBg: Color,
    val plannedBg: Color,
    val primaryDotColor: Color,
    val secondaryDotColor: Color,
    val tertiaryDotColor: Color,
    val cellCornerRadius: Dp = 12.dp,
    val cellAspectSquare: Boolean = false,
    val cellHeight: Dp = 40.dp,
    val showContainerCard: Boolean = true,
    val useShortWeekdayLabels: Boolean = false
)

@Composable
fun defaultBasicCalendarStyle(): UniversalCalendarStyle {
    val colors = ExecutingTheme.colors
    return UniversalCalendarStyle(
        containerBg = colors.surface,
        containerBorder = colors.borderSubtle,
        containerCornerRadius = 18.dp,
        titleColor = colors.textPrimary,
        weekdayColor = colors.textTertiary,
        navButtonBg = colors.surfaceRecessed,
        navButtonIcon = colors.textPrimary,
        accent = colors.accent,
        onAccent = colors.onAccent,
        selectedBg = colors.accent,
        selectedBorder = colors.accent,
        selectedText = colors.onAccent,
        todayBorder = colors.accent,
        todayText = colors.accent,
        defaultCellBg = colors.surfaceElevated,
        defaultCellBorder = colors.borderSubtle,
        defaultCellText = colors.textPrimary,
        futureMutedText = colors.textSecondary,
        allDoneBg = colors.successSoft,
        allDoneText = colors.textPrimary,
        partialBg = colors.accentSoft,
        missedBg = colors.dangerSoft,
        plannedBg = colors.warningSoft,
        primaryDotColor = colors.success,
        secondaryDotColor = colors.warning,
        tertiaryDotColor = colors.accent,
        cellCornerRadius = 12.dp,
        cellAspectSquare = true,
        showContainerCard = true,
        useShortWeekdayLabels = false
    )
}

private data class CalendarPeriodRenderKey(
    val isExpanded: Boolean,
    val weekStart: LocalDate,
    val month: YearMonth
)

@Composable
fun UniversalExpandableCalendar(
    controller: UniversalCalendarController,
    style: UniversalCalendarStyle,
    dayVisualFor: (LocalDate) -> CalendarDayCellVisual,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    locale: Locale = Locale.getDefault(),
    visualCacheKey: Any? = null,
    onDateSelected: (LocalDate) -> Unit = {},
    onDateLongClick: ((LocalDate) -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null
) {
    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val settings = ExecutingTheme.settings
    val policy = ExecutingTheme.motionPolicy
    val tokens = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.tokensFor(policy)
    val reduceMotion = policy.isOff || resolved.reducedMotion || settings.liteMode
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    val firstDayOfWeek = remember(locale, settings.weekStartDay) { settings.resolvedFirstDayOfWeek(locale) }
    val weekdays = remember(firstDayOfWeek) { CalendarWeekMonthEngine.orderedWeekdays(firstDayOfWeek) }
    val weekStart = remember(controller.visibleWeekAnchor, firstDayOfWeek) {
        CalendarWeekMonthEngine.weekStartFor(controller.visibleWeekAnchor, firstDayOfWeek)
    }
    val weekDays = remember(weekStart) {
        (0..6).map { weekStart.plusDays(it.toLong()) }
    }

    val cachedVisuals = if (visualCacheKey != null) {
        remember(today, visualCacheKey) { HashMap<LocalDate, CalendarDayCellVisual>(64) }
    } else {
        remember(today, dayVisualFor) { HashMap<LocalDate, CalendarDayCellVisual>(64) }
    }
    val resolvedDayVisual: (LocalDate) -> CalendarDayCellVisual = remember(cachedVisuals, dayVisualFor) {
        { date -> cachedVisuals.getOrPut(date) { dayVisualFor(date) } }
    }

    val headerTitle = if (controller.isExpanded) {
        controller.visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    } else {
        CalendarWeekMonthEngine.headerLabelForWeek(weekDays, locale)
    }
    val isCurrentPeriod = if (controller.isExpanded) {
        controller.selectedDate == today && controller.visibleMonth == YearMonth.from(today)
    } else {
        controller.selectedDate == today && today in weekDays
    }

    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    var swipeTriggeredThisGesture by remember { mutableStateOf(false) }

    val cardModifier = modifier
        .fillMaxWidth()
        .then(
            if (style.showContainerCard) {
                val shape = RoundedCornerShape(style.containerCornerRadius)
                Modifier
                    .clip(shape)
                    .background(style.containerBg)
                    .then(
                        if (style.containerBorderBrush != null) {
                            Modifier.border(1.dp, style.containerBorderBrush, shape)
                        } else {
                            Modifier.border(1.dp, style.containerBorder, shape)
                        }
                    )
                    .padding(14.dp)
            } else {
                Modifier
            }
        )
        .pointerInput(controller.isExpanded, swipeThresholdPx) {
            detectHorizontalDragGestures(
                onDragStart = {
                    dragAccumulated = 0f
                    swipeTriggeredThisGesture = false
                },
                onDragCancel = {
                    dragAccumulated = 0f
                    swipeTriggeredThisGesture = false
                },
                onHorizontalDrag = { change, dragAmount ->
                    dragAccumulated += dragAmount
                    if (!swipeTriggeredThisGesture && kotlin.math.abs(dragAccumulated) >= swipeThresholdPx) {
                        swipeTriggeredThisGesture = true
                        change.consume()
                        haptics.buttonPress()
                        if (dragAccumulated > 0f) {
                            if (controller.isExpanded) controller.previousMonth() else controller.previousWeek()
                        } else {
                            if (controller.isExpanded) controller.nextMonth() else controller.nextWeek()
                        }
                    }
                },
                onDragEnd = {
                    dragAccumulated = 0f
                    swipeTriggeredThisGesture = false
                }
            )
        }

    Column(modifier = cardModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Compact Header: Month/Year + ~50% smaller Today / Prev / Next / Expand icons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = style.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isCurrentPeriod) {
                    Surface(
                        shape = CircleShape,
                        color = style.accent.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, style.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.calendarSelect()
                                controller.jumpToToday(today)
                                onDateSelected(today)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Today,
                                contentDescription = stringResource(R.string.a11y_jump_to_today),
                                tint = style.accent,
                                modifier = Modifier.size(9.dp)
                            )
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.5.sp),
                                color = style.accent
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(style.navButtonBg)
                        .clickable {
                            haptics.buttonPress()
                            if (controller.isExpanded) controller.previousMonth() else controller.previousWeek()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = if (controller.isExpanded) "Previous month" else "Previous week",
                        tint = style.navButtonIcon,
                        modifier = Modifier.size(12.5.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(style.navButtonBg)
                        .clickable {
                            haptics.buttonPress()
                            if (controller.isExpanded) controller.nextMonth() else controller.nextWeek()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = if (controller.isExpanded) "Next month" else "Next week",
                        tint = style.navButtonIcon,
                        modifier = Modifier.size(12.5.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(style.accent.copy(alpha = 0.14f))
                        .border(0.75.dp, style.accent.copy(alpha = 0.35f), CircleShape)
                        .clickable {
                            haptics.segmentSwitch()
                            controller.toggleExpanded()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (controller.isExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = if (controller.isExpanded) "Collapse to week" else "Expand to full month",
                        tint = style.accent,
                        modifier = Modifier.size(12.5.dp)
                    )
                }
            }
        }

        // Weekday header row (locale first-day-of-week aware)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            weekdays.forEach { dow ->
                val textStyle = if (style.useShortWeekdayLabels) TextStyle.SHORT else TextStyle.NARROW
                Text(
                    text = dow.getDisplayName(textStyle, locale).uppercase(locale),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (style.useShortWeekdayLabels) 10.sp else 11.sp
                    ),
                    color = style.weekdayColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Body: Compact 7-day strip (default) OR Expanded full monthly calendar
        val renderPeriod = if (controller.isExpanded) {
            CalendarPeriodRenderKey(true, LocalDate.MIN, controller.visibleMonth)
        } else {
            CalendarPeriodRenderKey(false, weekStart, YearMonth.of(2000, 1))
        }

        val renderGrid: @Composable (CalendarPeriodRenderKey) -> Unit = { period ->
            if (!period.isExpanded) {
                val targetWeekDays = remember(period.weekStart) {
                    (0..6).map { period.weekStart.plusDays(it.toLong()) }
                }
                CalendarWeekRow(
                    dates = targetWeekDays,
                    selectedDate = controller.selectedDate,
                    today = today,
                    style = style,
                    dayVisualFor = resolvedDayVisual,
                    onClickDate = { date ->
                        haptics.calendarSelect()
                        controller.selectDate(date)
                        onDateSelected(date)
                    },
                    onLongClickDate = onDateLongClick?.let { cb ->
                        { date ->
                            haptics.buttonPress()
                            controller.selectDate(date)
                            cb(date)
                        }
                    }
                )
            } else {
                val targetMonthWeeks = remember(period.month, firstDayOfWeek) {
                    CalendarWeekMonthEngine.monthGridWeeks(period.month, firstDayOfWeek)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    targetMonthWeeks.forEach { week ->
                        CalendarWeekRow(
                            dates = week,
                            selectedDate = controller.selectedDate,
                            today = today,
                            style = style,
                            dayVisualFor = resolvedDayVisual,
                            onClickDate = { date ->
                                haptics.calendarSelect()
                                controller.selectDate(date)
                                onDateSelected(date)
                            },
                            onLongClickDate = onDateLongClick?.let { cb ->
                                { date ->
                                    haptics.buttonPress()
                                    controller.selectDate(date)
                                    cb(date)
                                }
                            }
                        )
                    }
                }
            }
        }

        if (reduceMotion) {
            renderGrid(renderPeriod)
        } else {
            AnimatedContent(
                targetState = renderPeriod,
                transitionSpec = {
                    val isExpandCollapse = initialState.isExpanded != targetState.isExpanded
                    val compMs = tokens.componentMs
                    val microMs = tokens.microMs
                    if (isExpandCollapse) {
                        (fadeIn(tween(compMs, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(microMs, easing = FastOutLinearInEasing)))
                            .using(
                                SizeTransform(clip = true) { _, _ ->
                                    tween(compMs, easing = FastOutSlowInEasing)
                                }
                            )
                    } else {
                        val dir = controller.slideDirection
                        val enter = if (dir != 0) {
                            slideInHorizontally(tween(compMs, easing = FastOutSlowInEasing)) { w -> (w / 4) * dir } +
                                fadeIn(tween(compMs))
                        } else {
                            fadeIn(tween(microMs))
                        }
                        val exit = if (dir != 0) {
                            slideOutHorizontally(tween(microMs, easing = FastOutLinearInEasing)) { w -> -(w / 4) * dir } +
                                fadeOut(tween(microMs))
                        } else {
                            fadeOut(tween(microMs))
                        }
                        (enter togetherWith exit).using(
                            SizeTransform(clip = true) { _, _ ->
                                tween(compMs, easing = FastOutSlowInEasing)
                            }
                        )
                    }
                },
                label = "calendar_expand_collapse"
            ) { period ->
                renderGrid(period)
            }
        }

        footerContent?.invoke()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarWeekRow(
    dates: List<LocalDate?>,
    selectedDate: LocalDate,
    today: LocalDate,
    style: UniversalCalendarStyle,
    dayVisualFor: (LocalDate) -> CalendarDayCellVisual,
    onClickDate: (LocalDate) -> Unit,
    onLongClickDate: ((LocalDate) -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        dates.forEach { date ->
            if (date == null) {
                val blankMod = if (style.cellAspectSquare) {
                    Modifier.weight(1f).aspectRatio(1f)
                } else {
                    Modifier.weight(1f).height(style.cellHeight)
                }
                Spacer(modifier = blankMod)
            } else {
                val isSelected = date == selectedDate
                val isToday = date == today
                val isFuture = date.isAfter(today)
                val visual = dayVisualFor(date)

                val bg = when {
                    isSelected -> style.selectedBg
                    visual.status == CalendarCompletionStatus.ALL_DONE -> style.allDoneBg
                    visual.status == CalendarCompletionStatus.PARTIAL -> style.partialBg
                    visual.status == CalendarCompletionStatus.MISSED && !isFuture -> style.missedBg
                    visual.status == CalendarCompletionStatus.PLANNED -> style.plannedBg
                    else -> style.defaultCellBg
                }
                val textColor = when {
                    isSelected -> style.selectedText
                    visual.status == CalendarCompletionStatus.ALL_DONE -> style.allDoneText
                    isToday -> style.todayText
                    isFuture -> style.futureMutedText
                    else -> style.defaultCellText
                }
                val borderWidth = when {
                    isSelected -> 1.8.dp
                    isToday -> 1.6.dp
                    else -> 0.8.dp
                }
                val borderColor = when {
                    isSelected -> style.selectedBorder
                    isToday && visual.status == CalendarCompletionStatus.ALL_DONE && style.todayBorder == style.allDoneBg -> style.selectedBorder
                    isToday -> style.todayBorder
                    else -> style.defaultCellBorder
                }
                val shape = RoundedCornerShape(style.cellCornerRadius)
                val cellMod = (if (style.cellAspectSquare) {
                    Modifier.weight(1f).aspectRatio(1f)
                } else {
                    Modifier.weight(1f).height(style.cellHeight)
                })
                    .clip(shape)
                    .background(bg)
                    .border(borderWidth, borderColor, shape)
                    .combinedClickable(
                        onClick = { onClickDate(date) },
                        onLongClick = onLongClickDate?.let { cb -> { cb(date) } }
                    )

                Box(modifier = cellMod, contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = textColor,
                            maxLines = 1
                        )
                        if (visual.showCheckmarkOnAllDone && visual.status == CalendarCompletionStatus.ALL_DONE) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) style.selectedText else style.primaryDotColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = if (isSelected) style.selectedBg else Color.White,
                                    modifier = Modifier.size(8.dp)
                                )
                            }
                        } else if (visual.hasPrimaryDot || visual.hasSecondaryDot || visual.hasTertiaryDot) {
                            val dotInk = when {
                                isSelected -> style.selectedText
                                visual.status == CalendarCompletionStatus.ALL_DONE -> style.allDoneText
                                else -> null
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                if (visual.hasPrimaryDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(dotInk ?: style.primaryDotColor)
                                    )
                                }
                                if (visual.hasSecondaryDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(dotInk?.copy(alpha = 0.78f) ?: style.secondaryDotColor)
                                    )
                                }
                                if (visual.hasTertiaryDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(dotInk?.copy(alpha = 0.62f) ?: style.tertiaryDotColor)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(4.5.dp))
                        }
                    }
                }
            }
        }
    }
}
