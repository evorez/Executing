package com.evorez.executing.ui.rewards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CatStageLayout(
    val bodyWidth: Float,
    val bodyHeight: Float,
    val headRx: Float,
    val headRy: Float,
    val earHeight: Float,
    val earSpread: Float,
    val eyeRx: Float,
    val eyeRy: Float,
    val eyeX: Float,
    val eyeYOffset: Float,
    val defaultTiltDeg: Float,
    val pedRx: Float
)

private fun catStageLayoutFor(stage: PetStage): CatStageLayout = when (stage) {
    PetStage.BABY -> CatStageLayout(
        bodyWidth = 40f,
        bodyHeight = 35f,
        headRx = 64f,
        headRy = 54f,
        earHeight = 36f,
        earSpread = 40f,
        eyeRx = 14.5f,
        eyeRy = 16.5f,
        eyeX = 25f,
        eyeYOffset = 4f,
        defaultTiltDeg = -5f,
        pedRx = 86f
    )
    PetStage.YOUNG -> CatStageLayout(
        bodyWidth = 46f,
        bodyHeight = 50f,
        headRx = 61f,
        headRy = 51f,
        earHeight = 44f,
        earSpread = 39f,
        eyeRx = 13.0f,
        eyeRy = 15.2f,
        eyeX = 23f,
        eyeYOffset = 3f,
        defaultTiltDeg = -2f,
        pedRx = 94f
    )
    PetStage.ELITE -> CatStageLayout(
        bodyWidth = 45f,
        bodyHeight = 62f,
        headRx = 58f,
        headRy = 49f,
        earHeight = 49f,
        earSpread = 38f,
        eyeRx = 12.2f,
        eyeRy = 14.0f,
        eyeX = 21.5f,
        eyeYOffset = 2f,
        defaultTiltDeg = 0f,
        pedRx = 102f
    )
    PetStage.LEGENDARY -> CatStageLayout(
        bodyWidth = 48f,
        bodyHeight = 68f,
        headRx = 58f,
        headRy = 49f,
        earHeight = 53f,
        earSpread = 39f,
        eyeRx = 12.2f,
        eyeRy = 14.0f,
        eyeX = 21.5f,
        eyeYOffset = 2f,
        defaultTiltDeg = 0f,
        pedRx = 112f
    )
}

private object CatCoatColors {
    val cream = Color(0xFFFFE9CB)
    val warmHighlight = Color(0xFFF7BE7C)
    val midtone = Color(0xFFF2A154)
    val deepShade = Color(0xFFB65B1B)
    val stripe = Color(0xFFB45616)
    val stripeSoft = Color(0xFFCC7028)
    val earInner = Color(0xFFFFB4B8)
    val earInnerShade = Color(0xFFD26874)
    val nosePink = Color(0xFFE9727A)
    val outline = Color(0xFF5A2C10)
    val irisDark = Color(0xFF5C3207)
    val irisMid = Color(0xFFE08A14)
    val irisGlow = Color(0xFFFFD24C)
    val pupil = Color(0xFF120C0A)
}

@Composable
fun PetCatCanvas(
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
    onTapPet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scratchPathA = remember { Path() }
    val scratchPathB = remember { Path() }
    val scratchPathC = remember { Path() }

    val gestureModifier = if (interactive && controller != null) {
        Modifier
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
                        if (kotlin.math.abs(nx) < 0.45f && kotlin.math.abs(ny) < 0.48f) {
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
                        if (kotlin.math.abs(nx) < 0.46f && kotlin.math.abs(ny) < 0.50f && kotlin.math.abs(dragAmount.x) > 1.2f) {
                            controller.beginOrUpdateStroke(Offset(nx, ny))
                        } else {
                            controller.beginOrUpdateDrag(Offset(nx, ny))
                        }
                    },
                    onDragEnd = { controller.endPointerInteraction() },
                    onDragCancel = { controller.endPointerInteraction() }
                )
            }
    } else {
        Modifier
    }

    Box(modifier = modifier.then(gestureModifier)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val s = minOf(w / 280f, h / 310f)
            val cx = w * 0.5f + (controller?.danceSwayX ?: 0f) * s + (controller?.purrJitter ?: 0f) * s
            val gy = h * (if (showPlatform) 0.80f else 0.86f)
            val layout = catStageLayoutFor(stage)

            val accent = colors.accent
            val rimColor = if (colors.isDark) accent.copy(alpha = 0.88f) else accent.copy(alpha = 0.72f)
            val goldAccent = Color(0xFFFFD859)

            // Evolve 3s sequence alpha & silhouette morph
            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val renderAsEvolveSilhouette = evolveP in 0.25f..0.56f
            val useSilhouette = silhouetteMode || renderAsEvolveSilhouette

            val hopY = (controller?.hopOffsetDp ?: 0f) * s
            val breath = controller?.breathPhase ?: 0f
            val curlSleep = controller?.curlSleepMix ?: 0f
            val stretch = controller?.stretchMix ?: 0f

            // Layer 0: Aura (scales with currentStreak + stage + Premium Golden Aura)
            if (!silhouetteMode) {
                drawAuraLayer(
                    path = scratchPathC,
                    cx = cx,
                    gy = gy,
                    s = s,
                    stage = stage,
                    auraLevel = auraLevel,
                    accent = accent,
                    rimColor = rimColor,
                    isDark = colors.isDark,
                    hasGoldenAura = premiumActive && PremiumConfig.V1_GOLDEN_AURA_ID in premiumUnlocks,
                    hasStarfall = premiumActive && PremiumConfig.V1_SPECIAL_EFFECT_ID in premiumUnlocks,
                    timeSec = controller?.timeSec ?: 0f,
                    evolveP = evolveP
                )
            }

            // Layer 1: Themed 3D Platform
            if (showPlatform && !silhouetteMode) {
                drawPlatformLayer(
                    path = scratchPathC,
                    cx = w * 0.5f,
                    gy = gy,
                    s = s,
                    pedRx = layout.pedRx,
                    colors = colors,
                    petHopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f)
                )
            }

            val bodyScaleY = (1f + breath * 0.022f - stretch * 0.14f - curlSleep * 0.26f).coerceIn(0.62f, 1.15f)
            val bodyScaleX = (1f - breath * 0.014f + stretch * 0.12f + curlSleep * 0.24f).coerceIn(0.85f, 1.35f)
            val petBaseY = gy + hopY + curlSleep * 12f * s

            val bodyCx = cx
            val bodyCy = petBaseY - layout.bodyHeight * s * bodyScaleY
            val headCx = cx + (controller?.headLeanDeg ?: 0f) * 0.35f * s + curlSleep * 12f * s
            val headCy = petBaseY - (layout.bodyHeight * 2f * bodyScaleY + layout.headRy * 0.72f) * s +
                (if (stage == PetStage.BABY) 6f * s else 2f * s) +
                curlSleep * (layout.bodyHeight * 0.85f) * s

            val totalHeadTilt = layout.defaultTiltDeg +
                (controller?.headLeanDeg ?: 0f) +
                curlSleep * 12f

            // Layer 2: Tail (behind body)
            drawTailLayer(
                path = scratchPathA,
                bodyCx = bodyCx,
                bodyCy = bodyCy,
                s = s,
                stage = stage,
                tailSwayDeg = (controller?.tailSwayDeg ?: 0f),
                curlSleep = curlSleep,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1),
                isDark = colors.isDark
            )

            // Layer 3: Body
            drawBodyLayer(
                path = scratchPathA,
                auxPath = scratchPathB,
                bodyCx = bodyCx,
                bodyCy = bodyCy,
                headCy = headCy,
                layout = layout,
                s = s,
                scaleX = bodyScaleX,
                scaleY = bodyScaleY,
                stage = stage,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1),
                isDark = colors.isDark
            )

            // Layer 4: Paws
            drawPawsLayer(
                path = scratchPathA,
                bodyCx = bodyCx,
                bodyCy = bodyCy,
                petBaseY = petBaseY,
                layout = layout,
                s = s,
                stage = stage,
                pawLickMix = controller?.pawLickMix ?: 0f,
                curlSleep = curlSleep,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)
            )

            // Layers 5, 6, 7, 8: Ears + Head + Eyes + Mouth (rotated together by head tilt!)
            withTransform({
                rotate(degrees = totalHeadTilt, pivot = Offset(headCx, headCy))
            }) {
                // Layer 5: Ears
                drawEarsLayer(
                    path = scratchPathA,
                    auxPath = scratchPathB,
                    hx = headCx,
                    hy = headCy,
                    layout = layout,
                    s = s,
                    stage = stage,
                    leftTwitchDeg = controller?.leftEarTwitchDeg ?: 0f,
                    rightTwitchDeg = controller?.rightEarTwitchDeg ?: 0f,
                    rimColor = rimColor,
                    silhouette = useSilhouette,
                    silhouetteColor = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)
                )

                // Layer 6: Head
                drawHeadLayer(
                    path = scratchPathA,
                    auxPath = scratchPathB,
                    hx = headCx,
                    hy = headCy,
                    layout = layout,
                    s = s,
                    stage = stage,
                    accent = accent,
                    rimColor = rimColor,
                    silhouette = useSilhouette,
                    silhouetteColor = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)
                )

                if (!useSilhouette) {
                    // Layer 7: Eyes
                    drawEyesLayer(
                        path = scratchPathA,
                        hx = headCx,
                        hy = headCy,
                        layout = layout,
                        s = s,
                        stage = stage,
                        eyeOpenness = controller?.eyeOpenness ?: 1f,
                        happyMix = controller?.happyEyesMix ?: 0f,
                        sleepyMix = controller?.sleepyMix ?: 0f,
                        curlSleep = curlSleep,
                        lookOffset = controller?.lookOffset ?: Offset.Zero,
                        rimColor = rimColor
                    )

                    // Layer 8: Mouth, Nose, Whiskers & Blush
                    drawMouthLayer(
                        path = scratchPathA,
                        hx = headCx,
                        hy = headCy,
                        layout = layout,
                        s = s,
                        yawnOpenness = controller?.yawnOpenness ?: 0f
                    )
                }
            }

            // Layer 9: Unlocked Accessories (Toy Ball, Bell, Scarf, Golden Collar, Halo, Starlight Crown)
            if (!useSilhouette) {
                drawAccessoriesLayer(
                    path = scratchPathA,
                    auxPath = scratchPathB,
                    cx = bodyCx,
                    gy = petBaseY,
                    bodyCy = bodyCy,
                    hx = headCx,
                    hy = headCy,
                    layout = layout,
                    s = s,
                    stage = stage,
                    headTiltDeg = totalHeadTilt,
                    activeAccessories = activeAccessories,
                    accent = accent,
                    goldAccent = goldAccent,
                    hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f),
                    timeSec = controller?.timeSec ?: 0f
                )
            }

            // Interactive non-circular bursts (Hearts, Polygon Confetti, Gem Burst, Evolve Prism) + Sleepy Z's
            if (!silhouetteMode && controller != null) {
                drawPetEffectsLayer(
                    path = scratchPathC,
                    cx = cx,
                    hy = headCy,
                    layout = layout,
                    s = s,
                    controller = controller,
                    accent = accent,
                    gold = goldAccent
                )
            }
        }
    }
}

private fun DrawScope.drawAuraLayer(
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

    // Floating 4-point star sparkles for Legendary or v1 Starfall Trail
    if (stage == PetStage.LEGENDARY || hasStarfall) {
        val count = if (hasStarfall) 8 else 6
        for (i in 0 until count) {
            val angle = (i / count.toFloat()) * PI.toFloat() * 2f + timeSec * 0.45f
            val distX = (78f + (i % 3) * 18f) * s
            val distY = (85f + (i % 2) * 26f) * s
            val px = cx + cos(angle) * distX
            val py = (gy - 115f * s) + sin(angle) * distY * 0.85f
            val r = (5.2f + (i % 2) * 2.4f) * s
            drawFourPointStar(path, px, py, r, if (hasStarfall && i % 2 == 0) Color(0xFFFFE066) else rimColor)
        }
    }
}

private fun DrawScope.drawPlatformLayer(
    path: Path,
    cx: Float,
    gy: Float,
    s: Float,
    pedRx: Float,
    colors: ExecutingColors,
    petHopFraction: Float
) {
    val rx = pedRx * s
    val ry = 23f * s
    val height = 14f * s
    val pedTop = if (colors.isDark) colors.surfaceElevated else Color.White
    val pedSide = if (colors.isDark) colors.surfaceRecessed else colors.surfaceMuted

    // Ambient glow beneath platform
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.32f else 0.18f), Color.Transparent),
            center = Offset(cx, gy + 12f * s),
            radius = rx * 1.25f
        ),
        topLeft = Offset(cx - rx * 1.25f, gy - ry * 0.6f),
        size = Size(rx * 2.5f, ry * 2.4f)
    )

    // Extruded bottom thickness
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

    // Top oval surface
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

    // Contact shadow shrinking cleanly when pet jumps
    val shadowScale = (1f - petHopFraction * 0.42f).coerceIn(0.45f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = (if (colors.isDark) 0.48f else 0.16f) * shadowScale),
        topLeft = Offset(cx - rx * 0.56f * shadowScale, gy - ry * 0.36f * shadowScale),
        size = Size(rx * 1.12f * shadowScale, ry * 0.72f * shadowScale)
    )
}

private fun DrawScope.drawTailLayer(
    path: Path,
    bodyCx: Float,
    bodyCy: Float,
    s: Float,
    stage: PetStage,
    tailSwayDeg: Float,
    curlSleep: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color,
    isDark: Boolean
) {
    val pivot = Offset(bodyCx + 28f * s, bodyCy + 24f * s)
    withTransform({
        rotate(degrees = tailSwayDeg * (1f - curlSleep * 0.7f), pivot = pivot)
    }) {
        path.reset()
        when (stage) {
            PetStage.BABY -> {
                path.moveTo(bodyCx + 24f * s, bodyCy + 22f * s)
                path.cubicTo(
                    bodyCx + 58f * s, bodyCy + 22f * s,
                    bodyCx + 72f * s, bodyCy + 4f * s,
                    bodyCx + 64f * s, bodyCy - 12f * s
                )
                path.cubicTo(
                    bodyCx + 58f * s, bodyCy - 22f * s,
                    bodyCx + 44f * s, bodyCy - 16f * s,
                    bodyCx + 46f * s, bodyCy - 4f * s
                )
                path.cubicTo(
                    bodyCx + 48f * s, bodyCy + 6f * s,
                    bodyCx + 36f * s, bodyCy + 10f * s,
                    bodyCx + 22f * s, bodyCy + 10f * s
                )
                path.close()
            }
            PetStage.YOUNG -> {
                path.moveTo(bodyCx + 32f * s, bodyCy + 34f * s)
                path.cubicTo(
                    bodyCx + 74f * s, bodyCy + 34f * s,
                    bodyCx + 94f * s, bodyCy + 2f * s,
                    bodyCx + 85f * s, bodyCy - 34f * s
                )
                path.cubicTo(
                    bodyCx + 79f * s, bodyCy - 56f * s,
                    bodyCx + 92f * s, bodyCy - 68f * s,
                    bodyCx + 82f * s, bodyCy - 78f * s
                )
                path.cubicTo(
                    bodyCx + 73f * s, bodyCy - 86f * s,
                    bodyCx + 62f * s, bodyCy - 70f * s,
                    bodyCx + 67f * s, bodyCy - 42f * s
                )
                path.cubicTo(
                    bodyCx + 73f * s, bodyCy - 8f * s,
                    bodyCx + 54f * s, bodyCy + 18f * s,
                    bodyCx + 28f * s, bodyCy + 20f * s
                )
                path.close()
            }
            PetStage.ELITE -> {
                path.moveTo(bodyCx + 30f * s, bodyCy + 44f * s)
                path.cubicTo(
                    bodyCx + 80f * s, bodyCy + 44f * s,
                    bodyCx + 112f * s, bodyCy + 2f * s,
                    bodyCx + 104f * s, bodyCy - 50f * s
                )
                path.cubicTo(
                    bodyCx + 98f * s, bodyCy - 84f * s,
                    bodyCx + 82f * s, bodyCy - 98f * s,
                    bodyCx + 72f * s, bodyCy - 90f * s
                )
                path.cubicTo(
                    bodyCx + 62f * s, bodyCy - 84f * s,
                    bodyCx + 80f * s, bodyCy - 66f * s,
                    bodyCx + 84f * s, bodyCy - 40f * s
                )
                path.cubicTo(
                    bodyCx + 89f * s, bodyCy - 6f * s,
                    bodyCx + 68f * s, bodyCy + 28f * s,
                    bodyCx + 28f * s, bodyCy + 32f * s
                )
                path.close()
            }
            PetStage.LEGENDARY -> {
                path.moveTo(bodyCx + 32f * s, bodyCy + 50f * s)
                path.cubicTo(
                    bodyCx + 84f * s, bodyCy + 48f * s,
                    bodyCx + 118f * s, bodyCy + 4f * s,
                    bodyCx + 108f * s, bodyCy - 50f * s
                )
                path.cubicTo(
                    bodyCx + 100f * s, bodyCy - 92f * s,
                    bodyCx + 124f * s, bodyCy - 126f * s,
                    bodyCx + 98f * s, bodyCy - 156f * s
                )
                path.cubicTo(
                    bodyCx + 82f * s, bodyCy - 170f * s,
                    bodyCx + 64f * s, bodyCy - 158f * s,
                    bodyCx + 78f * s, bodyCy - 138f * s
                )
                path.cubicTo(
                    bodyCx + 92f * s, bodyCy - 118f * s,
                    bodyCx + 78f * s, bodyCy - 88f * s,
                    bodyCx + 88f * s, bodyCy - 48f * s
                )
                path.cubicTo(
                    bodyCx + 96f * s, bodyCy - 6f * s,
                    bodyCx + 72f * s, bodyCy + 30f * s,
                    bodyCx + 30f * s, bodyCy + 34f * s
                )
                path.close()
            }
        }

        if (silhouette) {
            drawPath(path, color = silhouetteColor)
            return@withTransform
        }

        clipPath(path) {
            drawPath(
                path,
                brush = Brush.linearGradient(
                    colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                    start = Offset(bodyCx + 35f * s, bodyCy - 60f * s),
                    end = Offset(bodyCx + 95f * s, bodyCy + 45f * s)
                )
            )
            // Tabby rings & cream tip
            val tipCenter = when (stage) {
                PetStage.BABY -> Offset(bodyCx + 55f * s, bodyCy - 11f * s)
                PetStage.YOUNG -> Offset(bodyCx + 76f * s, bodyCy - 72f * s)
                PetStage.ELITE -> Offset(bodyCx + 76f * s, bodyCy - 86f * s)
                PetStage.LEGENDARY -> Offset(bodyCx + 86f * s, bodyCy - 148f * s)
            }
            drawCircle(color = CatCoatColors.cream, radius = 12f * s, center = tipCenter)
            for (i in 1..3) {
                drawOval(
                    color = CatCoatColors.stripe.copy(alpha = 0.72f),
                    topLeft = Offset(bodyCx + (42f + i * 14f) * s, bodyCy + (14f - i * 18f) * s),
                    size = Size(18f * s, 7.5f * s)
                )
            }
        }
        drawPath(
            path,
            color = rimColor.copy(alpha = if (isDark) 0.55f else 0.35f),
            style = Stroke(width = 2.0f * s)
        )
        drawPath(
            path,
            color = CatCoatColors.outline.copy(alpha = 0.28f),
            style = Stroke(width = 1.2f * s)
        )
    }
}

private fun DrawScope.drawBodyLayer(
    path: Path,
    auxPath: Path,
    bodyCx: Float,
    bodyCy: Float,
    headCy: Float,
    layout: CatStageLayout,
    s: Float,
    scaleX: Float,
    scaleY: Float,
    stage: PetStage,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color,
    isDark: Boolean
) {
    val bw = layout.bodyWidth * s * scaleX
    val bh = layout.bodyHeight * s * scaleY
    path.reset()
    path.moveTo(bodyCx, bodyCy - bh)
    path.cubicTo(
        bodyCx + bw * 0.72f, bodyCy - bh,
        bodyCx + bw * 1.04f, bodyCy - bh * 0.22f,
        bodyCx + bw * 0.98f, bodyCy + bh * 0.54f
    )
    path.cubicTo(
        bodyCx + bw * 0.94f, bodyCy + bh * 0.94f,
        bodyCx + bw * 0.52f, bodyCy + bh,
        bodyCx, bodyCy + bh
    )
    path.cubicTo(
        bodyCx - bw * 0.52f, bodyCy + bh,
        bodyCx - bw * 0.94f, bodyCy + bh * 0.94f,
        bodyCx - bw * 0.98f, bodyCy + bh * 0.54f
    )
    path.cubicTo(
        bodyCx - bw * 1.04f, bodyCy - bh * 0.22f,
        bodyCx - bw * 0.72f, bodyCy - bh,
        bodyCx, bodyCy - bh
    )
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    clipPath(path) {
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                center = Offset(bodyCx - bw * 0.28f, bodyCy - bh * 0.24f),
                radius = maxOf(bw, bh) * 1.65f
            )
        )
        // Side tabby stripes
        for (side in listOf(-1f, 1f)) {
            for (dy in listOf(-0.28f, 0.02f, 0.32f)) {
                val ySt = bodyCy + bh * dy
                auxPath.reset()
                auxPath.moveTo(bodyCx + side * bw * 0.42f, ySt)
                auxPath.quadraticTo(
                    bodyCx + side * bw * 0.76f, ySt - 4f * s,
                    bodyCx + side * bw * 0.96f, ySt + 4f * s
                )
                auxPath.quadraticTo(
                    bodyCx + side * bw * 0.70f, ySt + 6f * s,
                    bodyCx + side * bw * 0.42f, ySt + 6f * s
                )
                auxPath.close()
                drawPath(auxPath, color = CatCoatColors.stripeSoft.copy(alpha = 0.65f))
            }
        }
        // Creamy chest bib / mane
        val chestW = bw * (if (stage == PetStage.LEGENDARY) 0.68f else 0.54f)
        drawOval(
            color = CatCoatColors.cream,
            topLeft = Offset(bodyCx - chestW, bodyCy - bh * 0.78f),
            size = Size(chestW * 2f, bh * 1.48f)
        )
        // Under-chin cast shadow
        drawOval(
            color = CatCoatColors.deepShade.copy(alpha = 0.44f),
            topLeft = Offset(bodyCx - bw * 0.65f, headCy + layout.headRy * 0.72f * s),
            size = Size(bw * 1.3f, 22f * s)
        )
        // Theme rim light on right shoulder
        auxPath.reset()
        auxPath.moveTo(bodyCx + bw * 0.46f, bodyCy - bh * 0.82f)
        auxPath.cubicTo(
            bodyCx + bw * 0.92f, bodyCy - bh * 0.25f,
            bodyCx + bw * 0.96f, bodyCy + bh * 0.42f,
            bodyCx + bw * 0.72f, bodyCy + bh * 0.88f
        )
        drawPath(
            auxPath,
            color = rimColor.copy(alpha = if (isDark) 0.62f else 0.42f),
            style = Stroke(width = 4.2f * s, cap = StrokeCap.Round)
        )
    }

    drawPath(
        path,
        color = CatCoatColors.outline.copy(alpha = 0.28f),
        style = Stroke(width = 1.3f * s)
    )
}

private fun DrawScope.drawPawsLayer(
    path: Path,
    bodyCx: Float,
    bodyCy: Float,
    petBaseY: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    pawLickMix: Float,
    curlSleep: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val pawY = petBaseY - 4f * s
    val spread = (14.5f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f)
    val pawRx = 11.5f * s
    val pawRy = 8.8f * s

    // Tucked hind paws beside hips
    for (side in listOf(-1f, 1f)) {
        val hxP = bodyCx + side * (layout.bodyWidth * 0.82f * s)
        if (silhouette) {
            drawOval(
                color = silhouetteColor,
                topLeft = Offset(hxP - 10f * s, pawY - 10f * s),
                size = Size(20f * s, 14f * s)
            )
        } else {
            drawOval(
                color = CatCoatColors.deepShade,
                topLeft = Offset(hxP - 10f * s, pawY - 10f * s),
                size = Size(20f * s, 14f * s)
            )
            drawOval(
                color = CatCoatColors.cream,
                topLeft = Offset(hxP - 7f * s, pawY - 8.5f * s),
                size = Size(14f * s, 10f * s)
            )
        }
    }

    // Forelegs + front paws
    val legTopY = bodyCy - layout.bodyHeight * 0.20f * s
    for (side in listOf(-1f, 1f)) {
        val px = bodyCx + side * spread
        val liftY = if (side > 0f) -pawLickMix * 34f * s else 0f
        val liftX = if (side > 0f) -pawLickMix * 10f * s else 0f

        if (!silhouette) {
            val legLeft = px + liftX - 9f * s
            val legRight = px + liftX + 9f * s
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                    startX = legLeft,
                    endX = legRight
                ),
                topLeft = Offset(legLeft, legTopY + liftY * 0.45f),
                size = Size(18f * s, (pawY + liftY - (legTopY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                cornerRadius = CornerRadius(8f * s, 8f * s)
            )
            // Tabby arm bands
            val legH = (pawY - legTopY).coerceAtLeast(10f * s)
            for (t in listOf(0.32f, 0.58f)) {
                val bandY = legTopY + legH * t + liftY * 0.65f
                drawRoundRect(
                    color = CatCoatColors.stripe.copy(alpha = 0.65f),
                    topLeft = Offset(legLeft + 1.5f * s, bandY),
                    size = Size(15f * s, 3.2f * s),
                    cornerRadius = CornerRadius(2f * s, 2f * s)
                )
            }
        }

        // Front paw
        val pCx = px + liftX
        val pCy = pawY + liftY
        if (silhouette) {
            drawOval(
                color = silhouetteColor,
                topLeft = Offset(pCx - pawRx, pCy - pawRy),
                size = Size(pawRx * 2f, pawRy * 2f)
            )
        } else {
            drawOval(
                color = CatCoatColors.midtone,
                topLeft = Offset(pCx - pawRx, pCy - pawRy),
                size = Size(pawRx * 2f, pawRy * 2f)
            )
            drawOval(
                color = CatCoatColors.cream,
                topLeft = Offset(pCx - pawRx * 0.85f, pCy - pawRy * 0.78f),
                size = Size(pawRx * 1.65f, pawRy * 1.48f)
            )
            drawOval(
                color = CatCoatColors.outline.copy(alpha = 0.28f),
                topLeft = Offset(pCx - pawRx, pCy - pawRy),
                size = Size(pawRx * 2f, pawRy * 2f),
                style = Stroke(width = 1.2f * s)
            )
            for (toe in listOf(-0.35f, 0.35f)) {
                val tx = pCx + toe * pawRx
                drawLine(
                    color = CatCoatColors.outline.copy(alpha = 0.28f),
                    start = Offset(tx, pCy + 1.5f * s),
                    end = Offset(tx, pCy + pawRy - 1f * s),
                    strokeWidth = 1.1f * s,
                    cap = StrokeCap.Round
                )
            }
            if (stage == PetStage.LEGENDARY) {
                path.reset()
                path.moveTo(pCx - 7f * s, pCy - 11f * s)
                path.quadraticTo(pCx, pCy - 8f * s, pCx + 7f * s, pCy - 11f * s)
                drawPath(path, color = rimColor.copy(alpha = 0.65f), style = Stroke(width = 1.8f * s, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawEarsLayer(
    path: Path,
    auxPath: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    leftTwitchDeg: Float,
    rightTwitchDeg: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s
    val earH = layout.earHeight * s
    val earSpread = layout.earSpread * s

    for (side in listOf(-1f, 1f)) {
        val baseX = hx + side * earSpread * 0.56f
        val baseY = hy - hh * 0.58f
        val tipX = hx + side * earSpread * 1.14f
        val tipY = hy - hh - earH * 0.60f
        val outerX = hx + side * hw * 0.90f
        val outerY = hy - hh * 0.08f
        val twitch = if (side < 0f) leftTwitchDeg else rightTwitchDeg

        withTransform({
            rotate(degrees = twitch, pivot = Offset(baseX, baseY))
        }) {
            path.reset()
            path.moveTo(baseX, baseY)
            path.quadraticTo(hx + side * earSpread * 0.95f, tipY - 4f * s, tipX, tipY)
            path.quadraticTo(hx + side * hw * 0.98f, tipY + earH * 0.42f, outerX, outerY)
            path.close()

            if (silhouette) {
                drawPath(path, color = silhouetteColor)
            } else {
                clipPath(path) {
                    drawPath(
                        path,
                        brush = Brush.linearGradient(
                            colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                            start = Offset(baseX, tipY),
                            end = Offset(outerX, outerY)
                        )
                    )
                    if (side > 0f) {
                        auxPath.reset()
                        auxPath.moveTo(tipX, tipY)
                        auxPath.quadraticTo(hx + side * hw * 0.98f, tipY + earH * 0.42f, outerX, outerY)
                        drawPath(auxPath, color = rimColor, style = Stroke(width = 3.8f * s, cap = StrokeCap.Round))
                    }
                }
                drawPath(path, color = CatCoatColors.outline.copy(alpha = 0.28f), style = Stroke(width = 1.2f * s))

                // Inner pink ear shell
                val ibx = hx + side * earSpread * 0.66f
                val iby = hy - hh * 0.44f
                val itx = hx + side * earSpread * 1.06f
                val ity = tipY + 10.5f * s
                val iox = hx + side * hw * 0.78f
                val ioy = hy - hh * 0.16f
                auxPath.reset()
                auxPath.moveTo(ibx, iby)
                auxPath.quadraticTo(itx - side * 2f * s, ity, itx, ity)
                auxPath.quadraticTo(iox, ioy - 5f * s, iox, ioy)
                auxPath.close()
                drawPath(
                    auxPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(CatCoatColors.earInner, CatCoatColors.earInnerShade),
                        startY = ity,
                        endY = ioy
                    )
                )

                // Lynx tufts on Elite & Legendary
                if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                    val tuftLen = (if (stage == PetStage.ELITE) 9f else 13f) * s
                    auxPath.reset()
                    auxPath.moveTo(tipX - side * 3f * s, tipY + 3f * s)
                    auxPath.lineTo(tipX + side * tuftLen * 0.4f, tipY - tuftLen)
                    auxPath.lineTo(tipX + side * 4f * s, tipY + 5f * s)
                    auxPath.close()
                    drawPath(auxPath, color = CatCoatColors.cream)
                }
            }
        }
    }
}

private fun DrawScope.drawHeadLayer(
    path: Path,
    auxPath: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    accent: Color,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s

    path.reset()
    path.moveTo(hx, hy - hh)
    path.cubicTo(hx + hw * 0.62f, hy - hh, hx + hw * 0.98f, hy - hh * 0.48f, hx + hw, hy + hh * 0.14f)
    path.cubicTo(hx + hw * 1.02f, hy + hh * 0.72f, hx + hw * 0.58f, hy + hh, hx, hy + hh)
    path.cubicTo(hx - hw * 0.58f, hy + hh, hx - hw * 1.02f, hy + hh * 0.72f, hx - hw, hy + hh * 0.14f)
    path.cubicTo(hx - hw * 0.98f, hy - hh * 0.48f, hx - hw * 0.62f, hy - hh, hx, hy - hh)
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    clipPath(path) {
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                center = Offset(hx - hw * 0.25f, hy - hh * 0.34f),
                radius = hw * 1.55f
            )
        )

        // Forehead tabby "M" markings (matching 1705.png)
        for (dx in listOf(-8f, 0f, 8f)) {
            val topX = hx + dx * s
            val hLen = (if (dx == 0f) 24f else 21f) * s
            auxPath.reset()
            auxPath.moveTo(topX - 3f * s, hy - hh + 3f * s)
            auxPath.quadraticTo(topX, hy - hh + hLen, topX + (if (dx == 0f) 0f else -dx * 0.3f * s), hy - hh + hLen + 3f * s)
            auxPath.quadraticTo(topX + 3f * s, hy - hh + hLen * 0.5f, topX + 3f * s, hy - hh + 3f * s)
            auxPath.close()
            drawPath(auxPath, color = CatCoatColors.stripe.copy(alpha = 0.78f))
        }

        // Cheek tabby stripes
        for (side in listOf(-1f, 1f)) {
            for (row in listOf(0.04f, 0.26f)) {
                auxPath.reset()
                auxPath.moveTo(hx + side * hw * 0.56f, hy + hh * row)
                auxPath.quadraticTo(hx + side * hw * 0.82f, hy + hh * (row + 0.05f), hx + side * hw * 0.96f, hy + hh * (row + 0.16f))
                auxPath.quadraticTo(hx + side * hw * 0.76f, hy + hh * (row + 0.12f), hx + side * hw * 0.56f, hy + hh * (row + 0.06f))
                auxPath.close()
                drawPath(auxPath, color = CatCoatColors.stripe.copy(alpha = 0.72f))
            }
        }

        // Creamy muzzle cushion & chin
        for (side in listOf(-1f, 1f)) {
            drawOval(
                color = CatCoatColors.cream.copy(alpha = 0.90f),
                topLeft = Offset(hx + side * 7f * s - 16f * s, hy + hh * 0.24f),
                size = Size(32f * s, 21f * s)
            )
        }
        drawOval(
            color = CatCoatColors.cream.copy(alpha = 0.76f),
            topLeft = Offset(hx - 20f * s, hy + hh * 0.42f),
            size = Size(40f * s, 19f * s)
        )

        // Theme rim light on right temple & cheek
        auxPath.reset()
        auxPath.moveTo(hx + hw * 0.26f, hy - hh * 0.96f)
        auxPath.cubicTo(
            hx + hw * 0.86f, hy - hh * 0.76f,
            hx + hw * 1.02f, hy - hh * 0.10f,
            hx + hw * 0.94f, hy + hh * 0.54f
        )
        drawPath(auxPath, color = rimColor, style = Stroke(width = 4.6f * s, cap = StrokeCap.Round))
    }

    drawPath(path, color = CatCoatColors.outline.copy(alpha = 0.30f), style = Stroke(width = 1.4f * s))

    // Legendary glowing Head Mark
    if (stage == PetStage.LEGENDARY) {
        val mx = hx
        val my = hy - hh * 0.48f
        drawCircle(color = accent.copy(alpha = 0.38f), radius = 12f * s, center = Offset(mx, my))
        auxPath.reset()
        auxPath.moveTo(mx, my - 10.5f * s)
        auxPath.lineTo(mx + 6.2f * s, my)
        auxPath.lineTo(mx, my + 10.5f * s)
        auxPath.lineTo(mx - 6.2f * s, my)
        auxPath.close()
        drawPath(auxPath, color = Color(0xFFFFE078))

        auxPath.reset()
        auxPath.moveTo(mx, my - 6.2f * s)
        auxPath.lineTo(mx + 3.6f * s, my)
        auxPath.lineTo(mx, my + 6.2f * s)
        auxPath.lineTo(mx - 3.6f * s, my)
        auxPath.close()
        drawPath(auxPath, color = accent)
        drawCircle(color = Color.White, radius = 1.6f * s, center = Offset(mx - 1f * s, my - 2f * s))
    }
}

private fun DrawScope.drawEyesLayer(
    path: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    eyeOpenness: Float,
    happyMix: Float,
    sleepyMix: Float,
    curlSleep: Float,
    lookOffset: Offset,
    rimColor: Color
) {
    val ey = hy + layout.eyeYOffset * s
    val eyeRx = layout.eyeRx * s
    val eyeRy = layout.eyeRy * s
    val eyeX = layout.eyeX * s

    for (side in listOf(-1f, 1f)) {
        val ex = hx + side * eyeX

        if (eyeOpenness < 0.16f || curlSleep > 0.7f) {
            // Closed happy arc (^ ^) when stroked/tapped, calm gentle closed arc (- -) when asleep
            path.reset()
            val arcDir = if (happyMix > 0.4f) -1f else 0.45f
            path.moveTo(ex - eyeRx * 0.85f, ey)
            path.quadraticTo(ex, ey + arcDir * eyeRy * 0.62f, ex + eyeRx * 0.85f, ey)
            drawPath(
                path,
                color = Color(0xFF2D170E),
                style = Stroke(width = 2.8f * s, cap = StrokeCap.Round)
            )
            continue
        }

        val currentRy = (eyeRy * eyeOpenness).coerceAtLeast(3f * s)
        val gx = lookOffset.x * eyeRx * 0.24f
        val gyOff = lookOffset.y * eyeRy * 0.20f

        // Subtle outer sclera rim (matching 1705.png)
        drawOval(
            color = Color(0xFFF4EEE6),
            topLeft = Offset(ex + side * 2f * s - eyeRx * 1.04f, ey - currentRy * 0.96f),
            size = Size(eyeRx * 2.08f, currentRy * 1.92f)
        )
        // Outer dark amber-brown iris ring
        drawOval(
            color = CatCoatColors.irisDark,
            topLeft = Offset(ex - eyeRx, ey - currentRy),
            size = Size(eyeRx * 2f, currentRy * 2f)
        )
        // Golden-amber iris gradient
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(CatCoatColors.irisMid, CatCoatColors.irisGlow),
                startY = ey - currentRy * 0.85f,
                endY = ey + currentRy * 0.85f
            ),
            topLeft = Offset(ex - eyeRx * 0.90f, ey - currentRy * 0.90f),
            size = Size(eyeRx * 1.80f, currentRy * 1.80f)
        )
        // Deep glossy pupil tracking drag/look offset
        val pRx = eyeRx * 0.62f
        val pRy = currentRy * 0.66f
        drawOval(
            color = CatCoatColors.pupil,
            topLeft = Offset(ex + gx - pRx, ey + gyOff - pRy),
            size = Size(pRx * 2f, pRy * 2f)
        )
        // Primary upper-left catchlight
        drawOval(
            color = Color.White,
            topLeft = Offset(ex + gx * 0.4f - eyeRx * 0.56f, ey + gyOff * 0.4f - currentRy * 0.58f),
            size = Size(eyeRx * 0.54f, currentRy * 0.48f)
        )
        // Secondary lower-right catchlight
        drawOval(
            color = Color.White.copy(alpha = 0.86f),
            topLeft = Offset(ex + gx * 0.4f + eyeRx * 0.14f, ey + gyOff * 0.4f + currentRy * 0.18f),
            size = Size(eyeRx * 0.25f, currentRy * 0.22f)
        )
        // Subtle theme reflection glint
        drawCircle(
            color = rimColor.copy(alpha = 0.44f),
            radius = eyeRx * 0.12f,
            center = Offset(ex + side * eyeRx * 0.36f, ey - currentRy * 0.10f)
        )

        // Sleepy eyelid drape for night sleepy state
        if (sleepyMix > 0.1f) {
            path.reset()
            path.moveTo(ex - eyeRx, ey - currentRy * 0.15f)
            path.quadraticTo(ex, ey - currentRy * (1f - sleepyMix * 0.65f), ex + eyeRx, ey - currentRy * 0.15f)
            path.lineTo(ex + eyeRx, ey - currentRy * 1.05f)
            path.lineTo(ex - eyeRx, ey - currentRy * 1.05f)
            path.close()
            drawPath(path, color = CatCoatColors.midtone.copy(alpha = sleepyMix * 0.85f))
        }

        // Upper lash arch
        path.reset()
        path.moveTo(ex - eyeRx, ey - currentRy * 0.08f)
        path.quadraticTo(ex, ey - currentRy * 1.08f, ex + eyeRx, ey - currentRy * 0.08f)
        drawPath(path, color = Color(0xFF2D170E), style = Stroke(width = 2.5f * s, cap = StrokeCap.Round))
        if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
            val wx = ex + side * eyeRx * 1.02f
            val wy = ey - currentRy * 0.12f
            drawLine(
                color = Color(0xFF2D170E),
                start = Offset(wx - side * 2f * s, wy + 1f * s),
                end = Offset(wx + side * 4.5f * s, wy - 3f * s),
                strokeWidth = 2.2f * s,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawMouthLayer(
    path: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    yawnOpenness: Float
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s

    // Soft cheek blushes
    for (side in listOf(-1f, 1f)) {
        drawOval(
            color = Color(0xFFFF8C82).copy(alpha = 0.28f),
            topLeft = Offset(hx + side * hw * 0.54f - 10.5f * s, hy + hh * 0.28f),
            size = Size(21f * s, 12f * s)
        )
    }

    // Coral heart nose + specular
    val ny = hy + hh * 0.28f
    path.reset()
    path.moveTo(hx - 5f * s, ny - 2f * s)
    path.quadraticTo(hx, ny - 4.4f * s, hx + 5f * s, ny - 2f * s)
    path.quadraticTo(hx + 2.6f * s, ny + 4.4f * s, hx, ny + 4.4f * s)
    path.quadraticTo(hx - 2.6f * s, ny + 4.4f * s, hx - 5f * s, ny - 2f * s)
    path.close()
    drawPath(path, color = CatCoatColors.nosePink)
    drawOval(
        color = Color.White.copy(alpha = 0.72f),
        topLeft = Offset(hx - 3f * s, ny - 2.3f * s),
        size = Size(3f * s, 1.8f * s)
    )

    // Mouth: yawn oval OR gentle :3 smile
    val my = ny + 4.5f * s
    if (yawnOpenness > 0.15f) {
        val yawnW = 6.5f * s * (0.6f + 0.4f * yawnOpenness)
        val yawnH = 7.5f * s * yawnOpenness
        drawOval(
            color = Color(0xFF9F394D),
            topLeft = Offset(hx - yawnW, my),
            size = Size(yawnW * 2f, yawnH * 2f)
        )
        drawOval(
            color = Color(0xFFFF8FA3),
            topLeft = Offset(hx - yawnW * 0.55f, my + yawnH * 1.0f),
            size = Size(yawnW * 1.1f, yawnH * 0.7f)
        )
    } else {
        path.reset()
        path.moveTo(hx - 8.2f * s, my + 1.5f * s)
        path.quadraticTo(hx - 4.1f * s, my + 5.8f * s, hx, my + 1.2f * s)
        path.quadraticTo(hx + 4.1f * s, my + 5.8f * s, hx + 8.2f * s, my + 1.5f * s)
        drawPath(path, color = Color(0xFF5C3126), style = Stroke(width = 1.8f * s, cap = StrokeCap.Round))
    }

    // Delicate white whiskers
    for (side in listOf(-1f, 1f)) {
        val wx0 = hx + side * hw * 0.36f
        val wy0 = hy + hh * 0.36f
        for ((dyStart, dyEnd, len) in listOf(
            Triple(-4f, -3f, 34f),
            Triple(1f, 7f, 33f),
            Triple(5f, 13f, 29f)
        )) {
            path.reset()
            path.moveTo(wx0, wy0 + dyStart * s)
            path.quadraticTo(
                wx0 + side * len * 0.56f * s,
                wy0 + (dyStart + dyEnd) * 0.45f * s,
                wx0 + side * len * s,
                wy0 + dyEnd * s
            )
            drawPath(path, color = Color(0xFFFFFAF2).copy(alpha = 0.86f), style = Stroke(width = 1.3f * s, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawAccessoriesLayer(
    path: Path,
    auxPath: Path,
    cx: Float,
    gy: Float,
    bodyCy: Float,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    headTiltDeg: Float,
    activeAccessories: Set<PetAccessoryId>,
    accent: Color,
    goldAccent: Color,
    hopFraction: Float,
    timeSec: Float
) {
    val neckY = bodyCy - layout.bodyHeight * 0.68f * s

    // 3d unlock: Toy Ball resting beside paws (bounces lightly when pet hops!)
    if (PetAccessoryId.TOY_BALL in activeAccessories) {
        val bx = cx - 54f * s
        val bounce = -hopFraction * 10f * s
        val by = gy - 11f * s + bounce
        val br = 14f * s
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

    // 60d unlock: Flowing Scarf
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

    // 14d Bell / 180d Golden Collar / Young stage collar
    val showGoldenCollar = PetAccessoryId.GOLDEN_COLLAR in activeAccessories
    val showBell = PetAccessoryId.BELL in activeAccessories
    if (showGoldenCollar || showBell || stage == PetStage.YOUNG) {
        val collarColor = if (showGoldenCollar) goldAccent else accent
        val collarWidth = (if (showGoldenCollar) 8.2f else 6.8f) * s
        val cHalfW = 28f * s
        path.reset()
        path.moveTo(cx - cHalfW, neckY - 2f * s)
        path.quadraticTo(cx, neckY + 12f * s, cx + cHalfW, neckY - 2f * s)
        drawPath(path, color = collarColor, style = Stroke(width = collarWidth, cap = StrokeCap.Round))
        drawPath(path, color = Color.White.copy(alpha = 0.4f), style = Stroke(width = 1.6f * s, cap = StrokeCap.Round))

        if (showBell) {
            val bellCenter = Offset(cx, neckY + 12f * s)
            drawCircle(color = Color(0xFFC98A1A), radius = 8.8f * s, center = bellCenter)
            drawCircle(color = Color(0xFFFFD65A), radius = 7.6f * s, center = bellCenter.copy(y = bellCenter.y - 1f * s))
            drawCircle(color = Color(0xFFFFF6C4), radius = 2.6f * s, center = Offset(bellCenter.x - 2.6f * s, bellCenter.y - 3f * s))
            drawCircle(color = Color(0xFF6E4506), radius = 2f * s, center = bellCenter.copy(y = bellCenter.y + 3.2f * s))
        } else if (showGoldenCollar) {
            val gemCenter = Offset(cx, neckY + 12f * s)
            drawCircle(color = Color(0xFFFFE078), radius = 8f * s, center = gemCenter)
            auxPath.reset()
            auxPath.moveTo(gemCenter.x, gemCenter.y - 6f * s)
            auxPath.lineTo(gemCenter.x + 4.8f * s, gemCenter.y)
            auxPath.lineTo(gemCenter.x, gemCenter.y + 6f * s)
            auxPath.lineTo(gemCenter.x - 4.8f * s, gemCenter.y)
            auxPath.close()
            drawPath(auxPath, color = accent)
        }
    }

    // 365d Halo & v1 Premium Starlight Crown (move gently with head tilt)
    withTransform({
        rotate(degrees = headTiltDeg, pivot = Offset(hx, hy))
    }) {
        if (PetAccessoryId.STARLIGHT_CROWN in activeAccessories) {
            val cyCrown = hy - layout.headRy * s - 12f * s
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
            val haloY = hy - layout.headRy * s - 40f * s + hover
            drawOval(
                color = goldAccent.copy(alpha = 0.34f),
                topLeft = Offset(hx - 38f * s, haloY - 10f * s),
                size = Size(76f * s, 20f * s),
                style = Stroke(width = 7f * s)
            )
            drawOval(
                color = Color(0xFFFFE066),
                topLeft = Offset(hx - 38f * s, haloY - 10f * s),
                size = Size(76f * s, 20f * s),
                style = Stroke(width = 3.5f * s)
            )
        }
    }
}

private fun DrawScope.drawPetEffectsLayer(
    path: Path,
    cx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    controller: PetAnimationController,
    accent: Color,
    gold: Color
) {
    // Sleepy Z's
    if (controller.sleepyMix > 0.45f || controller.curlSleepMix > 0.55f) {
        val zBaseX = cx + 52f * s
        val zBaseY = hy - layout.headRy * 0.7f * s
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
                drawHeartShape(path, px, py, (7.5f + (i % 2) * 2.5f) * s, Color(0xFFFF6B9D).copy(alpha = alpha))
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
                drawDiamondPolygon(path, px, py, 6.5f * s, palette[i % palette.size].copy(alpha = alpha), angle * 45f)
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
                drawDiamondPolygon(path, px, py, (8f + (i % 3) * 2f) * s, col.copy(alpha = alpha), p * 90f)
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
                    drawFourPointStar(path, px, py, 7.5f * s, confettiPalette[i % confettiPalette.size].copy(alpha = glowAlpha))
                } else {
                    drawDiamondPolygon(path, px, py, 6.2f * s, confettiPalette[i % confettiPalette.size].copy(alpha = glowAlpha), angle * 55f)
                }
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(path: Path, x: Float, y: Float, r: Float, color: Color) {
    path.reset()
    path.moveTo(x, y - r)
    path.quadraticTo(x + r * 0.22f, y - r * 0.22f, x + r, y)
    path.quadraticTo(x + r * 0.22f, y + r * 0.22f, x, y + r)
    path.quadraticTo(x - r * 0.22f, y + r * 0.22f, x - r, y)
    path.quadraticTo(x - r * 0.22f, y - r * 0.22f, x, y - r)
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawDiamondPolygon(path: Path, x: Float, y: Float, r: Float, color: Color, rotDeg: Float) {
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

private fun DrawScope.drawHeartShape(path: Path, x: Float, y: Float, r: Float, color: Color) {
    path.reset()
    path.moveTo(x, y + r * 0.6f)
    path.cubicTo(x - r * 1.15f, y - r * 0.1f, x - r * 0.65f, y - r * 0.95f, x, y - r * 0.35f)
    path.cubicTo(x + r * 0.65f, y - r * 0.95f, x + r * 1.15f, y - r * 0.1f, x, y + r * 0.6f)
    path.close()
    drawPath(path, color = color)
}
