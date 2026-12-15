package com.evorez.executing.ui.rewards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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

private object PhoenixColors {
    val flameYellow = Color(0xFFFEF08A)
    val flameAmber = Color(0xFFFFA928)
    val flameOrange = Color(0xFFFF5E1E)
    val crimson = Color(0xFFB91C1C)
    val crimsonDark = Color(0xFF7F1D1D)
    val bellyCream = Color(0xFFFFF1C9)
    val beakGold = Color(0xFFF59E0B)
    val nestBrown = Color(0xFF6B3E26)
    val nestLight = Color(0xFF9A5B37)
}

private data class PhoenixStageLayout(
    val bodyW: Float,
    val bodyH: Float,
    val headRx: Float,
    val headRy: Float,
    val wingSpan: Float,
    val crestScale: Float,
    val eyeRx: Float,
    val eyeRy: Float,
    val eyeX: Float,
    val pedRx: Float
)

private fun phoenixLayoutFor(stage: PetStage): PhoenixStageLayout = when (stage) {
    PetStage.BABY -> PhoenixStageLayout(36f, 34f, 48f, 44f, 44f, 0.80f, 12.6f, 13.8f, 20f, 88f)
    PetStage.YOUNG -> PhoenixStageLayout(40f, 44f, 46f, 42f, 58f, 0.98f, 11.6f, 12.8f, 19f, 98f)
    PetStage.ELITE -> PhoenixStageLayout(42f, 52f, 45f, 40f, 76f, 1.15f, 11.0f, 12.0f, 18f, 108f)
    PetStage.LEGENDARY -> PhoenixStageLayout(44f, 58f, 45f, 40f, 92f, 1.32f, 11.0f, 12.0f, 18f, 116f)
}

@Composable
fun PetPhoenixCanvas(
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
            val layout = phoenixLayoutFor(stage)

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.85f else 0.72f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            if (showScenicBackdrop && !silhouetteMode) {
                drawVolcanicSunriseBackdrop(pathA, w, h, s, colors.isDark, timeSec)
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
                // Woven twig nest ring cradling the phoenix on the pedestal (1718.gif!)
                drawOval(
                    color = PhoenixColors.nestBrown,
                    topLeft = Offset(w * 0.5f - 54f * s, gy - 14f * s),
                    size = Size(108f * s, 24f * s),
                    style = Stroke(width = 7f * s)
                )
                drawOval(
                    color = PhoenixColors.nestLight.copy(alpha = 0.7f),
                    topLeft = Offset(w * 0.5f - 50f * s, gy - 12f * s),
                    size = Size(100f * s, 20f * s),
                    style = Stroke(width = 2.4f * s)
                )
            }

            val bodyScaleY = (1f + breath * 0.025f - stretch * 0.12f - curlSleep * 0.22f).coerceIn(0.68f, 1.15f)
            val bodyScaleX = (1f - breath * 0.015f + stretch * 0.10f + curlSleep * 0.20f).coerceIn(0.86f, 1.30f)
            val baseY = gy + hopY + curlSleep * 10f * s
            val bw = layout.bodyW * s * bodyScaleX
            val bh = layout.bodyH * s * bodyScaleY
            val bcy = baseY - bh
            val hcx = cx + (controller?.headLeanDeg ?: 0f) * 0.30f * s
            val hcy = baseY - (bh * 1.88f + layout.headRy * 0.65f * s) + (if (stage == PetStage.BABY) 5f * s else 2f * s) + curlSleep * bh * 0.7f
            val tilt = (controller?.headLeanDeg ?: 0f) + curlSleep * 10f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Flaming Tail Plumes (grows from fiery tail tuft -> sweeping solar plumes!)
            val plumeCount = when (stage) {
                PetStage.BABY -> 2
                PetStage.YOUNG -> 3
                PetStage.ELITE -> 4
                PetStage.LEGENDARY -> 5
            }
            for (i in 0 until plumeCount) {
                val baseAng = -55f + (i / (plumeCount - 1).coerceAtLeast(1).toFloat()) * 42f
                val sway = sin(timeSec * 3.5f + i * 0.7f) * 5f + (controller?.tailSwayDeg ?: 0f)
                val len = (52f + stage.index * 16f) * s
                withTransform({
                    rotate(degrees = baseAng + sway, pivot = Offset(cx - bw * 0.55f, bcy + bh * 0.25f))
                }) {
                    val tx = cx - bw * 0.55f
                    val ty = bcy + bh * 0.25f
                    pathA.reset()
                    pathA.moveTo(tx, ty)
                    pathA.cubicTo(tx - len * 0.45f, ty - 16f * s, tx - len * 0.85f, ty - 28f * s, tx - len, ty - 42f * s)
                    pathA.cubicTo(tx - len * 0.65f, ty - 12f * s, tx - len * 0.35f, ty + 6f * s, tx, ty + 8f * s)
                    pathA.close()
                    if (useSilhouette) {
                        drawPath(pathA, color = silCol)
                    } else {
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                listOf(PhoenixColors.crimson, PhoenixColors.flameOrange, PhoenixColors.flameYellow),
                                start = Offset(tx, ty),
                                end = Offset(tx - len, ty - 42f * s)
                            )
                        )
                    }
                }
            }

            // Flapping Feathered Wings
            val flapDeg = when (controller?.animState) {
                PetAnimState.TAP, PetAnimState.TASK_DONE, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM ->
                    sin(timeSec * 18f) * 26f
                else -> sin(timeSec * 3.0f) * 6f
            }
            for (side in listOf(-1f, 1f)) {
                val wx = cx + side * bw * 0.74f
                val wy = bcy - bh * 0.34f
                val wSpan = layout.wingSpan * s
                withTransform({
                    rotate(degrees = side * flapDeg, pivot = Offset(wx, wy))
                }) {
                    pathA.reset()
                    pathA.moveTo(wx, wy)
                    pathA.cubicTo(wx + side * wSpan * 0.65f, wy - 14f * s, wx + side * wSpan, wy + 12f * s, wx + side * wSpan * 0.78f, wy + 34f * s)
                    pathA.cubicTo(wx + side * wSpan * 0.45f, wy + 38f * s, wx + side * 8f * s, wy + 24f * s, wx, wy + 16f * s)
                    pathA.close()
                    if (useSilhouette) {
                        drawPath(pathA, color = silCol)
                    } else {
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                listOf(PhoenixColors.crimson, PhoenixColors.flameOrange, PhoenixColors.flameAmber),
                                start = Offset(wx, wy),
                                end = Offset(wx + side * wSpan, wy + 30f * s)
                            )
                        )
                        drawPath(pathA, rimColor.copy(alpha = 0.55f), style = Stroke(1.6f * s))
                    }
                }
            }

            // Plump Avian Torso
            pathA.reset()
            pathA.moveTo(cx, bcy - bh)
            pathA.cubicTo(cx + bw * 0.75f, bcy - bh, cx + bw * 1.05f, bcy - bh * 0.14f, cx + bw * 0.94f, bcy + bh * 0.58f)
            pathA.cubicTo(cx + bw * 0.86f, bcy + bh * 0.96f, cx + bw * 0.46f, bcy + bh, cx, bcy + bh)
            pathA.cubicTo(cx - bw * 0.46f, bcy + bh, cx - bw * 0.86f, bcy + bh * 0.96f, cx - bw * 0.94f, bcy + bh * 0.58f)
            pathA.cubicTo(cx - bw * 1.05f, bcy - bh * 0.14f, cx - bw * 0.75f, bcy - bh, cx, bcy - bh)
            pathA.close()

            if (useSilhouette) {
                drawPath(pathA, color = silCol)
            } else {
                clipPath(pathA) {
                    drawPath(
                        pathA,
                        Brush.radialGradient(
                            colors = listOf(PhoenixColors.flameAmber, PhoenixColors.flameOrange, PhoenixColors.crimson),
                            center = Offset(cx - bw * 0.20f, bcy - bh * 0.25f),
                            radius = maxOf(bw, bh) * 1.55f
                        )
                    )
                    // Soft sunlit belly down feathers
                    drawOval(
                        color = PhoenixColors.bellyCream,
                        topLeft = Offset(cx - bw * 0.56f, bcy - bh * 0.42f),
                        size = Size(bw * 1.12f, bh * 1.32f)
                    )
                    pathB.reset()
                    pathB.moveTo(cx + bw * 0.48f, bcy - bh * 0.76f)
                    pathB.cubicTo(cx + bw * 0.92f, bcy - bh * 0.16f, cx + bw * 0.92f, bcy + bh * 0.45f, cx + bw * 0.64f, bcy + bh * 0.88f)
                    drawPath(pathB, color = rimColor.copy(alpha = 0.6f), style = Stroke(3.2f * s, cap = StrokeCap.Round))
                }
                drawPath(pathA, color = PhoenixColors.crimsonDark.copy(alpha = 0.34f), style = Stroke(1.3f * s))
            }

            // Bird Talons on Nest
            if (!useSilhouette) {
                for (side in listOf(-1f, 1f)) {
                    val tx = cx + side * 14f * s
                    val ty = baseY - 3f * s
                    for (ang in listOf(-20f, 0f, 20f)) {
                        val rad = ((ang + 90f) * (PI / 180.0)).toFloat()
                        drawLine(
                            color = PhoenixColors.beakGold,
                            start = Offset(tx, ty - 6f * s),
                            end = Offset(tx + cos(rad) * 10f * s, ty + sin(rad) * 4f * s),
                            strokeWidth = 2.6f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Head + Flickering Flame Crest + Large Ember Eyes + Golden Beak (1718.gif!)
            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s

                // Flickering Crown Flame Plumes
                val flick = sin(timeSec * 6.5f) * 3.5f * s
                val cs = layout.crestScale * s
                pathA.reset()
                pathA.moveTo(hcx - 12f * cs, hcy - hh * 0.82f)
                pathA.quadraticTo(hcx - 16f * cs, hcy - hh - 20f * cs, hcx - 4f * cs + flick * 0.4f, hcy - hh - 34f * cs)
                pathA.quadraticTo(hcx + 2f * cs, hcy - hh - 16f * cs, hcx + 8f * cs, hcy - hh - 24f * cs)
                pathA.quadraticTo(hcx + 16f * cs, hcy - hh - 12f * cs, hcx + 12f * cs, hcy - hh * 0.80f)
                pathA.close()
                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    drawPath(
                        pathA,
                        Brush.verticalGradient(listOf(PhoenixColors.flameYellow, PhoenixColors.flameOrange, PhoenixColors.crimson))
                    )
                }

                // Rounded fiery head
                pathA.reset()
                pathA.moveTo(hcx, hcy - hh)
                pathA.cubicTo(hcx + hw * 0.66f, hcy - hh, hcx + hw * 1.04f, hcy - hh * 0.40f, hcx + hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx + hw * 0.96f, hcy + hh * 0.78f, hcx + hw * 0.54f, hcy + hh, hcx, hcy + hh)
                pathA.cubicTo(hcx - hw * 0.54f, hcy + hh, hcx - hw * 0.96f, hcy + hh * 0.78f, hcx - hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx - hw * 1.04f, hcy - hh * 0.40f, hcx - hw * 0.66f, hcy - hh, hcx, hcy - hh)
                pathA.close()

                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            Brush.radialGradient(
                                colors = listOf(PhoenixColors.flameAmber, PhoenixColors.flameOrange, PhoenixColors.crimson),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.30f),
                                radius = hw * 1.55f
                            )
                        )
                        drawOval(PhoenixColors.bellyCream, Offset(hcx - hw * 0.60f, hcy + hh * 0.25f), Size(hw * 1.20f, hh * 0.75f))
                        pathB.reset()
                        pathB.moveTo(hcx + hw * 0.28f, hcy - hh * 0.94f)
                        pathB.cubicTo(hcx + hw * 0.90f, hcy - hh * 0.66f, hcx + hw * 1.02f, hcy + hh * 0.06f, hcx + hw * 0.86f, hcy + hh * 0.62f)
                        drawPath(pathB, color = rimColor, style = Stroke(3.6f * s, cap = StrokeCap.Round))
                    }
                    drawPath(pathA, color = PhoenixColors.crimsonDark.copy(alpha = 0.30f), style = Stroke(1.3f * s))

                    // Luminous Ember Eyes (1718.gif!)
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
                            pathB.moveTo(ex - erx * 0.82f, ey)
                            pathB.quadraticTo(ex, ey + dir * ery * 0.58f, ex + erx * 0.82f, ey)
                            drawPath(pathB, color = PhoenixColors.crimsonDark, style = Stroke(2.5f * s, cap = StrokeCap.Round))
                        } else {
                            val curRy = (ery * openness).coerceAtLeast(3f * s)
                            val gx = (controller?.lookOffset?.x ?: 0f) * erx * 0.22f
                            val gyOff = (controller?.lookOffset?.y ?: 0f) * curRy * 0.18f
                            drawOval(Color(0xFF451A03), Offset(ex - erx, ey - curRy), Size(erx * 2f, curRy * 2f))
                            drawOval(
                                Brush.verticalGradient(listOf(Color(0xFFD97706), PhoenixColors.flameYellow)),
                                Offset(ex - erx * 0.88f, ey - curRy * 0.88f),
                                Size(erx * 1.76f, curRy * 1.76f)
                            )
                            drawOval(Color(0xFF1A0905), Offset(ex + gx - erx * 0.58f, ey + gyOff - curRy * 0.62f), Size(erx * 1.16f, curRy * 1.24f))
                            drawOval(Color.White, Offset(ex + gx * 0.4f - erx * 0.54f, ey + gyOff * 0.4f - curRy * 0.54f), Size(erx * 0.52f, curRy * 0.46f))
                            drawOval(Color.White.copy(alpha = 0.85f), Offset(ex + gx * 0.4f + erx * 0.14f, ey + gyOff * 0.4f + curRy * 0.18f), Size(erx * 0.22f, curRy * 0.20f))
                        }
                    }

                    // Cute Golden Beak
                    val by = hcy + hh * 0.30f
                    pathB.reset()
                    pathB.moveTo(hcx - 8f * s, by)
                    pathB.quadraticTo(hcx, by - 6f * s, hcx + 8f * s, by)
                    pathB.lineTo(hcx, by + 11f * s)
                    pathB.close()
                    drawPath(pathB, color = PhoenixColors.beakGold)
                    drawPath(pathB, color = Color(0xFF78350F).copy(alpha = 0.4f), style = Stroke(1.1f * s))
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
                    customCollarColor = PhoenixColors.flameYellow,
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

private fun DrawScope.drawVolcanicSunriseBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF28121E) else Color(0xFFFB923C)
        val skyBot = if (isDark) Color(0xFF542024) else Color(0xFFFDE68A)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        // Rising golden sun + rays on right
        val sunX = w * 0.80f
        val sunY = h * 0.34f
        drawCircle(Color(0xFFFEF08A).copy(alpha = 0.24f), 58f * s, Offset(sunX, sunY))
        drawCircle(Color(0xFFFEF9C3), 18f * s, Offset(sunX, sunY))

        // Volcano cone on left (1718.gif!)
        val vx = w * 0.24f
        val vy = h * 0.26f
        val volCol = if (isDark) Color(0xFF23131A) else Color(0xFF573634)
        path.reset()
        path.moveTo(-20f, h * 0.72f)
        path.lineTo(vx - 16f * s, vy)
        path.lineTo(vx + 16f * s, vy)
        path.lineTo(w * 0.56f, h * 0.72f)
        path.close()
        drawPath(path, color = volCol)

        // Glowing lava crater + lava vein
        drawOval(Color(0xFFFF7A2F), Offset(vx - 14f * s, vy - 4f * s), Size(28f * s, 8f * s))
        path.reset()
        path.moveTo(vx, vy + 2f * s)
        path.quadraticTo(vx + 12f * s, vy + 36f * s, vx + 6f * s, vy + 68f * s)
        drawPath(path, color = Color(0xFFFF7A2F).copy(alpha = 0.85f), style = Stroke(2.4f * s, cap = StrokeCap.Round))

        // Distant mountain ridge + rocky cliff ledge
        val cliffCol = if (isDark) Color(0xFF170E14) else Color(0xFF422C2A)
        path.reset()
        path.moveTo(0f, h * 0.72f)
        path.quadraticTo(w * 0.45f, h * 0.66f, w, h * 0.75f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = cliffCol)

        // Animated rising glowing embers
        for (i in 0..8) {
            val u = ((timeSec * 0.22f + i * 0.14f) % 1f)
            val ex = w * (0.12f + i * 0.10f) + sin(timeSec * 2.1f + i) * 10f * s
            val ey = h * (0.90f - u * 0.82f)
            drawCircle(
                color = (if (i % 2 == 0) Color(0xFFFEF08A) else Color(0xFFFF6B1A)).copy(alpha = (1f - u) * 0.85f),
                radius = (2.0f + (i % 2) * 1.2f) * s,
                center = Offset(ex, ey)
            )
        }
    }
}
