package Com.Evorez.executing.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger

import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.abs

@Composable
fun CompletionRing(
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 38.dp,
    strokeWidth: Dp = 3.dp,
    content: @Composable () -> Unit = {},
) {
    val tokens = LocalExecutingTokens.current
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = tokens.hairline,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = tokens.accent,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
fun MonthPickerPopover(
    month: YearMonth,
    onMonthSelected: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    label: String = DateLedger.formatMonth(month),
) {
    val tokens = LocalExecutingTokens.current
    var expanded by remember { mutableStateOf(false) }
    var year by remember(month) { mutableStateOf(month.year) }
    Box(modifier) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.heightIn(min = 48.dp).semantics {
                contentDescription = "Choose month, currently $label"
            },
        ) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(300.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { year-- }) {
                    Icon(LucideIcons.ChevronLeft, contentDescription = "Previous year")
                }
                Text(
                    year.toString(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                IconButton(onClick = { year++ }) {
                    Icon(LucideIcons.ChevronRight, contentDescription = "Next year")
                }
            }
            (1..12).chunked(3).forEach { rowMonths ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)) {
                    rowMonths.forEach { monthNumber ->
                        val candidate = YearMonth.of(year, monthNumber)
                        val selected = candidate == month
                        TextButton(
                            onClick = {
                                onMonthSelected(candidate)
                                expanded = false
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(
                                candidate.month.getDisplayName(JavaTextStyle.SHORT, Locale.ENGLISH),
                                color = if (selected) tokens.accentText else tokens.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** Month title with adjacent arrows and a year/month popover. */
@Composable
fun MonthSwitcher(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    onOpenCalendar: (() -> Unit)? = null,
) {
    val tokens = LocalExecutingTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .opaqueSurface(RoundedCornerShape(tokens.radii.medium))
            .monthSwipe(month, onMonthChange)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
            Icon(LucideIcons.ChevronLeft, contentDescription = "Previous month", tint = tokens.textPrimary)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            MonthPickerPopover(month = month, onMonthSelected = onMonthChange)
        }
        IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
            Icon(LucideIcons.ChevronRight, contentDescription = "Next month", tint = tokens.textPrimary)
        }
        if (onOpenCalendar != null) {
            IconButton(onClick = onOpenCalendar) {
                Icon(
                    LucideIcons.CalendarDays,
                    contentDescription = "Open Calendar",
                    tint = tokens.accentText,
                )
            }
        }
    }
}

/**
 * Seven-day opaque strip. Rings show real habit completion for each date; the month
 * label opens a year/month popover. Swiping the header changes month.
 */
@Composable
fun WeekStrip(
    selectedDate: LocalDate,
    completionForDay: (LocalDate) -> Float,
    onSelectDate: (LocalDate) -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val tokens = LocalExecutingTokens.current
    val weekStart = DateLedger.weekStart(selectedDate)
    val month = YearMonth.from(selectedDate)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .opaqueSurface(RoundedCornerShape(tokens.radii.large))
            .monthSwipe(month, onMonthSelected)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onSelectDate(selectedDate.minusDays(7)) }) {
                Icon(LucideIcons.ChevronLeft, contentDescription = "Previous week", tint = tokens.textPrimary)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                MonthPickerPopover(month = month, onMonthSelected = onMonthSelected)
            }
            IconButton(onClick = { onSelectDate(selectedDate.plusDays(7)) }) {
                Icon(LucideIcons.ChevronRight, contentDescription = "Next week", tint = tokens.textPrimary)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (0L..6L).forEach { offset ->
                val day = weekStart.plusDays(offset)
                val selected = day == selectedDate
                val progress = completionForDay(day)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(tokens.radii.medium))
                        .then(
                            if (selected) {
                                Modifier.opaqueSurface(RoundedCornerShape(tokens.radii.medium))
                            } else {
                                Modifier
                            },
                        )
                        .semantics { contentDescription = "${DateLedger.formatDate(day)}, ${(progress * 100).toInt()} percent complete" }
                        .heightIn(min = 48.dp)
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(tokens.radii.medium))
                        .then(
                            Modifier.clickableNoRipple { onSelectDate(day) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!compact) {
                        Text(
                            day.dayOfWeek.getDisplayName(JavaTextStyle.NARROW, Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) tokens.accentText else tokens.textMuted,
                        )
                        Spacer(Modifier.height(3.dp))
                    }
                    CompletionRing(
                        progress = progress,
                        diameter = if (compact) 32.dp else 36.dp,
                        strokeWidth = 2.5.dp,
                    ) {
                        Text(
                            day.dayOfMonth.toString(),
                            fontFamily = LocalNumericFontFamily.current,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) tokens.accentText else tokens.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    return this.then(
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        ),
    )
}

@Composable
fun Modifier.monthSwipe(
    month: YearMonth,
    onMonthSelected: (YearMonth) -> Unit,
): Modifier {
    val dragged = remember { mutableFloatStateOf(0f) }
    return this.pointerInput(month) {
        detectHorizontalDragGestures(
            onDragEnd = { dragged.floatValue = 0f },
            onDragCancel = { dragged.floatValue = 0f }
        ) { _, amount ->
            dragged.floatValue += amount
            val threshold = 90.dp.toPx()
            if (abs(dragged.floatValue) >= threshold) {
                onMonthSelected(if (dragged.floatValue < 0) month.plusMonths(1) else month.minusMonths(1))
                dragged.floatValue = 0f
            }
        }
    }
}

/** Simple, non-consumptive focus-visible empty state with real actions. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    actions: @Composable () -> Unit = {},
) {
    val tokens = LocalExecutingTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .opaqueSurface(RoundedCornerShape(tokens.radii.medium))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = tokens.accentText,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        actions()
    }
}

@Composable
fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(Locale.ENGLISH),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = LocalExecutingTokens.current.textMuted,
    )
}
