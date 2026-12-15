package com.evorez.executing.ui.rewards

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage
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
    onTapPet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = ExecutingTheme.reduceMotion
    val containerModifier = if (showScenicBackdrop) {
        modifier.clipToBounds()
    } else {
        modifier
    }

    Box(modifier = containerModifier) {
        // Layer 0: Completely decoupled scenic background layer (only shown when explicitly requested)
        if (showScenicBackdrop && !silhouetteMode) {
            PetScenicBackdropLayer(
                species = species,
                isDark = colors.isDark,
                timeSec = if (reduceMotion) 0f else (controller?.timeSec ?: 0f),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 1: Pure real-time procedural UE5-style 3D pet canvas (zero background inside pet renderers)
        when (species) {
            PetSpeciesId.CAT -> PetCatCanvas(
                stage = stage,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                premiumActive = premiumActive,
                premiumUnlocks = premiumUnlocks,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                showPlatform = showPlatform,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
            PetSpeciesId.KITSUNE -> PetKitsuneCanvas(
                stage = stage,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                premiumActive = premiumActive,
                premiumUnlocks = premiumUnlocks,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                showPlatform = showPlatform,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
            PetSpeciesId.PANDA -> PetPandaCanvas(
                stage = stage,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                premiumActive = premiumActive,
                premiumUnlocks = premiumUnlocks,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                showPlatform = showPlatform,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
            PetSpeciesId.WOLF -> PetWolfCanvas(
                stage = stage,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                premiumActive = premiumActive,
                premiumUnlocks = premiumUnlocks,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                showPlatform = showPlatform,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
            PetSpeciesId.PHOENIX -> PetPhoenixCanvas(
                stage = stage,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                premiumActive = premiumActive,
                premiumUnlocks = premiumUnlocks,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                showPlatform = showPlatform,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
            PetSpeciesId.DRAGON -> PetDragonCanvas(
                stage = stage,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                premiumActive = premiumActive,
                premiumUnlocks = premiumUnlocks,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                showPlatform = showPlatform,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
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

// ============================================================================
// UE5 PBR-Style 3D Lighting, Contact AO, Glassy Eyes & Studio Plinth Helpers
// ============================================================================

internal fun DrawScope.drawUE5ContactShadow(
    cx: Float,
    gy: Float,
    rx: Float,
    ry: Float,
    hopFraction: Float = 0f,
    intensity: Float = 1f
) {
    val scale = (1f - hopFraction * 0.45f).coerceIn(0.42f, 1f)
    val alphaMul = (1f - hopFraction * 0.55f).coerceIn(0.25f, 1f) * intensity
    // Wide ambient penumbra
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.34f * alphaMul), Color.Transparent),
            center = Offset(cx, gy),
            radius = rx * 1.35f * scale
        ),
        topLeft = Offset(cx - rx * 1.35f * scale, gy - ry * 1.15f * scale),
        size = Size(rx * 2.7f * scale, ry * 2.3f * scale)
    )
    // Tight core contact AO
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.56f * alphaMul), Color.Black.copy(alpha = 0.16f * alphaMul), Color.Transparent),
            center = Offset(cx, gy),
            radius = rx * 0.78f * scale
        ),
        topLeft = Offset(cx - rx * 0.78f * scale, gy - ry * 0.56f * scale),
        size = Size(rx * 1.56f * scale, ry * 1.12f * scale)
    )
}

internal fun DrawScope.drawUE5SoftRim(
    path: Path,
    rimColor: Color,
    s: Float,
    widthDp: Float = 2.8f,
    alpha: Float = 0.34f
) {
    // Atmospheric outer Fresnel bloom + crisp inner rim specular
    drawPath(
        path = path,
        color = rimColor.copy(alpha = alpha * 0.42f),
        style = Stroke(width = widthDp * 2.1f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = rimColor.copy(alpha = alpha),
        style = Stroke(width = widthDp * 0.85f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

internal fun DrawScope.drawUE5FurTuft(
    path: Path,
    baseX: Float,
    baseY: Float,
    tipX: Float,
    tipY: Float,
    width: Float,
    lightColor: Color,
    shadowColor: Color
) {
    val dx = tipX - baseX
    val dy = tipY - baseY
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    path.reset()
    path.moveTo(baseX - nx * width * 0.5f, baseY - ny * width * 0.5f)
    path.quadraticTo(
        (baseX + tipX) * 0.5f - nx * width * 0.25f,
        (baseY + tipY) * 0.5f - ny * width * 0.25f,
        tipX,
        tipY
    )
    path.quadraticTo(
        (baseX + tipX) * 0.5f + nx * width * 0.25f,
        (baseY + tipY) * 0.5f + ny * width * 0.25f,
        baseX + nx * width * 0.5f,
        baseY + ny * width * 0.5f
    )
    path.close()
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(shadowColor, lightColor),
            start = Offset(baseX, baseY),
            end = Offset(tipX, tipY)
        )
    )
}

/**
 * Raytraced UE5-style 3D glossy eye with recessed socket AO, upper eyelid shadow,
 * multi-stop radial iris caustics, radial iris fibers, softbox studio reflection & dual catchlights.
 */
internal fun DrawScope.drawUE5Eye(
    path: Path,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    s: Float,
    irisTop: Color,
    irisMid: Color,
    irisGlow: Color,
    eyeOpenness: Float,
    happyMix: Float,
    sleepyMix: Float,
    curlSleep: Float,
    lookOffset: Offset,
    lashSide: Float = 0f,
    slitPupil: Boolean = false,
    eyelidColor: Color = Color(0xFF281915)
) {
    val closed = curlSleep > 0.65f || eyeOpenness < 0.14f
    if (happyMix > 0.45f) {
        // Warm shaded happy arch with soft socket shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(eyelidColor.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx, cy),
                radius = rx * 1.25f
            ),
            topLeft = Offset(cx - rx * 1.25f, cy - ry * 0.8f),
            size = Size(rx * 2.5f, ry * 1.6f)
        )
        path.reset()
        path.moveTo(cx - rx * 0.92f, cy + ry * 0.14f)
        path.quadraticTo(cx, cy - ry * 0.72f, cx + rx * 0.92f, cy + ry * 0.14f)
        drawPath(path, eyelidColor, style = Stroke(width = 3.2f * s, cap = StrokeCap.Round))
        return
    }
    if (closed) {
        path.reset()
        path.moveTo(cx - rx * 0.88f, cy + ry * 0.08f)
        path.quadraticTo(cx, cy + ry * 0.38f, cx + rx * 0.88f, cy + ry * 0.08f)
        drawPath(path, eyelidColor, style = Stroke(width = 2.8f * s, cap = StrokeCap.Round))
        return
    }

    val open = (eyeOpenness * (1f - sleepyMix * 0.45f)).coerceIn(0.22f, 1f)
    val effRy = ry * open

    // 1. Soft recessed orbital socket AO
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF1A0F0A).copy(alpha = 0.34f), Color(0xFF1A0F0A).copy(alpha = 0.10f), Color.Transparent),
            center = Offset(cx, cy + 1.2f * s),
            radius = maxOf(rx, effRy) * 1.38f
        ),
        topLeft = Offset(cx - rx * 1.38f, cy - effRy * 1.32f),
        size = Size(rx * 2.76f, effRy * 2.74f)
    )

    // 2. Curved 3D Sclera Sphere
    path.reset()
    path.addOval(androidx.compose.ui.geometry.Rect(cx - rx, cy - effRy, cx + rx, cy + effRy))

    clipPath(path) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3F5FA), Color(0xFFC8D0DE)),
                center = Offset(cx - rx * 0.16f, cy - effRy * 0.14f),
                radius = maxOf(rx, effRy) * 1.25f
            ),
            topLeft = Offset(cx - rx, cy - effRy),
            size = Size(rx * 2f, effRy * 2f)
        )

        val lx = (lookOffset.x * rx * 0.18f).coerceIn(-rx * 0.24f, rx * 0.24f)
        val ly = (lookOffset.y * effRy * 0.16f).coerceIn(-effRy * 0.20f, effRy * 0.20f)
        val ix = cx + lx
        val iy = cy + ly
        val irx = rx * 0.82f
        val iry = effRy * 0.84f

        // 3. Limbal outer shadow ring + Deep Iris Bowl
        drawOval(
            color = Color(0xFF0A0708),
            topLeft = Offset(ix - irx * 1.04f, iy - iry * 1.04f),
            size = Size(irx * 2.08f, iry * 2.08f)
        )
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(irisTop, irisMid, irisGlow),
                startY = iy - iry,
                endY = iy + iry
            ),
            topLeft = Offset(ix - irx, iy - iry),
            size = Size(irx * 2f, iry * 2f)
        )

        // Subsurface caustic crescent in lower iris
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(irisGlow.copy(alpha = 0.72f), Color.Transparent),
                center = Offset(ix + irx * 0.08f, iy + iry * 0.56f),
                radius = irx * 0.78f
            ),
            topLeft = Offset(ix - irx * 0.72f, iy),
            size = Size(irx * 1.44f, iry * 1.04f)
        )

        // Fine radial iris fibers
        val fiberCount = 14
        for (i in 0 until fiberCount) {
            val ang = (i / fiberCount.toFloat()) * PI.toFloat() * 2f
            val rIn = irx * 0.42f
            val rOut = irx * 0.92f
            drawLine(
                color = irisGlow.copy(alpha = if (i % 2 == 0) 0.24f else 0.12f),
                start = Offset(ix + cos(ang) * rIn, iy + sin(ang) * rIn * (iry / irx)),
                end = Offset(ix + cos(ang) * rOut, iy + sin(ang) * rOut * (iry / irx)),
                strokeWidth = 0.75f * s
            )
        }

        // 4. Deep Glossy Pupil
        val px = if (slitPupil) irx * 0.46f else irx * 0.58f
        val py = iry * 0.62f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF030305), Color(0xFF100C12)),
                center = Offset(ix, iy),
                radius = maxOf(px, py)
            ),
            topLeft = Offset(ix - px, iy - py),
            size = Size(px * 2f, py * 2f)
        )

        // 5. Upper eyelid overhang shadow inside cornea
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0B070A).copy(alpha = 0.56f), Color.Transparent),
                startY = cy - effRy,
                endY = cy - effRy * 0.15f
            ),
            topLeft = Offset(cx - rx, cy - effRy),
            size = Size(rx * 2f, effRy * 0.90f)
        )

        // 6. Raytraced Cornea Speculars (Softbox reflection + primary + bounce catchlight + tearline)
        withTransform({
            rotate(degrees = -24f, pivot = Offset(ix - irx * 0.36f, iy - iry * 0.34f))
        }) {
            drawOval(
                color = Color.White.copy(alpha = 0.34f),
                topLeft = Offset(ix - irx * 0.64f, iy - iry * 0.58f),
                size = Size(irx * 0.54f, iry * 0.34f)
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.96f),
            radius = minOf(rx, effRy) * 0.23f,
            center = Offset(ix - irx * 0.36f, iy - iry * 0.38f)
        )
        drawCircle(
            color = Color(0xFFFFF7E6).copy(alpha = 0.72f),
            radius = minOf(rx, effRy) * 0.11f,
            center = Offset(ix + irx * 0.34f, iy + iry * 0.36f)
        )
        // Lower tearline moisture glint
        drawArc(
            color = Color.White.copy(alpha = 0.32f),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(cx - rx * 0.78f, cy - effRy * 0.55f),
            size = Size(rx * 1.56f, effRy * 1.46f),
            style = Stroke(width = 1.1f * s, cap = StrokeCap.Round)
        )
    }

    // Soft upper eyelid crease (no heavy black cartoon circle)
    drawArc(
        color = eyelidColor.copy(alpha = 0.86f),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - rx * 1.03f, cy - effRy * 1.04f),
        size = Size(rx * 2.06f, effRy * 2.08f),
        style = Stroke(width = 2.0f * s, cap = StrokeCap.Round)
    )
    if (lashSide != 0f) {
        val lxEnd = cx + lashSide * rx * 1.16f
        val lyEnd = cy - effRy * 0.52f
        drawLine(
            color = eyelidColor.copy(alpha = 0.85f),
            start = Offset(cx + lashSide * rx * 0.88f, cy - effRy * 0.30f),
            end = Offset(lxEnd, lyEnd),
            strokeWidth = 1.9f * s,
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawUE5WetNose(
    path: Path,
    nx: Float,
    ny: Float,
    halfW: Float,
    height: Float,
    s: Float,
    topColor: Color,
    midColor: Color,
    shadowColor: Color
) {
    // Soft ambient shadow below nose
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(nx, ny + height * 0.55f),
            radius = halfW * 1.1f
        ),
        topLeft = Offset(nx - halfW * 1.1f, ny + height * 0.1f),
        size = Size(halfW * 2.2f, height * 1.1f)
    )
    path.reset()
    path.moveTo(nx - halfW, ny - height * 0.28f)
    path.quadraticTo(nx, ny - height * 0.60f, nx + halfW, ny - height * 0.28f)
    path.cubicTo(nx + halfW * 1.06f, ny + height * 0.18f, nx + halfW * 0.42f, ny + height * 0.62f, nx, ny + height * 0.65f)
    path.cubicTo(nx - halfW * 0.42f, ny + height * 0.62f, nx - halfW * 1.06f, ny + height * 0.18f, nx - halfW, ny - height * 0.28f)
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(topColor, midColor, shadowColor),
            center = Offset(nx - halfW * 0.15f, ny - height * 0.20f),
            radius = halfW * 1.45f
        )
    )
    // Wet nose specular bridge
    drawOval(
        color = Color.White.copy(alpha = 0.68f),
        topLeft = Offset(nx - halfW * 0.44f, ny - height * 0.34f),
        size = Size(halfW * 0.62f, height * 0.26f)
    )
    // Subtle nostrils
    drawCircle(shadowColor.copy(alpha = 0.78f), 1.4f * s, Offset(nx - halfW * 0.42f, ny + height * 0.08f))
    drawCircle(shadowColor.copy(alpha = 0.78f), 1.4f * s, Offset(nx + halfW * 0.42f, ny + height * 0.08f))
}

internal fun DrawScope.drawSharedAuraLayer(
    path: Path,
    cx: Float,
    gy: Float,
    s: Float,
    stage: PetStage,
    auraLevel: Float,
    accent: Color,
    rimColor: Color,
    isDark: Boolean,
    hasGoldenAura: Boolean,
    hasStarfall: Boolean,
    timeSec: Float,
    evolveP: Float
) {
    val stageFloor = when (stage) {
        PetStage.BABY -> 0.05f
        PetStage.YOUNG -> 0.26f
        PetStage.ELITE -> 0.56f
        PetStage.LEGENDARY -> 0.92f
    }
    val strength = maxOf(auraLevel, stageFloor).coerceIn(0f, 1f)
    val evolveBoost = if (evolveP >= 0f) sin(evolveP * PI.toFloat()) * 0.55f else 0f
    val totalStrength = (strength + evolveBoost).coerceIn(0f, 1.3f)

    if (totalStrength > 0.04f) {
        val auraCy = gy - 110f * s
        val radius = (92f + totalStrength * 58f) * s
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = (if (isDark) 0.30f else 0.18f) * totalStrength),
                    rimColor.copy(alpha = (if (isDark) 0.12f else 0.07f) * totalStrength),
                    Color.Transparent
                ),
                center = Offset(cx, auraCy),
                radius = radius
            ),
            topLeft = Offset(cx - radius, auraCy - radius * 1.05f),
            size = Size(radius * 2f, radius * 2.1f)
        )
    }

    if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY || hasGoldenAura) {
        val ringCy = gy - 118f * s
        val rx = (if (stage == PetStage.LEGENDARY) 108f else 92f) * s
        val ry = (if (stage == PetStage.LEGENDARY) 128f else 108f) * s
        val ringColor = if (hasGoldenAura) Color(0xFFFFD859) else rimColor
        drawOval(
            color = ringColor.copy(alpha = if (isDark) 0.24f else 0.20f),
            topLeft = Offset(cx - rx, ringCy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 3.2f * s)
        )
        drawOval(
            color = ringColor.copy(alpha = if (isDark) 0.45f else 0.36f),
            topLeft = Offset(cx - rx, ringCy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.1f * s)
        )
    }

    if (stage == PetStage.LEGENDARY || hasStarfall) {
        val count = if (hasStarfall) 8 else 6
        for (i in 0 until count) {
            val angle = (i / count.toFloat()) * PI.toFloat() * 2f + timeSec * 0.45f
            val distX = (78f + (i % 3) * 18f) * s
            val distY = (85f + (i % 2) * 26f) * s
            val px = cx + cos(angle) * distX
            val py = (gy - 115f * s) + sin(angle) * distY * 0.85f
            val r = (5.0f + (i % 2) * 2.2f) * s
            drawSharedFourPointStar(path, px, py, r, if (hasStarfall && i % 2 == 0) Color(0xFFFFE066) else rimColor)
        }
    }
}

internal fun DrawScope.drawSharedPlatformLayer(
    path: Path,
    cx: Float,
    gy: Float,
    s: Float,
    pedRx: Float,
    colors: ExecutingColors,
    petHopFraction: Float
) {
    val rx = pedRx * s
    val ry = 22f * s
    val height = 14f * s

    val topHi = if (colors.isDark) Color(0xFF2B3146) else Color(0xFFF6F7FB)
    val topMid = if (colors.isDark) Color(0xFF1D2234) else Color(0xFFE7EAF3)
    val topEdge = if (colors.isDark) Color(0xFF131724) else Color(0xFFCFD6E6)
    val sideLit = if (colors.isDark) Color(0xFF22283C) else Color(0xFFD5DCEB)
    val sideDark = if (colors.isDark) Color(0xFF0A0D16) else Color(0xFF9AA5BD)

    // Wide ambient floor shadow & bounce glow beneath plinth
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = if (colors.isDark) 0.52f else 0.22f), Color.Transparent),
            center = Offset(cx, gy + height + 8f * s),
            radius = rx * 1.28f
        ),
        topLeft = Offset(cx - rx * 1.28f, gy - ry * 0.4f),
        size = Size(rx * 2.56f, ry * 2.4f)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.26f else 0.14f), Color.Transparent),
            center = Offset(cx, gy + 12f * s),
            radius = rx * 1.18f
        ),
        topLeft = Offset(cx - rx * 1.18f, gy - ry * 0.55f),
        size = Size(rx * 2.36f, ry * 2.2f)
    )

    // 3D cylindrical pedestal bevelled skirt
    path.reset()
    path.moveTo(cx - rx, gy)
    path.lineTo(cx - rx, gy + height)
    path.cubicTo(
        cx - rx, gy + height + ry * 1.15f,
        cx + rx, gy + height + ry * 1.15f,
        cx + rx, gy + height
    )
    path.lineTo(cx + rx, gy)
    path.close()
    drawPath(
        path = path,
        brush = Brush.horizontalGradient(
            colors = listOf(sideLit, sideDark, sideDark, sideLit.copy(alpha = 0.82f)),
            startX = cx - rx,
            endX = cx + rx
        )
    )

    // 3D top deck with directional PBR sheen
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(topHi, topMid, topEdge),
            center = Offset(cx - rx * 0.28f, gy - ry * 0.28f),
            radius = rx * 1.25f
        ),
        topLeft = Offset(cx - rx, gy - ry),
        size = Size(rx * 2f, ry * 2f)
    )

    // Chamfered metallic accent bezel
    drawOval(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.90f),
                colors.accent.copy(alpha = 0.65f),
                colors.accent.copy(alpha = 0.22f)
            ),
            start = Offset(cx - rx, gy - ry),
            end = Offset(cx + rx, gy + ry)
        ),
        topLeft = Offset(cx - rx + 1.2f * s, gy - ry + 0.9f * s),
        size = Size((rx - 1.2f * s) * 2f, (ry - 0.9f * s) * 2f),
        style = Stroke(width = 1.6f * s)
    )

    // Soft pet contact AO shadow on top of plinth
    drawUE5ContactShadow(
        cx = cx,
        gy = gy + 1.5f * s,
        rx = rx * 0.62f,
        ry = ry * 0.42f,
        hopFraction = petHopFraction,
        intensity = if (colors.isDark) 1.15f else 0.72f
    )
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
    haloExtraClearanceDp: Float = 44f
) {
    if (PetAccessoryId.TOY_BALL in activeAccessories) {
        val bx = cx - 54f * s
        val bounce = -hopFraction * 10f * s
        val by = gy - 11f * s + bounce
        val br = 13.5f * s
        drawUE5ContactShadow(bx, gy - 1f * s, br * 0.95f, br * 0.36f, hopFraction, 0.75f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), accent, accent.copy(alpha = 0.55f), Color(0xFF14111A).copy(alpha = 0.45f)),
                center = Offset(bx - br * 0.35f, by - br * 0.38f),
                radius = br * 1.45f
            ),
            radius = br,
            center = Offset(bx, by)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = br * 0.24f,
            center = Offset(bx - br * 0.34f, by - br * 0.36f)
        )
    }

    if (PetAccessoryId.SCARF in activeAccessories) {
        val wave = sin(timeSec * 2.4f) * 3.5f * s
        // Soft scarf AO on chest
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, neckY + 14f * s),
                radius = 36f * s
            ),
            topLeft = Offset(cx - 36f * s, neckY),
            size = Size(72f * s, 28f * s)
        )
        path.reset()
        path.moveTo(cx - 22f * s, neckY + 4f * s)
        path.cubicTo(
            cx - 48f * s, neckY + 10f * s + wave,
            cx - 60f * s, neckY + 30f * s,
            cx - 52f * s, neckY + 50f * s + wave
        )
        path.lineTo(cx - 36f * s, neckY + 44f * s + wave)
        path.cubicTo(
            cx - 40f * s, neckY + 28f * s,
            cx - 28f * s, neckY + 16f * s,
            cx - 12f * s, neckY + 12f * s
        )
        path.close()
        drawPath(
            path,
            brush = Brush.linearGradient(
                listOf(accent, accent.copy(alpha = 0.72f)),
                start = Offset(cx - 22f * s, neckY + 4f * s),
                end = Offset(cx - 52f * s, neckY + 50f * s)
            )
        )

        path.reset()
        path.moveTo(cx - 32f * s, neckY - 3f * s)
        path.quadraticTo(cx, neckY + 15f * s, cx + 32f * s, neckY - 3f * s)
        path.quadraticTo(cx + 33f * s, neckY + 10f * s, cx, neckY + 20f * s)
        path.quadraticTo(cx - 33f * s, neckY + 10f * s, cx - 32f * s, neckY - 3f * s)
        path.close()
        drawPath(
            path,
            brush = Brush.verticalGradient(
                listOf(accent, accent.copy(alpha = 0.80f)),
                startY = neckY - 3f * s,
                endY = neckY + 20f * s
            )
        )
    }

    val showGoldenCollar = PetAccessoryId.GOLDEN_COLLAR in activeAccessories
    val showBell = PetAccessoryId.BELL in activeAccessories
    if (showGoldenCollar || showBell || stage == PetStage.YOUNG) {
        val collarColor = when {
            showGoldenCollar -> goldAccent
            customCollarColor != null -> customCollarColor
            else -> accent
        }
        val collarWidth = (if (showGoldenCollar) 8.0f else 6.6f) * s
        val cHalfW = 26f * s
        path.reset()
        path.moveTo(cx - cHalfW, neckY - 2f * s)
        path.quadraticTo(cx, neckY + 12f * s, cx + cHalfW, neckY - 2f * s)
        // AO under collar
        drawPath(path, color = Color.Black.copy(alpha = 0.22f), style = Stroke(width = collarWidth + 3.2f * s, cap = StrokeCap.Round))
        drawPath(path, color = collarColor, style = Stroke(width = collarWidth, cap = StrokeCap.Round))
        drawPath(path, color = Color.White.copy(alpha = 0.40f), style = Stroke(width = 1.4f * s, cap = StrokeCap.Round))

        if (showBell) {
            val bellCenter = Offset(cx, neckY + 12f * s)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF8D6), Color(0xFFFFD65A), Color(0xFFB37412)),
                    center = Offset(bellCenter.x - 2.6f * s, bellCenter.y - 2.8f * s),
                    radius = 10f * s
                ),
                radius = 8.4f * s,
                center = bellCenter
            )
            drawCircle(color = Color(0xFF5A3704), radius = 1.7f * s, center = bellCenter.copy(y = bellCenter.y + 3.2f * s))
        } else if (showGoldenCollar) {
            val gemCenter = Offset(cx, neckY + 12f * s)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF6C4), Color(0xFFFFD859), Color(0xFFB37A14)),
                    center = Offset(gemCenter.x - 2f * s, gemCenter.y - 2f * s),
                    radius = 9f * s
                ),
                radius = 7.8f * s,
                center = gemCenter
            )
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
            val cyCrown = hy - headRy * s - 12f * s
            path.reset()
            path.moveTo(hx - 16f * s, cyCrown + 6f * s)
            path.lineTo(hx - 18f * s, cyCrown - 8f * s)
            path.lineTo(hx - 7f * s, cyCrown)
            path.lineTo(hx, cyCrown - 16f * s)
            path.lineTo(hx + 7f * s, cyCrown)
            path.lineTo(hx + 18f * s, cyCrown - 8f * s)
            path.lineTo(hx + 16f * s, cyCrown + 6f * s)
            path.close()
            drawPath(
                path,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFF6C4), goldAccent, Color(0xFFC28212)),
                    start = Offset(hx - 18f * s, cyCrown - 16f * s),
                    end = Offset(hx + 18f * s, cyCrown + 6f * s)
                )
            )
            drawPath(path, color = Color.White.copy(alpha = 0.60f), style = Stroke(width = 1.2f * s, join = StrokeJoin.Round))
            drawCircle(color = accent, radius = 3.2f * s, center = Offset(hx, cyCrown - 2f * s))
        }

        if (PetAccessoryId.HALO in activeAccessories) {
            val hover = sin(timeSec * 2.2f) * 3f * s
            val haloY = hy - headRy * s - haloExtraClearanceDp * s + hover
            drawOval(
                color = goldAccent.copy(alpha = 0.28f),
                topLeft = Offset(hx - 36f * s, haloY - 9.5f * s),
                size = Size(72f * s, 19f * s),
                style = Stroke(width = 8.2f * s)
            )
            drawOval(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFF8D6), Color(0xFFFFE066), Color(0xFFD99B26)),
                    start = Offset(hx - 36f * s, haloY - 9f * s),
                    end = Offset(hx + 36f * s, haloY + 9f * s)
                ),
                topLeft = Offset(hx - 36f * s, haloY - 9.5f * s),
                size = Size(72f * s, 19f * s),
                style = Stroke(width = 3.2f * s)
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
        val zBaseX = cx + 52f * s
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
            for (i in 0..13) {
                val angle = (i / 14f) * PI.toFloat() * 2f + controller.burstSeed * 0.4f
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
