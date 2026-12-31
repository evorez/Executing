package `in`.evorez.executing.ui.screens.neon

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * Neon home summary carousel: horizontally snapping telemetry pages led by an oversized progress
 * dial. Illumination is deliberately bounded — thin translucent rim glows and small halos only —
 * and the page stepper / add control float above the carousel as interactive pills.
 */
@Composable
internal fun NeonHomeSummaryCarousel(
    selectedDate: LocalDate,
    today: LocalDate,
    pct: Int,
    completedForDate: Int,
    scheduledCount: Int,
    bestStreak: Int,
    todayScore: Int?,
    onOpenAdd: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenScore: () -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val glowEnabled = !resolved.liteMode && resolved.glowEnabled
    val scope = rememberCoroutineScope()
    val carouselState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = carouselState)
    val activePage by remember { derivedStateOf { carouselState.firstVisibleItemIndex } }
    val pageCount = 3

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth * 0.84f).coerceAtLeast(220.dp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    state = carouselState,
                    flingBehavior = flingBehavior,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "neon_dial_page") {
                        NeonGlassCard(
                            modifier = Modifier.width(cardWidth),
                            cornerRadius = 20.dp,
                            borderBrush = Brush.linearGradient(
                                listOf(
                                    palette.cyan.copy(alpha = 0.48f),
                                    palette.violet.copy(alpha = 0.38f),
                                    palette.magenta.copy(alpha = 0.30f)
                                )
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatFriendlyDateWithDay(selectedDate, today).uppercase(),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = palette.cyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                NeonOversizedDial(
                                    percent = pct,
                                    completed = completedForDate,
                                    total = scheduledCount,
                                    glowEnabled = glowEnabled
                                )
                            }
                        }
                    }
                    item(key = "neon_score_page") {
                        NeonGlassCard(
                            modifier = Modifier.width(cardWidth),
                            cornerRadius = 20.dp,
                            borderBrush = Brush.linearGradient(
                                listOf(palette.magenta.copy(alpha = 0.45f), palette.cyan.copy(alpha = 0.24f))
                            ),
                            onClick = onOpenScore
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.a11y_execution_score).uppercase(),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = palette.magenta
                                )
                                Text(
                                    text = todayScore?.let { "$it" } ?: "—",
                                    fontFamily = ExecutingFonts.ManropeFamily,
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.inkPrimary,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(palette.magenta, palette.cyan, palette.magenta.copy(alpha = 0f))
                                            )
                                        )
                                )
                                Text(
                                    text = stringResource(R.string.ui_home_open_insights),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.cyan
                                )
                            }
                        }
                    }
                    item(key = "neon_streak_page") {
                        NeonGlassCard(
                            modifier = Modifier.width(cardWidth),
                            cornerRadius = 20.dp,
                            borderBrush = Brush.linearGradient(
                                listOf(palette.lime.copy(alpha = 0.45f), palette.cyan.copy(alpha = 0.24f))
                            ),
                            onClick = onOpenStreak
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.a11y_streak).uppercase(),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = palette.lime
                                )
                                Text(
                                    text = "$bestStreak",
                                    fontFamily = ExecutingFonts.ManropeFamily,
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.inkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = stringResource(R.string.ui_home_missions_done),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.6.sp,
                                    color = palette.cyan
                                )
                                Text(
                                    text = "$completedForDate / $scheduledCount",
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.lime
                                )
                            }
                        }
                    }
                }

                // Floating page stepper — bottom start
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NeonFloatingPill(
                        symbol = "‹",
                        description = stringResource(R.string.a11y_home_previous_card),
                        enabled = activePage > 0,
                        accent = palette.cyan,
                        onClick = {
                            haptics.buttonPress()
                            scope.launch {
                                carouselState.animateScrollToItem((activePage - 1).coerceAtLeast(0))
                            }
                        }
                    )
                    NeonFloatingPill(
                        symbol = "›",
                        description = stringResource(R.string.a11y_home_next_card),
                        enabled = activePage < pageCount - 1,
                        accent = palette.cyan,
                        onClick = {
                            haptics.buttonPress()
                            scope.launch {
                                carouselState.animateScrollToItem((activePage + 1).coerceAtMost(pageCount - 1))
                            }
                        }
                    )
                }

                // Floating add control — bottom end, bounded illumination
                val addLabel = stringResource(R.string.a11y_add)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .border(1.dp, palette.cyan.copy(alpha = 0.65f), CircleShape)
                        .semantics { contentDescription = addLabel }
                        .clickable {
                            haptics.buttonPress()
                            onOpenAdd()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (glowEnabled) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.cyan.copy(alpha = 0.12f))
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = palette.cyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { index ->
                    val selected = index == activePage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(if (selected) 20.dp else 8.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (selected) palette.cyan else palette.cardBorder
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonFloatingPill(
    symbol: String,
    description: String,
    enabled: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) LocalNeonColors.current.cardBg else LocalNeonColors.current.cardSoft)
            .border(1.dp, accent.copy(alpha = if (enabled) 0.6f else 0.2f), CircleShape)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) accent else LocalNeonColors.current.inkMuted
        )
    }
}

@Composable
private fun NeonOversizedDial(
    percent: Int,
    completed: Int,
    total: Int,
    glowEnabled: Boolean
) {
    val palette = LocalNeonColors.current
    val hasData = total > 0
    val targetRatio = if (hasData) percent.coerceIn(0, 100) / 100f else 0f
    val ratio by animateFloatAsState(targetValue = targetRatio, label = "neonOversizedDial")
    val dialSize = 196.dp

    Box(
        modifier = Modifier.size(dialSize),
        contentAlignment = Alignment.Center
    ) {
        if (glowEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(palette.cyan.copy(alpha = 0.13f), palette.cyan.copy(alpha = 0f))
                        )
                    )
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val pad = stroke / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = Offset(pad, pad)
            drawArc(
                color = palette.cardSoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (ratio > 0f) {
                if (glowEnabled) {
                    drawArc(
                        color = palette.cyan.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f * ratio,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke * 1.5f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(palette.cyan, palette.electricCyan, palette.violet, palette.magenta, palette.cyan)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasData) "$percent%" else "—",
                fontFamily = ExecutingFonts.ManropeFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 44.sp,
                color = if (hasData) palette.inkPrimary else palette.inkSecondary,
                maxLines = 1
            )
            Text(
                text = "$completed / $total",
                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.lime,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.ui_home_daily_progress).uppercase(),
                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = palette.cyan,
                maxLines = 1
            )
        }
    }
}
