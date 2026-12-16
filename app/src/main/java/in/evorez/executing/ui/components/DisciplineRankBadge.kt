package `in`.evorez.executing.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.ui.theme.ExecutingTheme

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
    val initiate = DisciplineBadgeMaterialColors(
        primary = Color(0xFF64748B),
        secondary = Color(0xFF334155),
        highlight = Color(0xFFE2E8F0),
        auraGlow = Color(0x3394A3B8)
    )
    val disciplined = DisciplineBadgeMaterialColors(
        primary = Color(0xFFD97706),
        secondary = Color(0xFF78350F),
        highlight = Color(0xFFFDE68A),
        auraGlow = Color(0x33D97706)
    )
    val vanguard = DisciplineBadgeMaterialColors(
        primary = Color(0xFF94A3B8),
        secondary = Color(0xFF334155),
        highlight = Color(0xFFF8FAFC),
        auraGlow = Color(0x38CBD5E1)
    )
    val elite = DisciplineBadgeMaterialColors(
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFF78350F),
        highlight = Color(0xFFFEF3C7),
        auraGlow = Color(0x40FBBF24)
    )
    val ascendant = DisciplineBadgeMaterialColors(
        primary = Color(0xFF06B6D4),
        secondary = Color(0xFF083344),
        highlight = Color(0xFFA5F3FC),
        auraGlow = Color(0x4422D3EE)
    )
    val sovereign = DisciplineBadgeMaterialColors(
        primary = Color(0xFF9333EA),
        secondary = Color(0xFF3B0764),
        highlight = Color(0xFFE9D5FF),
        auraGlow = Color(0x44C084FC)
    )
    val immortal = DisciplineBadgeMaterialColors(
        primary = Color(0xFFE11D48),
        secondary = Color(0xFF4C0519),
        highlight = Color(0xFFFFE4E6),
        auraGlow = Color(0x44FB7185)
    )
    val executor = DisciplineBadgeMaterialColors(
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFF0B0D12),
        highlight = Color(0xFFFEF3C7),
        auraGlow = Color(0x66FBBF24)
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
 * Renders any official discipline rank badge using fixed material palettes
 * independent of theme accent / OKLCH Color Vibrancy settings.
 *
 * Rank VIII (THE EXECUTOR) displays an exclusive obsidian-and-gold animated aura
 * that automatically simplifies to a crisp static aura under Lite Mode or Reduced Motion.
 */
@Composable
fun DisciplineRankBadge(
    rank: DisciplineRank,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    unlocked: Boolean = rank != DisciplineRank.UNRANKED,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion
) {
    val material = DisciplineBadgePalette.colorsFor(rank)
    val drawableRes = DisciplineBadgePalette.drawableResFor(rank)
    val animateExecutorAura = unlocked && rank.hasExclusiveAura && !liteMode && !reduceMotion

    val auraRotationDeg: Float
    val auraPulse: Float
    if (animateExecutorAura) {
        val transition = rememberInfiniteTransition(label = "executorAura")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "executorAuraRotation"
        )
        val pulse by transition.animateFloat(
            initialValue = 0.72f,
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
        auraPulse = 0.85f
    }

    Box(
        modifier = modifier
            .size(size)
            .alpha(if (unlocked) 1f else 0.36f),
        contentAlignment = Alignment.Center
    ) {
        if (unlocked && rank.hasExclusiveAura) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            material.auraGlow.copy(alpha = 0.48f * auraPulse),
                            Color(0xFF0B0D12).copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                val ringSize = Size(this.size.width * 0.90f, this.size.height * 0.90f)
                val ringTopLeft = Offset(
                    (this.size.width - ringSize.width) / 2f,
                    (this.size.height - ringSize.height) / 2f
                )
                val strokeWidth = (this.size.minDimension * 0.036f).coerceAtLeast(1.5f)
                rotate(degrees = auraRotationDeg, pivot = center) {
                    drawArc(
                        color = Color(0xFFFBBF24).copy(alpha = 0.82f * auraPulse),
                        startAngle = 15f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFFEF3C7).copy(alpha = 0.85f * auraPulse),
                        startAngle = 135f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFF59E0B).copy(alpha = 0.78f * auraPulse),
                        startAngle = 255f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
        } else if (unlocked && !liteMode && rank.tier >= 5) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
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
        }

        if (drawableRes != null) {
            val emblemSize = if (rank.hasExclusiveAura) size * 0.80f else size * 0.88f
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = "${rank.title} badge (${rank.badgeTitle})",
                modifier = Modifier.size(emblemSize)
            )
        } else {
            // Unranked minimal slate polygon emblem (no placeholder text or emojis)
            Canvas(modifier = Modifier.size(size * 0.78f)) {
                val w = this.size.width
                val h = this.size.height
                val outline = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.25f)
                    lineTo(w * 0.86f, h * 0.58f)
                    lineTo(w * 0.5f, h * 0.92f)
                    lineTo(w * 0.14f, h * 0.58f)
                    lineTo(w * 0.14f, h * 0.25f)
                    close()
                }
                drawPath(path = outline, color = material.secondary)
                drawPath(
                    path = outline,
                    color = material.primary,
                    style = Stroke(width = (w * 0.06f).coerceAtLeast(1.5f))
                )
            }
        }
    }
}
