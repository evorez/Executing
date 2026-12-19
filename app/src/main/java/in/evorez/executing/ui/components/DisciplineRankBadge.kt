package `in`.evorez.executing.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fixed material color tokens for all discipline rank badges.
 * Strictly independent of theme accents and OKLCH Color Vibrancy settings.
 */
@Immutable
data class DisciplineBadgeMaterialColors(
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
    val auraGlow: Color
)

object DisciplineBadgePalette {
    val unranked = DisciplineBadgeMaterialColors(
        primary = Color(0xFF475569),
        secondary = Color(0xFF1E293B),
        highlight = Color(0xFF94A3B8),
        auraGlow = Color.Transparent
    )
    // 7D — INITIATE: Minimal brushed steel shield
    val initiate = DisciplineBadgeMaterialColors(
        primary = Color(0xFF7B8CA3),
        secondary = Color(0xFF283344),
        highlight = Color(0xFFE2E8F0),
        auraGlow = Color(0x3394A3B8)
    )
    // 30D — DISCIPLINED: Bronze geometric insignia
    val disciplined = DisciplineBadgeMaterialColors(
        primary = Color(0xFFCD7F32),
        secondary = Color(0xFF5A2E0E),
        highlight = Color(0xFFF6C68E),
        auraGlow = Color(0x38D97706)
    )
    // 60D — VANGUARD: Silver crossed blades and angular crest
    val vanguard = DisciplineBadgeMaterialColors(
        primary = Color(0xFFB8C4D4),
        secondary = Color(0xFF2B3648),
        highlight = Color(0xFFF8FAFC),
        auraGlow = Color(0x40CBD5E1)
    )
    // 90D — ELITE: Precision-crafted golden emblem
    val elite = DisciplineBadgeMaterialColors(
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFF6B3E07),
        highlight = Color(0xFFFEF08A),
        auraGlow = Color(0x48FBBF24)
    )
    // 120D — ASCENDANT: Amethyst crystal and ascending wings
    val ascendant = DisciplineBadgeMaterialColors(
        primary = Color(0xFFA855F7),
        secondary = Color(0xFF3B0764),
        highlight = Color(0xFFF3E8FF),
        auraGlow = Color(0x4CC084FC)
    )
    // 180D — SOVEREIGN: Royal sapphire and platinum crown
    val sovereign = DisciplineBadgeMaterialColors(
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFF172554),
        highlight = Color(0xFFE2E8F0),
        auraGlow = Color(0x4C60A5FA)
    )
    // 240D — IMMORTAL: Dark titanium with luminous emerald details
    val immortal = DisciplineBadgeMaterialColors(
        primary = Color(0xFF10B981),
        secondary = Color(0xFF0F172A),
        highlight = Color(0xFFA7F3D0),
        auraGlow = Color(0x5234D399)
    )
    // 365D — THE EXECUTOR: Obsidian, platinum and golden legendary crest
    val executor = DisciplineBadgeMaterialColors(
        primary = Color(0xFFFBBF24),
        secondary = Color(0xFF090B10),
        highlight = Color(0xFFF8FAFC),
        auraGlow = Color(0x6EFBBF24)
    )

    fun colorsFor(rank: DisciplineRank): DisciplineBadgeMaterialColors = when (rank) {
        DisciplineRank.UNRANKED -> unranked
        DisciplineRank.INITIATE -> initiate
        DisciplineRank.DISCIPLINED -> disciplined
        DisciplineRank.VANGUARD -> vanguard
        DisciplineRank.ELITE -> elite
        DisciplineRank.ASCENDANT -> ascendant
        DisciplineRank.SOVEREIGN -> sovereign
        DisciplineRank.IMMORTAL -> immortal
        DisciplineRank.THE_EXECUTOR -> executor
    }

    @DrawableRes
    fun drawableResFor(rank: DisciplineRank): Int? = when (rank) {
        DisciplineRank.UNRANKED -> null
        DisciplineRank.INITIATE -> R.drawable.badge_rank_1_initiate
        DisciplineRank.DISCIPLINED -> R.drawable.badge_rank_2_disciplined
        DisciplineRank.VANGUARD -> R.drawable.badge_rank_3_vanguard
        DisciplineRank.ELITE -> R.drawable.badge_rank_4_elite
        DisciplineRank.ASCENDANT -> R.drawable.badge_rank_5_ascendant
        DisciplineRank.SOVEREIGN -> R.drawable.badge_rank_6_sovereign
        DisciplineRank.IMMORTAL -> R.drawable.badge_rank_7_immortal
        DisciplineRank.THE_EXECUTOR -> R.drawable.badge_rank_8_executor
    }
}

/**
 * Renders any official discipline rank emblem using native Compose Canvas vector art
 * with distinct silhouettes, material depth, specular highlights, and shadows.
 *
 * Fixed material palettes remain invariant across editions, accent overrides, and Vibrancy.
 * Rank VIII (THE EXECUTOR) renders an exclusive obsidian-platinum-gold crest with Max Aura
 * that gracefully simplifies to a crisp static aura under Lite Mode or Reduced Motion.
 */
@Composable
fun DisciplineRankBadge(
    rank: DisciplineRank,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    unlocked: Boolean = rank != DisciplineRank.UNRANKED,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion,
    showMaxAuraEffect: Boolean = rank.hasExclusiveAura
) {
    val material = DisciplineBadgePalette.colorsFor(rank)
    val animateExecutorAura = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(
        enabled = unlocked && showMaxAuraEffect && rank.hasExclusiveAura,
        reduceMotion = reduceMotion,
        liteMode = liteMode
    )

    val auraRotationDeg: Float
    val auraPulse: Float
    if (animateExecutorAura) {
        val transition = rememberInfiniteTransition(label = "executorAura")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "executorAuraRotation"
        )
        val pulse by transition.animateFloat(
            initialValue = 0.75f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "executorAuraPulse"
        )
        auraRotationDeg = rot
        auraPulse = pulse
    } else {
        auraRotationDeg = 0f
        auraPulse = 0.88f
    }

    Box(
        modifier = modifier
            .size(size)
            .alpha(if (unlocked) 1f else 0.36f)
            .semantics {
                contentDescription = "${rank.title} emblem (${rank.badgeTitle})"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            if (unlocked && showMaxAuraEffect && rank.hasExclusiveAura) {
                val radius = minDim / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFBBF24).copy(alpha = 0.44f * auraPulse),
                            Color(0xFF090B10).copy(alpha = 0.36f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                val ringSize = Size(this.size.width * 0.92f, this.size.height * 0.92f)
                val ringTopLeft = Offset(
                    (this.size.width - ringSize.width) / 2f,
                    (this.size.height - ringSize.height) / 2f
                )
                val strokeWidth = (minDim * 0.032f).coerceAtLeast(1.3f)
                rotate(degrees = auraRotationDeg, pivot = center) {
                    drawArc(
                        color = Color(0xFFFBBF24).copy(alpha = 0.85f * auraPulse),
                        startAngle = 14f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFF8FAFC).copy(alpha = 0.88f * auraPulse),
                        startAngle = 134f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFF59E0B).copy(alpha = 0.80f * auraPulse),
                        startAngle = 254f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            } else if (unlocked && !liteMode && rank.tier >= 5) {
                val radius = minDim / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(material.auraGlow, Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            val emblemInset = if (rank.hasExclusiveAura) minDim * 0.10f else minDim * 0.05f
            inset(emblemInset) {
                drawRankEmblem(rank = rank)
            }
        }
    }
}

private fun DrawScope.drawRankEmblem(rank: DisciplineRank) {
    when (rank) {
        DisciplineRank.UNRANKED -> drawUnrankedEmblem()
        DisciplineRank.INITIATE -> drawInitiateSteelShield()
        DisciplineRank.DISCIPLINED -> drawDisciplinedBronzeInsignia()
        DisciplineRank.VANGUARD -> drawVanguardCrossedBlades()
        DisciplineRank.ELITE -> drawEliteGoldenEmblem()
        DisciplineRank.ASCENDANT -> drawAscendantAmethystWings()
        DisciplineRank.SOVEREIGN -> drawSovereignSapphireCrown()
        DisciplineRank.IMMORTAL -> drawImmortalTitaniumEmerald()
        DisciplineRank.THE_EXECUTOR -> drawExecutorObsidianGoldCrest()
    }
}

private fun DrawScope.drawUnrankedEmblem() {
    val w = size.width
    val h = size.height
    val outline = Path().apply {
        moveTo(w * 0.50f, h * 0.10f)
        lineTo(w * 0.84f, h * 0.28f)
        lineTo(w * 0.84f, h * 0.62f)
        lineTo(w * 0.50f, h * 0.90f)
        lineTo(w * 0.16f, h * 0.62f)
        lineTo(w * 0.16f, h * 0.28f)
        close()
    }
    drawPath(
        path = outline,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF334155), Color(0xFF1E293B)),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )
    drawPath(
        path = outline,
        color = Color(0xFF64748B),
        style = Stroke(width = (w * 0.055f).coerceAtLeast(1.4f), join = StrokeJoin.Round)
    )
    drawLine(
        color = Color(0xFF475569),
        start = Offset(w * 0.50f, h * 0.24f),
        end = Offset(w * 0.50f, h * 0.74f),
        strokeWidth = (w * 0.04f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
}

/**
 * 7D — INITIATE: Minimal brushed steel shield.
 */
private fun DrawScope.drawInitiateSteelShield() {
    val w = size.width
    val h = size.height
    val stroke = (w * 0.036f).coerceAtLeast(1.2f)

    // Drop shadow silhouette
    val shadow = Path().apply {
        moveTo(w * 0.50f, h * 0.09f)
        lineTo(w * 0.85f, h * 0.21f)
        lineTo(w * 0.82f, h * 0.56f)
        quadraticTo(w * 0.74f, h * 0.80f, w * 0.50f, h * 0.94f)
        quadraticTo(w * 0.26f, h * 0.80f, w * 0.18f, h * 0.56f)
        lineTo(w * 0.15f, h * 0.21f)
        close()
    }
    drawPath(shadow, color = Color(0x66090D14))

    // Outer steel rim
    val outer = Path().apply {
        moveTo(w * 0.50f, h * 0.06f)
        lineTo(w * 0.84f, h * 0.18f)
        lineTo(w * 0.81f, h * 0.54f)
        quadraticTo(w * 0.73f, h * 0.78f, w * 0.50f, h * 0.91f)
        quadraticTo(w * 0.27f, h * 0.78f, w * 0.19f, h * 0.54f)
        lineTo(w * 0.16f, h * 0.18f)
        close()
    }
    drawPath(
        path = outer,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFF334155)),
            start = Offset(w * 0.14f, h * 0.10f),
            end = Offset(w * 0.86f, h * 0.90f)
        )
    )

    // Left/Right brushed steel facet split
    val leftFace = Path().apply {
        moveTo(w * 0.50f, h * 0.13f)
        lineTo(w * 0.50f, h * 0.83f)
        quadraticTo(w * 0.31f, h * 0.72f, w * 0.25f, h * 0.52f)
        lineTo(w * 0.22f, h * 0.23f)
        close()
    }
    val rightFace = Path().apply {
        moveTo(w * 0.50f, h * 0.13f)
        lineTo(w * 0.78f, h * 0.23f)
        lineTo(w * 0.75f, h * 0.52f)
        quadraticTo(w * 0.69f, h * 0.72f, w * 0.50f, h * 0.83f)
        close()
    }
    drawPath(
        path = leftFace,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFCBD5E1), Color(0xFF64748B)),
            start = Offset(w * 0.20f, h * 0.15f),
            end = Offset(w * 0.50f, h * 0.82f)
        )
    )
    drawPath(
        path = rightFace,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF475569), Color(0xFF1E293B)),
            start = Offset(w * 0.50f, h * 0.15f),
            end = Offset(w * 0.80f, h * 0.82f)
        )
    )

    // Recessed inner chevron mark
    val chevron = Path().apply {
        moveTo(w * 0.36f, h * 0.42f)
        lineTo(w * 0.50f, h * 0.56f)
        lineTo(w * 0.64f, h * 0.42f)
    }
    drawPath(
        path = chevron,
        color = Color(0xFFE2E8F0),
        style = Stroke(width = (w * 0.052f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Miter)
    )

    // Vertical spine highlight & outer crisp bevel
    drawLine(
        color = Color(0xFFF8FAFC).copy(alpha = 0.75f),
        start = Offset(w * 0.50f, h * 0.13f),
        end = Offset(w * 0.50f, h * 0.82f),
        strokeWidth = stroke * 0.7f
    )
    drawPath(
        path = outer,
        color = Color(0xFFE2E8F0).copy(alpha = 0.65f),
        style = Stroke(width = stroke, join = StrokeJoin.Round)
    )
}

/**
 * 30D — DISCIPLINED: Bronze geometric insignia (chamfered octagonal seal + recessed diamond core).
 */
private fun DrawScope.drawDisciplinedBronzeInsignia() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val cy = h * 0.50f

    fun octagonPath(radius: Float, insetCorner: Float = 0f): Path {
        val pts = (0 until 8).map { idx ->
            val deg = idx * 45.0 - 22.5
            val rad = Math.toRadians(deg)
            val r = if (idx % 2 == 0) radius else radius - insetCorner
            Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())
        }
        return Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
            close()
        }
    }

    // Outer bronze chamfered octagon
    val outer = octagonPath(w * 0.44f)
    drawPath(
        path = outer,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF6C68E), Color(0xFFCD7F32), Color(0xFF6E350D)),
            start = Offset(w * 0.1f, h * 0.1f),
            end = Offset(w * 0.9f, h * 0.9f)
        )
    )

    // Recessed dark bronze chamber
    val middle = octagonPath(w * 0.34f)
    drawPath(
        path = middle,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF5A2E0E), Color(0xFF2B1406)),
            center = Offset(cx, cy),
            radius = w * 0.35f
        )
    )
    drawPath(
        path = middle,
        color = Color(0xFFFDE68A).copy(alpha = 0.5f),
        style = Stroke(width = (w * 0.025f).coerceAtLeast(1f))
    )

    // Geometric rotated diamond core split into 4 faceted planes
    val top = Offset(cx, cy - h * 0.25f)
    val right = Offset(cx + w * 0.25f, cy)
    val bottom = Offset(cx, cy + h * 0.25f)
    val left = Offset(cx - w * 0.25f, cy)
    val centerPt = Offset(cx, cy)

    fun tri(a: Offset, b: Offset, c: Offset, color: Color) {
        drawPath(
            Path().apply {
                moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
            },
            color = color
        )
    }
    tri(top, left, centerPt, Color(0xFFFDE68A))
    tri(top, right, centerPt, Color(0xFFD97706))
    tri(bottom, left, centerPt, Color(0xFFB45309))
    tri(bottom, right, centerPt, Color(0xFF78350F))

    // Cardinal precision notches
    val notchStroke = (w * 0.042f).coerceAtLeast(1.3f)
    drawLine(Color(0xFFFDE68A), Offset(cx, h * 0.08f), Offset(cx, h * 0.16f), notchStroke, StrokeCap.Round)
    drawLine(Color(0xFF92400E), Offset(cx, h * 0.84f), Offset(cx, h * 0.92f), notchStroke, StrokeCap.Round)
    drawPath(
        path = outer,
        color = Color(0xFFFCD34D).copy(alpha = 0.6f),
        style = Stroke(width = (w * 0.03f).coerceAtLeast(1.1f), join = StrokeJoin.Bevel)
    )
}

/**
 * 60D — VANGUARD: Silver crossed blades and angular crest.
 */
private fun DrawScope.drawVanguardCrossedBlades() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val cy = h * 0.50f

    fun drawBlade(angleDeg: Float, lightOnLeft: Boolean) {
        rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
            val bladeWidth = w * 0.11f
            // Left edge of blade
            val leftHalf = Path().apply {
                moveTo(cx, h * 0.05f)
                lineTo(cx - bladeWidth, h * 0.20f)
                lineTo(cx - bladeWidth * 0.72f, h * 0.72f)
                lineTo(cx, h * 0.72f)
                close()
            }
            // Right edge of blade
            val rightHalf = Path().apply {
                moveTo(cx, h * 0.05f)
                lineTo(cx + bladeWidth, h * 0.20f)
                lineTo(cx + bladeWidth * 0.72f, h * 0.72f)
                lineTo(cx, h * 0.72f)
                close()
            }
            drawPath(leftHalf, color = if (lightOnLeft) Color(0xFFF8FAFC) else Color(0xFF94A3B8))
            drawPath(rightHalf, color = if (lightOnLeft) Color(0xFF94A3B8) else Color(0xFF64748B))

            // Crossguard & hilt
            drawRoundRect(
                color = Color(0xFFCBD5E1),
                topLeft = Offset(cx - w * 0.15f, h * 0.70f),
                size = Size(w * 0.30f, h * 0.065f),
                cornerRadius = CornerRadius(w * 0.02f)
            )
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(cx - w * 0.035f, h * 0.76f),
                size = Size(w * 0.07f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.02f)
            )
            drawCircle(
                color = Color(0xFFE2E8F0),
                radius = w * 0.048f,
                center = Offset(cx, h * 0.91f)
            )
        }
    }

    drawBlade(-38f, lightOnLeft = true)
    drawBlade(38f, lightOnLeft = false)

    // Angular silver shield crest in center
    val crest = Path().apply {
        moveTo(cx, h * 0.21f)
        lineTo(w * 0.77f, h * 0.36f)
        lineTo(w * 0.68f, h * 0.67f)
        lineTo(cx, h * 0.80f)
        lineTo(w * 0.32f, h * 0.67f)
        lineTo(w * 0.23f, h * 0.36f)
        close()
    }
    drawPath(
        path = crest,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF1F5F9), Color(0xFF64748B), Color(0xFF1E293B)),
            start = Offset(w * 0.24f, h * 0.22f),
            end = Offset(w * 0.76f, h * 0.78f)
        )
    )
    drawPath(
        path = crest,
        color = Color(0xFFFFFFFF).copy(alpha = 0.85f),
        style = Stroke(width = (w * 0.034f).coerceAtLeast(1.2f), join = StrokeJoin.Miter)
    )

    // Inner angular chevron
    val innerChevron = Path().apply {
        moveTo(w * 0.34f, h * 0.45f)
        lineTo(cx, h * 0.62f)
        lineTo(w * 0.66f, h * 0.45f)
    }
    drawPath(
        path = innerChevron,
        color = Color(0xFFF8FAFC),
        style = Stroke(width = (w * 0.055f).coerceAtLeast(1.6f), cap = StrokeCap.Round, join = StrokeJoin.Miter)
    )
}

/**
 * 90D — ELITE: Precision-crafted golden emblem (stepped hexagonal crest + sunburst points).
 */
private fun DrawScope.drawEliteGoldenEmblem() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val cy = h * 0.50f

    // 8-point precision starburst silhouette behind medallion
    val star = Path()
    for (i in 0 until 16) {
        val deg = i * 22.5 - 90.0
        val rad = Math.toRadians(deg)
        val r = when {
            i % 4 == 0 -> w * 0.47f
            i % 2 == 0 -> w * 0.40f
            else -> w * 0.29f
        }
        val px = cx + (r * cos(rad)).toFloat()
        val py = cy + (r * sin(rad)).toFloat()
        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
    }
    star.close()
    drawPath(
        path = star,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFF92400E)),
            start = Offset(w * 0.1f, h * 0.1f),
            end = Offset(w * 0.9f, h * 0.9f)
        )
    )

    // Precision hexagonal inner bezel
    val hex = Path().apply {
        for (i in 0 until 6) {
            val rad = Math.toRadians(i * 60.0 - 90.0)
            val px = cx + (w * 0.30f * cos(rad)).toFloat()
            val py = cy + (h * 0.30f * sin(rad)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(
        path = hex,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF78350F), Color(0xFF3B1B04)),
            center = Offset(cx, cy),
            radius = w * 0.31f
        )
    )
    drawPath(
        path = hex,
        color = Color(0xFFFEF3C7),
        style = Stroke(width = (w * 0.032f).coerceAtLeast(1.1f), join = StrokeJoin.Miter)
    )

    // Precision cut 4-facet golden core diamond
    val coreTop = Offset(cx, cy - h * 0.19f)
    val coreRight = Offset(cx + w * 0.16f, cy)
    val coreBottom = Offset(cx, cy + h * 0.19f)
    val coreLeft = Offset(cx - w * 0.16f, cy)
    val mid = Offset(cx, cy)
    fun facet(a: Offset, b: Offset, c: Offset, col: Color) {
        drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }, col)
    }
    facet(coreTop, coreLeft, mid, Color(0xFFFFFBEB))
    facet(coreTop, coreRight, mid, Color(0xFFFBBF24))
    facet(coreBottom, coreLeft, mid, Color(0xFFD97706))
    facet(coreBottom, coreRight, mid, Color(0xFF92400E))
}

/**
 * 120D — ASCENDANT: Amethyst crystal and ascending wings.
 */
private fun DrawScope.drawAscendantAmethystWings() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    // Ascending layered wings (left & right)
    fun drawWing(mirrorSign: Float) {
        val outerWing = Path().apply {
            moveTo(cx + mirrorSign * w * 0.08f, h * 0.62f)
            lineTo(cx + mirrorSign * w * 0.47f, h * 0.17f)
            lineTo(cx + mirrorSign * w * 0.41f, h * 0.44f)
            lineTo(cx + mirrorSign * w * 0.44f, h * 0.54f)
            lineTo(cx + mirrorSign * w * 0.33f, h * 0.68f)
            lineTo(cx + mirrorSign * w * 0.10f, h * 0.74f)
            close()
        }
        drawPath(
            path = outerWing,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE9D5FF), Color(0xFF9333EA), Color(0xFF3B0764)),
                start = Offset(cx + mirrorSign * w * 0.46f, h * 0.16f),
                end = Offset(cx + mirrorSign * w * 0.10f, h * 0.75f)
            )
        )
        drawPath(
            path = outerWing,
            color = Color(0xFFF3E8FF).copy(alpha = 0.75f),
            style = Stroke(width = (w * 0.025f).coerceAtLeast(1f), join = StrokeJoin.Round)
        )
        // Wing feather ribs
        drawLine(
            color = Color(0xFFF3E8FF).copy(alpha = 0.65f),
            start = Offset(cx + mirrorSign * w * 0.15f, h * 0.58f),
            end = Offset(cx + mirrorSign * w * 0.39f, h * 0.34f),
            strokeWidth = (w * 0.024f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }

    drawWing(-1f)
    drawWing(1f)

    // Faceted central amethyst crystal spire
    val crystalOuter = Path().apply {
        moveTo(cx, h * 0.07f)
        lineTo(w * 0.66f, h * 0.29f)
        lineTo(w * 0.63f, h * 0.73f)
        lineTo(cx, h * 0.93f)
        lineTo(w * 0.37f, h * 0.73f)
        lineTo(w * 0.34f, h * 0.29f)
        close()
    }
    drawPath(
        path = crystalOuter,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF3E8FF), Color(0xFFA855F7), Color(0xFF4C1D95)),
            start = Offset(w * 0.34f, h * 0.10f),
            end = Offset(w * 0.66f, h * 0.90f)
        )
    )
    // Inner bright crystal facet
    val crystalCore = Path().apply {
        moveTo(cx, h * 0.16f)
        lineTo(w * 0.58f, h * 0.34f)
        lineTo(w * 0.55f, h * 0.68f)
        lineTo(cx, h * 0.83f)
        lineTo(w * 0.45f, h * 0.68f)
        lineTo(w * 0.42f, h * 0.34f)
        close()
    }
    drawPath(
        path = crystalCore,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFD8B4FE), Color(0xFF7E22CE)),
            start = Offset(cx, h * 0.16f),
            end = Offset(cx, h * 0.83f)
        )
    )
    drawPath(
        path = crystalOuter,
        color = Color(0xFFFAF5FF),
        style = Stroke(width = (w * 0.032f).coerceAtLeast(1.1f), join = StrokeJoin.Miter)
    )
}

/**
 * 180D — SOVEREIGN: Royal sapphire and platinum crown.
 */
private fun DrawScope.drawSovereignSapphireCrown() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    // Sapphire velvet backing behind crown spires
    val sapphireBacking = Path().apply {
        moveTo(w * 0.17f, h * 0.68f)
        lineTo(w * 0.22f, h * 0.34f)
        lineTo(cx, h * 0.22f)
        lineTo(w * 0.78f, h * 0.34f)
        lineTo(w * 0.83f, h * 0.68f)
        close()
    }
    drawPath(
        path = sapphireBacking,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF2563EB), Color(0xFF172554)),
            center = Offset(cx, h * 0.48f),
            radius = w * 0.42f
        )
    )

    // Platinum 3-spire crown silhouette
    val crown = Path().apply {
        moveTo(w * 0.16f, h * 0.74f)
        lineTo(w * 0.10f, h * 0.30f)
        lineTo(w * 0.33f, h * 0.48f)
        lineTo(cx, h * 0.15f)
        lineTo(w * 0.67f, h * 0.48f)
        lineTo(w * 0.90f, h * 0.30f)
        lineTo(w * 0.84f, h * 0.74f)
        close()
    }
    drawPath(
        path = crown,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF64748B)),
            start = Offset(w * 0.12f, h * 0.16f),
            end = Offset(w * 0.88f, h * 0.80f)
        )
    )
    drawPath(
        path = crown,
        color = Color(0xFFF8FAFC),
        style = Stroke(width = (w * 0.032f).coerceAtLeast(1.1f), join = StrokeJoin.Miter)
    )

    // Platinum crown base bar
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF64748B), Color(0xFFF8FAFC), Color(0xFF94A3B8))
        ),
        topLeft = Offset(w * 0.14f, h * 0.72f),
        size = Size(w * 0.72f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.04f)
    )

    // Crown tip pearls / platinum finials
    listOf(
        Offset(w * 0.10f, h * 0.27f) to w * 0.045f,
        Offset(cx, h * 0.13f) to w * 0.055f,
        Offset(w * 0.90f, h * 0.27f) to w * 0.045f
    ).forEach { (pos, r) ->
        drawCircle(Color(0xFFF8FAFC), radius = r, center = pos)
        drawCircle(Color(0xFF60A5FA), radius = r * 0.45f, center = pos)
    }

    // Center Royal Sapphire lozenge jewel
    val centerGem = Path().apply {
        moveTo(cx, h * 0.36f)
        lineTo(w * 0.60f, h * 0.54f)
        lineTo(cx, h * 0.69f)
        lineTo(w * 0.40f, h * 0.54f)
        close()
    }
    drawPath(
        path = centerGem,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF93C5FD), Color(0xFF2563EB), Color(0xFF1E3A8A)),
            start = Offset(w * 0.42f, h * 0.38f),
            end = Offset(w * 0.58f, h * 0.68f)
        )
    )
    drawPath(
        path = centerGem,
        color = Color(0xFFE2E8F0),
        style = Stroke(width = (w * 0.025f).coerceAtLeast(1f))
    )

    // Side band sapphire cabochons
    drawCircle(Color(0xFF3B82F6), radius = w * 0.04f, center = Offset(w * 0.28f, h * 0.785f))
    drawCircle(Color(0xFF3B82F6), radius = w * 0.04f, center = Offset(w * 0.72f, h * 0.785f))
    drawCircle(Color(0xFF93C5FD), radius = w * 0.048f, center = Offset(cx, h * 0.785f))
}

/**
 * 240D — IMMORTAL: Dark titanium with luminous emerald details.
 */
private fun DrawScope.drawImmortalTitaniumEmerald() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val cy = h * 0.50f

    // Horned/armored dark titanium silhouette
    val armor = Path().apply {
        moveTo(cx, h * 0.14f)
        lineTo(w * 0.66f, h * 0.22f)
        lineTo(w * 0.85f, h * 0.10f)
        lineTo(w * 0.82f, h * 0.48f)
        lineTo(w * 0.70f, h * 0.76f)
        lineTo(cx, h * 0.93f)
        lineTo(w * 0.30f, h * 0.76f)
        lineTo(w * 0.18f, h * 0.48f)
        lineTo(w * 0.15f, h * 0.10f)
        lineTo(w * 0.34f, h * 0.22f)
        close()
    }
    drawPath(
        path = armor,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF334155), Color(0xFF0F172A), Color(0xFF020617)),
            start = Offset(w * 0.15f, h * 0.10f),
            end = Offset(w * 0.85f, h * 0.90f)
        )
    )
    drawPath(
        path = armor,
        color = Color(0xFF64748B),
        style = Stroke(width = (w * 0.032f).coerceAtLeast(1.1f), join = StrokeJoin.Miter)
    )

    // Luminous emerald energy ribs
    val ribWidth = (w * 0.036f).coerceAtLeast(1.2f)
    drawLine(Color(0xFF10B981), Offset(w * 0.24f, h * 0.32f), Offset(cx, h * 0.48f), ribWidth, StrokeCap.Round)
    drawLine(Color(0xFF10B981), Offset(w * 0.76f, h * 0.32f), Offset(cx, h * 0.48f), ribWidth, StrokeCap.Round)
    drawLine(Color(0xFF34D399), Offset(cx, h * 0.22f), Offset(cx, h * 0.80f), ribWidth, StrokeCap.Round)

    // Razor-cut luminous emerald core
    val emeraldCore = Path().apply {
        moveTo(cx, h * 0.30f)
        lineTo(w * 0.63f, cy)
        lineTo(cx, h * 0.72f)
        lineTo(w * 0.37f, cy)
        close()
    }
    drawPath(
        path = emeraldCore,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF065F46)),
            center = Offset(cx, cy),
            radius = w * 0.22f
        )
    )
    drawPath(
        path = emeraldCore,
        color = Color(0xFFD1FAE5),
        style = Stroke(width = (w * 0.025f).coerceAtLeast(1f), join = StrokeJoin.Miter)
    )
}

/**
 * 365D — THE EXECUTOR: Obsidian, platinum and golden legendary crest.
 */
private fun DrawScope.drawExecutorObsidianGoldCrest() {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    // Twin gilded-platinum wings
    fun drawGrandWing(mirrorSign: Float) {
        val wing = Path().apply {
            moveTo(cx + mirrorSign * w * 0.14f, h * 0.34f)
            lineTo(cx + mirrorSign * w * 0.47f, h * 0.17f)
            lineTo(cx + mirrorSign * w * 0.43f, h * 0.38f)
            lineTo(cx + mirrorSign * w * 0.46f, h * 0.49f)
            lineTo(cx + mirrorSign * w * 0.35f, h * 0.65f)
            lineTo(cx + mirrorSign * w * 0.16f, h * 0.66f)
            close()
        }
        drawPath(
            path = wing,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFF92400E)),
                start = Offset(cx + mirrorSign * w * 0.46f, h * 0.16f),
                end = Offset(cx + mirrorSign * w * 0.16f, h * 0.66f)
            )
        )
        drawPath(
            path = wing,
            color = Color(0xFFF8FAFC).copy(alpha = 0.85f),
            style = Stroke(width = (w * 0.022f).coerceAtLeast(1f), join = StrokeJoin.Miter)
        )
    }
    drawGrandWing(-1f)
    drawGrandWing(1f)

    // Crowned apex platinum-gold spire
    val apex = Path().apply {
        moveTo(cx, h * 0.04f)
        lineTo(w * 0.61f, h * 0.19f)
        lineTo(w * 0.39f, h * 0.19f)
        close()
    }
    drawPath(
        path = apex,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFFBBF24)),
            start = Offset(cx, h * 0.04f),
            end = Offset(cx, h * 0.19f)
        )
    )

    // Outer platinum & gold bevel shield
    val outerCrest = Path().apply {
        moveTo(cx, h * 0.15f)
        lineTo(w * 0.77f, h * 0.27f)
        lineTo(w * 0.73f, h * 0.62f)
        lineTo(cx, h * 0.94f)
        lineTo(w * 0.27f, h * 0.62f)
        lineTo(w * 0.23f, h * 0.27f)
        close()
    }
    drawPath(
        path = outerCrest,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFFBBF24), Color(0xFF94A3B8), Color(0xFFD97706)),
            start = Offset(w * 0.23f, h * 0.15f),
            end = Offset(w * 0.77f, h * 0.94f)
        )
    )

    // Deep Obsidian core plate
    val obsidianPlate = Path().apply {
        moveTo(cx, h * 0.22f)
        lineTo(w * 0.70f, h * 0.32f)
        lineTo(w * 0.66f, h * 0.59f)
        lineTo(cx, h * 0.85f)
        lineTo(w * 0.34f, h * 0.59f)
        lineTo(w * 0.30f, h * 0.32f)
        close()
    }
    drawPath(
        path = obsidianPlate,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF1E222E), Color(0xFF07090E)),
            center = Offset(cx, h * 0.48f),
            radius = w * 0.36f
        )
    )
    drawPath(
        path = obsidianPlate,
        color = Color(0xFFF8FAFC).copy(alpha = 0.72f),
        style = Stroke(width = (w * 0.022f).coerceAtLeast(1f))
    )

    // Golden Execution Chevron + Star-Diamond Core inside Obsidian plate
    val innerChevron = Path().apply {
        moveTo(w * 0.37f, h * 0.48f)
        lineTo(cx, h * 0.64f)
        lineTo(w * 0.63f, h * 0.48f)
    }
    drawPath(
        path = innerChevron,
        color = Color(0xFFFBBF24),
        style = Stroke(width = (w * 0.052f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Miter)
    )

    val coreGem = Path().apply {
        moveTo(cx, h * 0.30f)
        lineTo(w * 0.57f, h * 0.41f)
        lineTo(cx, h * 0.52f)
        lineTo(w * 0.43f, h * 0.41f)
        close()
    }
    drawPath(
        path = coreGem,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706)),
            start = Offset(w * 0.43f, h * 0.30f),
            end = Offset(w * 0.57f, h * 0.52f)
        )
    )
}
