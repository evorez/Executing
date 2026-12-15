package com.evorez.executing.ui.rewards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PetCompanionCanvas(
    species: PetSpeciesId,
    stage: PetStage,
    colors: ExecutingColors,
    auraLevel: Float,
    activeAccessories: Set<PetAccessoryId>,
    premiumActive: Boolean,
    premiumUnlocks: Set<String>,
    controller: PetAnimationController? = null,
    silhouetteMode: Boolean = false,
    interactive: Boolean = false,
    showPlatform: Boolean = true,
    showScenicBackdrop: Boolean = true,
    preferCutout: Boolean = !showScenicBackdrop,
    onTapPet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = ExecutingTheme.reduceMotion
    val (resolvedAsset, bitmap) = rememberPetStageImage(
        species = species,
        stage = stage,
        preferCutout = preferCutout
    )

    val pathA = remember { Path() }
    val pathB = remember { Path() }
    val pathC = remember { Path() }

    val timeSec = if (reduceMotion) 0f else (controller?.timeSec ?: 0f)
    val breath = if (reduceMotion) 0f else (controller?.breathPhase ?: 0f)
    val hopDp = if (reduceMotion) 0f else (controller?.hopOffsetDp ?: 0f)
    val headLean = if (reduceMotion) 0f else (controller?.headLeanDeg ?: 0f)
    val swayX = if (reduceMotion) 0f else (controller?.danceSwayX ?: 0f)

    // Compose-only float & tap bounce
    val floatOffsetPx = if (reduceMotion || controller == null) 0f else sin(timeSec * 2.0f) * 4.5f
    val hopFraction = (-hopDp / 24f).coerceIn(0f, 1f)
    val tapSquashX = if (reduceMotion) 1f else 1f - hopFraction * 0.05f
    val tapSquashY = if (reduceMotion) 1f else 1f + hopFraction * 0.06f

    // TEMP: temporary stage scale difference while Young/Elite/Legendary use Baby still WebP fallback
    val tempStageScale = if (resolvedAsset.isBabyFallback) {
        when (stage) {
            PetStage.BABY -> 1.00f
            PetStage.YOUNG -> if (preferCutout) 1.05f else 1.04f // TEMP
            PetStage.ELITE -> if (preferCutout) 1.10f else 1.08f // TEMP
            PetStage.LEGENDARY -> if (preferCutout) 1.15f else 1.12f // TEMP
        }
    } else {
        1.00f
    }

    val speciesAccent = remember(species) { speciesParticleAccent(species) }
    val hasGoldenAura = premiumActive && PremiumConfig.V1_GOLDEN_AURA_ID in premiumUnlocks
    val hasStarfall = premiumActive && PremiumConfig.V1_SPECIAL_EFFECT_ID in premiumUnlocks
    val evolveProgress = if (!reduceMotion && controller?.animState == PetAnimState.EVOLVE) {
        controller.evolveProgress
    } else {
        -1f
    }

    val boxModifier = if (preferCutout) {
        modifier.petInteractiveGestures(interactive, controller, onTapPet)
    } else {
        modifier
            .clipToBounds()
            .petInteractiveGestures(interactive, controller, onTapPet)
    }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        // Layer 0: Aura glow (TEMP stage aura when using Baby fallback + Premium Golden Aura / Starfall)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val s = minOf(w, h) / 260f
            val cx = w * 0.5f
            val cy = h * 0.54f

            if (!silhouetteMode) {
                drawStageAndTempAuraLayer(
                    path = pathC,
                    cx = cx,
                    cy = cy,
                    s = s,
                    stage = stage,
                    isTempFallback = resolvedAsset.isBabyFallback,
                    auraLevel = auraLevel,
                    accent = speciesAccent,
                    isDark = colors.isDark,
                    hasGoldenAura = hasGoldenAura,
                    hasStarfall = hasStarfall,
                    timeSec = timeSec,
                    evolveProgress = evolveProgress
                )
            }
        }

        // Layer 1: Still WebP Pet Asset animated purely in Compose (breathing, float, tap bounce)
        if (bitmap != null) {
            val baseOverscan = if (preferCutout) 0.90f else 1.05f
            val scaleX = baseOverscan * tempStageScale * (1f - breath * 0.012f) * tapSquashX
            val scaleY = baseOverscan * tempStageScale * (1f + breath * 0.026f) * tapSquashY
            val silhouetteFilter = if (silhouetteMode) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else {
                null
            }

            Image(
                bitmap = bitmap,
                contentDescription = "${species.name.lowercase()} ${stage.label}",
                contentScale = if (preferCutout) ContentScale.Fit else ContentScale.Crop,
                colorFilter = silhouetteFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.scaleX = scaleX
                        this.scaleY = scaleY
                        translationX = swayX * 1.4f
                        translationY = (hopDp * 1.8f) + floatOffsetPx
                        rotationZ = headLean * 0.35f
                    }
            )
        }

        // Layer 2: Per-pet particles, TEMP stage crown/accessory overlay, Milestone reward overlays, & Evolution burst/confetti
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val s = minOf(w, h) / 260f
            val cx = w * 0.5f + swayX * s
            val gy = h * (if (preferCutout) 0.90f else 0.88f) + hopDp * s + floatOffsetPx * 0.35f
            val neckY = h * (if (preferCutout) 0.58f else 0.60f) + hopDp * s + floatOffsetPx * 0.35f
            val hx = cx
            val hy = h * (if (preferCutout) 0.36f else 0.38f) + hopDp * s + floatOffsetPx * 0.35f
            val goldAccent = Color(0xFFFFD859)

            // TEMP: temporary crown / crest overlay while Young/Elite/Legendary use Baby still WebP fallback
            if (resolvedAsset.isBabyFallback && !silhouetteMode) {
                drawTempStageCrownOverlay(
                    path = pathA,
                    hx = hx,
                    hy = hy,
                    s = s,
                    stage = stage,
                    accent = speciesAccent,
                    goldAccent = goldAccent,
                    headTiltDeg = headLean * 0.35f
                )
            }

            // Milestone reward overlays (Toy Ball, Golden Bell, Scarf, Golden Collar, Halo, Starlight Crown)
            if (!silhouetteMode && activeAccessories.isNotEmpty()) {
                drawSharedAccessoriesLayer(
                    path = pathA,
                    auxPath = pathB,
                    cx = cx,
                    gy = gy,
                    neckY = neckY,
                    hx = hx,
                    hy = hy,
                    headRy = 52f,
                    s = s,
                    stage = PetStage.BABY, // Do not auto-add TEMP collar from stage here; milestone accessories control exact overlay
                    headTiltDeg = headLean * 0.35f,
                    activeAccessories = activeAccessories,
                    accent = speciesAccent,
                    goldAccent = goldAccent,
                    hopFraction = hopFraction,
                    timeSec = timeSec,
                    haloExtraClearanceDp = 24f
                )
            }

            // Per-pet particle effect (respects reducedMotion)
            if (!reduceMotion && !silhouetteMode && controller != null) {
                drawSpeciesParticlesLayer(
                    path = pathC,
                    species = species,
                    w = w,
                    h = h,
                    s = s,
                    timeSec = timeSec,
                    accent = speciesAccent
                )
            }

            // Tap hearts / Task confetti / Reward gems / Evolution unlock glow burst + confetti (respects reducedMotion)
            if (!reduceMotion && !silhouetteMode && controller != null) {
                drawSharedEffectsLayer(
                    path = pathC,
                    cx = cx,
                    hy = hy,
                    headRy = 48f,
                    s = s,
                    controller = controller,
                    accent = speciesAccent,
                    gold = goldAccent
                )
            }
        }
    }
}

private fun speciesParticleAccent(species: PetSpeciesId): Color = when (species) {
    PetSpeciesId.PHOENIX -> Color(0xFFFF7A2F)
    PetSpeciesId.WOLF -> Color(0xFF38BDF8)
    PetSpeciesId.KITSUNE -> Color(0xFFFB7185)
    PetSpeciesId.PANDA -> Color(0xFF22C55E)
    PetSpeciesId.CAT -> Color(0xFFF59E0B)
    PetSpeciesId.DRAGON -> Color(0xFF10B981)
}

private fun DrawScope.drawStageAndTempAuraLayer(
    path: Path,
    cx: Float,
    cy: Float,
    s: Float,
    stage: PetStage,
    isTempFallback: Boolean,
    auraLevel: Float,
    accent: Color,
    isDark: Boolean,
    hasGoldenAura: Boolean,
    hasStarfall: Boolean,
    timeSec: Float,
    evolveProgress: Float
) {
    // TEMP: stage floor aura boost when Young/Elite/Legendary use Baby still WebP fallback
    val tempStageFloor = if (isTempFallback) {
        when (stage) {
            PetStage.BABY -> 0.08f
            PetStage.YOUNG -> 0.36f // TEMP
            PetStage.ELITE -> 0.65f // TEMP
            PetStage.LEGENDARY -> 0.96f // TEMP
        }
    } else {
        when (stage) {
            PetStage.BABY -> 0.06f
            PetStage.YOUNG -> 0.25f
            PetStage.ELITE -> 0.50f
            PetStage.LEGENDARY -> 0.85f
        }
    }

    val strength = maxOf(auraLevel, tempStageFloor).coerceIn(0f, 1.15f)
    val evolveBoost = if (evolveProgress >= 0f) sin(evolveProgress * PI.toFloat()) * 0.7f else 0f
    val totalStrength = (strength + evolveBoost).coerceIn(0f, 1.4f)

    if (totalStrength > 0.04f) {
        val radius = (86f + totalStrength * 48f) * s
        val baseGlowColor = if (hasGoldenAura || stage == PetStage.LEGENDARY) Color(0xFFFFD859) else accent
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseGlowColor.copy(alpha = (if (isDark) 0.42f else 0.28f) * totalStrength.coerceAtMost(1.1f)),
                    accent.copy(alpha = (if (isDark) 0.16f else 0.10f) * totalStrength.coerceAtMost(1.1f)),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
    }

    // TEMP: aura ring for Young/Elite/Legendary (or Golden Aura perk)
    if ((isTempFallback && stage != PetStage.BABY) || stage == PetStage.ELITE || stage == PetStage.LEGENDARY || hasGoldenAura) {
        val pulse = 1f + sin(timeSec * 2.6f) * 0.03f
        val ringR = (when (stage) {
            PetStage.BABY -> 86f
            PetStage.YOUNG -> 94f
            PetStage.ELITE -> 104f
            PetStage.LEGENDARY -> 114f
        }) * s * pulse
        val ringColor = if (hasGoldenAura || stage == PetStage.LEGENDARY) Color(0xFFFFD859) else accent
        drawCircle(
            color = ringColor.copy(alpha = if (isDark) 0.44f else 0.36f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = (if (stage == PetStage.LEGENDARY) 2.4f else 1.7f) * s)
        )
    }

    if (stage == PetStage.LEGENDARY || hasStarfall) {
        val count = if (hasStarfall) 8 else 6
        for (i in 0 until count) {
            val angle = (i / count.toFloat()) * PI.toFloat() * 2f + timeSec * 0.55f
            val dist = (86f + (i % 2) * 20f) * s
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist * 0.88f
            val r = (5.0f + (i % 2) * 2.2f) * s
            drawSharedFourPointStar(path, px, py, r, if (i % 2 == 0) Color(0xFFFFE066) else accent)
        }
    }
}

/**
 * TEMP: temporary stage crown / crest overlay while Young, Elite, and Legendary share the Baby still WebP asset.
 */
private fun DrawScope.drawTempStageCrownOverlay(
    path: Path,
    hx: Float,
    hy: Float,
    s: Float,
    stage: PetStage,
    accent: Color,
    goldAccent: Color,
    headTiltDeg: Float
) {
    if (stage == PetStage.BABY) return
    withTransform({
        rotate(degrees = headTiltDeg, pivot = Offset(hx, hy))
    }) {
        when (stage) {
            PetStage.BABY -> Unit
            PetStage.YOUNG -> {
                // TEMP: cute mini gem crest badge above forehead
                val cy = hy - 56f * s
                drawCircle(color = goldAccent.copy(alpha = 0.28f), radius = 13f * s, center = Offset(hx, cy))
                drawSharedFourPointStar(path, hx, cy, 9.5f * s, goldAccent)
                drawCircle(color = accent, radius = 3.2f * s, center = Offset(hx, cy))
            }
            PetStage.ELITE -> {
                // TEMP: silver-accent circlet crown
                val cy = hy - 58f * s
                val silver = Color(0xFFE2E8F0)
                path.reset()
                path.moveTo(hx - 18f * s, cy + 7f * s)
                path.lineTo(hx - 15f * s, cy - 5f * s)
                path.lineTo(hx - 7f * s, cy + 1f * s)
                path.lineTo(hx, cy - 11f * s)
                path.lineTo(hx + 7f * s, cy + 1f * s)
                path.lineTo(hx + 15f * s, cy - 5f * s)
                path.lineTo(hx + 18f * s, cy + 7f * s)
                path.close()
                drawPath(path, color = silver)
                drawPath(path, color = accent, style = Stroke(width = 1.6f * s, join = StrokeJoin.Round))
                drawCircle(color = accent, radius = 3.4f * s, center = Offset(hx, cy - 1f * s))
            }
            PetStage.LEGENDARY -> {
                // TEMP: ornate royal golden crown
                val cy = hy - 60f * s
                path.reset()
                path.moveTo(hx - 22f * s, cy + 8f * s)
                path.lineTo(hx - 24f * s, cy - 10f * s)
                path.lineTo(hx - 10f * s, cy - 1f * s)
                path.lineTo(hx, cy - 18f * s)
                path.lineTo(hx + 10f * s, cy - 1f * s)
                path.lineTo(hx + 24f * s, cy - 10f * s)
                path.lineTo(hx + 22f * s, cy + 8f * s)
                path.close()
                drawPath(path, color = goldAccent)
                drawPath(path, color = Color.White.copy(alpha = 0.72f), style = Stroke(width = 1.6f * s, join = StrokeJoin.Round))
                drawCircle(color = accent, radius = 4.2f * s, center = Offset(hx, cy - 3f * s))
                drawCircle(color = Color(0xFFFFF6C4), radius = 2.6f * s, center = Offset(hx - 12f * s, cy + 1f * s))
                drawCircle(color = Color(0xFFFFF6C4), radius = 2.6f * s, center = Offset(hx + 12f * s, cy + 1f * s))
            }
        }
    }
}

/**
 * Per-pet particle effect drawn purely in Compose:
 * - Phoenix: rising embers
 * - Wolf: falling snow
 * - Kitsune: drifting sakura petals
 * - Panda: floating bamboo leaves
 * - Cat: twinkling sparkles
 * - Dragon: rising emerald-gold sparks
 */
private fun DrawScope.drawSpeciesParticlesLayer(
    path: Path,
    species: PetSpeciesId,
    w: Float,
    h: Float,
    s: Float,
    timeSec: Float,
    accent: Color
) {
    val count = 10
    for (i in 0 until count) {
        val seed = i * 1.37f
        when (species) {
            PetSpeciesId.PHOENIX -> {
                // Rising glowing embers
                val p = ((timeSec * (0.32f + (i % 3) * 0.09f) + i * 0.11f) % 1f)
                val x = w * (0.15f + ((i * 0.17f) % 0.70f)) + sin(timeSec * 2.5f + seed) * 10f * s
                val y = h * (0.90f - p * 0.80f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.9f
                val r = (3.4f + (i % 3) * 1.4f) * s
                val col = if (i % 2 == 0) Color(0xFFFFB020) else Color(0xFFFF5A1F)
                drawCircle(color = col.copy(alpha = alpha * 0.35f), radius = r * 2.0f, center = Offset(x, y))
                drawCircle(color = Color(0xFFFFF3B0).copy(alpha = alpha), radius = r * 0.75f, center = Offset(x, y))
            }
            PetSpeciesId.WOLF -> {
                // Falling snow crystals
                val p = ((timeSec * (0.24f + (i % 3) * 0.06f) + i * 0.13f) % 1f)
                val x = w * (0.10f + ((i * 0.19f) % 0.80f)) + sin(timeSec * 1.6f + seed) * 12f * s
                val y = h * (0.06f + p * 0.86f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.88f
                val r = (3.2f + (i % 3) * 1.2f) * s
                val col = if (i % 3 == 0) Color(0xFFBAE6FD) else Color.White
                drawCircle(color = col.copy(alpha = alpha), radius = r, center = Offset(x, y))
                if (i % 2 == 0) {
                    drawSharedFourPointStar(path, x, y, r * 1.4f, col.copy(alpha = alpha * 0.7f))
                }
            }
            PetSpeciesId.KITSUNE -> {
                // Drifting sakura petals
                val p = ((timeSec * (0.22f + (i % 3) * 0.05f) + i * 0.12f) % 1f)
                val x = w * (0.12f + ((i * 0.18f) % 0.76f)) + sin(timeSec * 1.8f + seed) * 16f * s
                val y = h * (0.08f + p * 0.84f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.90f
                val r = (5.2f + (i % 2) * 1.8f) * s
                val rot = timeSec * 45f + i * 36f
                withTransform({ rotate(degrees = rot, pivot = Offset(x, y)) }) {
                    path.reset()
                    path.moveTo(x, y - r)
                    path.cubicTo(x + r * 0.8f, y - r * 0.3f, x + r * 0.6f, y + r * 0.8f, x, y + r)
                    path.cubicTo(x - r * 0.6f, y + r * 0.8f, x - r * 0.8f, y - r * 0.3f, x, y - r)
                    path.close()
                    val petalCol = if (i % 2 == 0) Color(0xFFFFB7C5) else Color(0xFFFF8FAB)
                    drawPath(path, color = petalCol.copy(alpha = alpha))
                }
            }
            PetSpeciesId.PANDA -> {
                // Floating bamboo leaves
                val p = ((timeSec * (0.21f + (i % 3) * 0.05f) + i * 0.14f) % 1f)
                val x = w * (0.12f + ((i * 0.19f) % 0.76f)) + cos(timeSec * 1.5f + seed) * 15f * s
                val y = h * (0.08f + p * 0.84f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.86f
                val r = (6.0f + (i % 2) * 2.0f) * s
                val rot = sin(timeSec * 1.8f + seed) * 35f + i * 25f
                withTransform({ rotate(degrees = rot, pivot = Offset(x, y)) }) {
                    path.reset()
                    path.moveTo(x - r, y)
                    path.quadraticTo(x, y - r * 0.65f, x + r, y)
                    path.quadraticTo(x, y + r * 0.65f, x - r, y)
                    path.close()
                    val leafCol = if (i % 2 == 0) Color(0xFF4ADE80) else Color(0xFF16A34A)
                    drawPath(path, color = leafCol.copy(alpha = alpha))
                }
            }
            PetSpeciesId.CAT -> {
                // Twinkling sparkles
                val phase = (timeSec * 1.7f + seed) % (PI.toFloat() * 2f)
                val twinkle = ((sin(phase) + 1f) * 0.5f).coerceIn(0.1f, 1f)
                val x = w * (0.14f + ((i * 0.19f) % 0.72f))
                val y = h * (0.14f + ((i * 0.23f) % 0.68f)) + sin(timeSec * 1.4f + seed) * 5f * s
                val r = (4.5f + twinkle * 4.5f) * s
                val col = if (i % 2 == 0) Color(0xFFFFE58F) else Color(0xFFFFFFFF)
                drawSharedFourPointStar(path, x, y, r, col.copy(alpha = twinkle * 0.92f))
            }
            PetSpeciesId.DRAGON -> {
                // Rising emerald-gold sparks
                val p = ((timeSec * (0.36f + (i % 3) * 0.10f) + i * 0.11f) % 1f)
                val x = w * (0.14f + ((i * 0.17f) % 0.72f)) + sin(timeSec * 3.4f + seed) * 9f * s
                val y = h * (0.88f - p * 0.78f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.92f
                val r = (4.2f + (i % 2) * 1.6f) * s
                val col = if (i % 2 == 0) Color(0xFF34D399) else Color(0xFFFBBF24)
                drawSharedDiamondPolygon(path, x, y, r, col.copy(alpha = alpha), timeSec * 120f + i * 30f)
            }
        }
    }
}

internal fun Modifier.petInteractiveGestures(
    interactive: Boolean,
    controller: PetAnimationController?,
    onTapPet: (() -> Unit)?
): Modifier {
    if (!interactive || controller == null) return this
    return this
        .pointerInput(controller) {
            detectTapGestures(
                onTap = {
                    if (controller.animState == PetAnimState.EVOLVE) {
                        controller.skipEvolution()
                    } else {
                        controller.triggerTap()
                        onTapPet?.invoke()
                    }
                }
            )
        }
        .pointerInput(controller) {
            detectDragGestures(
                onDragStart = { start ->
                    val nx = ((start.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f
                    val ny = ((start.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f
                    if (abs(nx) < 0.45f && abs(ny) < 0.48f) {
                        controller.beginOrUpdateStroke(Offset(nx, ny))
                    } else {
                        controller.beginOrUpdateDrag(Offset(nx, ny))
                    }
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val pos = change.position
                    val nx = ((pos.x / size.width.coerceAtLeast(1)) - 0.5f) * 2f
                    val ny = ((pos.y / size.height.coerceAtLeast(1)) - 0.5f) * 2f
                    if (abs(nx) < 0.46f && abs(ny) < 0.50f && abs(dragAmount.x) > 1.2f) {
                        controller.beginOrUpdateStroke(Offset(nx, ny))
                    } else {
                        controller.beginOrUpdateDrag(Offset(nx, ny))
                    }
                },
                onDragEnd = { controller.endPointerInteraction() },
                onDragCancel = { controller.endPointerInteraction() }
            )
        }
}

internal fun DrawScope.drawSharedAccessoriesLayer(
    path: Path,
    auxPath: Path,
    cx: Float,
    gy: Float,
    neckY: Float,
    hx: Float,
    hy: Float,
    headRy: Float,
    s: Float,
    stage: PetStage,
    headTiltDeg: Float,
    activeAccessories: Set<PetAccessoryId>,
    accent: Color,
    goldAccent: Color,
    hopFraction: Float,
    timeSec: Float,
    customCollarColor: Color? = null,
    haloExtraClearanceDp: Float = 24f
) {
    if (PetAccessoryId.TOY_BALL in activeAccessories) {
        val bx = cx - 54f * s
        val bounce = -hopFraction * 10f * s
        val by = gy - 11f * s + bounce
        val br = 13.5f * s
        drawOval(
            color = Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(bx - br * 0.9f, gy - 4f * s),
            size = Size(br * 1.8f, br * 0.65f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.6f), accent, accent.copy(alpha = 0.7f)),
                center = Offset(bx - br * 0.35f, by - br * 0.35f),
                radius = br * 1.6f
            ),
            radius = br,
            center = Offset(bx, by)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = br * 0.28f,
            center = Offset(bx - br * 0.34f, by - br * 0.36f)
        )
    }

    if (PetAccessoryId.SCARF in activeAccessories) {
        val wave = sin(timeSec * 2.4f) * 3.5f * s
        path.reset()
        path.moveTo(cx - 20f * s, neckY + 4f * s)
        path.cubicTo(
            cx - 44f * s, neckY + 10f * s + wave,
            cx - 56f * s, neckY + 28f * s,
            cx - 48f * s, neckY + 46f * s + wave
        )
        path.lineTo(cx - 33f * s, neckY + 40f * s + wave)
        path.cubicTo(
            cx - 36f * s, neckY + 26f * s,
            cx - 26f * s, neckY + 16f * s,
            cx - 12f * s, neckY + 12f * s
        )
        path.close()
        drawPath(path, color = accent)

        path.reset()
        path.moveTo(cx - 30f * s, neckY - 3f * s)
        path.quadraticTo(cx, neckY + 14f * s, cx + 30f * s, neckY - 3f * s)
        path.quadraticTo(cx + 31f * s, neckY + 9f * s, cx, neckY + 18f * s)
        path.quadraticTo(cx - 31f * s, neckY + 9f * s, cx - 30f * s, neckY - 3f * s)
        path.close()
        drawPath(path, color = accent.copy(alpha = 0.94f))
    }

    val showGoldenCollar = PetAccessoryId.GOLDEN_COLLAR in activeAccessories
    val showBell = PetAccessoryId.BELL in activeAccessories
    if (showGoldenCollar || showBell || stage == PetStage.YOUNG) {
        val collarColor = when {
            showGoldenCollar -> goldAccent
            customCollarColor != null -> customCollarColor
            else -> accent
        }
        val collarWidth = (if (showGoldenCollar) 7.6f else 6.2f) * s
        val cHalfW = 24f * s
        path.reset()
        path.moveTo(cx - cHalfW, neckY - 2f * s)
        path.quadraticTo(cx, neckY + 11f * s, cx + cHalfW, neckY - 2f * s)
        drawPath(path, color = collarColor, style = Stroke(width = collarWidth, cap = StrokeCap.Round))
        drawPath(path, color = Color.White.copy(alpha = 0.35f), style = Stroke(width = 1.4f * s, cap = StrokeCap.Round))

        if (showBell) {
            val bellCenter = Offset(cx, neckY + 12f * s)
            drawCircle(color = Color(0xFFC98A1A), radius = 8.4f * s, center = bellCenter)
            drawCircle(color = Color(0xFFFFD65A), radius = 7.2f * s, center = bellCenter.copy(y = bellCenter.y - 1f * s))
            drawCircle(color = Color(0xFFFFF6C4), radius = 2.5f * s, center = Offset(bellCenter.x - 2.4f * s, bellCenter.y - 2.8f * s))
            drawCircle(color = Color(0xFF6E4506), radius = 1.8f * s, center = bellCenter.copy(y = bellCenter.y + 3.0f * s))
        } else if (showGoldenCollar) {
            val gemCenter = Offset(cx, neckY + 12f * s)
            drawCircle(color = Color(0xFFFFE078), radius = 7.8f * s, center = gemCenter)
            auxPath.reset()
            auxPath.moveTo(gemCenter.x, gemCenter.y - 5.8f * s)
            auxPath.lineTo(gemCenter.x + 4.6f * s, gemCenter.y)
            auxPath.lineTo(gemCenter.x, gemCenter.y + 5.8f * s)
            auxPath.lineTo(gemCenter.x - 4.6f * s, gemCenter.y)
            auxPath.close()
            drawPath(auxPath, color = accent)
        }
    }

    withTransform({
        rotate(degrees = headTiltDeg, pivot = Offset(hx, hy))
    }) {
        if (PetAccessoryId.STARLIGHT_CROWN in activeAccessories) {
            val cyCrown = hy - headRy * s - 10f * s
            path.reset()
            path.moveTo(hx - 16f * s, cyCrown + 6f * s)
            path.lineTo(hx - 18f * s, cyCrown - 8f * s)
            path.lineTo(hx - 7f * s, cyCrown)
            path.lineTo(hx, cyCrown - 16f * s)
            path.lineTo(hx + 7f * s, cyCrown)
            path.lineTo(hx + 18f * s, cyCrown - 8f * s)
            path.lineTo(hx + 16f * s, cyCrown + 6f * s)
            path.close()
            drawPath(path, color = goldAccent)
            drawPath(path, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))
            drawCircle(color = accent, radius = 3.2f * s, center = Offset(hx, cyCrown - 2f * s))
        }

        if (PetAccessoryId.HALO in activeAccessories) {
            val hover = sin(timeSec * 2.2f) * 3f * s
            val haloY = hy - headRy * s - haloExtraClearanceDp * s + hover
            drawOval(
                color = goldAccent.copy(alpha = 0.34f),
                topLeft = Offset(hx - 36f * s, haloY - 9.5f * s),
                size = Size(72f * s, 19f * s),
                style = Stroke(width = 6.8f * s)
            )
            drawOval(
                color = Color(0xFFFFE066),
                topLeft = Offset(hx - 36f * s, haloY - 9.5f * s),
                size = Size(72f * s, 19f * s),
                style = Stroke(width = 3.4f * s)
            )
        }
    }
}

internal fun DrawScope.drawSharedEffectsLayer(
    path: Path,
    cx: Float,
    hy: Float,
    headRy: Float,
    s: Float,
    controller: PetAnimationController,
    accent: Color,
    gold: Color
) {
    if (controller.sleepyMix > 0.45f || controller.curlSleepMix > 0.55f) {
        val zBaseX = cx + 48f * s
        val zBaseY = hy - headRy * 0.7f * s
        for (i in 0..2) {
            val phase = ((controller.timeSec * 0.55f + i * 0.33f) % 1f)
            val zx = zBaseX + i * 10f * s + sin(phase * PI.toFloat()) * 6f * s
            val zy = zBaseY - phase * 36f * s
            val alpha = (1f - phase).coerceIn(0f, 1f) * 0.75f
            val sz = (7f + i * 2f) * s
            path.reset()
            path.moveTo(zx - sz * 0.5f, zy - sz * 0.5f)
            path.lineTo(zx + sz * 0.5f, zy - sz * 0.5f)
            path.lineTo(zx - sz * 0.5f, zy + sz * 0.5f)
            path.lineTo(zx + sz * 0.5f, zy + sz * 0.5f)
            drawPath(path, color = accent.copy(alpha = alpha), style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    val p = controller.burstProgress
    when (controller.burstKind) {
        PetBurstKind.NONE -> Unit
        PetBurstKind.HEARTS -> {
            val alpha = (1f - p).coerceIn(0f, 1f)
            for (i in 0..4) {
                val angle = -PI.toFloat() * 0.85f + (i / 4f) * PI.toFloat() * 0.7f
                val dist = (28f + p * 74f) * s
                val px = cx + cos(angle) * dist * 0.85f
                val py = (hy - 30f * s) + sin(angle) * dist - p * 26f * s
                drawSharedHeartShape(path, px, py, (7.5f + (i % 2) * 2.5f) * s, Color(0xFFFF6B9D).copy(alpha = alpha))
            }
        }
        PetBurstKind.CONFETTI -> {
            val alpha = (1f - p * 0.9f).coerceIn(0f, 1f)
            val palette = listOf(accent, gold, Color(0xFF34D399), Color(0xFFFF6B9D))
            for (i in 0..15) {
                val angle = (i / 16f) * PI.toFloat() * 2f + controller.burstSeed * 0.4f
                val dist = (20f + p * 125f) * s
                val px = cx + cos(angle) * dist
                val py = (hy - 10f * s) + sin(angle) * dist * 0.72f + p * p * 38f * s
                drawSharedDiamondPolygon(path, px, py, 6.5f * s, palette[i % palette.size].copy(alpha = alpha), angle * 45f)
            }
        }
        PetBurstKind.GEMS -> {
            val alpha = (1f - p * 0.85f).coerceIn(0f, 1f)
            for (i in 0..9) {
                val angle = (i / 10f) * PI.toFloat() * 2f
                val dist = (24f + p * 112f) * s
                val px = cx + cos(angle) * dist
                val py = (hy - 12f * s) + sin(angle) * dist * 0.8f
                val col = if (i % 2 == 0) accent else gold
                drawSharedDiamondPolygon(path, px, py, (8f + (i % 3) * 2f) * s, col.copy(alpha = alpha), p * 90f)
            }
        }
        PetBurstKind.EVOLVE_PRISM -> {
            // Evolution unlock: radial glow burst + colorful confetti
            val glowAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val burstR = (45f + p * 125f) * s
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(gold.copy(alpha = glowAlpha * 0.65f), accent.copy(alpha = glowAlpha * 0.25f), Color.Transparent),
                    center = Offset(cx, hy + 10f * s),
                    radius = burstR
                ),
                radius = burstR,
                center = Offset(cx, hy + 10f * s)
            )
            val confettiPalette = listOf(accent, gold, Color(0xFF34D399), Color(0xFFFF6B9D), Color(0xFF38BDF8))
            for (i in 0..17) {
                val angle = (i / 18f) * PI.toFloat() * 2f + p * 3.2f
                val radius = (22f + p * 130f) * s
                val px = cx + cos(angle) * radius
                val py = (hy + 10f * s) + sin(angle) * radius * 0.82f + p * p * 26f * s
                if (i % 3 == 0) {
                    drawSharedFourPointStar(path, px, py, 7.5f * s, confettiPalette[i % confettiPalette.size].copy(alpha = glowAlpha))
                } else {
                    drawSharedDiamondPolygon(path, px, py, 6.2f * s, confettiPalette[i % confettiPalette.size].copy(alpha = glowAlpha), angle * 55f)
                }
            }
        }
    }
}

internal fun DrawScope.drawSharedFourPointStar(path: Path, x: Float, y: Float, r: Float, color: Color) {
    path.reset()
    path.moveTo(x, y - r)
    path.quadraticTo(x + r * 0.22f, y - r * 0.22f, x + r, y)
    path.quadraticTo(x + r * 0.22f, y + r * 0.22f, x, y + r)
    path.quadraticTo(x - r * 0.22f, y + r * 0.22f, x - r, y)
    path.quadraticTo(x - r * 0.22f, y - r * 0.22f, x, y - r)
    path.close()
    drawPath(path, color = color)
}

internal fun DrawScope.drawSharedDiamondPolygon(path: Path, x: Float, y: Float, r: Float, color: Color, rotDeg: Float) {
    withTransform({
        rotate(degrees = rotDeg, pivot = Offset(x, y))
    }) {
        path.reset()
        path.moveTo(x, y - r)
        path.lineTo(x + r * 0.68f, y)
        path.lineTo(x, y + r)
        path.lineTo(x - r * 0.68f, y)
        path.close()
        drawPath(path, color = color)
    }
}

internal fun DrawScope.drawSharedHeartShape(path: Path, x: Float, y: Float, r: Float, color: Color) {
    path.reset()
    path.moveTo(x, y + r * 0.6f)
    path.cubicTo(x - r * 1.15f, y - r * 0.1f, x - r * 0.65f, y - r * 0.95f, x, y - r * 0.35f)
    path.cubicTo(x + r * 0.65f, y - r * 0.95f, x + r * 1.15f, y - r * 0.1f, x, y + r * 0.6f)
    path.close()
    drawPath(path, color = color)
}
