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

private object DragonColors {
    val jadeLight = Color(0xFF4ADE80)
    val jadeMid = Color(0xFF10B981)
    val jadeDark = Color(0xFF047857)
    val jadeShadow = Color(0xFF022C22)
    val bellyCream = Color(0xFFFEF3C7)
    val bellyShade = Color(0xFFE5C486)
    val hornIvory = Color(0xFFFFFBEB)
    val hornGold = Color(0xFFF59E0B)
    val hornShadow = Color(0xFF92400E)
    val wingMembraneSSS = Color(0xFF5EEAD4)
    val wingMembraneBase = Color(0xFF0F766E)
    val eyeTop = Color(0xFF78350F)
    val eyeMid = Color(0xFFF59E0B)
    val eyeGlow = Color(0xFFFEF08A)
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
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.72f else 0.58f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            val hopY = (controller?.hopOffsetDp ?: 0f) * s
            val hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f)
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
                    petHopFraction = hopFraction
                )
            } else if (!silhouetteMode) {
                drawUE5ContactShadow(
                    cx = cx,
                    gy = gy + 2f * s,
                    rx = layout.bodyW * 1.15f * s,
                    ry = 11f * s,
                    hopFraction = hopFraction,
                    intensity = if (colors.isDark) 0.95f else 0.65f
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

            // Coiled Jade Dragon Tail with golden spade crest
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
                    drawPath(
                        pathA,
                        Brush.linearGradient(
                            colors = listOf(DragonColors.jadeShadow, DragonColors.jadeDark, DragonColors.jadeLight),
                            start = Offset(cx + bw * 0.54f, bcy + bh * 0.40f),
                            end = Offset(cx + bw * 1.65f, bcy - bh * 0.58f)
                        )
                    )
                    val sx = cx + bw * 1.56f
                    val sy = bcy - bh * 0.62f
                    pathB.reset()
                    pathB.moveTo(sx, sy - 11f * s)
                    pathB.lineTo(sx + 8f * s, sy)
                    pathB.lineTo(sx, sy + 7f * s)
                    pathB.lineTo(sx - 8f * s, sy)
                    pathB.close()
                    drawPath(pathB, Brush.linearGradient(listOf(DragonColors.hornIvory, DragonColors.hornGold, DragonColors.hornShadow)))
                }
            }

            // Dragon Wings with SSS translucent emerald membrane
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
                            Brush.radialGradient(
                                colors = listOf(DragonColors.wingMembraneSSS, DragonColors.jadeMid, DragonColors.wingMembraneBase),
                                center = Offset(wx + side * wSpan * 0.45f, wy),
                                radius = wSpan * 0.9f
                            )
                        )
                        // Wing strut bone
                        drawLine(
                            brush = Brush.linearGradient(listOf(DragonColors.jadeLight, DragonColors.jadeDark)),
                            start = Offset(wx, wy),
                            end = Offset(wx + side * wSpan, wy - 28f * s),
                            strokeWidth = 3.4f * s,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = DragonColors.jadeShadow.copy(alpha = 0.45f),
                            start = Offset(wx + side * wSpan * 0.38f, wy - 8f * s),
                            end = Offset(wx + side * wSpan * 0.52f, wy + 22f * s),
                            strokeWidth = 1.8f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // PBR Jade Dragon Body + Sculpted Segmented Belly Armor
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
                            colors = listOf(DragonColors.jadeLight, DragonColors.jadeMid, DragonColors.jadeDark, DragonColors.jadeShadow),
                            center = Offset(cx - bw * 0.24f, bcy - bh * 0.22f),
                            radius = maxOf(bw, bh) * 1.68f
                        )
                    )
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(DragonColors.bellyCream, DragonColors.bellyShade),
                            center = Offset(cx - bw * 0.12f, bcy),
                            radius = bw * 0.85f
                        ),
                        topLeft = Offset(cx - bw * 0.54f, bcy - bh * 0.58f),
                        size = Size(bw * 1.08f, bh * 1.42f)
                    )
                    for (row in 0..3) {
                        val sy = bcy - bh * 0.22f + row * (bh * 0.26f)
                        drawLine(
                            color = DragonColors.hornShadow.copy(alpha = 0.24f),
                            start = Offset(cx - bw * 0.34f, sy),
                            end = Offset(cx + bw * 0.34f, sy),
                            strokeWidth = 1.6f * s,
                            cap = StrokeCap.Round
                        )
                    }
                    // Under-chin AO
                    drawOval(
                        brush = Brush.radialGradient(listOf(DragonColors.jadeShadow.copy(alpha = 0.52f), Color.Transparent)),
                        topLeft = Offset(cx - bw * 0.68f, bcy - bh * 1.06f),
                        size = Size(bw * 1.36f, 24f * s)
                    )
                }
                pathB.reset()
                pathB.moveTo(cx + bw * 0.44f, bcy - bh * 0.80f)
                pathB.cubicTo(cx + bw * 0.90f, bcy - bh * 0.20f, cx + bw * 0.92f, bcy + bh * 0.45f, cx + bw * 0.66f, bcy + bh * 0.88f)
                drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.2f, alpha = 0.38f)
            }

            // Sculpted Dragon Claws & Forelegs
            val py = baseY - 4f * s
            val spread = (14.5f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f)
            val topY = bcy - bh * 0.16f
            for (side in listOf(-1f, 1f)) {
                val hxP = cx + side * bw * 0.80f
                if (useSilhouette) {
                    drawOval(silCol, Offset(hxP - 10f * s, py - 9f * s), Size(20f * s, 14f * s))
                } else {
                    drawOval(
                        brush = Brush.radialGradient(listOf(DragonColors.jadeMid, DragonColors.jadeDark, DragonColors.jadeShadow)),
                        topLeft = Offset(hxP - 10f * s, py - 9f * s),
                        size = Size(20f * s, 14f * s)
                    )
                }
                val px = cx + side * spread + (if (side > 0f) -(controller?.pawLickMix ?: 0f) * 10f * s else 0f)
                val liftY = if (side > 0f) -(controller?.pawLickMix ?: 0f) * 30f * s else 0f
                if (!useSilhouette) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(DragonColors.jadeLight, DragonColors.jadeMid, DragonColors.jadeDark)),
                        topLeft = Offset(px - 8.5f * s, topY + liftY * 0.45f),
                        size = Size(17f * s, (py + liftY - (topY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                        cornerRadius = CornerRadius(8f * s, 8f * s)
                    )
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(DragonColors.jadeLight, DragonColors.jadeMid, DragonColors.jadeDark),
                            center = Offset(px - 2f * s, py + liftY - 3f * s),
                            radius = 12f * s
                        ),
                        topLeft = Offset(px - 11.5f * s, py + liftY - 8.5f * s),
                        size = Size(23f * s, 17f * s)
                    )
                    for (c in listOf(-4f, 0f, 4f)) {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(DragonColors.hornIvory, DragonColors.hornGold)),
                            radius = 2.2f * s,
                            center = Offset(px + c * s, py + liftY + 6.5f * s)
                        )
                    }
                } else {
                    drawOval(silCol, Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s))
                }
            }

            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s
                val hhHorn = layout.hornH * s

                // Polished 3D Curved Ivory-to-Gold Horns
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
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                colors = listOf(DragonColors.hornIvory, DragonColors.hornGold, DragonColors.hornShadow),
                                start = Offset(htx, hty),
                                end = Offset(hbx, hby + 4f * s)
                            )
                        )
                    }
                }

                // Beveled Cheek Scale Fins
                for (side in listOf(-1f, 1f)) {
                    drawUE5FurTuft(
                        path = pathA,
                        baseX = hcx + side * hw * 0.88f,
                        baseY = hcy + 6f * s,
                        tipX = hcx + side * (hw + 14f * s),
                        tipY = hcy + 2f * s,
                        width = 10f * s,
                        lightColor = DragonColors.jadeLight,
                        shadowColor = DragonColors.jadeDark
                    )
                }

                // Head volume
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
                                colors = listOf(DragonColors.jadeLight, DragonColors.jadeMid, DragonColors.jadeDark, DragonColors.jadeShadow),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.34f),
                                radius = hw * 1.6f
                            )
                        )
                        drawOval(
                            brush = Brush.radialGradient(listOf(DragonColors.bellyCream, DragonColors.bellyShade)),
                            topLeft = Offset(hcx - hw * 0.72f, hcy + hh * 0.16f),
                            size = Size(hw * 1.44f, hh * 0.90f)
                        )
                    }
                    pathB.reset()
                    pathB.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
                    pathB.cubicTo(hcx + hw * 0.88f, hcy - hh * 0.70f, hcx + hw * 1.02f, hcy + hh * 0.02f, hcx + hw * 0.86f, hcy + hh * 0.60f)
                    drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.4f, alpha = 0.42f)

                    // Glowing Volumetric Rune on Elite & Elder Dragon
                    if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                        val fy = hcy - hh * 0.64f
                        val runeCol = if (stage == PetStage.LEGENDARY) DragonColors.runeCyan else DragonColors.hornGold
                        drawCircle(
                            brush = Brush.radialGradient(listOf(runeCol.copy(alpha = 0.50f), Color.Transparent)),
                            radius = 15f * s,
                            center = Offset(hcx, fy)
                        )
                        pathB.reset()
                        pathB.moveTo(hcx, fy - 7.5f * s)
                        pathB.lineTo(hcx + 5.8f * s, fy)
                        pathB.lineTo(hcx, fy + 7.5f * s)
                        pathB.lineTo(hcx - 5.8f * s, fy)
                        pathB.close()
                        drawPath(pathB, Brush.verticalGradient(listOf(Color.White, runeCol)))
                    }

                    // Raytraced Golden Dragon Eyes
                    val ey = hcy + 1f * s
                    for (side in listOf(-1f, 1f)) {
                        drawUE5Eye(
                            path = pathB,
                            cx = hcx + side * layout.eyeX * s,
                            cy = ey,
                            rx = layout.eyeRx * s,
                            ry = layout.eyeRy * s,
                            s = s,
                            irisTop = DragonColors.eyeTop,
                            irisMid = DragonColors.eyeMid,
                            irisGlow = DragonColors.eyeGlow,
                            eyeOpenness = controller?.eyeOpenness ?: 1f,
                            happyMix = controller?.happyEyesMix ?: 0f,
                            sleepyMix = controller?.sleepyMix ?: 0f,
                            curlSleep = curlSleep,
                            lookOffset = controller?.lookOffset ?: Offset.Zero,
                            lashSide = side,
                            eyelidColor = DragonColors.jadeShadow
                        )
                    }

                    val ny = hcy + hh * 0.32f
                    drawCircle(DragonColors.jadeShadow, 2.3f * s, Offset(hcx - 5.5f * s, ny))
                    drawCircle(DragonColors.jadeShadow, 2.3f * s, Offset(hcx + 5.5f * s, ny))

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
                    hopFraction = hopFraction,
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
