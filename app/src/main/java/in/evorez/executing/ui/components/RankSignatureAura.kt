package `in`.evorez.executing.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ResolvedMotionPolicy
import `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
private data class AuraParticleSeed(
    val baseAngleDeg: Float,
    val orbitRadiusNorm: Float,
    val driftSpeed: Float,
    val phaseOffset: Float,
    val sizeNorm: Float,
    val useSecondaryColor: Boolean
)

/**
 * Precomputed, zero-allocation signature particle seeds per rank tier.
 */
private object RankAuraParticleSeeds {
    val emberSeeds = listOf(
        AuraParticleSeed(210f, 0.38f, 1.0f, 0.05f, 0.018f, false),
        AuraParticleSeed(245f, 0.42f, 1.2f, 0.22f, 0.014f, true),
        AuraParticleSeed(285f, 0.40f, 0.9f, 0.41f, 0.017f, false),
        AuraParticleSeed(320f, 0.37f, 1.1f, 0.63f, 0.015f, true),
        AuraParticleSeed(175f, 0.41f, 1.05f, 0.78f, 0.014f, false),
        AuraParticleSeed(25f,  0.39f, 1.15f, 0.90f, 0.016f, true)
    )

    val crystalSeeds = listOf(
        AuraParticleSeed(30f,  0.42f, 1.0f, 0.0f,  0.022f, false),
        AuraParticleSeed(90f,  0.44f, 0.8f, 0.18f, 0.017f, true),
        AuraParticleSeed(150f, 0.41f, 1.1f, 0.35f, 0.020f, false),
        AuraParticleSeed(210f, 0.43f, 0.9f, 0.52f, 0.018f, true),
        AuraParticleSeed(270f, 0.42f, 1.2f, 0.70f, 0.021f, false),
        AuraParticleSeed(330f, 0.40f, 0.85f, 0.86f, 0.016f, true)
    )

    val emeraldWispSeeds = listOf(
        AuraParticleSeed(200f, 0.39f, 1.1f, 0.02f, 0.020f, false),
        AuraParticleSeed(235f, 0.43f, 0.95f, 0.19f, 0.016f, true),
        AuraParticleSeed(270f, 0.45f, 1.25f, 0.36f, 0.022f, false),
        AuraParticleSeed(305f, 0.42f, 1.0f, 0.54f, 0.017f, true),
        AuraParticleSeed(340f, 0.39f, 1.15f, 0.72f, 0.019f, false),
        AuraParticleSeed(155f, 0.41f, 0.90f, 0.88f, 0.015f, true),
        AuraParticleSeed(25f,  0.41f, 1.05f, 0.47f, 0.016f, false)
    )

    val executorOrbitalSeeds = listOf(
        AuraParticleSeed(0f,   0.44f, 1.0f, 0.00f, 0.021f, false),
        AuraParticleSeed(45f,  0.46f, 1.0f, 0.12f, 0.015f, true),
        AuraParticleSeed(90f,  0.44f, 1.0f, 0.25f, 0.020f, false),
        AuraParticleSeed(135f, 0.47f, 1.0f, 0.37f, 0.014f, true),
        AuraParticleSeed(180f, 0.44f, 1.0f, 0.50f, 0.021f, false),
        AuraParticleSeed(225f, 0.46f, 1.0f, 0.62f, 0.015f, true),
        AuraParticleSeed(270f, 0.44f, 1.0f, 0.75f, 0.020f, false),
        AuraParticleSeed(315f, 0.47f, 1.0f, 0.87f, 0.016f, true)
    )

    val executorGlintAngles = floatArrayOf(38f, 142f, 218f, 322f)
}

fun rankLoreDescription(rank: DisciplineRank): String = when (rank) {
    DisciplineRank.UNRANKED ->
        "Complete 7 genuine qualifying days to forge your Initiate shield and begin your collection."
    DisciplineRank.INITIATE ->
        "Forged in brushed silver and titanium — proof that you stood firm through your first week of pure execution."
    DisciplineRank.DISCIPLINED ->
        "The molten copper eagle rises above hesitation, fueled by thirty days of relentless momentum."
    DisciplineRank.VANGUARD ->
        "Crossed ceremonial blades and electric sapphire precision mark sixty days on the front line."
    DisciplineRank.ELITE ->
        "Imperial 24k gold wings and a radiant diamond core honor ninety days of unyielding mastery."
    DisciplineRank.ASCENDANT ->
        "Iridescent amethyst wings lift you above routine — four full months of sustained transformation."
    DisciplineRank.SOVEREIGN ->
        "Crowned in mirror platinum and royal sapphire, commanding six months of sovereign self-rule."
    DisciplineRank.IMMORTAL ->
        "Reborn in emerald fire and gleaming platinum wings — two hundred forty days of unbroken spirit."
    DisciplineRank.THE_EXECUTOR ->
        "Twin golden dragons, obsidian-crimson armor, and a celestial halo — an entire year of pure discipline."
}

fun rankAuraTagline(rank: DisciplineRank): String = when (rank) {
    DisciplineRank.UNRANKED -> "Unforged Crest"
    DisciplineRank.INITIATE -> "Silver Breathing Aura"
    DisciplineRank.DISCIPLINED -> "Molten Ember Drift"
    DisciplineRank.VANGUARD -> "Electric Sapphire Pulse"
    DisciplineRank.ELITE -> "Radiant Solar Shimmer"
    DisciplineRank.ASCENDANT -> "Amethyst Crystal Mist"
    DisciplineRank.SOVEREIGN -> "Celestial Sapphire Orbit"
    DisciplineRank.IMMORTAL -> "Emerald Phoenix Flame"
    DisciplineRank.THE_EXECUTOR -> "Celestial Dragon Halo · Crimson Core"
}

/**
 * Reusable Signature Rank Aura renderer integrated with [ExecutingMotionPolicy].
 * - Locked badges without [previewAuraOverride]: static subtle ambient glow only (zero infinite loops).
 * - Compact badges (<= 48dp): static crisp aura only.
 * - Unlocked / previewed badges at Collection/Hero/Inspector tiers: rank-specific animated aura
 *   bounded by [ExecutingMotionPolicy], Reduced Motion, Lite Mode, Battery Saver, and Lifecycle.
 */
@Composable
internal fun RankSignatureAuraCanvas(
    rank: DisciplineRank,
    unlocked: Boolean,
    previewAuraOverride: Boolean,
    detailTier: BadgeDetailTier,
    showMaxAuraEffect: Boolean,
    motionPolicy: ResolvedMotionPolicy = ExecutingTheme.motionPolicy,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion,
    tiltOffset: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    if (rank == DisciplineRank.UNRANKED) return

    val isActiveAura = (unlocked || previewAuraOverride) &&
        (!rank.hasExclusiveAura || showMaxAuraEffect || previewAuraOverride)

    val animateAura = rememberLifecycleAnimationActive(
        enabled = isActiveAura &&
            detailTier != BadgeDetailTier.COMPACT &&
            !motionPolicy.isOff &&
            !motionPolicy.isTemporarilyThrottled,
        reduceMotion = reduceMotion || motionPolicy.isReduced,
        liteMode = liteMode,
        allowAmbientLoops = motionPolicy.allowAmbientLoops
    )

    val cycleMs = (14_000f * motionPolicy.durationScale.coerceIn(0.65f, 1.5f)).roundToInt().coerceAtLeast(8_000)
    val pulseMs = (2_800f * motionPolicy.durationScale.coerceIn(0.65f, 1.5f)).roundToInt().coerceAtLeast(1_600)

    val phase: Float
    val pulse: Float
    if (animateAura) {
        val transition = rememberInfiniteTransition(label = "rankSignatureAura_${rank.id}")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "auraCycle"
        )
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseMs, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraPulse"
        )
        phase = rot
        pulse = p
    } else {
        phase = 0.18f
        pulse = 0.62f
    }

    val allowParticles = animateAura && motionPolicy.allowParticles && detailTier >= BadgeDetailTier.COLLECTION
    val allowExpressive = animateAura && motionPolicy.allowExpressiveEffects && detailTier >= BadgeDetailTier.HERO
    val diamondPath = remember { Path() }
    val palette = DisciplineBadgePalette.colorsFor(rank)

    Canvas(modifier = modifier.fillMaxSize()) {
        val minDim = size.minDimension
        val radius = minDim * 0.50f
        val shiftedCenter = Offset(
            center.x + tiltOffset.x * minDim * 0.04f,
            center.y + tiltOffset.y * minDim * 0.04f
        )

        // Locked state: crisp static subtle ambient glow using full signature color (no dark muddiness)
        if (!isActiveAura) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = if (detailTier == BadgeDetailTier.COMPACT) 0.14f else 0.22f),
                        palette.auraGlow.copy(alpha = 0.08f),
                        palette.auraGlow.copy(alpha = 0f)
                    ),
                    center = shiftedCenter,
                    radius = radius * 0.96f
                ),
                radius = radius * 0.96f,
                center = shiftedCenter
            )
            return@Canvas
        }

        val pulseFactor = 0.72f + 0.28f * pulse
        when (rank) {
            DisciplineRank.UNRANKED -> Unit

            // I — INITIATE: Soft silver breathing glow
            DisciplineRank.INITIATE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE2E8F0).copy(alpha = 0.30f * pulseFactor),
                            Color(0xFF94A3B8).copy(alpha = 0.14f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
            }

            // II — DISCIPLINED: Warm molten copper & amber ember highlights + particles
            DisciplineRank.DISCIPLINED -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF59E0B).copy(alpha = 0.34f * pulseFactor),
                            Color(0xFFEA580C).copy(alpha = 0.14f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (allowParticles) {
                    drawDriftingParticles(
                        seeds = RankAuraParticleSeeds.emberSeeds,
                        center = shiftedCenter,
                        minDim = minDim,
                        phase = phase,
                        primaryColor = Color(0xFFFBBF24),
                        secondaryColor = Color(0xFFF97316),
                        upwardDrift = true,
                        maxCount = if (allowExpressive) 6 else 4
                    )
                }
            }

            // III — VANGUARD: Controlled electric-blue energy pulses
            DisciplineRank.VANGUARD -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.36f * pulseFactor),
                            Color(0xFF2563EB).copy(alpha = 0.16f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (animateAura && detailTier >= BadgeDetailTier.COLLECTION) {
                    val waveFrac = (phase * 2f) % 1f
                    val ringR = minDim * (0.30f + 0.17f * waveFrac)
                    val ringAlpha = (1f - waveFrac) * 0.42f
                    drawCircle(
                        color = Color(0xFF7DD3FC).copy(alpha = ringAlpha),
                        radius = ringR,
                        center = shiftedCenter,
                        style = Stroke(width = (minDim * 0.012f).coerceAtLeast(1.2f))
                    )
                }
            }

            // IV — ELITE: Radiant golden sunlight rays & subtle shimmer
            DisciplineRank.ELITE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEF08A).copy(alpha = 0.38f * pulseFactor),
                            Color(0xFFF59E0B).copy(alpha = 0.18f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (detailTier >= BadgeDetailTier.COLLECTION) {
                    val rayCount = if (detailTier >= BadgeDetailTier.HERO) 10 else 6
                    val rayRot = if (animateAura) phase * 360f * 0.35f else 15f
                    rotate(degrees = rayRot, pivot = shiftedCenter) {
                        for (i in 0 until rayCount) {
                            val deg = i * (360f / rayCount)
                            val rad = deg * (PI / 180.0)
                            val rIn = minDim * 0.28f
                            val rOut = minDim * 0.47f
                            drawLine(
                                color = Color(0xFFFEF08A).copy(alpha = 0.24f * pulseFactor),
                                start = Offset(
                                    shiftedCenter.x + (cos(rad) * rIn).toFloat(),
                                    shiftedCenter.y + (sin(rad) * rIn).toFloat()
                                ),
                                end = Offset(
                                    shiftedCenter.x + (cos(rad) * rOut).toFloat(),
                                    shiftedCenter.y + (sin(rad) * rOut).toFloat()
                                ),
                                strokeWidth = (minDim * 0.016f).coerceAtLeast(1.5f),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // V — ASCENDANT: Luminous violet/lavender energy & floating crystal fragments
            DisciplineRank.ASCENDANT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFC084FC).copy(alpha = 0.38f * pulseFactor),
                            Color(0xFF7E22CE).copy(alpha = 0.18f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (allowParticles) {
                    drawDiamondShards(
                        seeds = RankAuraParticleSeeds.crystalSeeds,
                        center = shiftedCenter,
                        minDim = minDim,
                        phase = phase,
                        primaryColor = Color(0xFFE9D5FF),
                        secondaryColor = Color(0xFFA855F7),
                        maxCount = if (allowExpressive) 6 else 4,
                        scratchPath = diamondPath
                    )
                }
            }

            // VI — SOVEREIGN: Royal blue & cyan celestial rotating orbit rings
            DisciplineRank.SOVEREIGN -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.34f * pulseFactor),
                            Color(0xFF1D4ED8).copy(alpha = 0.20f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (detailTier >= BadgeDetailTier.COLLECTION) {
                    val rotDeg = if (animateAura) phase * 360f else 18f
                    val ringR = minDim * 0.45f
                    val strokeW = (minDim * 0.014f).coerceAtLeast(1.5f)
                    val tl = Offset(shiftedCenter.x - ringR, shiftedCenter.y - ringR)
                    val sz = Size(ringR * 2f, ringR * 2f)
                    rotate(degrees = rotDeg, pivot = shiftedCenter) {
                        drawArc(Color(0xFF38BDF8).copy(alpha = 0.72f * pulseFactor), 0f, 82f, false, tl, sz, style = Stroke(strokeW, cap = StrokeCap.Round))
                        drawArc(Color(0xFF93C5FD).copy(alpha = 0.65f), 180f, 82f, false, tl, sz, style = Stroke(strokeW, cap = StrokeCap.Round))
                    }
                    rotate(degrees = -rotDeg * 0.65f, pivot = shiftedCenter) {
                        val innerR = minDim * 0.415f
                        val itl = Offset(shiftedCenter.x - innerR, shiftedCenter.y - innerR)
                        val isz = Size(innerR * 2f, innerR * 2f)
                        drawArc(Color(0xFFFBBF24).copy(alpha = 0.45f), 90f, 52f, false, itl, isz, style = Stroke(strokeW * 0.8f, cap = StrokeCap.Round))
                        drawArc(Color(0xFFFBBF24).copy(alpha = 0.45f), 270f, 52f, false, itl, isz, style = Stroke(strokeW * 0.8f, cap = StrokeCap.Round))
                    }
                }
            }

            // VII — IMMORTAL: Ethereal emerald flame wisps & rising green particles
            DisciplineRank.IMMORTAL -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF34D399).copy(alpha = 0.38f * pulseFactor),
                            Color(0xFF059669).copy(alpha = 0.20f * pulseFactor),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (allowParticles) {
                    drawDriftingParticles(
                        seeds = RankAuraParticleSeeds.emeraldWispSeeds,
                        center = shiftedCenter,
                        minDim = minDim,
                        phase = phase,
                        primaryColor = Color(0xFF6EE7B7),
                        secondaryColor = Color(0xFF10B981),
                        upwardDrift = true,
                        maxCount = if (allowExpressive) 7 else 4
                    )
                }
            }

            // VIII — THE EXECUTOR: Celestial golden halo, crimson core pulse, orbital particles & rare star glints
            DisciplineRank.THE_EXECUTOR -> {
                // Crimson core aura + outer celestial golden aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFEF4444).copy(alpha = 0.34f * pulseFactor),
                            Color(0xFFFBBF24).copy(alpha = 0.28f * pulseFactor),
                            Color(0xFF090B10).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = shiftedCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = shiftedCenter
                )
                if (detailTier >= BadgeDetailTier.COLLECTION) {
                    val rotDeg = if (animateAura) phase * 360f else 12f
                    val ringR = minDim * 0.46f
                    val strokeW = (minDim * 0.020f).coerceAtLeast(1.8f)
                    val tl = Offset(shiftedCenter.x - ringR, shiftedCenter.y - ringR)
                    val sz = Size(ringR * 2f, ringR * 2f)
                    rotate(degrees = rotDeg, pivot = shiftedCenter) {
                        drawArc(Color(0xFFFBBF24).copy(alpha = 0.88f * pulseFactor), 10f, 72f, false, tl, sz, style = Stroke(strokeW, cap = StrokeCap.Round))
                        drawArc(Color(0xFFFEF3C7).copy(alpha = 0.90f), 130f, 72f, false, tl, sz, style = Stroke(strokeW, cap = StrokeCap.Round))
                        drawArc(Color(0xFFEF4444).copy(alpha = 0.72f * pulseFactor), 250f, 72f, false, tl, sz, style = Stroke(strokeW, cap = StrokeCap.Round))
                    }
                }
                if (allowParticles) {
                    drawDriftingParticles(
                        seeds = RankAuraParticleSeeds.executorOrbitalSeeds,
                        center = shiftedCenter,
                        minDim = minDim,
                        phase = phase,
                        primaryColor = Color(0xFFFDE68A),
                        secondaryColor = Color(0xFFEF4444),
                        upwardDrift = false,
                        maxCount = if (allowExpressive) 8 else 5
                    )
                }
                if (allowExpressive) {
                    val glintCycle = (phase * 3f) % 1f
                    val glintAlpha = (1f - kotlin.math.abs(glintCycle * 2f - 1f)).coerceIn(0f, 1f) * 0.85f
                    RankAuraParticleSeeds.executorGlintAngles.forEachIndexed { idx, angle ->
                        val localAlpha = if ((idx + (phase * 4f).toInt()) % 2 == 0) glintAlpha else glintAlpha * 0.35f
                        val rad = (angle + phase * 35f) * (PI / 180.0)
                        val r = minDim * 0.41f
                        val gx = shiftedCenter.x + (cos(rad) * r).toFloat()
                        val gy = shiftedCenter.y + (sin(rad) * r).toFloat()
                        drawStarGlint(Offset(gx, gy), minDim * 0.032f, Color(0xFFFFFBEB).copy(alpha = localAlpha))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDriftingParticles(
    seeds: List<AuraParticleSeed>,
    center: Offset,
    minDim: Float,
    phase: Float,
    primaryColor: Color,
    secondaryColor: Color,
    upwardDrift: Boolean,
    maxCount: Int
) {
    val count = maxCount.coerceAtMost(seeds.size)
    for (i in 0 until count) {
        val s = seeds[i]
        val localP = (phase * s.driftSpeed + s.phaseOffset) % 1f
        val fade = sin(localP * PI).toFloat().coerceIn(0f, 1f)
        val angleRad = (s.baseAngleDeg + (if (upwardDrift) sin(localP * 2f * PI) * 8.0 else localP * 360.0)) * (PI / 180.0)
        val dist = minDim * (s.orbitRadiusNorm + (if (upwardDrift) localP * 0.08f else 0f))
        val yLift = if (upwardDrift) -localP * minDim * 0.12f else 0f
        val pos = Offset(
            center.x + (cos(angleRad) * dist).toFloat(),
            center.y + (sin(angleRad) * dist).toFloat() + yLift
        )
        drawCircle(
            color = (if (s.useSecondaryColor) secondaryColor else primaryColor).copy(alpha = fade * 0.82f),
            radius = (minDim * s.sizeNorm).coerceAtLeast(1.4f),
            center = pos
        )
    }
}

private fun DrawScope.drawDiamondShards(
    seeds: List<AuraParticleSeed>,
    center: Offset,
    minDim: Float,
    phase: Float,
    primaryColor: Color,
    secondaryColor: Color,
    maxCount: Int,
    scratchPath: Path
) {
    val count = maxCount.coerceAtMost(seeds.size)
    for (i in 0 until count) {
        val s = seeds[i]
        val localP = (phase * s.driftSpeed + s.phaseOffset) % 1f
        val fade = (0.35f + 0.65f * sin(localP * PI).toFloat()).coerceIn(0f, 1f)
        val angleRad = (s.baseAngleDeg + localP * 40f) * (PI / 180.0)
        val dist = minDim * (s.orbitRadiusNorm + sin(localP * 2f * PI).toFloat() * 0.025f)
        val cx = center.x + (cos(angleRad) * dist).toFloat()
        val cy = center.y + (sin(angleRad) * dist).toFloat()
        val r = (minDim * s.sizeNorm).coerceAtLeast(2f)
        scratchPath.reset()
        scratchPath.moveTo(cx, cy - r * 1.4f)
        scratchPath.lineTo(cx + r * 0.85f, cy)
        scratchPath.lineTo(cx, cy + r * 1.4f)
        scratchPath.lineTo(cx - r * 0.85f, cy)
        scratchPath.close()
        drawPath(
            path = scratchPath,
            color = (if (s.useSecondaryColor) secondaryColor else primaryColor).copy(alpha = fade * 0.85f)
        )
    }
}

private fun DrawScope.drawStarGlint(
    pos: Offset,
    radius: Float,
    color: Color
) {
    if (color.alpha <= 0.02f) return
    drawLine(
        color = color,
        start = Offset(pos.x - radius, pos.y),
        end = Offset(pos.x + radius, pos.y),
        strokeWidth = (radius * 0.26f).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(pos.x, pos.y - radius),
        end = Offset(pos.x, pos.y + radius),
        strokeWidth = (radius * 0.26f).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
}
