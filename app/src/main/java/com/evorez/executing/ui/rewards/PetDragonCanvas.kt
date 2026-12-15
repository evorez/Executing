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
import kotlin.math.sin

private object DragonColors {
    val jadeLight = Color(0xFF4ADE80)
    val jadeMid = Color(0xFF10B981)
    val jadeDark = Color(0xFF047857)
    val jadeShadow = Color(0xFF064E3B)
    val bellyCream = Color(0xFFFEF3C7)
    val bellyStripe = Color(0xFFFDE68A)
    val hornIvory = Color(0xFFFFFBEB)
    val hornGold = Color(0xFFF59E0B)
    val wingMembrane = Color(0xFF34D399)
    val eyeTop = Color(0xFFF59E0B)
    val eyeBot = Color(0xFFFEF08A)
    val runeCyan = Color(0xFF22D3EE)
}

private data class DragonStageLayout(
    val bodyW: Float,
    val bodyH: Float,
    val headRx: Float,
    val headRy: Float,
    val hornH: Float,
    val wingSpan: Float,
    val eyeRx: Float,
    val eyeRy: Float,
    val eyeX: Float,
    val pedRx: Float
)

private fun dragonLayoutFor(stage: PetStage): DragonStageLayout = when (stage) {
    PetStage.BABY -> DragonStageLayout(37f, 34f, 52f, 44f, 16f, 22f, 12.0f, 13.4f, 21f, 88f)
    PetStage.YOUNG -> DragonStageLayout(42f, 44f, 50f, 42f, 24f, 44f, 11.4f, 12.6f, 20f, 98f)
    PetStage.ELITE -> DragonStageLayout(45f, 54f, 49f, 41f, 32f, 68f, 10.8f, 12.0f, 19f, 108f)
    PetStage.LEGENDARY -> DragonStageLayout(48f, 60f, 49f, 41f, 40f, 84f, 10.8f, 12.0f, 19f, 116f)
}

@Composable
fun PetDragonCanvas(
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
            val cx = w * 0.5f + (controller?.danceSwayX ?: 0f) * s + (controller?.purrJitter ?: 0f) * s
            val gy = h * (if (showPlatform) 0.82f else 0.86f)
            val layout = dragonLayoutFor(stage)

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.85f else 0.72f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            if (showScenicBackdrop && !silhouetteMode) {
                drawSkyAuroraBackdrop(pathA, w, h, s, colors.isDark, timeSec)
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

            val bodyScaleY = (1f + breath * 0.022f - stretch * 0.14f - curlSleep * 0.24f).coerceIn(0.65f, 1.15f)
            val bodyScaleX = (1f - breath * 0.014f + stretch * 0.12f + curlSleep * 0.22f).coerceIn(0.85f, 1.32f)
            val baseY = gy + hopY + curlSleep * 12f * s
            val bw = layout.bodyW * s * bodyScaleX
            val bh = layout.bodyH * s * bodyScaleY
            val bcy = baseY - bh
            val hcx = cx + (controller?.headLeanDeg ?: 0f) * 0.32f * s + curlSleep * 10f * s
            val hcy = baseY - (bh * 1.96f + layout.headRy * 0.68f * s) + (if (stage == PetStage.BABY) 5f * s else 1f * s) + curlSleep * bh * 0.8f
            val tilt = (if (stage == PetStage.BABY) -3f else -1f) + (controller?.headLeanDeg ?: 0f) + curlSleep * 12f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Coiled Jade Dragon Tail with golden spade tip
            val tailPivot = Offset(cx + bw * 0.58f, bcy + bh * 0.36f)
            val wag = (controller?.tailSwayDeg ?: 0f) + sin(timeSec * 2.5f) * 3.5f
            withTransform({ rotate(degrees = wag, pivot = tailPivot) }) {
                pathA.reset()
                pathA.moveTo(cx + bw * 0.54f, bcy + bh * 0.40f)
                pathA.cubicTo(cx + bw * 1.48f, bcy + bh * 0.42f, cx + bw * 1.88f, bcy - bh * 0.12f, cx + bw * 1.56f, bcy - bh * 0.58f)
                pathA.cubicTo(cx + bw * 1.44f, bcy - bh * 0.40f, cx + bw * 1.38f, bcy + bh * 0.10f, cx + bw * 0.54f, bcy + bh * 0.18f)
                pathA.close()
                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    drawPath(pathA, Brush.linearGradient(listOf(DragonColors.jadeMid, DragonColors.jadeDark)))
                    // Spade tail tip
                    val sx = cx + bw * 1.56f
                    val sy = bcy - bh * 0.62f
                    pathB.reset()
                    pathB.moveTo(sx, sy - 11f * s)
                    pathB.lineTo(sx + 8f * s, sy)
                    pathB.lineTo(sx, sy + 7f * s)
                    pathB.lineTo(sx - 8f * s, sy)
                    pathB.close()
                    drawPath(pathB, color = DragonColors.hornGold)
                }
            }

            // Dragon Wings (tiny nubs on Hatchling -> soaring wings on Winged/Elder Dragon!)
            val flapDeg = when (controller?.animState) {
                PetAnimState.TAP, PetAnimState.TASK_DONE, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM ->
                    sin(timeSec * 15f) * 20f
                else -> sin(timeSec * 2.2f) * 4f
            }
            for (side in listOf(-1f, 1f)) {
                val wx = cx + side * bw * 0.72f
                val wy = bcy - bh * 0.36f
                val wSpan = layout.wingSpan * s
                withTransform({ rotate(degrees = side * flapDeg, pivot = Offset(wx, wy)) }) {
                    pathA.reset()
                    pathA.moveTo(wx, wy)
                    pathA.lineTo(wx + side * wSpan, wy - 28f * s)
                    pathA.quadraticTo(wx + side * wSpan * 0.78f, wy + 10f * s, wx + side * wSpan * 0.52f, wy + 22f * s)
                    pathA.quadraticTo(wx + side * wSpan * 0.25f, wy + 16f * s, wx, wy + 18f * s)
                    pathA.close()
                    if (useSilhouette) {
                        drawPath(pathA, color = silCol)
                    } else {
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                listOf(DragonColors.jadeDark, DragonColors.wingMembrane),
                                start = Offset(wx, wy),
                                end = Offset(wx + side * wSpan, wy - 20f * s)
                            )
                        )
                        drawLine(
                            color = DragonColors.jadeLight,
                            start = Offset(wx, wy),
                            end = Offset(wx + side * wSpan, wy - 28f * s),
                            strokeWidth = 3.2f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Dragon Body + Segmented Cream Belly Scales
            pathA.reset()
            pathA.moveTo(cx, bcy - bh)
            pathA.cubicTo(cx + bw * 0.72f, bcy - bh, cx + bw * 1.04f, bcy - bh * 0.16f, cx + bw * 0.96f, bcy + bh * 0.56f)
            pathA.cubicTo(cx + bw * 0.90f, bcy + bh * 0.94f, cx + bw * 0.50f, bcy + bh, cx, bcy + bh)
            pathA.cubicTo(cx - bw * 0.50f, bcy + bh, cx - bw * 0.90f, bcy + bh * 0.94f, cx - bw * 0.96f, bcy + bh * 0.56f)
            pathA.cubicTo(cx - bw * 1.04f, bcy - bh * 0.16f, cx - bw * 0.72f, bcy - bh, cx, bcy - bh)
            pathA.close()

            if (useSilhouette) {
                drawPath(pathA, color = silCol)
            } else {
                clipPath(pathA) {
                    drawPath(
                        pathA,
                        Brush.radialGradient(
                            colors = listOf(DragonColors.jadeLight, DragonColors.jadeMid, DragonColors.jadeDark),
                            center = Offset(cx - bw * 0.24f, bcy - bh * 0.22f),
                            radius = maxOf(bw, bh) * 1.6f
                        )
                    )
                    // Cream belly plate + segmented scale arcs
                    drawOval(DragonColors.bellyCream, Offset(cx - bw * 0.54f, bcy - bh * 0.58f), Size(bw * 1.08f, bh * 1.42f))
                    for (row in 0..3) {
                        val sy = bcy - bh * 0.22f + row * (bh * 0.26f)
                        drawLine(
                            color = DragonColors.hornGold.copy(alpha = 0.38f),
                            start = Offset(cx - bw * 0.34f, sy),
                            end = Offset(cx + bw * 0.34f, sy),
                            strokeWidth = 1.6f * s,
                            cap = StrokeCap.Round
                        )
                    }
                    pathB.reset()
                    pathB.moveTo(cx + bw * 0.44f, bcy - bh * 0.80f)
                    pathB.cubicTo(cx + bw * 0.90f, bcy - bh * 0.20f, cx + bw * 0.92f, bcy + bh * 0.45f, cx + bw * 0.66f, bcy + bh * 0.88f)
                    drawPath(pathB, color = rimColor.copy(alpha = 0.6f), style = Stroke(3.2f * s, cap = StrokeCap.Round))
                }
                drawPath(pathA, color = DragonColors.jadeShadow.copy(alpha = 0.32f), style = Stroke(1.3f * s))
            }

            // Dragon Claws & Forelegs
            val py = baseY - 4f * s
            val spread = (14.5f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f)
            val topY = bcy - bh * 0.16f
            for (side in listOf(-1f, 1f)) {
                val hxP = cx + side * bw * 0.80f
                if (useSilhouette) {
                    drawOval(silCol, Offset(hxP - 10f * s, py - 9f * s), Size(20f * s, 14f * s))
                } else {
                    drawOval(DragonColors.jadeDark, Offset(hxP - 10f * s, py - 9f * s), Size(20f * s, 14f * s))
                }
                val px = cx + side * spread + (if (side > 0f) -(controller?.pawLickMix ?: 0f) * 10f * s else 0f)
                val liftY = if (side > 0f) -(controller?.pawLickMix ?: 0f) * 30f * s else 0f
                if (!useSilhouette) {
                    drawRoundRect(
                        color = DragonColors.jadeMid,
                        topLeft = Offset(px - 8.5f * s, topY + liftY * 0.45f),
                        size = Size(17f * s, (py + liftY - (topY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                        cornerRadius = CornerRadius(8f * s, 8f * s)
                    )
                    drawOval(DragonColors.jadeLight, Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s))
                    // Tiny ivory claws
                    for (c in listOf(-4f, 0f, 4f)) {
                        drawCircle(DragonColors.hornIvory, 2.0f * s, Offset(px + c * s, py + liftY + 6.5f * s))
                    }
                    drawOval(DragonColors.jadeShadow.copy(alpha = 0.3f), Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s), style = Stroke(1.2f * s))
                } else {
                    drawOval(silCol, Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s))
                }
            }

            // Dragon Head, Swept Ivory Horns, Cheek Fins, Golden Dragon Eyes & Elder Forehead Rune
            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s
                val hhHorn = layout.hornH * s

                // Swept Ivory-Gold Horns
                for (side in listOf(-1f, 1f)) {
                    val hbx = hcx + side * hw * 0.42f
                    val hby = hcy - hh * 0.68f
                    val htx = hcx + side * (hw * 0.72f + hhHorn * 0.35f)
                    val hty = hcy - hh - hhHorn * 0.72f
                    pathA.reset()
                    pathA.moveTo(hbx - side * 7f * s, hby)
                    pathA.quadraticTo(hcx + side * hw * 0.68f, hty + hhHorn * 0.35f, htx, hty)
                    pathA.quadraticTo(hcx + side * hw * 0.85f, hby - hhHorn * 0.25f, hbx + side * 7f * s, hby + 4f * s)
                    pathA.close()
                    if (useSilhouette) {
                        drawPath(pathA, color = silCol)
                    } else {
                        drawPath(pathA, Brush.linearGradient(listOf(DragonColors.hornIvory, DragonColors.hornGold)))
                    }
                }

                // Cheek scale fins
                for (side in listOf(-1f, 1f)) {
                    pathA.reset()
                    pathA.moveTo(hcx + side * hw * 0.86f, hcy - 2f * s)
                    pathA.lineTo(hcx + side * (hw + 13f * s), hcy + 2f * s)
                    pathA.lineTo(hcx + side * hw * 0.86f, hcy + 16f * s)
                    pathA.close()
                    drawPath(pathA, color = if (useSilhouette) silCol else DragonColors.jadeDark)
                }

                // Head outline
                pathA.reset()
                pathA.moveTo(hcx, hcy - hh)
                pathA.cubicTo(hcx + hw * 0.64f, hcy - hh, hcx + hw * 1.02f, hcy - hh * 0.42f, hcx + hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx + hw * 0.98f, hcy + hh * 0.72f, hcx + hw * 0.48f, hcy + hh, hcx, hcy + hh * 1.02f)
                pathA.cubicTo(hcx - hw * 0.48f, hcy + hh, hcx - hw * 0.98f, hcy + hh * 0.72f, hcx - hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx - hw * 1.02f, hcy - hh * 0.42f, hcx - hw * 0.64f, hcy - hh, hcx, hcy - hh)
                pathA.close()

                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            Brush.radialGradient(
                                colors = listOf(DragonColors.jadeLight, DragonColors.jadeMid, DragonColors.jadeDark),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.34f),
                                radius = hw * 1.55f
                            )
                        )
                        drawOval(DragonColors.bellyCream, Offset(hcx - hw * 0.72f, hcy + hh * 0.16f), Size(hw * 1.44f, hh * 0.90f))
                        pathB.reset()
                        pathB.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
                        pathB.cubicTo(hcx + hw * 0.88f, hcy - hh * 0.70f, hcx + hw * 1.02f, hcy + hh * 0.02f, hcx + hw * 0.86f, hcy + hh * 0.60f)
                        drawPath(pathB, color = rimColor, style = Stroke(3.6f * s, cap = StrokeCap.Round))
                    }
                    drawPath(pathA, color = DragonColors.jadeShadow.copy(alpha = 0.32f), style = Stroke(1.3f * s))

                    // Glowing Forehead Rune on Elite & Elder Dragon
                    if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                        val fy = hcy - hh * 0.64f
                        val runeCol = if (stage == PetStage.LEGENDARY) DragonColors.runeCyan else DragonColors.hornGold
                        drawCircle(runeCol.copy(alpha = 0.28f), 11f * s, Offset(hcx, fy))
                        pathB.reset()
                        pathB.moveTo(hcx, fy - 7f * s)
                        pathB.lineTo(hcx + 5.5f * s, fy)
                        pathB.lineTo(hcx, fy + 7f * s)
                        pathB.lineTo(hcx - 5.5f * s, fy)
                        pathB.close()
                        drawPath(pathB, color = runeCol)
                    }

                    // Luminous Golden Dragon Eyes
                    val ey = hcy + 1f * s
                    val erx = layout.eyeRx * s
                    val ery = layout.eyeRy * s
                    val exOff = layout.eyeX * s
                    for (side in listOf(-1f, 1f)) {
                        val ex = hcx + side * exOff
                        val openness = controller?.eyeOpenness ?: 1f
                        if (openness < 0.16f || curlSleep > 0.7f) {
                            pathB.reset()
                            val dir = if ((controller?.happyEyesMix ?: 0f) > 0.4f) -1f else 0.45f
                            pathB.moveTo(ex - erx * 0.85f, ey)
                            pathB.quadraticTo(ex, ey + dir * ery * 0.62f, ex + erx * 0.85f, ey)
                            drawPath(pathB, color = DragonColors.jadeShadow, style = Stroke(2.6f * s, cap = StrokeCap.Round))
                        } else {
                            val curRy = (ery * openness).coerceAtLeast(3f * s)
                            val gx = (controller?.lookOffset?.x ?: 0f) * erx * 0.24f
                            val gyOff = (controller?.lookOffset?.y ?: 0f) * curRy * 0.20f
                            drawOval(Color(0xFF422006), Offset(ex - erx, ey - curRy), Size(erx * 2f, curRy * 2f))
                            drawOval(
                                Brush.verticalGradient(listOf(DragonColors.eyeTop, DragonColors.eyeBot)),
                                Offset(ex - erx * 0.88f, ey - curRy * 0.88f),
                                Size(erx * 1.76f, curRy * 1.76f)
                            )
                            drawOval(Color(0xFF1A0E05), Offset(ex + gx - erx * 0.38f, ey + gyOff - curRy * 0.66f), Size(erx * 0.76f, curRy * 1.32f))
                            drawOval(Color.White, Offset(ex + gx * 0.4f - erx * 0.52f, ey + gyOff * 0.4f - curRy * 0.52f), Size(erx * 0.48f, curRy * 0.44f))
                            drawOval(Color.White.copy(alpha = 0.85f), Offset(ex + gx * 0.4f + erx * 0.12f, ey + gyOff * 0.4f + curRy * 0.18f), Size(erx * 0.20f, curRy * 0.20f))
                        }
                    }

                    // Nostrils & Cheerful Dragon Grin
                    val ny = hcy + hh * 0.32f
                    drawCircle(DragonColors.jadeShadow, 2.2f * s, Offset(hcx - 5.5f * s, ny))
                    drawCircle(DragonColors.jadeShadow, 2.2f * s, Offset(hcx + 5.5f * s, ny))

                    val my = ny + 6f * s
                    val yawn = controller?.yawnOpenness ?: 0f
                    if (yawn > 0.15f) {
                        drawOval(Color(0xFF9F394D), Offset(hcx - 6f * s, my), Size(12f * s, 12f * s * yawn))
                    } else {
                        pathB.reset()
                        pathB.moveTo(hcx - 10f * s, my)
                        pathB.quadraticTo(hcx, my + 7f * s, hcx + 10f * s, my)
                        drawPath(pathB, color = DragonColors.jadeShadow, style = Stroke(2.0f * s, cap = StrokeCap.Round))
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
                    customCollarColor = DragonColors.hornGold,
                    haloExtraClearanceDp = 50f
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

private fun DrawScope.drawSkyAuroraBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF0A242E) else Color(0xFFA7F3D0)
        val skyBot = if (isDark) Color(0xFF134048) else Color(0xFFDBEAFE)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        // Shimmering Aurora Ribbon wave
        val shift = sin(timeSec * 0.9f) * 14f * s
        path.reset()
        path.moveTo(0f, h * 0.24f + shift)
        path.cubicTo(w * 0.30f, h * 0.12f - shift, w * 0.68f, h * 0.34f + shift, w, h * 0.16f - shift * 0.5f)
        drawPath(
            path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF34D399).copy(alpha = if (isDark) 0.26f else 0.35f),
                    Color(0xFF22D3EE).copy(alpha = if (isDark) 0.26f else 0.35f),
                    Color(0xFFA78BFA).copy(alpha = if (isDark) 0.20f else 0.28f)
                )
            ),
            style = Stroke(width = 24f * s, cap = StrokeCap.Round)
        )

        // Distant floating sky islands
        val islandCol = if (isDark) Color(0xFF1D4D54) else Color(0xFF6EE7B7)
        for ((ix, iy, ir) in listOf(Triple(0.18f, 0.36f, 22f), Triple(0.84f, 0.30f, 18f))) {
            val fx = w * ix
            val fy = h * iy + sin(timeSec * 1.4f + ix * 5f) * 3f * s
            path.reset()
            path.moveTo(fx - ir * s, fy)
            path.lineTo(fx + ir * s, fy)
            path.lineTo(fx, fy + ir * 0.85f * s)
            path.close()
            drawPath(path, color = islandCol.copy(alpha = 0.72f))
            drawOval(Color(0xFF34D399).copy(alpha = 0.65f), Offset(fx - ir * s, fy - 4f * s), Size(ir * 2f * s, 8f * s))
        }

        // Foreground cloud & jade stone terrace
        val cloudCol = if (isDark) Color(0xFF1A464D) else Color(0xFFECFDF5)
        drawOval(cloudCol, Offset(-20f * s, h * 0.72f), Size(w * 0.6f, h * 0.35f))
        drawOval(cloudCol, Offset(w * 0.45f, h * 0.70f), Size(w * 0.65f, h * 0.38f))

        // Drifting luminous sky motes
        for (i in 0..7) {
            val u = ((timeSec * 0.14f + i * 0.15f) % 1f)
            val mx = w * (0.10f + i * 0.12f) + sin(timeSec * 1.6f + i) * 8f * s
            val my = h * (0.85f - u * 0.75f)
            drawCircle(
                color = Color(0xFF5EEAD4).copy(alpha = (1f - u) * 0.65f),
                radius = (1.8f + (i % 2) * 1.0f) * s,
                center = Offset(mx, my)
            )
        }
    }
}
