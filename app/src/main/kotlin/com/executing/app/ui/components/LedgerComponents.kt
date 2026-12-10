package com.executing.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.executing.app.ui.glass.l1Glass
import com.executing.app.ui.glass.l2Glass
import com.executing.app.ui.glass.pressScale
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.executing.app.ExecutingApplication
import com.executing.app.core.BlockColorTag
import com.executing.app.core.DateLedger
import com.executing.app.data.AppContainer
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay

enum class PillTone { PINK, SKY, MINT, LAVENDER, PEACH, CYAN }

@Composable
fun LedgerPaletteColor(tone: PillTone): Color {
    val palette = LocalLedgerPalette.current
    return when (tone) {
        PillTone.PINK -> palette.pink
        PillTone.SKY -> palette.sky
        PillTone.MINT -> palette.mint
        PillTone.LAVENDER -> palette.lavender
        PillTone.PEACH -> palette.peach
        PillTone.CYAN -> palette.cyan
    }
}

@Composable
fun BlockTagColor(tag: String): Color {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val dark = tokens.isDark
    val evorez = tokens.theme == com.executing.app.core.UiTheme.EVOREZ_DARK ||
        (tokens.theme == com.executing.app.core.UiTheme.AUTO && dark)
    return when (BlockColorTag.from(tag)) {
        BlockColorTag.ROUTINE -> palette.mint
        BlockColorTag.PERSONAL -> if (evorez) {
            EvoTokens.BlockPersonal
        } else if (dark) {
            EvoTokens.LegacyPersonalDark
        } else {
            EvoTokens.LegacyPersonalLight
        }
        BlockColorTag.DEEP_WORK -> palette.sky
        BlockColorTag.BREAK -> palette.peach
        BlockColorTag.CREATIVE -> palette.cyan
        BlockColorTag.NIGHT -> palette.lavender
    }.let { if (dark) it.copy(alpha = 0.72f) else it }
}

@Composable
fun ledgerContainer(): AppContainer {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as ExecutingApplication).container }
}

@Composable
fun PillHeader(
    title: String,
    tone: PillTone,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    val palette = LocalLedgerPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(21.dp)
                .background(LedgerPaletteColor(tone), RoundedCornerShape(3.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = palette.ink,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun PaperCard(
    title: String,
    tone: PillTone,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(tokens.radii.large)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .l2Glass(shape)
            .padding(horizontal = 14.dp, vertical = 16.dp),
    ) {
        Column {
            PillHeader(title = title, tone = tone, trailing = trailing)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun GridHairlines(
    columns: Int,
    rows: Int,
    cellWidth: Dp,
    rowHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val lineColor = LocalLedgerPalette.current.grid
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .width(cellWidth * columns)
            .height(rowHeight * rows),
    ) {
        val cw = cellWidth.toPx()
        val rh = rowHeight.toPx()
        val stroke = 1.dp.toPx()
        for (column in 0..columns) {
            val x = column * cw
            drawLine(lineColor, Offset(x, 0f), Offset(x, rows * rh), stroke)
        }
        for (row in 0..rows) {
            val y = row * rh
            drawLine(lineColor, Offset(0f, y), Offset(columns * cw, y), stroke)
        }
    }
}

@Composable
fun PaperLines(
    lines: Int,
    lineHeight: Dp,
    modifier: Modifier = Modifier,
    bullets: Boolean = false,
) {
    val lineColor = LocalLedgerPalette.current.grid
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(lineHeight * lines),
    ) {
        val lh = lineHeight.toPx()
        for (index in 1..lines) {
            val y = index * lh
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            if (bullets) {
                drawCircle(
                    color = lineColor,
                    radius = 1.6.dp.toPx(),
                    center = Offset(8.dp.toPx(), y - lh / 2f),
                )
            }
        }
    }
}

@Composable
fun DebouncedTextField(
    value: String,
    onDebouncedChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    placeholder: String = "",
) {
    var text by rememberSaveable(value) { mutableStateOf(value) }
    LaunchedEffect(text) {
        if (text == value) return@LaunchedEffect
        delay(450L)
        onDebouncedChange(text)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text(label) },
        placeholder = if (placeholder.isBlank()) null else ({ Text(placeholder) }),
        singleLine = singleLine,
        minLines = minLines,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
fun MonthSwitcher(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    onOpenCalendar: (() -> Unit)? = null,
) {
    GlassMonthSwitcher(
        month = month,
        onMonthChange = onMonthChange,
        modifier = modifier,
        onOpenCalendar = onOpenCalendar,
    )
}

@Composable
fun DateSwitcher(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .l1Glass(RoundedCornerShape(tokens.radii.medium))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = { onDateChange(date.minusDays(1)) }) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous day", tint = tokens.textPrimary)
        }
        Text(
            text = DateLedger.formatDate(date),
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onDateChange(date.plusDays(1)) }) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next day", tint = tokens.textPrimary)
        }
    }
}

@Composable
fun StatBadge(label: String, value: String, tone: PillTone, modifier: Modifier = Modifier) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    Box(
        modifier = modifier
            .l1Glass(RoundedCornerShape(tokens.radii.medium))
            .padding(horizontal = 10.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value,
                fontFamily = NumericFont,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(LedgerPaletteColor(tone), CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .l1Glass(RoundedCornerShape(tokens.radii.medium))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = tokens.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun WaterDroplet(
    fill: Float,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val fillColor = tokens.accent
    val outline = tokens.textPrimary
    androidx.compose.foundation.Canvas(modifier = modifier.size(27.dp, 33.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w / 2f, 0f)
            cubicTo(w * 0.96f, h * 0.44f, w * 0.92f, h, w / 2f, h)
            cubicTo(w * 0.08f, h, w * 0.04f, h * 0.44f, w / 2f, 0f)
            close()
        }
        drawPath(path, color = outline.copy(alpha = 0.16f))
        clipRect(top = h * (1f - fill.coerceIn(0f, 1f)), bottom = h) {
            drawPath(path, color = fillColor)
        }
        drawPath(path, color = outline.copy(alpha = 0.65f), style = Stroke(width = 1.dp.toPx()))
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(3.dp)
                .height(20.dp)
                .background(tokens.accent, RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textPrimary,
        )
    }
}

@Composable
fun SmallAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.SKY,
) {
    val tokens = LocalExecutingTokens.current
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.radii.small),
        color = LedgerPaletteColor(tone),
        contentColor = LocalLedgerPalette.current.pillText,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
