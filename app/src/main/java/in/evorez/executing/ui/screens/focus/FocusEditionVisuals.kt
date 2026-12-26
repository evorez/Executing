package `in`.evorez.executing.ui.screens.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.ui.theme.ExecutingColors
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class EditionFocusVisualSpec(
    val edition: AppEdition,
    val title: String,
    val subtitle: String,
    val ringStartColor: Color,
    val ringEndColor: Color,
    val breakRingColor: Color,
    val trackColor: Color,
    val glowColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val ringStrokeDp: Float,
    val showTelemetryTicks: Boolean,
    val showCyberBackdrop: Boolean,
    val showClayHighlight: Boolean
)

@Composable
fun rememberEditionFocusVisualSpec(
    edition: AppEdition,
    colors: ExecutingColors
): EditionFocusVisualSpec {
    return remember(edition, colors) {
        when (edition) {
            AppEdition.CLASSIC -> EditionFocusVisualSpec(
                edition = edition,
                title = "Focus Studio",
                subtitle = "Distraction-free deep execution",
                ringStartColor = colors.accent,
                ringEndColor = colors.accent,
                breakRingColor = colors.success,
                trackColor = colors.surfaceMuted,
                glowColor = colors.accent.copy(alpha = 0.16f),
                badgeBg = colors.accentSoft,
                badgeText = colors.accent,
                ringStrokeDp = 12f,
                showTelemetryTicks = false,
                showCyberBackdrop = false,
                showClayHighlight = false
            )
            AppEdition.VERTEX -> EditionFocusVisualSpec(
                edition = edition,
                title = "Vertex Focus",
                subtitle = "Tactical precision · Emerald telemetry",
                ringStartColor = colors.accent,
                ringEndColor = Color(0xFF34D399),
                breakRingColor = Color(0xFF60A5FA),
                trackColor = colors.surfaceMuted,
                glowColor = colors.accent.copy(alpha = 0.22f),
                badgeBg = colors.accent.copy(alpha = 0.15f),
                badgeText = colors.accent,
                ringStrokeDp = 11f,
                showTelemetryTicks = true,
                showCyberBackdrop = false,
                showClayHighlight = false
            )
            AppEdition.NEON -> EditionFocusVisualSpec(
                edition = edition,
                title = "Neon Overdrive",
                subtitle = "Zero noise · Electric lock-in",
                ringStartColor = colors.accent,
                ringEndColor = Color(0xFFFF00B8),
                breakRingColor = Color(0xFF00F0FF),
                trackColor = colors.surfaceMuted,
                glowColor = Color(0xFF00F0FF).copy(alpha = 0.26f),
                badgeBg = Color(0xFFFF00B8).copy(alpha = 0.14f),
                badgeText = colors.accent,
                ringStrokeDp = 13f,
                showTelemetryTicks = true,
                showCyberBackdrop = true,
                showClayHighlight = false
            )
            AppEdition.LUMINA -> EditionFocusVisualSpec(
                edition = edition,
                title = "Lumina Focus",
                subtitle = "Radiant clarity · Calm momentum",
                ringStartColor = colors.accent,
                ringEndColor = Color(0xFFF59E0B),
                breakRingColor = Color(0xFF10B981),
                trackColor = colors.surfaceMuted,
                glowColor = colors.accent.copy(alpha = 0.18f),
                badgeBg = colors.accent.copy(alpha = 0.14f),
                badgeText = colors.accent,
                ringStrokeDp = 13f,
                showTelemetryTicks = false,
                showCyberBackdrop = false,
                showClayHighlight = false
            )
            AppEdition.MOCHI -> EditionFocusVisualSpec(
                edition = edition,
                title = "Mochi Focus",
                subtitle = "Cozy tactile flow · Gentle discipline",
                ringStartColor = colors.accent,
                ringEndColor = Color(0xFFF472B6),
                breakRingColor = Color(0xFF34D399),
                trackColor = colors.surfaceMuted,
                glowColor = colors.accent.copy(alpha = 0.18f),
                badgeBg = colors.accentSoft,
                badgeText = colors.accent,
                ringStrokeDp = 15f,
                showTelemetryTicks = false,
                showCyberBackdrop = false,
                showClayHighlight = true
            )
            AppEdition.AURA -> EditionFocusVisualSpec(
                edition = edition,
                title = "Aura Focus",
                subtitle = "Serene flow · Balanced presence",
                ringStartColor = colors.accent,
                ringEndColor = Color(0xFFA78BFA),
                breakRingColor = Color(0xFF34D399),
                trackColor = colors.surfaceMuted,
                glowColor = colors.accent.copy(alpha = 0.16f),
                badgeBg = colors.accentSoft,
                badgeText = colors.accent,
                ringStrokeDp = 11f,
                showTelemetryTicks = false,
                showCyberBackdrop = false,
                showClayHighlight = false
            )
        }
    }
}

@Composable
fun EditionFocusBackdrop(
    spec: EditionFocusVisualSpec,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val brush = remember(spec, colors.isDark, resolved.liteMode, resolved.illustrationsEnabled) {
        if (resolved.liteMode || !resolved.illustrationsEnabled) {
            null
        } else {
            when (spec.edition) {
                AppEdition.NEON -> Brush.verticalGradient(
                    listOf(
                        colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.06f),
                        colors.accent.copy(alpha = 0f),
                        Color(0xFFFF00B8).copy(alpha = if (colors.isDark) 0.09f else 0.04f)
                    )
                )
                AppEdition.LUMINA -> Brush.verticalGradient(
                    listOf(
                        Color(0xFFA78BFA).copy(alpha = if (colors.isDark) 0.10f else 0.11f),
                        Color(0xFFF59E0B).copy(alpha = if (colors.isDark) 0.04f else 0.06f),
                        Color(0xFFF59E0B).copy(alpha = 0f)
                    )
                )
                AppEdition.AURA -> Brush.verticalGradient(
                    listOf(
                        Color(0xFF818CF8).copy(alpha = if (colors.isDark) 0.09f else 0.08f),
                        Color(0xFF818CF8).copy(alpha = 0f)
                    )
                )
                AppEdition.MOCHI -> Brush.verticalGradient(
                    listOf(
                        colors.accent.copy(alpha = if (colors.isDark) 0.08f else 0.07f),
                        colors.accent.copy(alpha = 0f)
                    )
                )
                AppEdition.VERTEX -> Brush.verticalGradient(
                    listOf(
                        Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.09f else 0.05f),
                        Color(0xFF10B981).copy(alpha = 0f)
                    )
                )
                AppEdition.CLASSIC -> null
            }
        }
    }

    if (brush != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(brush)
        )
    }
}

/**
 * Isolated timer ring composable so 300ms timer ticks recompose ONLY the clock readout and arc,
 * avoiding full-screen recomposition across profile strips, analytics, and linked items.
 */
@Composable
fun FocusTimerRingDisplay(
    displaySeconds: Int,
    ringProgress: Float,
    mode: FocusModeType,
    phase: FocusSessionPhase,
    isRunning: Boolean,
    isPaused: Boolean,
    cycleIndex: Int,
    cyclesTotal: Int,
    targetLabel: String,
    blockerMode: FocusBlockerMode,
    blockedCount: Int,
    spec: EditionFocusVisualSpec,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion
    val resolved = ExecutingTheme.resolved

    val ringBrush = remember(spec, phase) {
        if (phase == FocusSessionPhase.WORK) {
            Brush.sweepGradient(listOf(spec.ringStartColor, spec.ringEndColor, spec.ringStartColor))
        } else {
            Brush.sweepGradient(listOf(spec.breakRingColor, colors.accent, spec.breakRingColor))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = spec.badgeBg
            ) {
                Text(
                    text = when {
                        mode == FocusModeType.STOPWATCH -> "STOPWATCH"
                        mode == FocusModeType.COUNTDOWN -> "COUNTDOWN"
                        phase == FocusSessionPhase.WORK -> "WORK · $cycleIndex/$cyclesTotal"
                        phase == FocusSessionPhase.SHORT_BREAK -> "SHORT BREAK"
                        else -> "LONG BREAK"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = spec.badgeText,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
            if (blockedCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceMuted
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${blockerMode.label} · $blockedCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier.size(228.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = spec.ringStrokeDp.dp.toPx()
                val pad = strokePx / 2f + 10.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = arcSize.width / 2f

                if (spec.showClayHighlight && !resolved.liteMode) {
                    drawCircle(
                        color = colors.surfaceElevated.copy(alpha = 0.55f),
                        radius = radius + 8.dp.toPx(),
                        center = center
                    )
                }

                if ((spec.showCyberBackdrop || isRunning) && !resolved.liteMode) {
                    drawCircle(
                        color = spec.glowColor,
                        radius = radius + 14.dp.toPx(),
                        center = center,
                        style = Stroke(width = strokePx + 10.dp.toPx())
                    )
                }

                if (spec.showTelemetryTicks) {
                    val tickOuter = radius + strokePx * 0.55f
                    val tickInner = radius + strokePx * 0.25f
                    for (deg in 0 until 360 step 15) {
                        val rad = Math.toRadians(deg.toDouble())
                        drawLine(
                            color = colors.borderSubtle.copy(alpha = if (deg % 45 == 0) 0.7f else 0.35f),
                            start = Offset(
                                center.x + (tickInner * cos(rad)).toFloat(),
                                center.y + (tickInner * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (tickOuter * cos(rad)).toFloat(),
                                center.y + (tickOuter * sin(rad)).toFloat()
                            ),
                            strokeWidth = if (deg % 45 == 0) 2.dp.toPx() else 1.dp.toPx()
                        )
                    }
                }

                drawArc(
                    color = spec.trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = (ringProgress * 360f).coerceIn(0f, 360f)
                if (sweep > 0.4f) {
                    drawArc(
                        brush = ringBrush,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    val endRad = Math.toRadians((sweep - 90f).toDouble())
                    val dotPos = Offset(
                        center.x + (radius * cos(endRad)).toFloat(),
                        center.y + (radius * sin(endRad)).toFloat()
                    )
                    drawCircle(
                        color = if (phase == FocusSessionPhase.WORK) spec.ringEndColor else spec.breakRingColor,
                        radius = strokePx * 0.58f,
                        center = dotPos
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (phase != FocusSessionPhase.WORK && mode == FocusModeType.POMODORO) {
                    Icon(
                        imageVector = Icons.Outlined.Coffee,
                        contentDescription = null,
                        tint = spec.breakRingColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                val formatted = FocusTimerEngine.formatMmSs(displaySeconds)
                AnimatedContent(
                    targetState = formatted,
                    transitionSpec = {
                        if (reduceMotion) fadeIn() togetherWith fadeOut()
                        else (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut()
                    },
                    label = "focus_clock"
                ) { clock ->
                    Text(
                        text = clock,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = when {
                        isRunning -> targetLabel
                        isPaused -> "Paused · $targetLabel"
                        else -> targetLabel
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
    }
}
