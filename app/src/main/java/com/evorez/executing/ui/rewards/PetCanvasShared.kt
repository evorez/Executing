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

        // Layer 1: Pure real-time procedural 3D pet canvas (zero background inside pet renderers)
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
        PetStage.BABY -> 0f
        PetStage.YOUNG -> 0.25f
        PetStage.ELITE -> 0.55f
        PetStage.LEGENDARY -> 0.90f
    }
    val strength = maxOf(auraLevel, stageFloor).coerceIn(0f, 1f)
    val evolveBoost = if (evolveP >= 0f) sin(evolveP * PI.toFloat()) * 0.55f else 0f
    val totalStrength = (strength + evolveBoost).coerceIn(0f, 1.3f)

    if (totalStrength > 0.04f) {
        val auraCy = gy - 110f * s
        val radius = (90f + totalStrength * 55f) * s
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = (if (isDark) 0.34f else 0.20f) * totalStrength),
                    rimColor.copy(alpha = (if (isDark) 0.14f else 0.08f) * totalStrength),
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
            color = ringColor.copy(alpha = if (isDark) 0.38f else 0.32f),
            topLeft = Offset(cx - rx, ringCy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.6f * s)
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
            val r = (5.2f + (i % 2) * 2.4f) * s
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
    val height = 13f * s
    val pedTop = if (colors.isDark) colors.surfaceElevated else Color.White
    val pedSide = if (colors.isDark) colors.surfaceRecessed else colors.surfaceMuted

    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.32f else 0.18f), Color.Transparent),
            center = Offset(cx, gy + 12f * s),
            radius = rx * 1.25f
        ),
        topLeft = Offset(cx - rx * 1.25f, gy - ry * 0.6f),
        size = Size(rx * 2.5f, ry * 2.4f)
    )

    path.reset()
    path.moveTo(cx - rx, gy)
    path.lineTo(cx - rx, gy + height)
    path.cubicTo(
        cx - rx, gy + height + ry * 1.1f,
        cx + rx, gy + height + ry * 1.1f,
        cx + rx, gy + height
    )
    path.lineTo(cx + rx, gy)
    path.close()
    drawPath(path, color = pedSide)

    drawOval(
        color = pedTop,
        topLeft = Offset(cx - rx, gy - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = colors.accent.copy(alpha = 0.65f),
        topLeft = Offset(cx - rx + 1.5f * s, gy - ry + 1f * s),
        size = Size((rx - 1.5f * s) * 2f, (ry - 1f * s) * 2f),
        style = Stroke(width = 1.9f * s)
    )
    drawOval(
        color = Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.8f),
        topLeft = Offset(cx - rx * 0.76f, gy - ry * 0.72f),
        size = Size(rx * 1.52f, ry * 1.44f),
        style = Stroke(width = 1.0f * s)
    )

    val shadowScale = (1f - petHopFraction * 0.42f).coerceIn(0.45f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = (if (colors.isDark) 0.48f else 0.16f) * shadowScale),
        topLeft = Offset(cx - rx * 0.56f * shadowScale, gy - ry * 0.36f * shadowScale),
        size = Size(rx * 1.12f * shadowScale, ry * 0.72f * shadowScale)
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
        drawPath(path, color = accent)

        path.reset()
        path.moveTo(cx - 32f * s, neckY - 3f * s)
        path.quadraticTo(cx, neckY + 15f * s, cx + 32f * s, neckY - 3f * s)
        path.quadraticTo(cx + 33f * s, neckY + 10f * s, cx, neckY + 20f * s)
        path.quadraticTo(cx - 33f * s, neckY + 10f * s, cx - 32f * s, neckY - 3f * s)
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
        val collarWidth = (if (showGoldenCollar) 8.0f else 6.6f) * s
        val cHalfW = 26f * s
        path.reset()
        path.moveTo(cx - cHalfW, neckY - 2f * s)
        path.quadraticTo(cx, neckY + 12f * s, cx + cHalfW, neckY - 2f * s)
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
