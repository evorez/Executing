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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object PhoenixColors {
    val flameWhite = Color(0xFFFFFBE6)
    val flameYellow = Color(0xFFFEF08A)
    val flameAmber = Color(0xFFFFB238)
    val flameOrange = Color(0xFFFA5C1F)
    val crimson = Color(0xFFB91C1C)
    val crimsonDeep = Color(0xFF6B0F12)
    val bellyCream = Color(0xFFFFF4D6)
    val bellyShade = Color(0xFFE7BF96)
    val beakHighlight = Color(0xFFFDE68A)
    val beakGold = Color(0xFFF59E0B)
    val beakShadow = Color(0xFF92400E)
    val nestShadow = Color(0xFF3E2212)
    val nestBrown = Color(0xFF6B3E26)
    val nestLight = Color(0xFFA46642)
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
            val rimColor = PhoenixColors.flameYellow.copy(alpha = if (colors.isDark) 0.72f else 0.55f)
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
                // Woven 3D twig nest with ambient occlusion
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(PhoenixColors.nestShadow.copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(w * 0.5f, gy - 2f * s),
                        radius = 56f * s
                    ),
                    topLeft = Offset(w * 0.5f - 58f * s, gy - 15f * s),
                    size = Size(116f * s, 26f * s)
                )
                drawOval(
                    brush = Brush.verticalGradient(listOf(PhoenixColors.nestLight, PhoenixColors.nestBrown, PhoenixColors.nestShadow)),
                    topLeft = Offset(w * 0.5f - 54f * s, gy - 14f * s),
                    size = Size(108f * s, 24f * s),
                    style = Stroke(width = 7.5f * s)
                )
                drawOval(
                    color = PhoenixColors.nestLight.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.5f - 50f * s, gy - 12f * s),
                    size = Size(100f * s, 19f * s),
                    style = Stroke(width = 2.0f * s)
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

            // Volumetric Flaming Tail Plumes with luminous solar bloom
            val plumeCount = when (stage) {
                PetStage.BABY -> 2
                PetStage.YOUNG -> 3
                PetStage.ELITE -> 4
                PetStage.LEGENDARY -> 5
            }
            for (i in 0 until plumeCount) {
                val baseAng = -55f + (i / (plumeCount - 1).coerceAtLeast(1).toFloat()) * 42f
                val sway = sin(timeSec * 3.5f + i * 0.7f) * 5f + (controller?.tailSwayDeg ?: 0f)
                val len = (54f + stage.index * 16f) * s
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
                        drawCircle(
                            brush = Brush.radialGradient(listOf(PhoenixColors.flameAmber.copy(alpha = 0.24f), Color.Transparent)),
                            radius = 22f * s,
                            center = Offset(tx - len * 0.85f, ty - 34f * s)
                        )
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                listOf(PhoenixColors.crimsonDeep, PhoenixColors.crimson, PhoenixColors.flameOrange, PhoenixColors.flameYellow),
                                start = Offset(tx, ty),
                                end = Offset(tx - len, ty - 42f * s)
                            )
                        )
                    }
                }
            }

            // Layered PBR Feathered Wings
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
                        clipPath(pathA) {
                            drawPath(
                                pathA,
                                Brush.linearGradient(
                                    listOf(PhoenixColors.crimsonDeep, PhoenixColors.crimson, PhoenixColors.flameOrange, PhoenixColors.flameYellow),
                                    start = Offset(wx, wy),
                                    end = Offset(wx + side * wSpan, wy + 30f * s)
                                )
                            )
                            // Secondary feather tier highlight
                            for (f in 1..3) {
                                val fx = wx + side * wSpan * (0.22f * f)
                                drawLine(
                                    color = PhoenixColors.flameYellow.copy(alpha = 0.28f),
                                    start = Offset(fx, wy - 4f * s),
                                    end = Offset(fx + side * 6f * s, wy + 30f * s),
                                    strokeWidth = 2.0f * s,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        drawUE5SoftRim(pathB.apply { set(pathA) }, PhoenixColors.flameYellow, s, widthDp = 1.6f, alpha = 0.42f)
                    }
                }
            }

            // Plump Volumetric Avian Torso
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
                            colors = listOf(PhoenixColors.flameAmber, PhoenixColors.flameOrange, PhoenixColors.crimson, PhoenixColors.crimsonDeep),
                            center = Offset(cx - bw * 0.22f, bcy - bh * 0.25f),
                            radius = maxOf(bw, bh) * 1.62f
                        )
                    )
                    // Soft sunlit down-feather belly
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(PhoenixColors.bellyCream, PhoenixColors.bellyShade),
                            center = Offset(cx - bw * 0.12f, bcy - bh * 0.05f),
                            radius = bw * 0.85f
                        ),
                        topLeft = Offset(cx - bw * 0.56f, bcy - bh * 0.42f),
                        size = Size(bw * 1.12f, bh * 1.32f)
                    )
                    // Under-chin AO
                    drawOval(
                        brush = Brush.radialGradient(listOf(PhoenixColors.crimsonDeep.copy(alpha = 0.45f), Color.Transparent)),
                        topLeft = Offset(cx - bw * 0.65f, bcy - bh * 1.05f),
                        size = Size(bw * 1.30f, 24f * s)
                    )
                }
                pathB.reset()
                pathB.moveTo(cx + bw * 0.48f, bcy - bh * 0.76f)
                pathB.cubicTo(cx + bw * 0.92f, bcy - bh * 0.16f, cx + bw * 0.92f, bcy + bh * 0.45f, cx + bw * 0.64f, bcy + bh * 0.88f)
                drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.2f, alpha = 0.45f)
            }

            // Sculpted Gold Bird Talons
            if (!useSilhouette) {
                for (side in listOf(-1f, 1f)) {
                    val tx = cx + side * 14f * s
                    val ty = baseY - 3f * s
                    for (ang in listOf(-22f, 0f, 22f)) {
                        val rad = ((ang + 90f) * (PI / 180.0)).toFloat()
                        drawLine(
                            brush = Brush.verticalGradient(listOf(PhoenixColors.beakHighlight, PhoenixColors.beakGold, PhoenixColors.beakShadow)),
                            start = Offset(tx, ty - 6f * s),
                            end = Offset(tx + cos(rad) * 10f * s, ty + sin(rad) * 4f * s),
                            strokeWidth = 2.8f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s

                // Flickering Crown Flame Plumes with core hot-white glow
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
                    drawCircle(
                        brush = Brush.radialGradient(listOf(PhoenixColors.flameYellow.copy(alpha = 0.28f), Color.Transparent)),
                        radius = 24f * cs,
                        center = Offset(hcx, hcy - hh - 14f * cs)
                    )
                    drawPath(
                        pathA,
                        Brush.verticalGradient(listOf(PhoenixColors.flameWhite, PhoenixColors.flameYellow, PhoenixColors.flameOrange, PhoenixColors.crimson))
                    )
                }

                // Rounded PBR fiery head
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
                    // Cheek feather tufts
                    for (side in listOf(-1f, 1f)) {
                        drawUE5FurTuft(
                            path = pathB,
                            baseX = hcx + side * hw * 0.92f,
                            baseY = hcy + hh * 0.18f,
                            tipX = hcx + side * (hw + 10f * s),
                            tipY = hcy + hh * 0.08f,
                            width = 9.5f * s,
                            lightColor = PhoenixColors.flameAmber,
                            shadowColor = PhoenixColors.crimson
                        )
                    }

                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            Brush.radialGradient(
                                colors = listOf(PhoenixColors.flameAmber, PhoenixColors.flameOrange, PhoenixColors.crimson, PhoenixColors.crimsonDeep),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.30f),
                                radius = hw * 1.55f
                            )
                        )
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(PhoenixColors.bellyCream, PhoenixColors.bellyShade.copy(alpha = 0.85f)),
                                center = Offset(hcx, hcy + hh * 0.55f),
                                radius = hw * 0.72f
                            ),
                            topLeft = Offset(hcx - hw * 0.60f, hcy + hh * 0.24f),
                            size = Size(hw * 1.20f, hh * 0.78f)
                        )
                    }
                    pathB.reset()
                    pathB.moveTo(hcx + hw * 0.28f, hcy - hh * 0.94f)
                    pathB.cubicTo(hcx + hw * 0.90f, hcy - hh * 0.66f, hcx + hw * 1.02f, hcy + hh * 0.06f, hcx + hw * 0.86f, hcy + hh * 0.62f)
                    drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.4f, alpha = 0.45f)

                    // Raytraced Ember Eyes
                    val ey = hcy + 1f * s
                    for (side in listOf(-1f, 1f)) {
                        drawUE5Eye(
                            path = pathB,
                            cx = hcx + side * layout.eyeX * s,
                            cy = ey,
                            rx = layout.eyeRx * s,
                            ry = layout.eyeRy * s,
                            s = s,
                            irisTop = Color(0xFF451A03),
                            irisMid = Color(0xFFD97706),
                            irisGlow = PhoenixColors.flameYellow,
                            eyeOpenness = controller?.eyeOpenness ?: 1f,
                            happyMix = controller?.happyEyesMix ?: 0f,
                            sleepyMix = controller?.sleepyMix ?: 0f,
                            curlSleep = curlSleep,
                            lookOffset = controller?.lookOffset ?: Offset.Zero,
                            lashSide = side,
                            eyelidColor = PhoenixColors.crimsonDeep
                        )
                    }

                    // Sculpted PBR Golden Beak with crest specular
                    val by = hcy + hh * 0.30f
                    pathB.reset()
                    pathB.moveTo(hcx - 8.4f * s, by)
                    pathB.quadraticTo(hcx, by - 6.2f * s, hcx + 8.4f * s, by)
                    pathB.lineTo(hcx, by + 11.4f * s)
                    pathB.close()
                    drawPath(
                        pathB,
                        Brush.verticalGradient(
                            colors = listOf(PhoenixColors.beakHighlight, PhoenixColors.beakGold, PhoenixColors.beakShadow),
                            startY = by - 5f * s,
                            endY = by + 11.4f * s
                        )
                    )
                    drawCircle(Color.White.copy(alpha = 0.72f), radius = 1.6f * s, center = Offset(hcx - 1.5f * s, by + 0.5f * s))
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
