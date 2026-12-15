package com.evorez.executing.ui.rewards

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.sin

private object PandaColors {
    val cream = Color(0xFFFCF9F5)
    val creamMid = Color(0xFFEBE4DA)
    val creamShade = Color(0xFFC9BFB3)
    val charcoalHi = Color(0xFF3E4554)
    val charcoal = Color(0xFF1E222A)
    val charcoalDeep = Color(0xFF0C0F14)
    val padPinkHi = Color(0xFFF4B6BA)
    val padPink = Color(0xFFD8848A)
    val bambooLight = Color(0xFF84CC16)
    val bambooMid = Color(0xFF65A30D)
    val bambooDark = Color(0xFF365314)
    val irisDark = Color(0xFF1A1410)
    val irisMid = Color(0xFF6B4423)
    val irisGlow = Color(0xFFD97706)
    val noseTop = Color(0xFF474C59)
    val noseMid = Color(0xFF1E222A)
    val noseShadow = Color(0xFF090B0E)
}

private data class PandaStageLayout(
    val bodyW: Float,
    val bodyH: Float,
    val headRx: Float,
    val headRy: Float,
    val earR: Float,
    val eyeRx: Float,
    val eyeRy: Float,
    val eyeX: Float,
    val pedRx: Float
)

private fun pandaLayoutFor(stage: PetStage): PandaStageLayout = when (stage) {
    PetStage.BABY -> PandaStageLayout(48f, 40f, 47f, 40f, 16f, 8.0f, 6.8f, 18.5f, 88f)
    PetStage.YOUNG -> PandaStageLayout(55f, 52f, 47f, 40f, 17.5f, 7.6f, 6.4f, 18.0f, 98f)
    PetStage.ELITE -> PandaStageLayout(60f, 60f, 46.5f, 39.5f, 18.5f, 7.4f, 6.2f, 17.5f, 108f)
    PetStage.LEGENDARY -> PandaStageLayout(64f, 65f, 47.5f, 40f, 19.5f, 7.4f, 6.2f, 17.8f, 116f)
}

@Composable
fun PetPandaCanvas(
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
    val pathA = remember { Path() }
    val pathB = remember { Path() }
    val pathC = remember { Path() }

    Box(modifier = modifier.petInteractiveGestures(interactive, controller, onTapPet)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val s = minOf(w / 280f, h / 320f)
            val timeSec = controller?.timeSec ?: 0f
            val weightX = (controller?.weightShiftX ?: 0f) * s
            val waddle = if (controller?.animState == PetAnimState.ALL_TASKS_DONE) {
                sin(timeSec * 5.2f) * 6.5f * s
            } else {
                0f
            }
            val cx = w * 0.5f + weightX + (controller?.danceSwayX ?: 0f) * s + waddle + (controller?.purrJitter ?: 0f) * s
            val gy = h * 0.86f
            val layout = pandaLayoutFor(stage)

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.44f else 0.32f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            val hopY = (controller?.hopOffsetDp ?: 0f) * s
            val hopSquashX = controller?.hopSquashX ?: 1f
            val hopSquashY = controller?.hopSquashY ?: 1f
            val hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f)
            val breath = controller?.breathPhase ?: 0f
            val chestLift = (controller?.chestLiftDp ?: 0f) * s
            val headBob = (controller?.headBobDp ?: 0f) * s
            val curlSleep = controller?.curlSleepMix ?: 0f
            val stretch = controller?.stretchMix ?: 0f

            if (!silhouetteMode) {
                drawUE5ContactShadow(
                    cx = cx,
                    gy = gy + 2f * s,
                    rx = layout.bodyW * 1.15f * s * hopSquashX,
                    ry = 11f * s,
                    hopFraction = hopFraction,
                    intensity = if (colors.isDark) 0.92f else 0.62f
                )
            }

            val bodyScaleY = ((1f + breath * 0.025f - stretch * 0.12f - curlSleep * 0.22f) * hopSquashY).coerceIn(0.66f, 1.18f)
            val bodyScaleX = ((1f - breath * 0.015f + stretch * 0.10f + curlSleep * 0.20f) * hopSquashX).coerceIn(0.84f, 1.34f)
            val baseY = gy + hopY + curlSleep * 12f * s
            val bw = layout.bodyW * s * bodyScaleX
            val bh = layout.bodyH * s * bodyScaleY
            val bcy = baseY - bh + chestLift * 0.35f
            val hcx = cx + weightX * 0.35f + (controller?.headLeanDeg ?: 0f) * 0.30f * s
            val hcy = baseY - (bh * 1.92f + layout.headRy * 0.65f * s) + (if (stage == PetStage.BABY) 6f * s else 2f * s) +
                chestLift * 0.65f + headBob + stretch * 8f * s + curlSleep * bh * 0.7f
            val tilt = (if (stage == PetStage.BABY) 5f else 2f) + (controller?.headLeanDeg ?: 0f) + curlSleep * 10f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Round velvety panda pom-pom tail
            if (useSilhouette) {
                drawCircle(silCol, radius = 10f * s, center = Offset(cx + bw * 0.84f, baseY - 14f * s))
            } else {
                drawCircle(
                    brush = Brush.radialGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep)),
                    radius = 10f * s,
                    center = Offset(cx + bw * 0.84f, baseY - 14f * s)
                )
            }

            // Chubby PBR Panda Torso + Sculpted Charcoal Shoulder Saddle
            pathA.reset()
            pathA.moveTo(cx, bcy - bh)
            pathA.cubicTo(cx + bw * 0.78f, bcy - bh, cx + bw * 1.06f, bcy - bh * 0.16f, cx + bw * 0.98f, bcy + bh * 0.56f)
            pathA.cubicTo(cx + bw * 0.92f, bcy + bh * 0.96f, cx + bw * 0.50f, bcy + bh, cx, bcy + bh)
            pathA.cubicTo(cx - bw * 0.50f, bcy + bh, cx - bw * 0.92f, bcy + bh * 0.96f, cx - bw * 0.98f, bcy + bh * 0.56f)
            pathA.cubicTo(cx - bw * 1.06f, bcy - bh * 0.16f, cx - bw * 0.78f, bcy - bh, cx, bcy - bh)
            pathA.close()

            if (useSilhouette) {
                drawPath(pathA, color = silCol)
            } else {
                clipPath(pathA) {
                    drawPath(
                        pathA,
                        brush = Brush.radialGradient(
                            colors = listOf(PandaColors.cream, PandaColors.creamMid, PandaColors.creamShade),
                            center = Offset(cx - bw * 0.20f, bcy + bh * 0.15f),
                            radius = maxOf(bw, bh) * 1.6f
                        )
                    )
                    drawOval(
                        brush = Brush.verticalGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep)),
                        topLeft = Offset(cx - bw * 1.15f, bcy - bh * 1.12f),
                        size = Size(bw * 2.3f, bh * 0.95f)
                    )
                    drawFurStrandField(
                        cx = cx,
                        cy = bcy,
                        rx = bw * 0.92f,
                        ry = bh * 0.90f,
                        s = s,
                        highlightColor = PandaColors.cream,
                        shadowColor = PandaColors.charcoalDeep,
                        rows = 8,
                        cols = 10,
                        flowAngleDeg = 90f,
                        strandLenDp = 10.5f,
                        alpha = 0.34f
                    )
                    // Under-chin cast AO
                    drawOval(
                        brush = Brush.radialGradient(listOf(PandaColors.charcoalDeep.copy(alpha = 0.50f), Color.Transparent)),
                        topLeft = Offset(cx - bw * 0.68f, bcy - bh * 1.08f),
                        size = Size(bw * 1.36f, 24f * s)
                    )
                }
                pathB.reset()
                pathB.moveTo(cx + bw * 0.50f, bcy - bh * 0.76f)
                pathB.cubicTo(cx + bw * 0.94f, bcy - bh * 0.16f, cx + bw * 0.94f, bcy + bh * 0.45f, cx + bw * 0.68f, bcy + bh * 0.88f)
                drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.2f, alpha = 0.34f)
            }

            // Seated Hind Feet WITH Plush 3D Pink Toe Pads + Chubby Charcoal Forearms
            val footY = baseY - 12f * s
            for (side in listOf(-1f, 1f)) {
                val fx = cx + side * bw * 0.72f
                withTransform({
                    rotate(degrees = side * 18f, pivot = Offset(fx, footY))
                }) {
                    if (useSilhouette) {
                        drawOval(silCol, Offset(fx - 15f * s, footY - 12f * s), Size(30f * s, 24f * s))
                    } else {
                        drawOval(
                            brush = Brush.radialGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep)),
                            topLeft = Offset(fx - 15f * s, footY - 12f * s),
                            size = Size(30f * s, 24f * s)
                        )
                        drawOval(
                            brush = Brush.radialGradient(listOf(PandaColors.padPinkHi, PandaColors.padPink)),
                            topLeft = Offset(fx - 6.5f * s, footY - 3.5f * s),
                            size = Size(13f * s, 10f * s)
                        )
                        for (t in listOf(-5.5f, 0f, 5.5f)) {
                            drawCircle(
                                brush = Brush.radialGradient(listOf(PandaColors.padPinkHi, PandaColors.padPink)),
                                radius = 2.5f * s,
                                center = Offset(fx + t * s, footY - 7.5f * s)
                            )
                        }
                    }
                }

                val armX = cx + side * bw * 0.46f
                val knead = if (side < 0f) -(controller?.pawKneadLeft ?: 0f) * s else -(controller?.pawKneadRight ?: 0f) * s
                val armY = bcy - bh * 0.10f + (if (side > 0f) -(controller?.pawLickMix ?: 0f) * 18f * s else 0f) + knead
                withTransform({
                    rotate(degrees = -side * 16f, pivot = Offset(armX, armY))
                }) {
                    if (useSilhouette) {
                        drawRoundRect(silCol, Offset(armX - 11f * s, armY), Size(22f * s, 32f * s), CornerRadius(11f * s, 11f * s))
                    } else {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep)),
                            topLeft = Offset(armX - 11f * s, armY),
                            size = Size(22f * s, 30f * s),
                            cornerRadius = CornerRadius(11f * s, 11f * s)
                        )
                        drawAnatomicalPaw(
                            cx = armX,
                            cy = armY + 29f * s,
                            rx = 11.2f * s,
                            ry = 8.0f * s,
                            s = s,
                            furLight = PandaColors.charcoalHi,
                            furMid = PandaColors.charcoal,
                            furShadow = PandaColors.charcoalDeep,
                            clawColor = PandaColors.creamMid.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            // Fresh Glossy Bamboo Shoot held by Panda on Young+
            if (!useSilhouette && stage != PetStage.BABY) {
                val bamX = cx + 22f * s
                val bamY = bcy + bh * 0.10f
                withTransform({ rotate(degrees = -26f, pivot = Offset(bamX, bamY)) }) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(PandaColors.bambooLight, PandaColors.bambooMid, PandaColors.bambooDark)),
                        topLeft = Offset(bamX - 4.2f * s, bamY - 26f * s),
                        size = Size(8.4f * s, 44f * s),
                        cornerRadius = CornerRadius(4.2f * s, 4.2f * s)
                    )
                    drawLine(PandaColors.bambooDark, Offset(bamX - 4f * s, bamY - 8f * s), Offset(bamX + 4f * s, bamY - 8f * s), 1.6f * s)
                    drawLine(PandaColors.bambooDark, Offset(bamX - 4f * s, bamY + 6f * s), Offset(bamX + 4f * s, bamY + 6f * s), 1.6f * s)
                    pathB.reset()
                    pathB.moveTo(bamX + 4f * s, bamY - 18f * s)
                    pathB.quadraticTo(bamX + 18f * s, bamY - 26f * s, bamX + 20f * s, bamY - 14f * s)
                    pathB.quadraticTo(bamX + 12f * s, bamY - 12f * s, bamX + 4f * s, bamY - 18f * s)
                    pathB.close()
                    drawPath(pathB, Brush.linearGradient(listOf(PandaColors.bambooLight, PandaColors.bambooDark)))
                }
            }

            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s

                // Round velvety black ears with spherical rim highlight
                for (side in listOf(-1f, 1f)) {
                    val ex = hcx + side * hw * 0.72f
                    val ey = hcy - hh * 0.72f
                    val twitch = if (side < 0f) controller?.leftEarTwitchDeg ?: 0f else controller?.rightEarTwitchDeg ?: 0f
                    withTransform({ rotate(degrees = twitch, pivot = Offset(ex, ey)) }) {
                        if (useSilhouette) {
                            drawCircle(silCol, radius = layout.earR * s, center = Offset(ex, ey))
                        } else {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep),
                                    center = Offset(ex - 4f * s, ey - 5f * s),
                                    radius = layout.earR * 1.4f * s
                                ),
                                radius = layout.earR * s,
                                center = Offset(ex, ey)
                            )
                            if (side > 0f) {
                                drawArc(
                                    color = rimColor.copy(alpha = 0.42f),
                                    startAngle = -75f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    topLeft = Offset(ex - layout.earR * s, ey - layout.earR * s),
                                    size = Size(layout.earR * 2f * s, layout.earR * 2f * s),
                                    style = Stroke(2.2f * s, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }

                // Plump round cream Panda head + soft cheek tufts
                pathA.reset()
                pathA.moveTo(hcx, hcy - hh)
                pathA.cubicTo(hcx + hw * 0.66f, hcy - hh, hcx + hw * 1.04f, hcy - hh * 0.42f, hcx + hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx + hw * 1.00f, hcy + hh * 0.78f, hcx + hw * 0.56f, hcy + hh, hcx, hcy + hh)
                pathA.cubicTo(hcx - hw * 0.56f, hcy + hh, hcx - hw * 1.00f, hcy + hh * 0.78f, hcx - hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx - hw * 1.04f, hcy - hh * 0.42f, hcx - hw * 0.66f, hcy - hh, hcx, hcy - hh)
                pathA.close()

                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    for (side in listOf(-1f, 1f)) {
                        drawUE5FurTuft(
                            path = pathB,
                            baseX = hcx + side * hw * 0.94f,
                            baseY = hcy + hh * 0.30f,
                            tipX = hcx + side * (hw + 8f * s),
                            tipY = hcy + hh * 0.34f,
                            width = 9f * s,
                            lightColor = PandaColors.cream,
                            shadowColor = PandaColors.creamShade
                        )
                    }

                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            brush = Brush.radialGradient(
                                colors = listOf(PandaColors.cream, PandaColors.creamMid, PandaColors.creamShade),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.30f),
                                radius = hw * 1.6f
                            )
                        )
                        drawFurStrandField(
                            cx = hcx,
                            cy = hcy,
                            rx = hw * 0.88f,
                            ry = hh * 0.88f,
                            s = s,
                            highlightColor = PandaColors.cream,
                            shadowColor = PandaColors.creamShade,
                            rows = 6,
                            cols = 8,
                            flowAngleDeg = 90f,
                            strandLenDp = 7.5f,
                            alpha = 0.34f
                        )
                    }
                    pathB.reset()
                    pathB.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
                    pathB.cubicTo(hcx + hw * 0.90f, hcy - hh * 0.68f, hcx + hw * 1.02f, hcy + hh * 0.06f, hcx + hw * 0.88f, hcy + hh * 0.62f)
                    drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.4f, alpha = 0.36f)

                    // Legendary Zen Emerald Forehead Gem
                    if (stage == PetStage.LEGENDARY) {
                        val fy = hcy - hh * 0.52f
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFF34D399).copy(alpha = 0.45f), Color.Transparent)),
                            radius = 14f * s,
                            center = Offset(hcx, fy)
                        )
                        pathB.reset()
                        pathB.moveTo(hcx, fy - 9f * s)
                        pathB.lineTo(hcx + 6f * s, fy)
                        pathB.lineTo(hcx, fy + 9f * s)
                        pathB.lineTo(hcx - 6f * s, fy)
                        pathB.close()
                        drawPath(pathB, Brush.verticalGradient(listOf(Color(0xFFA7F3D0), Color(0xFF10B981))))
                    }

                    // Tilted realistic Panda eye patches + natural warm-brown eyes
                    val ey = hcy - 1f * s
                    val erx = layout.eyeRx * s
                    val ery = layout.eyeRy * s
                    val exOff = layout.eyeX * s
                    for (side in listOf(-1f, 1f)) {
                        val ex = hcx + side * exOff
                        withTransform({ rotate(degrees = side * 24f, pivot = Offset(ex, ey)) }) {
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep),
                                    center = Offset(ex - 2f * s, ey - 3f * s),
                                    radius = erx * 2.15f
                                ),
                                topLeft = Offset(ex - erx * 1.65f, ey - ery * 1.55f),
                                size = Size(erx * 3.30f, ery * 3.10f)
                            )
                        }

                        drawUE5Eye(
                            path = pathB,
                            cx = ex,
                            cy = ey,
                            rx = erx * 0.94f,
                            ry = ery * 0.94f,
                            s = s,
                            irisTop = PandaColors.irisDark,
                            irisMid = PandaColors.irisMid,
                            irisGlow = PandaColors.irisGlow,
                            eyeOpenness = controller?.eyeOpenness ?: 1f,
                            happyMix = controller?.happyEyesMix ?: 0f,
                            sleepyMix = controller?.sleepyMix ?: 0f,
                            curlSleep = curlSleep,
                            lookOffset = controller?.lookOffset ?: Offset.Zero,
                            lashSide = side,
                            eyelidColor = PandaColors.cream,
                            pupilScale = controller?.pupilScale ?: 1f,
                            almondTiltDeg = side * -5f
                        )
                    }

                    // Anatomical bear muzzle, philtrum, & sculpted glossy black nose
                    val sniff = controller?.sniffPulse ?: 0f
                    val ny = hcy + hh * 0.33f - sniff * 2.0f * s
                    val yawn = controller?.yawnOpenness ?: 0f
                    drawAnatomicalSnoutMuzzle(
                        path = pathB,
                        hx = hcx,
                        ny = ny,
                        s = s,
                        bridgeHighlight = PandaColors.cream,
                        muzzleLight = PandaColors.cream,
                        muzzleShade = PandaColors.creamShade,
                        lipColor = PandaColors.charcoal,
                        yawnOpenness = yawn,
                        whiskerAlpha = 0.08f,
                        muzzleWidthDp = 16.5f,
                        sniffPulse = sniff
                    )
                    drawUE5WetNose(
                        path = pathB,
                        nx = hcx,
                        ny = ny,
                        halfW = 6.2f * s * (1f + sniff * 0.08f),
                        height = 5.6f * s,
                        s = s,
                        topColor = PandaColors.noseTop,
                        midColor = PandaColors.noseMid,
                        shadowColor = PandaColors.noseShadow
                    )
                }
            }

            if (!useSilhouette) {
                drawSharedAccessoriesLayer(
                    path = pathA,
                    auxPath = pathB,
                    cx = cx,
                    gy = baseY,
                    neckY = bcy - bh * 0.68f,
                    hx = hcx,
                    hy = hcy,
                    headRy = layout.headRy,
                    s = s,
                    stage = stage,
                    headTiltDeg = tilt,
                    activeAccessories = activeAccessories,
                    accent = accent,
                    goldAccent = gold,
                    hopFraction = hopFraction,
                    timeSec = timeSec,
                    customCollarColor = PandaColors.bambooMid,
                    haloExtraClearanceDp = 38f
                )
            }

            if (!silhouetteMode && controller != null) {
                drawSharedEffectsLayer(
                    path = pathC,
                    cx = cx,
                    hy = hcy,
                    headRy = layout.headRy,
                    s = s,
                    controller = controller,
                    accent = accent,
                    gold = gold
                )
            }
        }
    }
}
