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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object PandaColors {
    val cream = Color(0xFFFAF7F2)
    val creamMid = Color(0xFFEDE6DC)
    val creamShade = Color(0xFFD4CBBF)
    val charcoal = Color(0xFF1E222A)
    val charcoalHi = Color(0xFF333946)
    val charcoalDeep = Color(0xFF101318)
    val padPink = Color(0xFFE5989B)
    val bambooLight = Color(0xFF65A30D)
    val bambooDark = Color(0xFF365314)
    val irisDark = Color(0xFF1E1B18)
    val irisAmber = Color(0xFF6B4423)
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
    PetStage.BABY -> PandaStageLayout(45f, 36f, 62f, 52f, 20f, 12.2f, 13.4f, 24f, 88f)
    PetStage.YOUNG -> PandaStageLayout(52f, 48f, 60f, 50f, 22f, 11.4f, 12.6f, 23f, 98f)
    PetStage.ELITE -> PandaStageLayout(56f, 56f, 58f, 48f, 23f, 10.8f, 12.0f, 22f, 108f)
    PetStage.LEGENDARY -> PandaStageLayout(60f, 62f, 58f, 48f, 24f, 10.8f, 12.0f, 22f, 116f)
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
    showScenicBackdrop: Boolean = true,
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
            val waddle = if (controller?.animState == PetAnimState.ALL_TASKS_DONE) {
                sin(timeSec * 6f) * 8f * s
            } else {
                sin(timeSec * 1.4f) * 2.2f * s
            }
            val cx = w * 0.5f + (controller?.danceSwayX ?: 0f) * s + waddle + (controller?.purrJitter ?: 0f) * s
            val gy = h * (if (showPlatform) 0.82f else 0.86f)
            val layout = pandaLayoutFor(stage)

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.82f else 0.68f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            if (showScenicBackdrop && !silhouetteMode) {
                drawBambooGroveBackdrop(pathA, w, h, s, colors.isDark, timeSec)
            }

            val hopY = (controller?.hopOffsetDp ?: 0f) * s
            val breath = controller?.breathPhase ?: 0f
            val curlSleep = controller?.curlSleepMix ?: 0f
            val stretch = controller?.stretchMix ?: 0f

            if (!silhouetteMode) {
                drawSharedAuraLayer(
                    path = pathC,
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
                    timeSec = timeSec,
                    evolveP = evolveP
                )
            }

            if (showPlatform && !silhouetteMode) {
                drawSharedPlatformLayer(
                    path = pathC,
                    cx = w * 0.5f,
                    gy = gy,
                    s = s,
                    pedRx = layout.pedRx,
                    colors = colors,
                    petHopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f)
                )
            }

            val bodyScaleY = (1f + breath * 0.025f - stretch * 0.12f - curlSleep * 0.22f).coerceIn(0.68f, 1.15f)
            val bodyScaleX = (1f - breath * 0.015f + stretch * 0.10f + curlSleep * 0.20f).coerceIn(0.86f, 1.30f)
            val baseY = gy + hopY + curlSleep * 12f * s
            val bw = layout.bodyW * s * bodyScaleX
            val bh = layout.bodyH * s * bodyScaleY
            val bcy = baseY - bh
            val hcx = cx + (controller?.headLeanDeg ?: 0f) * 0.30f * s
            val hcy = baseY - (bh * 1.92f + layout.headRy * 0.65f * s) + (if (stage == PetStage.BABY) 6f * s else 2f * s) + curlSleep * bh * 0.7f
            val tilt = (if (stage == PetStage.BABY) 5f else 2f) + (controller?.headLeanDeg ?: 0f) + curlSleep * 10f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Cute round pom-pom panda tail (peeking softly on side)
            if (useSilhouette) {
                drawCircle(silCol, radius = 10f * s, center = Offset(cx + bw * 0.84f, baseY - 14f * s))
            } else {
                drawCircle(PandaColors.charcoal, radius = 10f * s, center = Offset(cx + bw * 0.84f, baseY - 14f * s))
            }

            // Chubby Panda Torso + Black Shoulder Saddle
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
                            radius = maxOf(bw, bh) * 1.5f
                        )
                    )
                    // Charcoal shoulder band across chest
                    drawOval(
                        brush = Brush.verticalGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoal, PandaColors.charcoalDeep)),
                        topLeft = Offset(cx - bw * 1.15f, bcy - bh * 1.12f),
                        size = Size(bw * 2.3f, bh * 0.95f)
                    )
                    // Cream belly patch & rim
                    drawOval(
                        color = PandaColors.cream.copy(alpha = 0.85f),
                        topLeft = Offset(cx - bw * 0.52f, bcy - bh * 0.12f),
                        size = Size(bw * 1.04f, bh * 1.02f)
                    )
                    pathB.reset()
                    pathB.moveTo(cx + bw * 0.50f, bcy - bh * 0.76f)
                    pathB.cubicTo(cx + bw * 0.94f, bcy - bh * 0.16f, cx + bw * 0.94f, bcy + bh * 0.45f, cx + bw * 0.68f, bcy + bh * 0.88f)
                    drawPath(pathB, color = rimColor.copy(alpha = 0.55f), style = Stroke(3.4f * s, cap = StrokeCap.Round))
                }
                drawPath(pathA, color = PandaColors.charcoalDeep.copy(alpha = 0.28f), style = Stroke(1.3f * s))
            }

            // Seated Hind Feet WITH Iconic Pink Toe Pads (1716.gif!) + Chubby Charcoal Forearms
            val footY = baseY - 12f * s
            for (side in listOf(-1f, 1f)) {
                val fx = cx + side * bw * 0.72f
                withTransform({
                    rotate(degrees = side * 18f, pivot = Offset(fx, footY))
                }) {
                    if (useSilhouette) {
                        drawOval(silCol, Offset(fx - 15f * s, footY - 12f * s), Size(30f * s, 24f * s))
                    } else {
                        drawOval(PandaColors.charcoal, Offset(fx - 15f * s, footY - 12f * s), Size(30f * s, 24f * s))
                        // Pink central sole pad + 3 tiny pink toe beans
                        drawOval(PandaColors.padPink, Offset(fx - 6.5f * s, footY - 3.5f * s), Size(13f * s, 10f * s))
                        for (t in listOf(-5.5f, 0f, 5.5f)) {
                            drawCircle(PandaColors.padPink, radius = 2.4f * s, center = Offset(fx + t * s, footY - 7.5f * s))
                        }
                    }
                }

                // Chubby front arms (holding fresh bamboo shoot on Young+!)
                val armX = cx + side * bw * 0.46f
                val armY = bcy - bh * 0.10f + (if (side > 0f) -(controller?.pawLickMix ?: 0f) * 18f * s else 0f)
                withTransform({
                    rotate(degrees = -side * 16f, pivot = Offset(armX, armY))
                }) {
                    if (useSilhouette) {
                        drawRoundRect(silCol, Offset(armX - 11f * s, armY), Size(22f * s, 32f * s), CornerRadius(11f * s, 11f * s))
                    } else {
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoal)),
                            topLeft = Offset(armX - 11f * s, armY),
                            size = Size(22f * s, 32f * s),
                            cornerRadius = CornerRadius(11f * s, 11f * s)
                        )
                    }
                }
            }

            // Fresh Bamboo Shoot held by Panda on Young / Elite / Legendary
            if (!useSilhouette && stage != PetStage.BABY) {
                val bamX = cx + 22f * s
                val bamY = bcy + bh * 0.10f
                withTransform({ rotate(degrees = -26f, pivot = Offset(bamX, bamY)) }) {
                    drawRoundRect(
                        color = PandaColors.bambooLight,
                        topLeft = Offset(bamX - 4f * s, bamY - 26f * s),
                        size = Size(8f * s, 44f * s),
                        cornerRadius = CornerRadius(4f * s, 4f * s)
                    )
                    drawLine(PandaColors.bambooDark, Offset(bamX - 4f * s, bamY - 8f * s), Offset(bamX + 4f * s, bamY - 8f * s), 1.6f * s)
                    drawLine(PandaColors.bambooDark, Offset(bamX - 4f * s, bamY + 6f * s), Offset(bamX + 4f * s, bamY + 6f * s), 1.6f * s)
                    // Leaf sprig
                    pathB.reset()
                    pathB.moveTo(bamX + 4f * s, bamY - 18f * s)
                    pathB.quadraticTo(bamX + 18f * s, bamY - 26f * s, bamX + 20f * s, bamY - 14f * s)
                    pathB.quadraticTo(bamX + 12f * s, bamY - 12f * s, bamX + 4f * s, bamY - 18f * s)
                    pathB.close()
                    drawPath(pathB, color = PandaColors.bambooLight)
                }
            }

            // Head, Round Ears, Tilted Eye Patches & Joyful Muzzle
            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s

                // Round velvety black ears
                for (side in listOf(-1f, 1f)) {
                    val ex = hcx + side * hw * 0.72f
                    val ey = hcy - hh * 0.72f
                    val twitch = if (side < 0f) controller?.leftEarTwitchDeg ?: 0f else controller?.rightEarTwitchDeg ?: 0f
                    withTransform({ rotate(degrees = twitch, pivot = Offset(ex, ey)) }) {
                        if (useSilhouette) {
                            drawCircle(silCol, radius = layout.earR * s, center = Offset(ex, ey))
                        } else {
                            drawCircle(
                                brush = Brush.radialGradient(listOf(PandaColors.charcoalHi, PandaColors.charcoalDeep)),
                                radius = layout.earR * s,
                                center = Offset(ex, ey)
                            )
                            if (side > 0f) {
                                drawArc(
                                    color = rimColor,
                                    startAngle = -75f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    topLeft = Offset(ex - layout.earR * s, ey - layout.earR * s),
                                    size = Size(layout.earR * 2f * s, layout.earR * 2f * s),
                                    style = Stroke(2.6f * s, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }

                // Plump round cream-white Panda head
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
                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            brush = Brush.radialGradient(
                                colors = listOf(PandaColors.cream, PandaColors.creamMid, PandaColors.creamShade),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.30f),
                                radius = hw * 1.55f
                            )
                        )
                        pathB.reset()
                        pathB.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
                        pathB.cubicTo(hcx + hw * 0.90f, hcy - hh * 0.68f, hcx + hw * 1.02f, hcy + hh * 0.06f, hcx + hw * 0.88f, hcy + hh * 0.62f)
                        drawPath(pathB, color = rimColor, style = Stroke(3.8f * s, cap = StrokeCap.Round))
                    }
                    drawPath(pathA, color = PandaColors.charcoalDeep.copy(alpha = 0.26f), style = Stroke(1.3f * s))

                    // Legendary Zen Emerald Forehead Gem
                    if (stage == PetStage.LEGENDARY) {
                        val fy = hcy - hh * 0.52f
                        drawCircle(PandaColors.bambooLight.copy(alpha = 0.35f), 11f * s, Offset(hcx, fy))
                        pathB.reset()
                        pathB.moveTo(hcx, fy - 9f * s)
                        pathB.lineTo(hcx + 6f * s, fy)
                        pathB.lineTo(hcx, fy + 9f * s)
                        pathB.lineTo(hcx - 6f * s, fy)
                        pathB.close()
                        drawPath(pathB, color = Color(0xFF34D399))
                    }

                    // Iconic Panda tilted oval eye patches + sparkling warm-brown eyes
                    val ey = hcy + 1f * s
                    val erx = layout.eyeRx * s
                    val ery = layout.eyeRy * s
                    val exOff = layout.eyeX * s
                    for (side in listOf(-1f, 1f)) {
                        val ex = hcx + side * exOff
                        withTransform({ rotate(degrees = side * 22f, pivot = Offset(ex, ey)) }) {
                            drawOval(
                                color = PandaColors.charcoal,
                                topLeft = Offset(ex - erx * 1.45f, ey - ery * 1.32f),
                                size = Size(erx * 2.90f, ery * 2.64f)
                            )
                        }

                        val openness = controller?.eyeOpenness ?: 1f
                        if (openness < 0.16f || (controller?.curlSleepMix ?: 0f) > 0.7f) {
                            pathB.reset()
                            val dir = if ((controller?.happyEyesMix ?: 0f) > 0.4f) -1f else 0.45f
                            pathB.moveTo(ex - erx * 0.75f, ey)
                            pathB.quadraticTo(ex, ey + dir * ery * 0.55f, ex + erx * 0.75f, ey)
                            drawPath(pathB, color = PandaColors.cream, style = Stroke(2.4f * s, cap = StrokeCap.Round))
                        } else {
                            val curRy = (ery * openness).coerceAtLeast(3f * s)
                            val gx = (controller?.lookOffset?.x ?: 0f) * erx * 0.22f
                            val gyOff = (controller?.lookOffset?.y ?: 0f) * curRy * 0.18f
                            drawOval(Color(0xFFF3EEE7), Offset(ex - erx * 0.96f, ey - curRy * 0.94f), Size(erx * 1.92f, curRy * 1.88f))
                            drawOval(PandaColors.irisAmber, Offset(ex + gx - erx * 0.80f, ey + gyOff - curRy * 0.82f), Size(erx * 1.60f, curRy * 1.64f))
                            drawOval(PandaColors.irisDark, Offset(ex + gx - erx * 0.52f, ey + gyOff - curRy * 0.56f), Size(erx * 1.04f, curRy * 1.12f))
                            drawOval(Color.White, Offset(ex + gx * 0.4f - erx * 0.48f, ey + gyOff * 0.4f - curRy * 0.50f), Size(erx * 0.44f, curRy * 0.42f))
                            drawOval(Color.White.copy(alpha = 0.8f), Offset(ex + gx * 0.4f + erx * 0.12f, ey + gyOff * 0.4f + curRy * 0.15f), Size(erx * 0.22f, curRy * 0.20f))
                        }
                    }

                    // Muzzle, wide glossy Panda nose & happy open/smiling mouth (1716.gif!)
                    val ny = hcy + hh * 0.34f
                    drawOval(PandaColors.cream, Offset(hcx - 19f * s, ny - 6f * s), Size(38f * s, 26f * s))
                    drawOval(PandaColors.charcoal, Offset(hcx - 7.5f * s, ny - 4.5f * s), Size(15f * s, 9.5f * s))
                    drawOval(Color.White.copy(alpha = 0.45f), Offset(hcx - 4f * s, ny - 3.2f * s), Size(5f * s, 2.5f * s))

                    val my = ny + 6f * s
                    val yawn = controller?.yawnOpenness ?: 0f
                    if (yawn > 0.15f) {
                        drawOval(Color(0xFF9F394D), Offset(hcx - 7f * s, my), Size(14f * s, 14f * s * yawn))
                    } else {
                        pathB.reset()
                        pathB.moveTo(hcx - 9f * s, my)
                        pathB.quadraticTo(hcx - 4.5f * s, my + 6.5f * s, hcx, my + 1.5f * s)
                        pathB.quadraticTo(hcx + 4.5f * s, my + 6.5f * s, hcx + 9f * s, my)
                        drawPath(pathB, color = PandaColors.charcoal, style = Stroke(2.0f * s, cap = StrokeCap.Round))
                        // Cute tiny joyful tongue peek
                        drawOval(PandaColors.padPink, Offset(hcx - 4f * s, my + 3f * s), Size(8f * s, 5.5f * s))
                    }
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
                    hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f),
                    timeSec = timeSec,
                    customCollarColor = PandaColors.bambooLight,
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

private fun DrawScope.drawBambooGroveBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF0A1B14) else Color(0xFFE7F5E3)
        val skyBot = if (isDark) Color(0xFF122C20) else Color(0xFFD0EAD2)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        // Golden sunlight glow streaming through canopy
        val sunAlpha = if (isDark) 0.14f else 0.34f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = sunAlpha), Color.Transparent),
                center = Offset(w * 0.72f, h * 0.18f),
                radius = w * 0.6f
            ),
            topLeft = Offset(w * 0.12f, -h * 0.2f),
            size = Size(w, h * 0.8f)
        )

        // Cascading forest waterfall & mossy rocks on right
        val streamCol = if (isDark) Color(0xFF19404A) else Color(0xFF81C3D7)
        val mossCol = if (isDark) Color(0xFF173620) else Color(0xFF4D7C3E)
        path.reset()
        path.moveTo(w * 0.62f, h * 0.60f)
        path.quadraticTo(w * 0.82f, h * 0.66f, w, h * 0.64f)
        path.lineTo(w, h)
        path.lineTo(w * 0.45f, h)
        path.close()
        drawPath(path, color = streamCol)
        val foamShift = sin(timeSec * 2.2f) * 3f * s
        drawOval(Color.White.copy(alpha = 0.45f), Offset(w * 0.78f + foamShift, h * 0.72f), Size(24f * s, 5f * s))
        drawOval(Color.White.copy(alpha = 0.35f), Offset(w * 0.70f - foamShift, h * 0.84f), Size(28f * s, 5f * s))

        // Swaying Bamboo Stalks on left & far right
        val stalks = listOf(0.08f, 0.15f, 0.22f, 0.90f)
        val bamCol = if (isDark) Color(0xFF2E5C27) else Color(0xFF5D9436)
        val bamNode = if (isDark) Color(0xFF1A3A15) else Color(0xFF3E6B20)
        for ((idx, bx) in stalks.withIndex()) {
            val sway = sin(timeSec * 1.1f + idx) * 4f * s
            val xPos = w * bx
            path.reset()
            path.moveTo(xPos, h)
            path.quadraticTo(xPos + sway * 0.5f, h * 0.5f, xPos + sway, -10f)
            drawPath(path, color = bamCol, style = Stroke(width = (8f - idx * 0.8f) * s))
            for (ny in listOf(0.22f, 0.44f, 0.66f, 0.86f)) {
                drawLine(bamNode, Offset(xPos - 5f * s + sway * (1f - ny), h * ny), Offset(xPos + 5f * s + sway * (1f - ny), h * ny), 2f * s)
            }
        }

        // Mossy grass bank
        path.reset()
        path.moveTo(0f, h * 0.75f)
        path.quadraticTo(w * 0.32f, h * 0.71f, w * 0.64f, h * 0.81f)
        path.lineTo(w * 0.60f, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = mossCol)

        // Drifting golden sunlit bamboo leaves/motes
        for (i in 0..4) {
            val u = ((timeSec * 0.12f + i * 0.21f) % 1f)
            val lx = w * (0.18f + i * 0.16f) + sin(timeSec * 1.3f + i) * 10f * s
            val ly = u * h * 0.82f
            drawOval(
                color = Color(0xFFBEF264).copy(alpha = (1f - u * 0.5f) * 0.65f),
                topLeft = Offset(lx, ly),
                size = Size(8f * s, 3.6f * s)
            )
        }
    }
}
