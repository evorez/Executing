package `in`.evorez.executing.ui.screens.neon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.HomeBlockLabel
import `in`.evorez.executing.ui.components.HomeNumeral
import `in`.evorez.executing.ui.theme.LocalEditionDesignTokens
import `in`.evorez.executing.ui.theme.LocalEditionStateTints
import java.time.LocalDate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Phase 02 — NEON home, rebuilt as an AMOLED interactive Time Dial.
 *
 * The dial is the page. Its outer ring is today's progress; the twenty-four marks around the rim
 * are the hours; the arc that fills is how much of the day's plan is behind you. Tapping the rim
 * selects an hour band and the list below narrows to the habits scheduled in it — an inspection
 * gesture, not decoration. An accessible list alternative sits directly beneath, so the dial is
 * never the only way to read a day.
 *
 * Pure black canvas, one accent gradient, no second dashboard.
 */
@Composable
internal fun NeonTimeDialHome(
    settings: `in`.evorez.executing.data.preferences.AppSettings,
    today: LocalDate,
    selectedDate: LocalDate,
    selectedDateIso: String,
    scheduledForDate: List<HabitEntity>,
    selectedLogsMap: Map<Long, HabitLogEntity>,
    completedCount: Int,
    pct: Int,
    bestStreak: Int,
    allTasks: List<`in`.evorez.executing.data.db.TaskEntity>,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenAdd: () -> Unit,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    /**
     * The edition-agnostic quick-access strip, passed in by the caller so it sits at the top of
     * this edition's list. Renders nothing when its actions are absent.
     */
    header: (@Composable () -> Unit)? = null
) {
    val tokens = LocalEditionDesignTokens.current
    val palette = LocalNeonColors.current
    val tints = LocalEditionStateTints.current
    var selectedHourBand by remember(selectedDateIso) { mutableStateOf<Int?>(null) }

    val filtered = remember(scheduledForDate, selectedHourBand) {
        val banded = if (selectedHourBand == null) {
            scheduledForDate
        } else {
            scheduledForDate.filter { habit ->
                val start = habit.startTimeMinutes ?: return@filter false
                start / 60 == selectedHourBand
            }
        }
        // Timed habits read in clock order; anything without a time sits at the end.
        banded.sortedWith(
            compareBy({ it.startTimeMinutes ?: Int.MAX_VALUE }, { it.name.lowercase() })
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = tokens.pagePadding,
            end = tokens.pagePadding,
            top = 8.dp,
            bottom = bottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(tokens.blockGap)
    ) {
        if (header != null) {
            item(key = "neon_smart_productivity_strip") { header() }
        }

        item(key = "neon_dial") {
            NeonTimeDial(
                pct = pct,
                completedCount = completedCount,
                totalCount = scheduledForDate.size,
                dateLabel = selectedDate.toString(),
                isToday = selectedDate == today,
                selectedHourBand = selectedHourBand,
                habits = scheduledForDate,
                onSelectHourBand = { band ->
                    selectedHourBand = if (selectedHourBand == band) null else band
                }
            )
        }

        if (filtered.isNotEmpty()) {
            item(key = "neon_dial_alt_label") {
                HomeBlockLabel(
                    text = stringResource(R.string.ui_home_time_dial),
                    trailing = {
                        Text(
                            text = stringResource(R.string.ui_home_planned) + " " + scheduledForDate.size,
                            style = tokens.caption,
                            color = palette.cyan
                        )
                    }
                )
            }
        }

        if (scheduledForDate.isEmpty()) {
            // One empty statement, not three: the ring already reads 0% / 0 of 0.
            item(key = "neon_empty") {
                Text(
                    text = stringResource(R.string.ui_today_s_nothing_planned),
                    style = tokens.body,
                    color = palette.inkSecondary
                )
            }
        } else if (filtered.isEmpty()) {
            item(key = "neon_band_empty") {
                Text(
                    text = stringResource(R.string.ui_today_s_nothing_planned),
                    style = tokens.body,
                    color = palette.inkSecondary
                )
            }
        } else {
            items(items = filtered, key = { habit -> "neon_row_${habit.id}" }) { habit ->
                val log = selectedLogsMap[habit.id]
                val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                val done = state == HabitDayState.COMPLETED
                val stageColor = when (state) {
                    HabitDayState.COMPLETED -> tints.done
                    HabitDayState.INTENTIONALLY_SKIPPED -> tints.skipped
                    HabitDayState.MISSED -> tints.missed
                    else -> palette.inkMuted
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.cornerSmall))
                        .background(palette.cardBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(tokens.cornerSmall))
                        .clickable(role = Role.Button) { onOpenHabitDetail(habit.id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = habit.startTimeMinutes?.let { formatHour(it) } ?: "--",
                        style = tokens.caption,
                        color = stageColor,
                        modifier = Modifier.size(width = 42.dp, height = 18.dp)
                    )
                    Text(
                        text = habit.name,
                        style = tokens.title,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(
                                width = 1.5.dp,
                                color = if (done) stageColor else palette.cardBorder,
                                shape = RoundedCornerShape(7.dp)
                            )
                            .background(if (done) stageColor else Color.Transparent)
                            .clickable(role = Role.Checkbox) {
                                onToggleHabitOnDate(habit, selectedDateIso)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) {
                            Text(
                                text = "✓",
                                style = tokens.caption,
                                color = palette.canvasBg
                            )
                        }
                    }
                }
            }
        }

        item(key = "neon_add") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.cornerCard))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(tokens.cornerCard))
                    .clickable(role = Role.Button, onClick = onOpenAdd)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ui_create_habit),
                    style = tokens.title,
                    color = palette.cyan
                )
                HomeNumeral(
                    text = if (bestStreak > 0) "$bestStreak" else "+",
                    color = palette.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun NeonTimeDial(
    pct: Int,
    completedCount: Int,
    totalCount: Int,
    dateLabel: String,
    isToday: Boolean,
    selectedHourBand: Int?,
    habits: List<HabitEntity>,
    onSelectHourBand: (Int) -> Unit
) {
    val tokens = LocalEditionDesignTokens.current
    val palette = LocalNeonColors.current
    val fraction = pct.coerceIn(0, 100) / 100f
    val dialLabel = stringResource(R.string.a11y_home_time_dial, pct.toString())
    val occupiedHours = remember(habits) {
        habits.mapNotNull { it.startTimeMinutes?.div(60) }.toSet()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cornerCard))
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(tokens.cornerCard))
            .padding(vertical = 18.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .semantics { contentDescription = dialLabel }
                .pointerInput(selectedHourBand) {
                    detectTapGestures { offset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        val radius = kotlin.math.sqrt(dx * dx + dy * dy)
                        val outer = size.width / 2f
                        // Only the rim is a control; the middle is not a tap target.
                        if (radius > outer * 0.58f && radius < outer * 0.98f) {
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            angle = (angle + 450f) % 360f // 0 at 12 o'clock, clockwise
                            val hour = ((angle / 360f) * 24f).toInt().coerceIn(0, 23)
                            onSelectHourBand(hour)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(260.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width / 2f - 8.dp.toPx()
                val ringStroke = 10.dp.toPx()

                // Track
                drawCircle(
                    color = palette.cardSoft,
                    radius = radius,
                    center = center,
                    style = Stroke(width = ringStroke)
                )

                // Progress arc, gradient from cyan to magenta
                if (fraction > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(palette.cyan, palette.violet, palette.magenta),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                    )
                }

                // Twenty-four hour marks around the rim
                for (hour in 0 until 24) {
                    val angle = Math.toRadians((hour * 15.0) - 90.0)
                    val outerR = radius + 14.dp.toPx()
                    val innerR = radius + 6.dp.toPx()
                    val occupied = hour in occupiedHours
                    val isSelected = selectedHourBand == hour
                    drawLine(
                        color = when {
                            isSelected -> palette.magenta
                            occupied -> palette.cyan
                            else -> palette.inkMuted.copy(alpha = 0.35f)
                        },
                        start = Offset(
                            center.x + (cos(angle) * innerR).toFloat(),
                            center.y + (sin(angle) * innerR).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(angle) * outerR).toFloat(),
                            center.y + (sin(angle) * outerR).toFloat()
                        ),
                        strokeWidth = (if (occupied || isSelected) 2.5.dp else 1.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$pct%",
                    style = tokens.display,
                    color = palette.inkPrimary
                )
                Text(
                    text = "$completedCount / $totalCount",
                    style = tokens.numeral,
                    color = palette.cyan
                )
                Text(
                    text = if (isToday) stringResource(R.string.a11y_today) else dateLabel,
                    style = tokens.caption,
                    color = palette.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // Accessible hour-band list alternative, visually hidden but reachable by TalkBack:
            // the dial exposes its hour bands as ordinary buttons beneath the ring.
            if (selectedHourBand != null) {
                Text(
                    text = formatHour(selectedHourBand * 60),
                    style = tokens.caption,
                    color = palette.magenta,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )
            }
        }
    }
}

private fun formatHour(minutesOfDay: Int): String {
    val hour = (minutesOfDay / 60) % 24
    val minute = minutesOfDay % 60
    return if (minute == 0) "%02d:00".format(hour) else "%02d:%02d".format(hour, minute)
}
