package `in`.evorez.executing.ui.components.premium

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.theme.ExecutingColors
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalMotionPolicy
import `in`.evorez.executing.ui.theme.ResolvedAppearance
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class ExecutingPremiumPalette(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val isLite: Boolean,
    val obsidianHeroTop: Color,
    val obsidianHeroBottom: Color,
    val obsidianCard: Color,
    val obsidianElevated: Color,
    val champagneGold: Color,
    val champagneGoldBright: Color,
    val champagneGoldText: Color,
    val champagneGoldSoft: Color,
    val titanium: Color,
    val titaniumMuted: Color,
    val crimsonAccent: Color,
    val crimsonSoft: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val heroTextPrimary: Color,
    val heroTextSecondary: Color,
    val lifetimeTop: Color,
    val lifetimeBottom: Color,
    val lifetimeBorder: Color,
    val glassAlpha: Float
)

object ExecutingPremiumTokens {

    val ObsidianCore = Color(0xFF07080C)
    val ObsidianDeep = Color(0xFF0E1017)
    val ObsidianSlate = Color(0xFF171A24)
    val ChampagneGold = Color(0xFFD8B86A)
    val ChampagneGoldBright = Color(0xFFF3DE9F)
    val ChampagneGoldDeep = Color(0xFF8C6B23)
    val PolishedTitanium = Color(0xFFBDC5D1)
    val TitaniumSlate = Color(0xFF6B7382)
    val CrimsonPrecision = Color(0xFFC8465A)

    @Composable
    fun rememberPalette(
        colors: ExecutingColors = ExecutingTheme.colors,
        resolved: ResolvedAppearance = ExecutingTheme.resolved
    ): ExecutingPremiumPalette {
        val isDark = colors.isDark
        val isAmoled = isDark && colors.background == Color.Black
        val isLite = resolved.liteMode
        return remember(isDark, isAmoled, isLite, colors.surface, colors.surfaceElevated, colors.borderSubtle, resolved.effectiveTransparency) {
            ExecutingPremiumPalette(
                isDark = isDark,
                isAmoled = isAmoled,
                isLite = isLite,
                obsidianHeroTop = if (isAmoled) Color.Black else Color(0xFF07080D),
                obsidianHeroBottom = if (isAmoled) Color(0xFF090A0F) else Color(0xFF121520),
                obsidianCard = if (isAmoled) Color(0xFF08090C) else Color(0xFF11131B),
                obsidianElevated = if (isAmoled) Color(0xFF101218) else Color(0xFF191D29),
                champagneGold = ChampagneGold,
                champagneGoldBright = ChampagneGoldBright,
                champagneGoldText = if (isDark) ChampagneGoldBright else ChampagneGoldDeep,
                champagneGoldSoft = if (isDark) ChampagneGold.copy(alpha = 0.16f) else ChampagneGold.copy(alpha = 0.14f),
                titanium = if (isDark) PolishedTitanium else Color(0xFF4C5564),
                titaniumMuted = if (isDark) Color(0xFF8B94A5) else Color(0xFF687182),
                crimsonAccent = if (isDark) Color(0xFFE06074) else CrimsonPrecision,
                crimsonSoft = if (isDark) CrimsonPrecision.copy(alpha = 0.18f) else CrimsonPrecision.copy(alpha = 0.11f),
                cardSurface = if (isLite) colors.surfaceElevated else colors.surfaceElevated.copy(alpha = resolved.effectiveTransparency.coerceAtLeast(0.88f)),
                cardBorder = colors.borderSubtle,
                heroTextPrimary = Color(0xFFF7F4EC),
                heroTextSecondary = Color(0xFFC3C7D1),
                lifetimeTop = if (isAmoled) Color(0xFF040507) else Color(0xFF090B10),
                lifetimeBottom = Color(0xFF1B170F),
                lifetimeBorder = ChampagneGold.copy(alpha = 0.85f),
                glassAlpha = if (isLite) 1f else resolved.effectiveTransparency
            )
        }
    }
}

@Immutable
data class EditionPreviewStyle(
    val edition: AppEdition,
    val bgTop: Color,
    val bgBottom: Color,
    val cardColor: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderColor: Color
)

object EditionShowcaseTokens {
    fun resolve(edition: AppEdition, isDark: Boolean): EditionPreviewStyle {
        return when (edition) {
            AppEdition.CLASSIC -> if (isDark) {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFF101319),
                    bgBottom = Color(0xFF171B24),
                    cardColor = Color(0xFF1E2430),
                    accent = Color(0xFF5B8DEF),
                    secondaryAccent = Color(0xFF38BDF8),
                    textPrimary = Color(0xFFF5F7FA),
                    textSecondary = Color(0xFFA7B0C0),
                    borderColor = Color(0xFF2D3546)
                )
            } else {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFFF6F7FB),
                    bgBottom = Color(0xFFECEFF6),
                    cardColor = Color.White,
                    accent = Color(0xFF2563EB),
                    secondaryAccent = Color(0xFF0EA5E9),
                    textPrimary = Color(0xFF111827),
                    textSecondary = Color(0xFF526075),
                    borderColor = Color(0xFFD8E0EC)
                )
            }

            AppEdition.VERTEX -> EditionPreviewStyle(
                edition = edition,
                bgTop = Color(0xFF091207),
                bgBottom = Color(0xFF13240D),
                cardColor = Color(0xFF162B10),
                accent = Color(0xFF8CFF26),
                secondaryAccent = Color(0xFF4ADE80),
                textPrimary = Color(0xFFF2FCEB),
                textSecondary = Color(0xFFA7C699),
                borderColor = Color(0xFF355C23)
            )

            AppEdition.NEON -> EditionPreviewStyle(
                edition = edition,
                bgTop = Color(0xFF06070D),
                bgBottom = Color(0xFF1D0C2B),
                cardColor = Color(0xFF121526),
                accent = Color(0xFF00F5D4),
                secondaryAccent = Color(0xFFFF3EC9),
                textPrimary = Color(0xFFF4F8FF),
                textSecondary = Color(0xFFA8B5D1),
                borderColor = Color(0xFF2B355C)
            )

            AppEdition.LUMINA -> if (isDark) {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFF181226),
                    bgBottom = Color(0xFF281A2C),
                    cardColor = Color(0xFF261E38),
                    accent = Color(0xFFB794F4),
                    secondaryAccent = Color(0xFFF6AD8F),
                    textPrimary = Color(0xFFF8F4FF),
                    textSecondary = Color(0xFFCBBEE3),
                    borderColor = Color(0xFF483868)
                )
            } else {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFFF2ECFF),
                    bgBottom = Color(0xFFFFEDE5),
                    cardColor = Color(0xFFFFFBFF),
                    accent = Color(0xFF7C3AED),
                    secondaryAccent = Color(0xFFFB7185),
                    textPrimary = Color(0xFF211738),
                    textSecondary = Color(0xFF60517C),
                    borderColor = Color(0xFFDDCFF9)
                )
            }

            AppEdition.MOCHI -> if (isDark) {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFF1B1829),
                    bgBottom = Color(0xFF262038),
                    cardColor = Color(0xFF2E2744),
                    accent = Color(0xFFA78BFA),
                    secondaryAccent = Color(0xFFF472B6),
                    textPrimary = Color(0xFFF8F5FF),
                    textSecondary = Color(0xFFC8BFE2),
                    borderColor = Color(0xFF483E69)
                )
            } else {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFFF4EFFC),
                    bgBottom = Color(0xFFE2D9FB),
                    cardColor = Color(0xFFFFFFFF),
                    accent = Color(0xFF7B5BF2),
                    secondaryAccent = Color(0xFFEC4899),
                    textPrimary = Color(0xFF241B40),
                    textSecondary = Color(0xFF635785),
                    borderColor = Color(0xFFD4C7F7)
                )
            }

            AppEdition.AURA -> if (isDark) {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFF11121A),
                    bgBottom = Color(0xFF1B1B29),
                    cardColor = Color(0xFF212232),
                    accent = Color(0xFF9C92FF),
                    secondaryAccent = Color(0xFFC4B5FD),
                    textPrimary = Color(0xFFF7F7FC),
                    textSecondary = Color(0xFFB3B4CC),
                    borderColor = Color(0xFF353752)
                )
            } else {
                EditionPreviewStyle(
                    edition = edition,
                    bgTop = Color(0xFFFAF9FD),
                    bgBottom = Color(0xFFECE7FB),
                    cardColor = Color(0xFFFFFFFF),
                    accent = Color(0xFF6C5CE7),
                    secondaryAccent = Color(0xFFA78BFA),
                    textPrimary = Color(0xFF191829),
                    textSecondary = Color(0xFF615E7D),
                    borderColor = Color(0xFFDCD6F5)
                )
            }
        }
    }
}

/**
 * Dimensional luxury Executing Premium emblem (120-160dp hero scale).
 * Reuses the authentic original Executing E-check logo (`R.drawable.executing_logo`)
 * framed inside layered obsidian + champagne-gold + minimal crimson radial lighting.
 * Strictly honors ExecutingMotionPolicy (static glow when animations are off/lite).
 */
@Composable
fun ExecutingPremiumHeroEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 140.dp
) {
    val policy = LocalMotionPolicy.current
    val allowGentlePulse = policy.allowAmbientLoops && !policy.isOff && !policy.liteModeApplied

    val pulseAlpha: Float = if (allowGentlePulse) {
        val transition = rememberInfiniteTransition(label = "premiumHeroEmblemGlow")
        val value by transition.animateFloat(
            initialValue = 0.76f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowAlpha"
        )
        value
    } else {
        0.88f
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Executing Premium brand emblem" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val cx = w / 2f
            val cy = this.size.height / 2f

            // Layered radial champagne + crimson atmospheric halo (no expensive blur)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ExecutingPremiumTokens.ChampagneGold.copy(alpha = 0.25f * pulseAlpha),
                        ExecutingPremiumTokens.CrimsonPrecision.copy(alpha = 0.08f * pulseAlpha),
                        ExecutingPremiumTokens.CrimsonPrecision.copy(alpha = 0f)
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(cx, cy)
            )

            // Subtle atmospheric shimmer accents around the halo
            val particleAngles = listOf(22.0, 68.0, 128.0, 165.0, 212.0, 256.0, 308.0, 342.0)
            particleAngles.forEachIndexed { idx, deg ->
                val rad = Math.toRadians(deg)
                val dist = w * (if (idx % 2 == 0) 0.43f else 0.38f)
                val px = cx + (cos(rad) * dist).toFloat()
                val py = cy + (sin(rad) * dist).toFloat()
                val pColor = if (idx == 1 || idx == 5) {
                    ExecutingPremiumTokens.CrimsonPrecision.copy(alpha = 0.70f * pulseAlpha)
                } else {
                    ExecutingPremiumTokens.ChampagneGoldBright.copy(alpha = (0.45f + (idx % 3) * 0.16f) * pulseAlpha)
                }
                drawCircle(
                    color = pColor,
                    radius = w * (if (idx % 3 == 0) 0.013f else 0.0085f),
                    center = Offset(px, py)
                )
            }

            // Soft metallic shadow offset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Black.copy(alpha = 0f)),
                    center = Offset(cx, cy + w * 0.04f),
                    radius = w * 0.39f
                ),
                radius = w * 0.39f,
                center = Offset(cx, cy + w * 0.04f)
            )

            // Deep obsidian circular medallion with champagne-gold rim
            val medallionRadius = w * 0.33f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1A1D26),
                        Color(0xFF07080C),
                        Color(0xFF15120D)
                    ),
                    start = Offset(cx - medallionRadius, cy - medallionRadius),
                    end = Offset(cx + medallionRadius, cy + medallionRadius)
                ),
                radius = medallionRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        ExecutingPremiumTokens.ChampagneGoldBright,
                        ExecutingPremiumTokens.ChampagneGold,
                        ExecutingPremiumTokens.ChampagneGoldDeep,
                        ExecutingPremiumTokens.ChampagneGoldBright
                    ),
                    start = Offset(cx - medallionRadius, cy - medallionRadius),
                    end = Offset(cx + medallionRadius, cy + medallionRadius)
                ),
                radius = medallionRadius,
                center = Offset(cx, cy),
                style = Stroke(width = w * 0.018f)
            )
        }

        Image(
            painter = painterResource(id = R.drawable.executing_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

/**
 * Compact authentic Executing E-check brand emblem for navigation bars, Settings rows, and discovery cards.
 */
@Composable
fun ExecutingMonogramMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    goldColor: Color = ExecutingPremiumTokens.ChampagneGoldBright,
    obsidianFill: Color = ExecutingPremiumTokens.ObsidianCore
) {
    Surface(
        shape = CircleShape,
        color = obsidianFill,
        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.58f)),
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Executing logo"
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.executing_logo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.72f)
            )
        }
    }
}
