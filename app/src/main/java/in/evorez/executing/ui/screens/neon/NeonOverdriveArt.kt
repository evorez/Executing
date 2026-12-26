package `in`.evorez.executing.ui.screens.neon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Angular chamfered cyberpunk silhouette shape (cut top-left and bottom-right or all 4 corners).
 */
class CyberChamferShape(
    private val cutDp: Dp = 10.dp,
    private val topLeftCut: Boolean = true,
    private val topRightCut: Boolean = false,
    private val bottomRightCut: Boolean = true,
    private val bottomLeftCut: Boolean = false
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cut = with(density) { cutDp.toPx() }
            .coerceAtMost(minOf(size.width, size.height) * 0.35f)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(if (topLeftCut) cut else 0f, 0f)
            lineTo(if (topRightCut) w - cut else w, 0f)
            if (topRightCut) lineTo(w, cut)
            lineTo(w, if (bottomRightCut) h - cut else h)
            if (bottomRightCut) lineTo(w - cut, h)
            lineTo(if (bottomLeftCut) cut else 0f, h)
            if (bottomLeftCut) lineTo(0f, h - cut)
            lineTo(0f, if (topLeftCut) cut else 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Glowing futuristic E monogram badge matching Neon: Overdrive branding.
 */
@Composable
fun NeonCyberMonogramBadge(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.violet.copy(alpha = 0.35f),
                        palette.magenta.copy(alpha = 0.25f),
                        palette.cyan.copy(alpha = 0.28f)
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.sweepGradient(
                    listOf(palette.cyan, palette.magenta, palette.violet, palette.cyan)
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!resolved.liteMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.magenta.copy(alpha = 0.26f), palette.magenta.copy(alpha = 0f))
                    ),
                    radius = this.size.minDimension * 0.55f
                )
            }
        }
        Text(
            text = "E",
            fontFamily = ExecutingFonts.ManropeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.50f).sp,
            color = palette.cyan
        )
    }
}

/**
 * Original lightweight vector/Canvas cyberpunk skyline header backdrop:
 * neon towers, atmospheric magenta moon arc, subtle light beams and lit window grids.
 * Automatically becomes a no-op when Lite Mode or Illustrations Disabled is active.
 */
@Composable
fun NeonCyberCityHeaderArt(
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    if (resolved.liteMode || !resolved.illustrationsEnabled) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val isDark = palette.isDark
        val towerBase = if (isDark) Color(0xFF0A0F22) else Color(0xFFD6E2FA)
        val towerFar = if (isDark) Color(0xFF070B19) else Color(0xFFE3ECFD)

        // Atmospheric magenta moon glow on right horizon
        val moonCenter = Offset(w * 0.80f, h * 0.38f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.magenta.copy(alpha = if (isDark) 0.28f else 0.14f),
                    palette.violet.copy(alpha = if (isDark) 0.12f else 0.06f),
                    palette.violet.copy(alpha = 0f)
                ),
                center = moonCenter,
                radius = h * 0.95f
            ),
            radius = h * 0.95f,
            center = moonCenter
        )

        // Subtle cyan light beam
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(palette.cyan.copy(alpha = 0f), palette.cyan.copy(alpha = if (isDark) 0.18f else 0.10f), palette.cyan.copy(alpha = 0f)),
                start = Offset(w * 0.12f, h),
                end = Offset(w * 0.42f, 0f)
            ),
            start = Offset(w * 0.12f, h),
            end = Offset(w * 0.42f, 0f),
            strokeWidth = 22.dp.toPx()
        )

        // Distant skyline silhouettes
        val buildings = listOf(
            Rect(w * 0.02f, h * 0.48f, w * 0.11f, h),
            Rect(w * 0.10f, h * 0.30f, w * 0.19f, h),
            Rect(w * 0.21f, h * 0.56f, w * 0.31f, h),
            Rect(w * 0.58f, h * 0.44f, w * 0.67f, h),
            Rect(w * 0.68f, h * 0.22f, w * 0.78f, h),
            Rect(w * 0.80f, h * 0.34f, w * 0.91f, h),
            Rect(w * 0.90f, h * 0.50f, w * 0.99f, h)
        )

        buildings.forEachIndexed { idx, rect ->
            drawRect(
                color = if (idx % 2 == 0) towerFar.copy(alpha = 0.85f) else towerBase.copy(alpha = 0.92f),
                topLeft = rect.topLeft,
                size = rect.size
            )
            // Illuminated rooftop rim
            val rimColor = if (idx % 2 == 0) palette.cyan else palette.magenta
            drawLine(
                color = rimColor.copy(alpha = if (isDark) 0.42f else 0.26f),
                start = Offset(rect.left, rect.top),
                end = Offset(rect.right, rect.top),
                strokeWidth = 1.2.dp.toPx()
            )
            // Compact neon window accents
            val cols = 2
            val cellW = (rect.width / (cols * 2.2f)).coerceAtLeast(2.dp.toPx())
            val winH = 2.5.dp.toPx()
            var y = rect.top + 6.dp.toPx()
            var rowIdx = 0
            while (y + winH < h - 4.dp.toPx() && rowIdx < 5) {
                for (c in 0 until cols) {
                    if ((idx + rowIdx + c) % 2 == 0) {
                        val x = rect.left + 4.dp.toPx() + c * (cellW * 1.7f)
                        if (x + cellW < rect.right - 3.dp.toPx()) {
                            drawRoundRect(
                                color = (if ((rowIdx + idx) % 3 == 0) palette.magenta else palette.cyan)
                                    .copy(alpha = if (isDark) 0.32f else 0.18f),
                                topLeft = Offset(x, y),
                                size = Size(cellW, winH),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }
                    }
                }
                y += 7.dp.toPx()
                rowIdx++
            }
        }
    }
}

/**
 * Original anime-inspired cyberpunk executor silhouette fallback avatar
 * (used when the user has not chosen a custom profile image).
 */
@Composable
fun NeonCyberExecutorAvatar(
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Deep cyberpunk night sky + glowing magenta moon
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0A0D1E), Color(0xFF1A0F36), Color(0xFF070A16))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(palette.magenta.copy(alpha = 0.65f), palette.violet.copy(alpha = 0.24f), palette.violet.copy(alpha = 0f)),
                center = Offset(w * 0.70f, h * 0.26f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.70f, h * 0.26f)
        )

        // Hooded cyber jacket shoulders
        val shoulders = Path().apply {
            moveTo(w * 0.10f, h)
            lineTo(w * 0.22f, h * 0.64f)
            lineTo(w * 0.38f, h * 0.56f)
            lineTo(w * 0.62f, h * 0.56f)
            lineTo(w * 0.78f, h * 0.64f)
            lineTo(w * 0.90f, h)
            close()
        }
        drawPath(shoulders, color = Color(0xFF10162D))
        drawPath(
            shoulders,
            brush = Brush.horizontalGradient(listOf(palette.cyan, palette.magenta)),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        // Jacket glowing collar trim
        val collar = Path().apply {
            moveTo(w * 0.34f, h * 0.59f)
            lineTo(w * 0.50f, h * 0.76f)
            lineTo(w * 0.66f, h * 0.59f)
        }
        drawPath(
            collar,
            brush = Brush.horizontalGradient(listOf(palette.cyan, palette.magenta)),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Cyber katana hilt accent behind shoulder
        drawLine(
            brush = Brush.linearGradient(listOf(palette.magenta, palette.cyan)),
            start = Offset(w * 0.24f, h * 0.20f),
            end = Offset(w * 0.40f, h * 0.58f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Head / spiky anime hair silhouette
        val hair = Path().apply {
            moveTo(w * 0.33f, h * 0.45f)
            lineTo(w * 0.30f, h * 0.30f)
            lineTo(w * 0.39f, h * 0.22f)
            lineTo(w * 0.47f, h * 0.17f)
            lineTo(w * 0.58f, h * 0.21f)
            lineTo(w * 0.69f, h * 0.29f)
            lineTo(w * 0.67f, h * 0.46f)
            lineTo(w * 0.58f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.54f)
            close()
        }
        drawPath(hair, color = Color(0xFF0E1326))
        drawPath(
            hair,
            color = palette.cyan.copy(alpha = 0.65f),
            style = Stroke(width = 1.1.dp.toPx(), join = StrokeJoin.Round)
        )

        // Glowing cyber visor eyes
        drawLine(
            color = palette.cyan,
            start = Offset(w * 0.40f, h * 0.39f),
            end = Offset(w * 0.47f, h * 0.40f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.magenta,
            start = Offset(w * 0.54f, h * 0.40f),
            end = Offset(w * 0.61f, h * 0.39f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
