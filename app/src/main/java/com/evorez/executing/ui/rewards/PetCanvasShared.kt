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
    val containerModifier = modifier

    Box(modifier = containerModifier) {
        val visualSpec = PetStageAssetRegistry.visualSpecFor(species, stage)
        if (visualSpec != null) {
            PetPhotorealisticRenderer(
                spec = visualSpec,
                colors = colors,
                auraLevel = auraLevel,
                activeAccessories = activeAccessories,
                controller = controller,
                silhouetteMode = silhouetteMode,
                interactive = interactive,
                onTapPet = onTapPet,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Legacy procedural renderer for species not yet migrated in current phase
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
 * Realistic almond animal eye with recessed orbital socket AO, inner lacrimal canthus,
 * layered radial iris fibers + collarette ring, slit/round pupil dilation, and natural cornea glint.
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
    eyelidColor: Color = Color(0xFF281915),
    pupilScale: Float = 1f,
    almondTiltDeg: Float = 0f
) {
    val closed = curlSleep > 0.65f || eyeOpenness < 0.14f
    if (happyMix > 0.45f) {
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
        path.quadraticTo(cx, cy - ry * 0.64f, cx + rx * 0.92f, cy + ry * 0.14f)
        drawPath(path, eyelidColor, style = Stroke(width = 2.6f * s, cap = StrokeCap.Round))
        return
    }
    if (closed) {
        path.reset()
        path.moveTo(cx - rx * 0.90f, cy + ry * 0.06f)
        path.quadraticTo(cx, cy + ry * 0.34f, cx + rx * 0.90f, cy + ry * 0.06f)
        drawPath(path, eyelidColor, style = Stroke(width = 2.3f * s, cap = StrokeCap.Round))
        return
    }

    val lidFollow = (lookOffset.y * 0.10f).coerceIn(-0.08f, 0.12f)
    val open = (eyeOpenness * (1f - sleepyMix * 0.45f - lidFollow)).coerceIn(0.20f, 1f)
    val effRy = ry * open

    // 1. Recessed orbital socket shadow & brow fold
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF140B07).copy(alpha = 0.42f), Color(0xFF140B07).copy(alpha = 0.12f), Color.Transparent),
            center = Offset(cx, cy + 0.8f * s),
            radius = maxOf(rx, effRy) * 1.48f
        ),
        topLeft = Offset(cx - rx * 1.48f, cy - effRy * 1.38f),
        size = Size(rx * 2.96f, effRy * 2.84f)
    )

    withTransform({
        if (almondTiltDeg != 0f) rotate(degrees = almondTiltDeg, pivot = Offset(cx, cy))
    }) {
        // 2. Anatomical Almond Aperture (tapered inner & outer canthus, never a giant cartoon circle)
        val innerDir = if (lashSide < 0f) 1f else if (lashSide > 0f) -1f else 0f
        path.reset()
        path.moveTo(cx - rx, cy + effRy * 0.06f)
        path.cubicTo(
            cx - rx * 0.56f, cy - effRy * 1.04f,
            cx + rx * 0.56f, cy - effRy * 1.04f,
            cx + rx, cy + effRy * 0.06f
        )
        path.cubicTo(
            cx + rx * 0.56f, cy + effRy * 1.04f,
            cx - rx * 0.56f, cy + effRy * 1.04f,
            cx - rx, cy + effRy * 0.06f
        )
        path.close()

        clipPath(path) {
            // Subtle warm/grey animal sclera edge (minimal white visible)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFECEFF4), Color(0xFFC5CCD8), Color(0xFF6B6568)),
                    center = Offset(cx, cy),
                    radius = maxOf(rx, effRy) * 1.12f
                ),
                topLeft = Offset(cx - rx, cy - effRy),
                size = Size(rx * 2f, effRy * 2f)
            )

            val lx = (lookOffset.x * rx * 0.16f).coerceIn(-rx * 0.22f, rx * 0.22f)
            val ly = (lookOffset.y * effRy * 0.14f).coerceIn(-effRy * 0.18f, effRy * 0.18f)
            val ix = cx + lx
            val iy = cy + ly
            val irx = rx * 0.88f
            val iry = effRy * 0.94f

            // 3. Dark Outer Limbal Ring + Multi-zone Iris
            drawOval(
                color = Color(0xFF0A0708),
                topLeft = Offset(ix - irx * 1.04f, iy - iry * 1.04f),
                size = Size(irx * 2.08f, iry * 2.08f)
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(irisGlow, irisMid, irisTop),
                    center = Offset(ix, iy + iry * 0.12f),
                    radius = maxOf(irx, iry) * 1.02f
                ),
                topLeft = Offset(ix - irx, iy - iry),
                size = Size(irx * 2f, iry * 2f)
            )

            // 22 fine radial iris crypt fibers
            val fiberCount = 22
            for (i in 0 until fiberCount) {
                val ang = (i / fiberCount.toFloat()) * PI.toFloat() * 2f
                val rIn = irx * 0.26f
                val rOut = irx * 0.93f
                drawLine(
                    color = if (i % 3 == 0) irisGlow.copy(alpha = 0.34f) else irisTop.copy(alpha = 0.28f),
                    start = Offset(ix + cos(ang) * rIn, iy + sin(ang) * rIn * (iry / irx)),
                    end = Offset(ix + cos(ang) * rOut, iy + sin(ang) * rOut * (iry / irx)),
                    strokeWidth = 0.65f * s
                )
            }

            // Inner iris collarette ring around pupil
            drawOval(
                color = irisGlow.copy(alpha = 0.32f),
                topLeft = Offset(ix - irx * 0.56f, iy - iry * 0.56f),
                size = Size(irx * 1.12f, iry * 1.12f),
                style = Stroke(width = 1.0f * s)
            )

            // 4. Anatomical Pupil (feline/reptilian vertical spindle slit OR realistic round pupil)
            val pScale = pupilScale.coerceIn(0.68f, 1.38f)
            if (slitPupil) {
                val pHalfW = (irx * 0.24f * pScale).coerceIn(irx * 0.14f, irx * 0.46f)
                val pHalfH = (iry * 0.78f).coerceAtLeast(1f)
                val slitPath = Path().apply {
                    moveTo(ix, iy - pHalfH)
                    cubicTo(ix + pHalfW * 1.35f, iy - pHalfH * 0.38f, ix + pHalfW * 1.35f, iy + pHalfH * 0.38f, ix, iy + pHalfH)
                    cubicTo(ix - pHalfW * 1.35f, iy + pHalfH * 0.38f, ix - pHalfW * 1.35f, iy - pHalfH * 0.38f, ix, iy - pHalfH)
                    close()
                }
                drawPath(slitPath, color = Color(0xFF050507))
            } else {
                val px = irx * 0.42f * pScale
                val py = iry * 0.44f * pScale
                drawOval(
                    color = Color(0xFF050507),
                    topLeft = Offset(ix - px, iy - py),
                    size = Size(px * 2f, py * 2f)
                )
            }

            // 5. Realistic upper eyelid shadow cast onto cornea
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B070A).copy(alpha = 0.52f), Color.Transparent),
                    startY = cy - effRy,
                    endY = cy - effRy * 0.08f
                ),
                topLeft = Offset(cx - rx, cy - effRy),
                size = Size(rx * 2f, effRy * 0.92f)
            )

            // 6. Crisp natural corneal catchlight (realistic size, not oversized anime blobs)
            drawOval(
                color = Color.White.copy(alpha = 0.26f),
                topLeft = Offset(ix - irx * 0.56f, iy - iry * 0.60f),
                size = Size(irx * 0.38f, iry * 0.24f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = minOf(rx, effRy) * 0.14f,
                center = Offset(ix - irx * 0.36f, iy - iry * 0.36f)
            )
            drawCircle(
                color = Color(0xFFFFF4DC).copy(alpha = 0.45f),
                radius = minOf(rx, effRy) * 0.07f,
                center = Offset(ix + irx * 0.30f, iy + iry * 0.34f)
            )
        }

        // Eyelid rim contour + inner tear duct shadow
        drawPath(
            path = path,
            color = eyelidColor.copy(alpha = 0.88f),
            style = Stroke(width = 1.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (innerDir != 0f) {
            val ductX = cx + innerDir * rx * 0.88f
            drawCircle(
                color = Color(0xFF1D1012).copy(alpha = 0.72f),
                radius = 1.6f * s,
                center = Offset(ductX, cy + effRy * 0.08f)
            )
        }
    }
}

/**
 * Draws layered directional micro-fur hairs across a bounded region to replace flat cartoon fills.
 */
internal fun DrawScope.drawFurStrandField(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    s: Float,
    highlightColor: Color,
    shadowColor: Color,
    rows: Int = 6,
    cols: Int = 9,
    flowAngleDeg: Float = 84f,
    strandLenDp: Float = 9.5f,
    alpha: Float = 0.42f
) {
    val baseRad = flowAngleDeg * PI.toFloat() / 180f
    val lenPx = strandLenDp * s
    for (r in 0 until rows) {
        val v = ((r + 0.5f) / rows) * 2f - 1f
        for (c in 0 until cols) {
            val u = ((c + (if (r % 2 == 0) 0.35f else 0.75f)) / cols) * 2f - 1f
            if (u * u + v * v > 0.92f) continue
            val px = cx + u * rx * 0.88f
            val py = cy + v * ry * 0.86f
            val fanAngle = baseRad + u * 0.36f + ((r + c) % 3 - 1) * 0.08f
            val dx = cos(fanAngle) * lenPx
            val dy = sin(fanAngle) * lenPx
            val isLight = (r + c * 2) % 2 == 0
            drawLine(
                color = (if (isLight) highlightColor else shadowColor).copy(alpha = alpha * (0.72f + (r % 2) * 0.28f)),
                start = Offset(px - dx * 0.35f, py - dy * 0.35f),
                end = Offset(px + dx * 0.65f, py + dy * 0.65f),
                strokeWidth = (if (isLight) 1.05f else 1.25f) * s,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Draws an anatomical mammal muzzle with sculpted nasal bridge, whisker pads,
 * follicle dots, philtrum cleft, and natural upper lip shadow (never a cartoon ':3' line).
 */
internal fun DrawScope.drawAnatomicalSnoutMuzzle(
    path: Path,
    hx: Float,
    ny: Float,
    s: Float,
    bridgeHighlight: Color,
    muzzleLight: Color,
    muzzleShade: Color,
    lipColor: Color,
    yawnOpenness: Float,
    whiskerAlpha: Float = 0.78f,
    muzzleWidthDp: Float = 15.5f,
    sniffPulse: Float = 0f
) {
    val mw = muzzleWidthDp * s
    // 1. Nasal bridge vertical ridge between eyes down to nose
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, bridgeHighlight.copy(alpha = 0.55f), muzzleLight.copy(alpha = 0.68f)),
            startY = ny - 22f * s,
            endY = ny + 2f * s
        ),
        topLeft = Offset(hx - mw * 0.42f, ny - 22f * s),
        size = Size(mw * 0.84f, 24f * s)
    )

    // 2. Sculpted left & right whisker-pad cushions
    for (side in listOf(-1f, 1f)) {
        val px = hx + side * mw * 0.52f
        val py = ny + 5.6f * s
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(muzzleLight, muzzleShade.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(px - side * 1.5f * s, py - 1.5f * s),
                radius = mw * 0.68f
            ),
            topLeft = Offset(px - mw * 0.65f, py - mw * 0.44f),
            size = Size(mw * 1.30f, mw * 0.88f)
        )
        // Subtle pigmented whisker follicle dots
        if (whiskerAlpha > 0.05f) {
            for ((fx, fy) in listOf(0.28f to -0.10f, 0.46f to 0.04f, 0.34f to 0.16f, 0.56f to 0.18f)) {
                drawCircle(
                    color = lipColor.copy(alpha = 0.36f),
                    radius = 0.85f * s,
                    center = Offset(hx + side * mw * fx, py + mw * fy)
                )
            }
        }
    }

    // 3. Natural philtrum cleft + anatomical curved lip + chin shadow
    val lipY = ny + 5.2f * s
    drawLine(
        color = lipColor.copy(alpha = 0.72f),
        start = Offset(hx, ny + 2.5f * s),
        end = Offset(hx, lipY + 2.2f * s),
        strokeWidth = 1.25f * s,
        cap = StrokeCap.Round
    )

    if (yawnOpenness > 0.15f) {
        val yawnW = 5.6f * s * (0.65f + 0.35f * yawnOpenness)
        val yawnH = 6.8f * s * yawnOpenness
        drawOval(Color(0xFF6B1E2E), Offset(hx - yawnW, lipY + 1.5f * s), Size(yawnW * 2f, yawnH * 1.9f))
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFFFB98AA), Color(0xFFC94B65))),
            topLeft = Offset(hx - yawnW * 0.55f, lipY + 1.5f * s + yawnH * 0.85f),
            size = Size(yawnW * 1.1f, yawnH * 0.75f)
        )
    } else {
        path.reset()
        path.moveTo(hx - mw * 0.52f, lipY + 2.4f * s)
        path.cubicTo(
            hx - mw * 0.24f, lipY + 3.6f * s,
            hx - mw * 0.10f, lipY + 2.8f * s,
            hx, lipY + 1.8f * s
        )
        path.cubicTo(
            hx + mw * 0.10f, lipY + 2.8f * s,
            hx + mw * 0.24f, lipY + 3.6f * s,
            hx + mw * 0.52f, lipY + 2.4f * s
        )
        drawPath(path, color = lipColor.copy(alpha = 0.82f), style = Stroke(width = 1.35f * s, cap = StrokeCap.Round))
    }

    // Subtle shaded lower chin
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(muzzleShade.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(hx, lipY + 7.5f * s),
            radius = mw * 0.65f
        ),
        topLeft = Offset(hx - mw * 0.65f, lipY + 3.5f * s),
        size = Size(mw * 1.3f, 8f * s)
    )

    // Fine semi-translucent whiskers emerging from follicle pads
    if (whiskerAlpha > 0.05f) {
        for (side in listOf(-1f, 1f)) {
            val wx0 = hx + side * mw * 0.44f
            val wy0 = ny + 5.6f * s - sniffPulse * 1.1f * s
            for ((dyStart, dyEnd, len) in listOf(
                Triple(-2.5f, -4.5f - sniffPulse * 3.0f, 32f),
                Triple(0.5f, 3.0f - sniffPulse * 2.0f, 35f),
                Triple(3.2f, 9.5f - sniffPulse * 1.2f, 29f)
            )) {
                path.reset()
                path.moveTo(wx0, wy0 + dyStart * s)
                path.quadraticTo(
                    wx0 + side * len * 0.55f * s,
                    wy0 + (dyStart + dyEnd) * 0.42f * s,
                    wx0 + side * len * s,
                    wy0 + dyEnd * s
                )
                drawPath(
                    path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFFAF2).copy(alpha = whiskerAlpha),
                            Color(0xFFFFFAF2).copy(alpha = 0.04f)
                        ),
                        startX = if (side > 0f) wx0 else wx0 - len * s,
                        endX = if (side > 0f) wx0 + len * s else wx0
                    ),
                    style = Stroke(width = 0.95f * s, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Sculpted anatomical animal paw with 4 articulated toes, furred knuckle highlights,
 * inter-toe depth creases, and subtle claw tips.
 */
internal fun DrawScope.drawAnatomicalPaw(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    s: Float,
    furLight: Color,
    furMid: Color,
    furShadow: Color,
    clawColor: Color? = null
) {
    // Soft ambient shadow at ankle joint
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(cx, cy - ry * 0.68f),
            radius = rx * 1.05f
        ),
        topLeft = Offset(cx - rx, cy - ry * 1.15f),
        size = Size(rx * 2f, ry * 0.92f)
    )
    // Main metacarpal paw volume
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(furLight, furMid, furShadow),
            center = Offset(cx - rx * 0.20f, cy - ry * 0.25f),
            radius = rx * 1.30f
        ),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    // 4 sculpted digit lobes with inter-toe shadow creases
    val toeXs = listOf(-0.56f, -0.19f, 0.19f, 0.56f)
    val toeScaleY = listOf(0.84f, 1.0f, 1.0f, 0.84f)
    for (i in toeXs.indices) {
        val tx = cx + toeXs[i] * rx * 0.88f
        val ty = cy + ry * 0.36f * toeScaleY[i]
        val trx = rx * 0.24f
        val tryy = ry * 0.48f * toeScaleY[i]
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(furLight, furMid, furShadow),
                center = Offset(tx - trx * 0.2f, ty - tryy * 0.25f),
                radius = maxOf(trx, tryy) * 1.3f
            ),
            topLeft = Offset(tx - trx, ty - tryy),
            size = Size(trx * 2f, tryy * 2f)
        )
        if (clawColor != null) {
            drawLine(
                color = clawColor,
                start = Offset(tx, ty + tryy * 0.65f),
                end = Offset(tx + toeXs[i] * 1.4f * s, ty + tryy + 2.4f * s),
                strokeWidth = 1.5f * s,
                cap = StrokeCap.Round
            )
        }
    }
    for (creaseX in listOf(-0.37f, 0f, 0.37f)) {
        val xPos = cx + creaseX * rx * 0.85f
        drawLine(
            color = furShadow.copy(alpha = 0.58f),
            start = Offset(xPos, cy + ry * 0.05f),
            end = Offset(xPos, cy + ry * 0.90f),
            strokeWidth = 1.15f * s,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Overlapping realistic feather barbs & quill shafts inside bird plumage regions.
 */
internal fun DrawScope.drawFeatherPlumageTexture(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    s: Float,
    quillColor: Color,
    barbHighlight: Color,
    barbShadow: Color,
    rows: Int = 5,
    cols: Int = 6
) {
    val fw = (rx * 2f) / cols
    val fh = (ry * 2f) / rows
    for (r in 0 until rows) {
        val y = cy - ry + (r + 0.55f) * fh
        for (c in 0 until cols) {
            val x = cx - rx + (c + (if (r % 2 == 0) 0.45f else 0.85f)) * fw
            val u = (x - cx) / rx.coerceAtLeast(1f)
            val v = (y - cy) / ry.coerceAtLeast(1f)
            if (u * u + v * v > 0.90f) continue
            // Feather vane edge scallop
            drawArc(
                color = barbShadow.copy(alpha = 0.44f),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(x - fw * 0.55f, y - fh * 0.40f),
                size = Size(fw * 1.10f, fh * 0.95f),
                style = Stroke(width = 1.1f * s, cap = StrokeCap.Round)
            )
            // Subtle golden/cream barb rim & central rachis quill
            drawLine(
                color = quillColor.copy(alpha = 0.45f),
                start = Offset(x, y - fh * 0.32f),
                end = Offset(x, y + fh * 0.42f),
                strokeWidth = 0.85f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = barbHighlight.copy(alpha = 0.28f),
                start = Offset(x - fw * 0.25f, y),
                end = Offset(x + fw * 0.25f, y + fh * 0.18f),
                strokeWidth = 0.75f * s,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Staggered overlapping reptilian osteoderm scales for dragon torso, neck, and tail.
 */
internal fun DrawScope.drawDragonScaleField(
    path: Path,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    s: Float,
    scaleLight: Color,
    scaleShadow: Color,
    rows: Int = 7,
    cols: Int = 8
) {
    val sw = (rx * 2f) / cols
    val sh = (ry * 2f) / rows
    for (r in 0 until rows) {
        val y = cy - ry + (r + 0.5f) * sh
        for (c in 0 until cols) {
            val x = cx - rx + (c + (if (r % 2 == 0) 0.45f else 0.95f)) * sw
            val u = (x - cx) / rx.coerceAtLeast(1f)
            val v = (y - cy) / ry.coerceAtLeast(1f)
            if (u * u + v * v > 0.90f) continue
            val w2 = sw * 0.48f
            val h2 = sh * 0.56f
            path.reset()
            path.moveTo(x, y - h2)
            path.lineTo(x + w2, y)
            path.lineTo(x, y + h2)
            path.lineTo(x - w2, y)
            path.close()
            drawPath(path, color = scaleLight.copy(alpha = 0.22f))
            drawPath(path, color = scaleShadow.copy(alpha = 0.48f), style = Stroke(width = 0.9f * s))
        }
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

@Suppress("UNUSED_PARAMETER")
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
    // Intentionally empty: zero background glow/ring/star clutter around realistic pets.
}

@Suppress("UNUSED_PARAMETER")
internal fun DrawScope.drawSharedPlatformLayer(
    path: Path,
    cx: Float,
    gy: Float,
    s: Float,
    pedRx: Float,
    colors: ExecutingColors,
    petHopFraction: Float
) {
    // Ground only with a realistic soft contact shadow directly under the animal's paws/feet.
    drawUE5ContactShadow(
        cx = cx,
        gy = gy + 2f * s,
        rx = pedRx * 0.68f * s,
        ry = 11f * s,
        hopFraction = petHopFraction,
        intensity = if (colors.isDark) 0.92f else 0.62f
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

@Suppress("UNUSED_PARAMETER")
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
    // Intentionally empty: zero artificial floating hearts/confetti/stars/Zzz clutter.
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
