package `in`.evorez.executing.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
    val auraGlow: Color,
    val chamberBg: Color = Color(0xFF0F172A),
    val coreAccent: Color = highlight
)

object DisciplineBadgePalette {
    val unranked = DisciplineBadgeMaterialColors(
        primary = Color(0xFF475569),
        secondary = Color(0xFF1E293B),
        highlight = Color(0xFF94A3B8),
        auraGlow = Color.Transparent,
        chamberBg = Color(0xFF0B1120),
        coreAccent = Color(0xFF64748B)
    )

    // 7D — INITIATE: Forged steel shield with riveted tabs & blade crest
    val initiate = DisciplineBadgeMaterialColors(
        primary = Color(0xFF7B8CA3),
        secondary = Color(0xFF283344),
        highlight = Color(0xFFE2E8F0),
        auraGlow = Color(0x3394A3B8),
        chamberBg = Color(0xFF111827),
        coreAccent = Color(0xFF94A3B8)
    )

    // 30D — DISCIPLINED: Burnished bronze octagon bastion
    val disciplined = DisciplineBadgeMaterialColors(
        primary = Color(0xFFCD7F32),
        secondary = Color(0xFF5A2E0E),
        highlight = Color(0xFFF6C68E),
        auraGlow = Color(0x38D97706),
        chamberBg = Color(0xFF1A0E06),
        coreAccent = Color(0xFFF59E0B)
    )

    // 60D — VANGUARD: Platinum silver swept wings & crossed blades
    val vanguard = DisciplineBadgeMaterialColors(
        primary = Color(0xFFB8C4D4),
        secondary = Color(0xFF2B3648),
        highlight = Color(0xFFF8FAFC),
        auraGlow = Color(0x4060A5FA),
        chamberBg = Color(0xFF0F172A),
        coreAccent = Color(0xFF60A5FA)
    )

    // 90D — ELITE: Precision-crafted golden sentinel emblem
    val elite = DisciplineBadgeMaterialColors(
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFF6B3E07),
        highlight = Color(0xFFFEF08A),
        auraGlow = Color(0x48FBBF24),
        chamberBg = Color(0xFF1C1205),
        coreAccent = Color(0xFFFFFBEB)
    )

    // 120D — ASCENDANT: Amethyst crystal & ascending swept pinions
    val ascendant = DisciplineBadgeMaterialColors(
        primary = Color(0xFFA855F7),
        secondary = Color(0xFF3B0764),
        highlight = Color(0xFFF3E8FF),
        auraGlow = Color(0x4CC084FC),
        chamberBg = Color(0xFF140524),
        coreAccent = Color(0xFFF472B6)
    )

    // 180D — SOVEREIGN: Royal sapphire & platinum crown crest
    val sovereign = DisciplineBadgeMaterialColors(
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFF172554),
        highlight = Color(0xFFE2E8F0),
        auraGlow = Color(0x4C60A5FA),
        chamberBg = Color(0xFF08122B),
        coreAccent = Color(0xFFF8FAFC)
    )

    // 240D — IMMORTAL: Dark titanium citadel with luminous emerald conduits
    val immortal = DisciplineBadgeMaterialColors(
        primary = Color(0xFF10B981),
        secondary = Color(0xFF0F172A),
        highlight = Color(0xFFA7F3D0),
        auraGlow = Color(0x5234D399),
        chamberBg = Color(0xFF061412),
        coreAccent = Color(0xFF34D399)
    )

    // 365D — THE EXECUTOR: Obsidian, platinum & 24k molten-gold apex crest
    val executor = DisciplineBadgeMaterialColors(
        primary = Color(0xFFFBBF24),
        secondary = Color(0xFF090B10),
        highlight = Color(0xFFF8FAFC),
        auraGlow = Color(0x6EFBBF24),
        chamberBg = Color(0xFF090B10),
        coreAccent = Color(0xFFF8FAFC)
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
        DisciplineRank.INITIATE -> R.drawable.badge_art_rank_1_initiate
        DisciplineRank.DISCIPLINED -> R.drawable.badge_art_rank_2_disciplined
        DisciplineRank.VANGUARD -> R.drawable.badge_art_rank_3_vanguard
        DisciplineRank.ELITE -> R.drawable.badge_art_rank_4_elite
        DisciplineRank.ASCENDANT -> R.drawable.badge_art_rank_5_ascendant
        DisciplineRank.SOVEREIGN -> R.drawable.badge_art_rank_6_sovereign
        DisciplineRank.IMMORTAL -> R.drawable.badge_art_rank_7_immortal
        DisciplineRank.THE_EXECUTOR -> R.drawable.badge_art_rank_8_executor
    }

    @DrawableRes
    fun vectorFallbackResFor(rank: DisciplineRank): Int = when (rank) {
        DisciplineRank.UNRANKED -> R.drawable.badge_rank_1_initiate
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

@DrawableRes
fun drawableResFor(rank: DisciplineRank): Int =
    DisciplineBadgePalette.drawableResFor(rank) ?: R.drawable.badge_rank_1_initiate

private val LockedBadgeColorFilter: ColorFilter by lazy {
    val matrix = ColorMatrix().apply {
        setToSaturation(0.24f)
        timesAssign(
            ColorMatrix(
                floatArrayOf(
                    0.74f, 0f, 0f, 0f, 10f,
                    0f, 0.76f, 0f, 0f, 12f,
                    0f, 0f, 0.82f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    ColorFilter.colorMatrix(matrix)
}

@Immutable
private data class ResolvedEmblemPalette(
    val frameBrush: Brush,
    val hiColor: Color,
    val midColor: Color,
    val darkColor: Color,
    val chamberColor: Color,
    val gemColor: Color,
    val accentColor: Color,
    val rimColor: Color,
    val glowColor: Color
)

private fun resolveEmblemPalette(
    rank: DisciplineRank,
    material: DisciplineBadgeMaterialColors,
    unlocked: Boolean
): ResolvedEmblemPalette {
    val slateHi = Color(0xFF94A3B8)
    val slateMid = Color(0xFF475569)
    val slateDark = Color(0xFF1E293B)

    // Locked badges stay at ~72-80% visual clarity with tempered slate + recognizable rank hue
    val hi = if (unlocked) material.highlight else lerp(material.highlight, slateHi, 0.42f)
    val mid = if (unlocked) {
        if (rank == DisciplineRank.IMMORTAL) Color(0xFF1E293B) else material.primary
    } else {
        lerp(material.primary, slateMid, 0.48f)
    }
    val dark = if (unlocked) {
        if (rank == DisciplineRank.THE_EXECUTOR) Color(0xFF78350F) else material.secondary
    } else {
        slateDark
    }
    val chamber = if (unlocked) material.chamberBg else Color(0xFF0F172A)
    val gem = if (unlocked) {
        when (rank) {
            DisciplineRank.VANGUARD -> Color(0xFF60A5FA)
            DisciplineRank.IMMORTAL -> Color(0xFF10B981)
            DisciplineRank.THE_EXECUTOR -> Color(0xFFF59E0B)
            else -> material.primary
        }
    } else {
        lerp(material.primary, slateMid, 0.46f)
    }
    val accent = if (unlocked) material.coreAccent else lerp(material.coreAccent, slateHi, 0.48f)
    val rim = if (unlocked) hi.copy(alpha = 0.85f) else slateHi.copy(alpha = 0.65f)
    val glow = if (unlocked) material.auraGlow else material.primary.copy(alpha = 0.14f)

    val frameBrush = Brush.linearGradient(
        colors = listOf(hi, mid, dark),
        start = Offset(10f, 8f),
        end = Offset(90f, 92f)
    )

    return ResolvedEmblemPalette(
        frameBrush = frameBrush,
        hiColor = hi,
        midColor = mid,
        darkColor = dark,
        chamberColor = chamber,
        gemColor = gem,
        accentColor = accent,
        rimColor = rim,
        glowColor = glow
    )
}

/**
 * Bounded process-wide WebP bitmap cache for Compose badge rendering (max 8 MB).
 * Prevents repeated WebP decoding during recomposition or LazyColumn scrolling and
 * downsamples COMPACT/COLLECTION badges to 256px while preserving full 512px for HERO/INSPECTOR.
 */
private object BadgeComposeArtworkCache {
    private const val MAX_CACHE_KB = 8 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width.toLong() * value.height.toLong() * 4L) / 1024L)
                .toInt()
                .coerceAtLeast(1)
        }
    }

    fun getOrDecode(
        context: Context,
        @DrawableRes resId: Int,
        detailTier: BadgeDetailTier
    ): ImageBitmap? {
        val sampleSize = if (detailTier <= BadgeDetailTier.COLLECTION) 2 else 1
        val key = "${resId}_s$sampleSize"
        cache.get(key)?.let { return it }
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = sampleSize
            inScaled = false
        }
        val bmp = runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
            ?: return null
        val imageBitmap = bmp.asImageBitmap()
        cache.put(key, imageBitmap)
        return imageBitmap
    }
}

/**
 * Renders any official discipline rank emblem using cached Compose vector geometry
 * with escalating silhouettes, multi-plane metallic bevels, gemstone facets,
 * and size-appropriate detail tiers.
 *
 * Fixed material palettes remain invariant across editions, accent overrides, and Vibrancy.
 */
@Composable
fun DisciplineRankBadge(
    rank: DisciplineRank,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    unlocked: Boolean = rank != DisciplineRank.UNRANKED,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion,
    showMaxAuraEffect: Boolean = rank.hasExclusiveAura,
    showLockIndicator: Boolean = !unlocked && rank != DisciplineRank.UNRANKED && size >= 40.dp,
    detailTier: BadgeDetailTier = BadgeDetailTier.forSize(size)
) {
    val material = DisciplineBadgePalette.colorsFor(rank)
    val layers = remember(rank) { DisciplineEmblemGeometryCache.layersFor(rank) }
    val resolvedPalette = remember(rank, material, unlocked) {
        resolveEmblemPalette(rank, material, unlocked)
    }

    // Continuous animations ONLY run for the exclusive Max Aura centerpiece when motion is allowed
    val animateExecutorAura = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive(
        enabled = unlocked && showMaxAuraEffect && rank.hasExclusiveAura && detailTier != BadgeDetailTier.COMPACT,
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
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "executorAuraRotation"
        )
        val pulse by transition.animateFloat(
            initialValue = 0.78f,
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
        auraPulse = 0.90f
    }

    val statusDesc = if (unlocked) {
        "${rank.title} rank emblem, unlocked"
    } else {
        "${rank.title} rank emblem, locked"
    }

    val artRes = remember(rank) { DisciplineBadgePalette.drawableResFor(rank) }
    val insetFraction = when {
        rank.hasExclusiveAura && unlocked && showMaxAuraEffect && detailTier != BadgeDetailTier.COMPACT -> 0.85f
        detailTier == BadgeDetailTier.COMPACT -> 0.96f
        else -> 0.92f
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = statusDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBadgeAura(
                rank = rank,
                unlocked = unlocked,
                palette = resolvedPalette,
                detailTier = detailTier,
                showMaxAuraEffect = showMaxAuraEffect,
                auraRotationDeg = auraRotationDeg,
                auraPulse = auraPulse
            )

            // Unranked renders with crisp geometric obsidian hex crest;
            // milestone ranks I..VIII use high-res transparent WebP artwork below.
            if (artRes == null) {
                val scaleX = this.size.width / 100f
                val scaleY = this.size.height / 100f
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                    for (layer in layers) {
                        if (layer.minTier.ordinal > detailTier.ordinal) continue
                        when (layer.role) {
                            EmblemLayerRole.OUTER_FRAME -> {
                                drawPath(layer.composePath, brush = resolvedPalette.frameBrush)
                                drawPath(
                                    layer.composePath,
                                    color = resolvedPalette.rimColor,
                                    style = Stroke(
                                        width = if (detailTier == BadgeDetailTier.COMPACT) 2.2f else 1.5f,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                            EmblemLayerRole.OUTER_LEFT_BEVEL -> {
                                drawPath(layer.composePath, color = Color.White.copy(alpha = 0.09f))
                            }
                            EmblemLayerRole.INNER_CHAMBER -> {
                                drawPath(layer.composePath, color = resolvedPalette.chamberColor)
                                drawPath(
                                    layer.composePath,
                                    color = resolvedPalette.darkColor,
                                    style = Stroke(width = 1.4f, join = StrokeJoin.Round)
                                )
                            }
                            EmblemLayerRole.CORE_DARK -> drawPath(layer.composePath, color = resolvedPalette.darkColor)
                            EmblemLayerRole.CORE_MID -> drawPath(layer.composePath, color = resolvedPalette.midColor)
                            else -> Unit
                        }
                    }
                }
            } else if (unlocked && detailTier >= BadgeDetailTier.HERO) {
                val scaleX = this.size.width / 100f
                val scaleY = this.size.height / 100f
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                    drawHeroRingTicks(resolvedPalette, detailTier == BadgeDetailTier.INSPECTOR)
                }
            }
        }

        if (artRes != null) {
            val context = LocalContext.current
            val cachedBitmap = remember(artRes, detailTier) {
                BadgeComposeArtworkCache.getOrDecode(context, artRes, detailTier)
            }
            if (cachedBitmap != null) {
                Image(
                    bitmap = cachedBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (unlocked) null else LockedBadgeColorFilter,
                    alpha = if (unlocked) 1f else 0.86f,
                    modifier = Modifier.fillMaxSize(insetFraction)
                )
            } else {
                Image(
                    painter = painterResource(id = artRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (unlocked) null else LockedBadgeColorFilter,
                    alpha = if (unlocked) 1f else 0.86f,
                    modifier = Modifier.fillMaxSize(insetFraction)
                )
            }
        }

        // Crisp, legible lock pill indicator on locked badges (replaces muddy 0.36f alpha!)
        if (showLockIndicator) {
            val pillSize = (size * 0.30f).coerceIn(14.dp, 32.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(1.dp)
                    .size(pillSize)
                    .clip(CircleShape)
                    .background(Color(0xFF0F172A))
                    .border(1.2.dp, Color(0xFF64748B), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color(0xFFE2E8F0),
                    modifier = Modifier.size(pillSize * 0.56f)
                )
            }
        }
    }
}

private fun DrawScope.drawBadgeAura(
    rank: DisciplineRank,
    unlocked: Boolean,
    palette: ResolvedEmblemPalette,
    detailTier: BadgeDetailTier,
    showMaxAuraEffect: Boolean,
    auraRotationDeg: Float,
    auraPulse: Float
) {
    if (rank == DisciplineRank.UNRANKED) return
    val radius = size.minDimension * 0.50f
    if (unlocked && showMaxAuraEffect && rank.hasExclusiveAura && detailTier != BadgeDetailTier.COMPACT) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFBBF24).copy(alpha = 0.36f * auraPulse),
                    Color(0xFF090B10).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        rotate(degrees = auraRotationDeg, pivot = center) {
            val ringRadius = size.minDimension * 0.455f
            val arcStroke = Stroke(
                width = (size.minDimension * 0.022f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            drawArc(Color(0xFFFBBF24).copy(alpha = 0.85f * auraPulse), 12f, 70f, false, topLeft, arcSize, style = arcStroke)
            drawArc(Color(0xFFF8FAFC).copy(alpha = 0.88f), 132f, 70f, false, topLeft, arcSize, style = arcStroke)
            drawArc(Color(0xFFF59E0B).copy(alpha = 0.82f * auraPulse), 252f, 70f, false, topLeft, arcSize, style = arcStroke)
        }
    } else if (palette.glowColor != Color.Transparent && (unlocked || detailTier >= BadgeDetailTier.COLLECTION)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glowColor, Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}

private fun DrawScope.drawHeroRingTicks(
    palette: ResolvedEmblemPalette,
    inspectorExtra: Boolean
) {
    val count = if (inspectorExtra) 24 else 12
    val rOut = 47.5f
    val rIn = if (inspectorExtra) 45.2f else 45.8f
    for (i in 0 until count) {
        val deg = i * (360.0 / count)
        val rad = Math.toRadians(deg)
        val x1 = 50f + (rIn * cos(rad)).toFloat()
        val y1 = 50f + (rIn * sin(rad)).toFloat()
        val x2 = 50f + (rOut * cos(rad)).toFloat()
        val y2 = 50f + (rOut * sin(rad)).toFloat()
        drawLine(
            color = palette.hiColor.copy(alpha = if (i % 3 == 0) 0.38f else 0.16f),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = if (i % 3 == 0) 1.0f else 0.6f,
            cap = StrokeCap.Round
        )
    }
}
