package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Compose visual widget preview used by the Visual Widget Gallery (6B),
 * Widget Detail & Customization (6C), and Settings Installed Widgets list (6H).
 * Uses strictly synthetic or caller-supplied snapshot data without touching Room.
 */
@Composable
internal fun ComposeLinearBar(fraction: Float, palette: LauncherWidgetPalette) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (palette.edition == AppEdition.MOCHI) 8.dp else 6.dp)
            .clip(RoundedCornerShape(if (palette.edition == AppEdition.VERTEX) 2.dp else 999.dp))
            .background(palette.trackBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(if (palette.edition == AppEdition.VERTEX) 2.dp else 999.dp))
                .background(palette.accent)
        )
    }
}

@Composable
internal fun ComposeRing(
    fraction: Float,
    palette: LauncherWidgetPalette,
    size: Dp,
    label: String
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = this.size.minDimension * if (palette.edition == AppEdition.MOCHI) 0.14f else 0.12f
            val cap = if (palette.edition == AppEdition.VERTEX) StrokeCap.Butt else StrokeCap.Round
            if (palette.edition == AppEdition.LUMINA) {
                drawArc(
                    color = palette.trackBg,
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
                drawArc(
                    color = palette.accent,
                    startAngle = 150f,
                    sweepAngle = 240f * clamped,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
            } else {
                drawArc(
                    color = palette.trackBg,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
                if (palette.edition == AppEdition.VERTEX) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val rOut = this.size.minDimension / 2f
                    val rIn = rOut - strokePx * 0.45f
                    for (step in 0 until 12) {
                        val a = (step * 30.0) * PI / 180.0
                        drawLine(
                            color = palette.borderColor,
                            start = Offset((cx + rIn * cos(a)).toFloat(), (cy + rIn * sin(a)).toFloat()),
                            end = Offset((cx + rOut * cos(a)).toFloat(), (cy + rOut * sin(a)).toFloat()),
                            strokeWidth = 1.5f
                        )
                    }
                }
                drawArc(
                    color = palette.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
            }
        }
        Text(
            text = label,
            fontSize = if (size < 46.dp) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
internal fun ComposeHydrationVessel(
    fraction: Float,
    palette: LauncherWidgetPalette,
    width: Dp,
    height: Dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.12f
        val top = h * 0.16f
        val corner = w * if (palette.edition == AppEdition.VERTEX) 0.12f else 0.24f
        drawRoundRect(
            color = palette.borderColor,
            topLeft = Offset(w * 0.32f, h * 0.04f),
            size = Size(w * 0.36f, h * 0.10f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = palette.trackBg,
            topLeft = Offset(pad, top),
            size = Size(w - pad * 2, h - top - 4f),
            cornerRadius = CornerRadius(corner, corner)
        )
        if (clamped > 0f) {
            val fillH = (h - top - 4f) * clamped
            val fillTop = (h - 4f) - fillH
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.85f),
                topLeft = Offset(pad, fillTop),
                size = Size(w - pad * 2, fillH),
                cornerRadius = CornerRadius(corner * 0.6f, corner * 0.6f)
            )
        }
    }
}

@Composable
internal fun ComposeMiniWeekBars(
    fractions: List<Float>,
    palette: LauncherWidgetPalette,
    height: Dp
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val count = 7
        val slotW = this.size.width / count
        val barW = (slotW * 0.46f).coerceAtLeast(6f)
        val corner = if (palette.edition == AppEdition.VERTEX) 3f else barW / 2f
        val maxH = this.size.height * 0.92f
        for (i in 0 until count) {
            val f = fractions.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val left = i * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = palette.trackBg,
                topLeft = Offset(left, this.size.height - maxH),
                size = Size(barW, maxH),
                cornerRadius = CornerRadius(corner, corner)
            )
            val h = (maxH * f).coerceAtLeast(if (f > 0f) barW else 0f)
            if (h > 0f) {
                drawRoundRect(
                    color = if (i == 5) palette.accent else palette.accent.copy(alpha = 0.62f),
                    topLeft = Offset(left, this.size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(corner, corner)
                )
            }
        }
        if (palette.edition == AppEdition.LUMINA) {
            val path = Path()
            for (i in 0 until count) {
                val f = fractions.getOrElse(i) { 0f }.coerceIn(0f, 1f)
                val x = i * slotW + slotW / 2f
                val y = this.size.height - maxH * f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = palette.textPrimary.copy(alpha = 0.72f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }
    }
}
