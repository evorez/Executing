package `in`.evorez.executing.ui.screens.library

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.ui.theme.ExecutingFonts
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BookCoverArtwork(
    book: BookCatalogItem,
    modifier: Modifier = Modifier,
    progressPercent: Float = 0f,
    isFavourite: Boolean = false,
    isCompleted: Boolean = false,
    compact: Boolean = false,
    elevationDp: Dp = 6.dp
) {
    val spec = book.coverSpec
    val primary = Color(spec.primaryHex)
    val secondary = Color(spec.secondaryHex)
    val accent = Color(spec.accentHex)
    val ink = Color(spec.inkHex)
    val titleFont: FontFamily = when (spec.titleStyleKey.uppercase()) {
        "SANS" -> ExecutingFonts.InterFamily
        "MONO" -> ExecutingFonts.IbmPlexMonoFamily
        "CONDENSED" -> ExecutingFonts.InterFamily
        else -> ExecutingFonts.SourceSerif4Family
    }

    val shape = RoundedCornerShape(
        topStart = 4.dp,
        bottomStart = 4.dp,
        topEnd = 10.dp,
        bottomEnd = 10.dp
    )

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(0.69f)
            .shadow(elevation = elevationDp, shape = shape, clip = false)
            .clip(shape)
    ) {
        val isLarge = maxWidth >= 150.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val edgeWidth = (w * 0.034f).coerceIn(3f, 9f)
            val coverW = w - edgeWidth

            // Layered paper right edge
            drawRect(
                color = Color(0xFFF3EBDC),
                topLeft = Offset(coverW - 1f, h * 0.014f),
                size = Size(edgeWidth + 1f, h * 0.972f)
            )
            for (i in 1..4) {
                val x = coverW + (edgeWidth * i / 5f)
                drawLine(
                    color = Color(0xFFD6CBB7),
                    start = Offset(x, h * 0.02f),
                    end = Offset(x, h * 0.98f),
                    strokeWidth = 0.8f
                )
            }

            // Cover background brush
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(primary, secondary),
                    start = Offset(0f, 0f),
                    end = Offset(coverW, h)
                ),
                size = Size(coverW, h)
            )

            // Procedural unique artwork per motifKey (30 distinct books + legacy fallbacks)
            drawBookMotif(
                motifKey = spec.motifKey,
                coverW = coverW,
                h = h,
                accent = accent,
                ink = ink
            )

            // Soft bottom scrim behind title/author to guarantee crisp readability
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        primary.copy(alpha = 0.72f),
                        primary.copy(alpha = 0.92f)
                    ),
                    startY = h * 0.48f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.48f),
                size = Size(coverW, h * 0.52f)
            )

            // Physical spine crease & specular highlight on left edge
            val spineW = (coverW * 0.068f).coerceIn(6f, 16f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.14f),
                        Color.Black.copy(alpha = 0.16f),
                        Color.Black.copy(alpha = 0f)
                    ),
                    startX = 0f,
                    endX = spineW * 1.4f
                ),
                size = Size(spineW * 1.4f, h)
            )

            // Subtle inner editorial frame
            val inset = coverW * 0.085f
            drawRoundRect(
                color = ink.copy(alpha = 0.14f),
                topLeft = Offset(inset + spineW * 0.45f, h * 0.055f),
                size = Size(coverW - inset * 2f - spineW * 0.45f, h * 0.89f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isLarge) 20.dp else if (compact) 11.dp else 14.dp,
                    end = if (isLarge) 18.dp else if (compact) 10.dp else 13.dp,
                    top = if (isLarge) 18.dp else if (compact) 10.dp else 13.dp,
                    bottom = if (isLarge) 14.dp else if (compact) 8.dp else 10.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = book.category.label.uppercase(),
                    color = accent,
                    fontSize = if (isLarge) 9.5.sp else if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.a11y_completed),
                        tint = accent,
                        modifier = Modifier.size(if (isLarge) 16.dp else 12.dp)
                    )
                } else if (isFavourite) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = stringResource(R.string.a11y_favourite),
                        tint = accent,
                        modifier = Modifier.size(if (isLarge) 15.dp else 11.dp)
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = book.title,
                    color = ink,
                    fontFamily = titleFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isLarge) 19.sp else if (compact) 11.sp else 13.5.sp,
                    lineHeight = if (isLarge) 23.sp else if (compact) 13.sp else 16.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(if (isLarge) 6.dp else 3.dp))
                Box(
                    modifier = Modifier
                        .width(if (isLarge) 28.dp else 18.dp)
                        .height(1.5.dp)
                        .background(accent.copy(alpha = 0.85f))
                )
                Spacer(modifier = Modifier.height(if (isLarge) 6.dp else 3.dp))
                Text(
                    text = book.author,
                    color = ink.copy(alpha = 0.84f),
                    fontFamily = ExecutingFonts.InterFamily,
                    fontSize = if (isLarge) 11.5.sp else if (compact) 8.sp else 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (progressPercent > 0f && !isCompleted) {
                    Spacer(modifier = Modifier.height(if (isLarge) 8.dp else 5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ink.copy(alpha = 0.18f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((progressPercent / 100f).coerceIn(0.03f, 1f))
                                .background(accent)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBookMotif(
    motifKey: String,
    coverW: Float,
    h: Float,
    accent: Color,
    ink: Color
) {
    val cx = coverW * 0.54f
    val cy = h * 0.37f
    when (motifKey) {
        // 01. Atomic Habits
        "ATOMIC_ORBITS", "ORBITAL_COMPOUND", "COMPOUND_STEPS" -> {
            for (i in 0..4) {
                val sw = coverW * 0.09f
                val sh = h * 0.042f
                drawRoundRect(
                    color = accent.copy(alpha = 0.14f + i * 0.09f),
                    topLeft = Offset(coverW * 0.23f + i * sw, h * 0.44f - i * sh),
                    size = Size(sw * 0.82f, (i + 1) * sh),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            for (deg in listOf(0f, 60f, 120f)) {
                val rx = coverW * 0.24f
                val ry = coverW * 0.09f
                val path = Path()
                for (a in 0..36) {
                    val t = a * 2.0 * PI / 36.0
                    val rad = deg * PI / 180.0
                    val lx = rx * cos(t)
                    val ly = ry * sin(t)
                    val px = cx + (lx * cos(rad) - ly * sin(rad)).toFloat()
                    val py = cy + (lx * sin(rad) + ly * cos(rad)).toFloat()
                    if (a == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, color = ink.copy(alpha = 0.26f), style = Stroke(width = 1.6f))
            }
            drawCircle(color = accent, radius = coverW * 0.042f, center = Offset(cx, cy))
        }

        // 02. The Power of Habit
        "HABIT_LOOP_RINGS", "CUE_LOOP" -> {
            val rad = coverW * 0.20f
            drawCircle(color = accent.copy(alpha = 0.38f), radius = rad, center = Offset(cx, cy), style = Stroke(width = 2.6f))
            drawCircle(color = ink.copy(alpha = 0.16f), radius = rad * 0.65f, center = Offset(cx, cy), style = Stroke(width = 1.4f))
            for (deg in listOf(-90.0, 30.0, 150.0)) {
                val radAngle = deg * PI / 180.0
                val nx = cx + (rad * cos(radAngle)).toFloat()
                val ny = cy + (rad * sin(radAngle)).toFloat()
                drawCircle(color = accent.copy(alpha = 0.85f), radius = coverW * 0.042f, center = Offset(nx, ny))
                drawCircle(color = ink.copy(alpha = 0.7f), radius = coverW * 0.016f, center = Offset(nx, ny))
            }
        }

        // 03. The 5 AM Club
        "DAWN_HORIZON_ARC", "HORIZON_DAWN" -> {
            drawLine(color = ink.copy(alpha = 0.28f), start = Offset(coverW * 0.16f, h * 0.45f), end = Offset(coverW * 0.88f, h * 0.45f), strokeWidth = 1.8f)
            drawArc(
                color = accent.copy(alpha = 0.65f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - coverW * 0.18f, h * 0.45f - coverW * 0.18f),
                size = Size(coverW * 0.36f, coverW * 0.36f)
            )
            for (ray in -2..2) {
                val ang = (-90.0 + ray * 26.0) * PI / 180.0
                drawLine(
                    color = accent.copy(alpha = 0.5f),
                    start = Offset(cx + (coverW * 0.22f * cos(ang)).toFloat(), h * 0.45f + (coverW * 0.22f * sin(ang)).toFloat()),
                    end = Offset(cx + (coverW * 0.30f * cos(ang)).toFloat(), h * 0.45f + (coverW * 0.30f * sin(ang)).toFloat()),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 04. Make Your Bed
        "NAVAL_ANCHOR_GRID", "FOLDED_LAYERS" -> {
            for (i in 0..3) {
                val top = h * (0.24f + i * 0.056f)
                drawRoundRect(
                    color = (if (i == 0) accent else ink).copy(alpha = 0.28f - i * 0.04f),
                    topLeft = Offset(coverW * 0.22f, top),
                    size = Size(coverW * 0.62f, h * 0.036f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            drawLine(color = accent, start = Offset(cx, h * 0.18f), end = Offset(cx, h * 0.48f), strokeWidth = 2.2f)
            drawArc(
                color = accent,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - coverW * 0.12f, h * 0.34f),
                size = Size(coverW * 0.24f, h * 0.14f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }

        // 05. Can't Hurt Me
        "IRON_MIRROR_SHARDS" -> {
            drawRoundRect(
                color = ink.copy(alpha = 0.22f),
                topLeft = Offset(cx - coverW * 0.18f, h * 0.21f),
                size = Size(coverW * 0.36f, h * 0.28f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 2.2f)
            )
            val crack = Path().apply {
                moveTo(cx - coverW * 0.14f, h * 0.24f)
                lineTo(cx + coverW * 0.02f, h * 0.34f)
                lineTo(cx - coverW * 0.06f, h * 0.39f)
                lineTo(cx + coverW * 0.13f, h * 0.46f)
            }
            drawPath(crack, color = accent.copy(alpha = 0.85f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
        }

        // 06. Discipline Is Destiny
        "DORIC_COLUMN_PLUMB" -> {
            val colW = coverW * 0.26f
            val left = cx - colW / 2f
            drawRect(color = accent.copy(alpha = 0.36f), topLeft = Offset(left - colW * 0.18f, h * 0.22f), size = Size(colW * 1.36f, h * 0.028f))
            for (f in 0..3) {
                val fx = left + colW * (f / 3f)
                drawLine(color = ink.copy(alpha = 0.35f), start = Offset(fx, h * 0.255f), end = Offset(fx, h * 0.47f), strokeWidth = 2.4f)
            }
            drawLine(color = accent, start = Offset(cx + colW * 0.8f, h * 0.22f), end = Offset(cx + colW * 0.8f, h * 0.46f), strokeWidth = 1.6f)
            drawCircle(color = accent, radius = coverW * 0.025f, center = Offset(cx + colW * 0.8f, h * 0.47f))
        }

        // 07. Deep Work
        "DEEP_SUBMERGED_LAYERS", "LIGHT_BEAM", "FOCUS_APERTURE" -> {
            for (row in 0..4) {
                val y = h * (0.24f + row * 0.048f)
                drawLine(color = ink.copy(alpha = 0.12f), start = Offset(coverW * 0.20f, y), end = Offset(coverW * 0.86f, y), strokeWidth = 1.5f)
            }
            drawLine(color = accent.copy(alpha = 0.78f), start = Offset(cx, h * 0.18f), end = Offset(cx, h * 0.50f), strokeWidth = coverW * 0.038f, cap = StrokeCap.Round)
            drawCircle(color = accent.copy(alpha = 0.35f), radius = coverW * 0.11f, center = Offset(cx, cy), style = Stroke(width = 2.0f))
        }

        // 08. Eat That Frog!
        "FROG_ASCENT_STEP", "LEAP_TARGET" -> {
            drawCircle(color = accent.copy(alpha = 0.35f), radius = coverW * 0.20f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
            val leap = Path().apply {
                moveTo(coverW * 0.24f, h * 0.45f)
                quadraticTo(cx, h * 0.18f, coverW * 0.80f, h * 0.30f)
            }
            drawPath(leap, color = accent.copy(alpha = 0.85f), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
            drawCircle(color = accent, radius = coverW * 0.05f, center = Offset(coverW * 0.80f, h * 0.30f))
        }

        // 09. The ONE Thing
        "DOMINO_CASCADE_BEAM" -> {
            for (i in 0..4) {
                val dw = coverW * (0.04f + i * 0.01f)
                val dh = h * (0.09f + i * 0.028f)
                val dx = coverW * 0.22f + i * coverW * 0.13f
                val dy = h * 0.46f - dh
                drawRoundRect(
                    color = if (i == 4) accent else ink.copy(alpha = 0.22f + i * 0.10f),
                    topLeft = Offset(dx, dy),
                    size = Size(dw, dh),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        // 10. Essentialism
        "MINIMAL_PRISM_CUT" -> {
            drawLine(color = ink.copy(alpha = 0.20f), start = Offset(coverW * 0.18f, cy), end = Offset(cx - coverW * 0.02f, cy), strokeWidth = 2f)
            drawLine(color = accent, start = Offset(cx - coverW * 0.02f, cy), end = Offset(coverW * 0.86f, h * 0.26f), strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawLine(color = ink.copy(alpha = 0.12f), start = Offset(cx - coverW * 0.02f, cy), end = Offset(coverW * 0.80f, h * 0.44f), strokeWidth = 1.2f)
            drawLine(color = ink.copy(alpha = 0.12f), start = Offset(cx - coverW * 0.02f, cy), end = Offset(coverW * 0.78f, h * 0.49f), strokeWidth = 1.2f)
        }

        // 11. Indistractable
        "TRACTION_COMPASS_NEEDLE" -> {
            drawCircle(color = ink.copy(alpha = 0.25f), radius = coverW * 0.20f, center = Offset(cx, cy), style = Stroke(width = 2.0f))
            val needle = Path().apply {
                moveTo(cx, cy - coverW * 0.16f)
                lineTo(cx + coverW * 0.045f, cy)
                lineTo(cx, cy + coverW * 0.16f)
                lineTo(cx - coverW * 0.045f, cy)
                close()
            }
            drawPath(needle, color = accent.copy(alpha = 0.78f))
            drawCircle(color = ink, radius = coverW * 0.022f, center = Offset(cx, cy))
        }

        // 12. Getting Things Done
        "GTD_WATER_RIPPLES" -> {
            for (r in 1..4) {
                drawOval(
                    color = accent.copy(alpha = 0.65f - r * 0.12f),
                    topLeft = Offset(cx - coverW * 0.065f * r, cy - h * 0.032f * r),
                    size = Size(coverW * 0.13f * r, h * 0.064f * r),
                    style = Stroke(width = 2.0f)
                )
            }
        }

        // 13. Subtle Art
        "VALUES_PRISM_WEDGE" -> {
            val wedge = Path().apply {
                moveTo(cx, h * 0.21f)
                lineTo(cx + coverW * 0.21f, h * 0.47f)
                lineTo(cx - coverW * 0.21f, h * 0.47f)
                close()
            }
            drawPath(wedge, color = accent.copy(alpha = 0.26f))
            drawPath(wedge, color = accent.copy(alpha = 0.85f), style = Stroke(width = 2.4f))
            drawLine(color = ink.copy(alpha = 0.45f), start = Offset(cx, h * 0.27f), end = Offset(cx, h * 0.43f), strokeWidth = 2.2f)
        }

        // 14. Mindset
        "GROWTH_BRANCH_RINGS" -> {
            drawLine(color = accent, start = Offset(cx, h * 0.48f), end = Offset(cx, h * 0.27f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawLine(color = accent.copy(alpha = 0.8f), start = Offset(cx, h * 0.37f), end = Offset(cx - coverW * 0.14f, h * 0.27f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(color = accent.copy(alpha = 0.8f), start = Offset(cx, h * 0.34f), end = Offset(cx + coverW * 0.15f, h * 0.25f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawCircle(color = accent, radius = coverW * 0.032f, center = Offset(cx, h * 0.25f))
            drawCircle(color = ink.copy(alpha = 0.65f), radius = coverW * 0.024f, center = Offset(cx - coverW * 0.14f, h * 0.27f))
            drawCircle(color = ink.copy(alpha = 0.65f), radius = coverW * 0.024f, center = Offset(cx + coverW * 0.15f, h * 0.25f))
        }

        // 15. Courage to Be Disliked
        "ADLER_DIALOGUE_SPHERES" -> {
            drawCircle(color = accent.copy(alpha = 0.72f), radius = coverW * 0.12f, center = Offset(cx - coverW * 0.12f, cy), style = Stroke(width = 2.4f))
            drawCircle(color = ink.copy(alpha = 0.55f), radius = coverW * 0.12f, center = Offset(cx + coverW * 0.12f, cy), style = Stroke(width = 2.4f))
            drawLine(color = accent, start = Offset(cx - coverW * 0.03f, cy), end = Offset(cx + coverW * 0.03f, cy), strokeWidth = 2.0f)
        }

        // 16. Thinking, Fast and Slow
        "DUAL_PENDULUM_ARC" -> {
            drawArc(
                color = accent.copy(alpha = 0.82f),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - coverW * 0.21f, cy - coverW * 0.14f),
                size = Size(coverW * 0.42f, coverW * 0.28f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
            drawCircle(color = accent, radius = coverW * 0.045f, center = Offset(cx - coverW * 0.15f, cy))
            drawCircle(color = ink.copy(alpha = 0.55f), radius = coverW * 0.045f, center = Offset(cx + coverW * 0.15f, cy), style = Stroke(width = 2.2f))
        }

        // 17. The Mountain Is You
        "PEAK_MONOLITH_SHADOW" -> {
            val leftPeak = Path().apply {
                moveTo(coverW * 0.20f, h * 0.48f)
                lineTo(cx, h * 0.22f)
                lineTo(cx, h * 0.48f)
                close()
            }
            val rightShadow = Path().apply {
                moveTo(cx, h * 0.22f)
                lineTo(coverW * 0.86f, h * 0.48f)
                lineTo(cx, h * 0.48f)
                close()
            }
            drawPath(leftPeak, color = accent.copy(alpha = 0.55f))
            drawPath(rightShadow, color = ink.copy(alpha = 0.18f))
        }

        // 18. The Power of Now
        "STILLNESS_RIPPLE_POINT" -> {
            drawCircle(color = accent, radius = coverW * 0.035f, center = Offset(cx, cy))
            for (r in 1..3) {
                drawCircle(color = accent.copy(alpha = 0.55f - r * 0.14f), radius = coverW * (0.075f * r), center = Offset(cx, cy), style = Stroke(width = 1.6f))
            }
        }

        // 19. Psychology of Money
        "COMPOUND_COIN_ARC", "COMPOUND_ORBITS", "COMPOUND_CURVE" -> {
            for (r in 1..4) {
                drawCircle(color = accent.copy(alpha = 0.18f + (4 - r) * 0.10f), radius = coverW * (0.06f * r), center = Offset(cx, cy), style = Stroke(width = 2.0f))
            }
            val curve = Path().apply {
                moveTo(coverW * 0.22f, h * 0.46f)
                quadraticTo(cx, h * 0.44f, coverW * 0.82f, h * 0.23f)
            }
            drawPath(curve, color = accent, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
        }

        // 20. Think and Grow Rich
        "GILDED_VAULT_DECAGON" -> {
            val poly = Path()
            val rad = coverW * 0.20f
            for (i in 0 until 8) {
                val a = (i * 45.0 - 22.5) * PI / 180.0
                val px = cx + (rad * cos(a)).toFloat()
                val py = cy + (rad * sin(a)).toFloat()
                if (i == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
            }
            poly.close()
            drawPath(poly, color = accent.copy(alpha = 0.22f))
            drawPath(poly, color = accent.copy(alpha = 0.85f), style = Stroke(width = 2.2f))
            drawCircle(color = accent.copy(alpha = 0.55f), radius = rad * 0.45f, center = Offset(cx, cy), style = Stroke(width = 1.8f))
        }

        // 21. Rich Dad Poor Dad
        "CASHFLOW_BALANCE_BARS" -> {
            for (i in 0..3) {
                val barW = coverW * 0.08f
                val x = coverW * 0.25f + i * coverW * 0.14f
                val barH = if (i % 2 == 0) h * 0.16f else h * 0.24f
                drawRoundRect(
                    color = if (i % 2 == 0) ink.copy(alpha = 0.28f) else accent.copy(alpha = 0.82f),
                    topLeft = Offset(x, h * 0.47f - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        // 22. Richest Man in Babylon
        "BABYLON_ZIGGURAT_COIN" -> {
            for (tier in 0..2) {
                val tw = coverW * (0.48f - tier * 0.12f)
                val th = h * 0.045f
                drawRoundRect(
                    color = accent.copy(alpha = 0.28f + tier * 0.16f),
                    topLeft = Offset(cx - tw / 2f, h * 0.43f - tier * th * 1.15f),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
            drawCircle(color = accent, radius = coverW * 0.06f, center = Offset(cx, h * 0.25f), style = Stroke(width = 2.4f))
        }

        // 23. Almanack of Naval Ravikant
        "LEVER_COMPOUND_ORBIT" -> {
            drawLine(color = ink.copy(alpha = 0.55f), start = Offset(coverW * 0.22f, h * 0.43f), end = Offset(coverW * 0.84f, h * 0.28f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            val fulcrum = Path().apply {
                moveTo(cx, h * 0.37f)
                lineTo(cx + coverW * 0.07f, h * 0.46f)
                lineTo(cx - coverW * 0.07f, h * 0.46f)
                close()
            }
            drawPath(fulcrum, color = accent.copy(alpha = 0.82f))
            drawCircle(color = accent, radius = coverW * 0.045f, center = Offset(coverW * 0.84f, h * 0.28f))
        }

        // 24. Zero to One
        "ZERO_TO_ONE_PORTAL" -> {
            drawCircle(color = ink.copy(alpha = 0.45f), radius = coverW * 0.13f, center = Offset(cx - coverW * 0.10f, cy), style = Stroke(width = 2.6f))
            drawLine(color = accent, start = Offset(cx + coverW * 0.12f, cy - h * 0.12f), end = Offset(cx + coverW * 0.12f, cy + h * 0.12f), strokeWidth = 4.2f, cap = StrokeCap.Round)
        }

        // 25. Meditations
        "STOIC_MARBLE_ARCH", "CLASSICAL_COLUMN" -> {
            val archW = coverW * 0.34f
            drawArc(
                color = accent.copy(alpha = 0.72f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - archW / 2f, h * 0.23f),
                size = Size(archW, archW),
                style = Stroke(width = 2.8f)
            )
            drawLine(color = accent.copy(alpha = 0.55f), start = Offset(cx - archW / 2f, h * 0.23f + archW / 2f), end = Offset(cx - archW / 2f, h * 0.47f), strokeWidth = 2.6f)
            drawLine(color = accent.copy(alpha = 0.55f), start = Offset(cx + archW / 2f, h * 0.23f + archW / 2f), end = Offset(cx + archW / 2f, h * 0.47f), strokeWidth = 2.6f)
        }

        // 26. The Art of War
        "BAMBOO_SEAL_GRID", "TACTICAL_CONTOUR" -> {
            for (wIdx in 0..3) {
                val path = Path().apply {
                    val y0 = h * (0.25f + wIdx * 0.056f)
                    moveTo(coverW * 0.20f, y0)
                    cubicTo(coverW * 0.38f, y0 - h * 0.032f, coverW * 0.64f, y0 + h * 0.032f, coverW * 0.84f, y0 - h * 0.01f)
                }
                drawPath(path, color = accent.copy(alpha = 0.55f - wIdx * 0.09f), style = Stroke(width = 2.2f))
            }
            drawRoundRect(
                color = accent.copy(alpha = 0.72f),
                topLeft = Offset(cx - coverW * 0.06f, cy - coverW * 0.06f),
                size = Size(coverW * 0.12f, coverW * 0.12f),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 2.0f)
            )
        }

        // 27. 48 Laws of Power
        "CHESS_CROWN_SHADOW" -> {
            val crown = Path().apply {
                moveTo(cx - coverW * 0.17f, h * 0.44f)
                lineTo(cx - coverW * 0.20f, h * 0.27f)
                lineTo(cx - coverW * 0.08f, h * 0.35f)
                lineTo(cx, h * 0.23f)
                lineTo(cx + coverW * 0.08f, h * 0.35f)
                lineTo(cx + coverW * 0.20f, h * 0.27f)
                lineTo(cx + coverW * 0.17f, h * 0.44f)
                close()
            }
            drawPath(crown, color = accent.copy(alpha = 0.28f))
            drawPath(crown, color = accent.copy(alpha = 0.85f), style = Stroke(width = 2.2f))
        }

        // 28. How to Win Friends
        "WARM_BRIDGE_ARCHES" -> {
            drawArc(
                color = accent.copy(alpha = 0.80f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - coverW * 0.22f, h * 0.28f),
                size = Size(coverW * 0.44f, h * 0.22f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
            drawCircle(color = accent, radius = coverW * 0.04f, center = Offset(cx - coverW * 0.22f, h * 0.39f))
            drawCircle(color = accent, radius = coverW * 0.04f, center = Offset(cx + coverW * 0.22f, h * 0.39f))
        }

        // 29. Ikigai
        "SUNRISE_MOAI_RINGS" -> {
            val rad = coverW * 0.10f
            for (deg in listOf(-90.0, 0.0, 90.0, 180.0)) {
                val a = deg * PI / 180.0
                drawCircle(
                    color = accent.copy(alpha = 0.42f),
                    radius = rad,
                    center = Offset(cx + (rad * 0.65f * cos(a)).toFloat(), cy + (rad * 0.65f * sin(a)).toFloat()),
                    style = Stroke(width = 1.8f)
                )
            }
            drawCircle(color = accent, radius = coverW * 0.025f, center = Offset(cx, cy))
        }

        // 30. Ego Is the Enemy & fallback
        "ECLIPSE_MIRROR_RING" -> {
            drawCircle(color = accent.copy(alpha = 0.72f), radius = coverW * 0.17f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
            drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = coverW * 0.145f, center = Offset(cx + coverW * 0.025f, cy))
        }

        else -> {
            val path = Path().apply {
                moveTo(cx, h * 0.20f)
                lineTo(cx + coverW * 0.20f, h * 0.37f)
                lineTo(cx, h * 0.52f)
                lineTo(cx - coverW * 0.20f, h * 0.37f)
                close()
            }
            drawPath(path, color = accent.copy(alpha = 0.28f))
            drawPath(path, color = accent.copy(alpha = 0.75f), style = Stroke(width = 2.0f))
        }
    }
}
