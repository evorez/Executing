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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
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
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fixed material color tokens for all discipline rank badges.
 * Strictly invariant across theme accents, editions, and OKLCH Color Vibrancy settings.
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
        primary = Color(0xFF64748B),
        secondary = Color(0xFF1E293B),
        highlight = Color(0xFFCBD5E1),
        auraGlow = Color.Transparent,
        chamberBg = Color(0xFF0B1120),
        coreAccent = Color(0xFF94A3B8)
    )

    // 7D — INITIATE: Polished silver & titanium shield with ice-white checkmark
    val initiate = DisciplineBadgeMaterialColors(
        primary = Color(0xFFCBD5E1),
        secondary = Color(0xFF334155),
        highlight = Color(0xFFF8FAFC),
        auraGlow = Color(0x45E2E8F0),
        chamberBg = Color(0xFF0F172A),
        coreAccent = Color(0xFFE0F2FE)
    )

    // 30D — DISCIPLINED: Molten copper & bronze eagle with amber gemstone
    val disciplined = DisciplineBadgeMaterialColors(
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFF7C2D12),
        highlight = Color(0xFFFDE68A),
        auraGlow = Color(0x4DF59E0B),
        chamberBg = Color(0xFF1C0F06),
        coreAccent = Color(0xFFFB923C)
    )

    // 60D — VANGUARD: Brilliant silver armor, crossed swords & electric sapphire
    val vanguard = DisciplineBadgeMaterialColors(
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFF1E3A8A),
        highlight = Color(0xFFE0F2FE),
        auraGlow = Color(0x5238BDF8),
        chamberBg = Color(0xFF0B152B),
        coreAccent = Color(0xFF60A5FA)
    )

    // 90D — ELITE: Imperial 24k gold wings & radiant diamond centerpiece
    val elite = DisciplineBadgeMaterialColors(
        primary = Color(0xFFFBBF24),
        secondary = Color(0xFF78350F),
        highlight = Color(0xFFFEF9C3),
        auraGlow = Color(0x59FBBF24),
        chamberBg = Color(0xFF1C1305),
        coreAccent = Color(0xFFFFFFFF)
    )

    // 120D — ASCENDANT: Luminous amethyst crystal & crystalline wings
    val ascendant = DisciplineBadgeMaterialColors(
        primary = Color(0xFFC084FC),
        secondary = Color(0xFF4C1D95),
        highlight = Color(0xFFF3E8FF),
        auraGlow = Color(0x59C084FC),
        chamberBg = Color(0xFF17072B),
        coreAccent = Color(0xFFE879F9)
    )

    // 180D — SOVEREIGN: Platinum royal crown, gold filigree & celestial sapphire
    val sovereign = DisciplineBadgeMaterialColors(
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFF1E3A8A),
        highlight = Color(0xFFBAE6FD),
        auraGlow = Color(0x5938BDF8),
        chamberBg = Color(0xFF071330),
        coreAccent = Color(0xFFFBBF24)
    )

    // 240D — IMMORTAL: Platinum emerald phoenix & bright emerald fire
    val immortal = DisciplineBadgeMaterialColors(
        primary = Color(0xFF10B981),
        secondary = Color(0xFF064E3B),
        highlight = Color(0xFFA7F3D0),
        auraGlow = Color(0x5E34D399),
        chamberBg = Color(0xFF051A14),
        coreAccent = Color(0xFF34D399)
    )

    // 365D — THE EXECUTOR: Twin golden dragons, obsidian-platinum armor & burning crimson core
    val executor = DisciplineBadgeMaterialColors(
        primary = Color(0xFFFBBF24),
        secondary = Color(0xFF450A0A),
        highlight = Color(0xFFFFFBEB),
        auraGlow = Color(0x72FBBF24),
        chamberBg = Color(0xFF0B0C12),
        coreAccent = Color(0xFFEF4444)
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

    @Immutable
    data class ArtworkOpticalBounds(
        val widthFraction: Float,
        val heightFraction: Float
    )

    @Immutable
    data class OpticalBadgeSizing(
        val insetFraction: Float,
        val scaleMultiplier: Float
    ) {
        fun effectiveWidthFraction(bounds: ArtworkOpticalBounds): Float =
            insetFraction * scaleMultiplier * bounds.widthFraction

        fun effectiveHeightFraction(bounds: ArtworkOpticalBounds): Float =
            insetFraction * scaleMultiplier * bounds.heightFraction
    }

    /**
     * Exact tight non-transparent bounding-box fractions measured from the official
     * transparent WebP badge artworks (preserves aspect ratio & zero clipping).
     */
    fun artworkOpticalBoundsFor(rank: DisciplineRank): ArtworkOpticalBounds = when (rank) {
        DisciplineRank.UNRANKED -> ArtworkOpticalBounds(0.80f, 0.88f)
        DisciplineRank.INITIATE -> ArtworkOpticalBounds(404f / 512f, 477f / 512f)
        DisciplineRank.DISCIPLINED -> ArtworkOpticalBounds(400f / 512f, 477f / 512f)
        DisciplineRank.VANGUARD -> ArtworkOpticalBounds(478f / 512f, 468f / 512f)
        DisciplineRank.ELITE -> ArtworkOpticalBounds(470f / 512f, 478f / 512f)
        DisciplineRank.ASCENDANT -> ArtworkOpticalBounds(476f / 512f, 341f / 512f)
        DisciplineRank.SOVEREIGN -> ArtworkOpticalBounds(403f / 512f, 477f / 512f)
        DisciplineRank.IMMORTAL -> ArtworkOpticalBounds(478f / 512f, 260f / 512f)
        DisciplineRank.THE_EXECUTOR -> ArtworkOpticalBounds(596f / 640f, 322f / 640f)
    }

    /**
     * Computes proportional optical sizing for wide-silhouette high-tier emblems
     * (VII — IMMORTAL and VIII — THE EXECUTOR) using their transparent artwork bounds
     * so they match visual prominence with lower ranks without cropping wings, dragons,
     * halos, or animation clearance.
     */
    fun resolveOpticalSizing(
        rank: DisciplineRank,
        detailTier: BadgeDetailTier,
        auraActive: Boolean
    ): OpticalBadgeSizing {
        if (rank == DisciplineRank.IMMORTAL || rank == DisciplineRank.THE_EXECUTOR) {
            val bounds = artworkOpticalBoundsFor(rank)
            val inset = if (detailTier == BadgeDetailTier.COMPACT) 0.98f else 0.96f
            val targetVisibleWidth = if (detailTier >= BadgeDetailTier.HERO) 0.98f else 0.965f
            val scale = (targetVisibleWidth / (inset * bounds.widthFraction)).coerceIn(1.0f, 1.095f)
            return OpticalBadgeSizing(insetFraction = inset, scaleMultiplier = scale)
        }
        val inset = when {
            rank.hasExclusiveAura && auraActive && detailTier != BadgeDetailTier.COMPACT -> 0.87f
            detailTier == BadgeDetailTier.COMPACT -> 0.96f
            else -> 0.92f
        }
        return OpticalBadgeSizing(insetFraction = inset, scaleMultiplier = 1f)
    }
}

@DrawableRes
fun drawableResFor(rank: DisciplineRank): Int =
    DisciplineBadgePalette.drawableResFor(rank) ?: R.drawable.badge_rank_1_initiate

@Immutable
private data class ResolvedEmblemPalette(
    val frameBrush: Brush,
    val hiColor: Color,
    val midColor: Color,
    val darkColor: Color,
    val chamberColor: Color,
    val rimColor: Color
)

private fun resolveUnrankedEmblemPalette(material: DisciplineBadgeMaterialColors): ResolvedEmblemPalette {
    val frameBrush = Brush.linearGradient(
        colors = listOf(material.highlight, material.primary, material.secondary),
        start = Offset(10f, 8f),
        end = Offset(90f, 92f)
    )
    return ResolvedEmblemPalette(
        frameBrush = frameBrush,
        hiColor = material.highlight,
        midColor = material.primary,
        darkColor = material.secondary,
        chamberColor = material.chamberBg,
        rimColor = material.highlight.copy(alpha = 0.72f)
    )
}

/**
 * Bounded process-wide WebP bitmap cache for Compose badge rendering (max 12 MB).
 * Prevents repeated WebP decoding during recomposition or LazyColumn scrolling and
 * downsamples COMPACT/COLLECTION badges while preserving full master resolution for HERO/INSPECTOR.
 */
private object BadgeComposeArtworkCache {
    private const val MAX_CACHE_KB = 12 * 1024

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
 * Renders any official discipline rank emblem using high-resolution transparent WebP artwork
 * paired with the Signature Rank Aura System.
 *
 * - Locked badges render at 100% vivid artwork opacity & full original colors (zero desaturation,
 *   zero dark overlays), accompanied by a static subtle ambient glow and a compact lock indicator.
 * - Unlocked (or temporarily previewed) badges render their rank-specific Signature Aura
 *   bounded strictly by [ExecutingMotionPolicy], Reduced Motion, Lite Mode, and Lifecycle.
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
    detailTier: BadgeDetailTier = BadgeDetailTier.forSize(size),
    previewAuraOverride: Boolean = false,
    tiltOffset: Offset = Offset.Zero
) {
    val material = DisciplineBadgePalette.colorsFor(rank)
    val motionPolicy = ExecutingTheme.motionPolicy
    val layers = remember(rank) { DisciplineEmblemGeometryCache.layersFor(rank) }
    val unrankedPalette = remember(material) { resolveUnrankedEmblemPalette(material) }

    val auraActive = (unlocked || previewAuraOverride) &&
        rank != DisciplineRank.UNRANKED &&
        (!rank.hasExclusiveAura || showMaxAuraEffect || previewAuraOverride)

    val animateShowcaseEffects = rememberLifecycleAnimationActive(
        enabled = auraActive &&
            detailTier >= BadgeDetailTier.HERO &&
            !motionPolicy.isOff &&
            !motionPolicy.isTemporarilyThrottled,
        reduceMotion = reduceMotion || motionPolicy.isReduced,
        liteMode = liteMode,
        allowAmbientLoops = motionPolicy.allowAmbientLoops
    )

    val sheenCycleMs = (5_400f * motionPolicy.durationScale.coerceIn(0.65f, 1.5f)).roundToInt().coerceAtLeast(3_200)
    val sheenPhase: Float
    if (animateShowcaseEffects && motionPolicy.allowExpressiveEffects) {
        val transition = rememberInfiniteTransition(label = "badgeSheen_${rank.id}")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = sheenCycleMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sheenSweep"
        )
        sheenPhase = t
    } else {
        sheenPhase = -1f
    }

    val floatOffsetPx = if (
        animateShowcaseEffects &&
        motionPolicy.allowExpressiveEffects &&
        rank == DisciplineRank.THE_EXECUTOR &&
        sheenPhase >= 0f
    ) {
        sin(sheenPhase * 2f * PI).toFloat() * 3.5f
    } else {
        0f
    }

    val statusDesc = when {
        unlocked -> "${rank.title} rank emblem, unlocked"
        previewAuraOverride -> "${rank.title} rank emblem, locked aura preview"
        else -> "${rank.title} rank emblem, locked"
    }

    val artRes = remember(rank) { DisciplineBadgePalette.drawableResFor(rank) }
    val opticalSizing = remember(rank, detailTier, auraActive) {
        DisciplineBadgePalette.resolveOpticalSizing(rank, detailTier, auraActive)
    }
    val insetFraction = opticalSizing.insetFraction
    val opticalScale = opticalSizing.scaleMultiplier

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = statusDesc },
        contentAlignment = Alignment.Center
    ) {
        // 1. Signature Rank Aura Layer (static subtle glow when locked; full signature aura when unlocked/previewed)
        RankSignatureAuraCanvas(
            rank = rank,
            unlocked = unlocked,
            previewAuraOverride = previewAuraOverride,
            detailTier = detailTier,
            showMaxAuraEffect = showMaxAuraEffect,
            motionPolicy = motionPolicy,
            liteMode = liteMode,
            reduceMotion = reduceMotion,
            tiltOffset = tiltOffset
        )

        // 2. Unranked crest fallback OR Hero ring ticks behind artwork
        if (artRes == null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scaleX = this.size.width / 100f
                val scaleY = this.size.height / 100f
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                    for (layer in layers) {
                        if (layer.minTier.ordinal > detailTier.ordinal) continue
                        when (layer.role) {
                            EmblemLayerRole.OUTER_FRAME -> {
                                drawPath(layer.composePath, brush = unrankedPalette.frameBrush)
                                drawPath(
                                    layer.composePath,
                                    color = unrankedPalette.rimColor,
                                    style = Stroke(
                                        width = if (detailTier == BadgeDetailTier.COMPACT) 2.2f else 1.5f,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                            EmblemLayerRole.OUTER_LEFT_BEVEL -> {
                                drawPath(layer.composePath, color = Color.White.copy(alpha = 0.12f))
                            }
                            EmblemLayerRole.INNER_CHAMBER -> {
                                drawPath(layer.composePath, color = unrankedPalette.chamberColor)
                                drawPath(
                                    layer.composePath,
                                    color = unrankedPalette.darkColor,
                                    style = Stroke(width = 1.4f, join = StrokeJoin.Round)
                                )
                            }
                            EmblemLayerRole.CORE_DARK -> drawPath(layer.composePath, color = unrankedPalette.darkColor)
                            EmblemLayerRole.CORE_MID -> drawPath(layer.composePath, color = unrankedPalette.midColor)
                            else -> Unit
                        }
                    }
                }
            }
        } else {
            if (auraActive && detailTier >= BadgeDetailTier.HERO) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scaleX = this.size.width / 100f
                    val scaleY = this.size.height / 100f
                    scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                        drawHeroRingTicks(material, detailTier == BadgeDetailTier.INSPECTOR)
                    }
                }
            }

            // 3. Crisp 2.0 Metallic & Gemstone Master Artwork — ALWAYS 100% opacity & full original colors!
            val context = LocalContext.current
            val cachedBitmap = remember(artRes, detailTier) {
                BadgeComposeArtworkCache.getOrDecode(context, artRes, detailTier)
            }
            val artModifier = Modifier
                .fillMaxSize(insetFraction)
                .graphicsLayer {
                    scaleX = opticalScale
                    scaleY = opticalScale
                    translationX = tiltOffset.x * 8f
                    translationY = floatOffsetPx + tiltOffset.y * 8f
                }

            if (cachedBitmap != null) {
                Image(
                    bitmap = cachedBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = null,
                    alpha = 1f,
                    modifier = artModifier
                )
            } else {
                Image(
                    painter = painterResource(id = artRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = null,
                    alpha = 1f,
                    modifier = artModifier
                )
            }

            // 4. Subtle reflective light sweep / interactive metallic highlight in Hero & Inspector
            val interactiveTiltActive = tiltOffset.x != 0f || tiltOffset.y != 0f
            if (auraActive && detailTier >= BadgeDetailTier.HERO && (sheenPhase in 0f..0.42f || interactiveTiltActive)) {
                val sweepFrac = if (interactiveTiltActive) {
                    (0.5f + tiltOffset.x * 0.45f).coerceIn(0.05f, 0.95f)
                } else {
                    (sheenPhase / 0.42f).coerceIn(0f, 1f)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize(insetFraction)
                        .clip(CircleShape)
                ) {
                    val xCenter = this.size.width * (-0.25f + 1.5f * sweepFrac)
                    val band = this.size.width * 0.24f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0f),
                                Color.White.copy(alpha = if (interactiveTiltActive) 0.20f else 0.14f),
                                Color.White.copy(alpha = 0f)
                            ),
                            start = Offset(xCenter - band, 0f),
                            end = Offset(xCenter + band, this.size.height)
                        ),
                        blendMode = BlendMode.Plus
                    )
                }
            }
        }

        // 5. Small elegant bottom-right lock indicator on locked badges (preserves 100% badge clarity)
        if (showLockIndicator && !previewAuraOverride) {
            val pillSize = (size * 0.26f).coerceIn(15.dp, 30.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(pillSize)
                    .clip(CircleShape)
                    .background(Color(0xE60F172A))
                    .border(1.1.dp, material.primary.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color(0xFFF8FAFC),
                    modifier = Modifier.size(pillSize * 0.56f)
                )
            }
        }
    }
}

private fun DrawScope.drawHeroRingTicks(
    material: DisciplineBadgeMaterialColors,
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
            color = material.highlight.copy(alpha = if (i % 3 == 0) 0.42f else 0.18f),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = if (i % 3 == 0) 1.0f else 0.6f,
            cap = StrokeCap.Round
        )
    }
}
