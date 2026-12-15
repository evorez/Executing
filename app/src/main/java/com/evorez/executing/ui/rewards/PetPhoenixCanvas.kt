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
    PetStage.BABY -> PhoenixStageLayout(38f, 38f, 33f, 30f, 50f, 0.85f, 8.2f, 6.0f, 13.5f, 88f)
    PetStage.YOUNG -> PhoenixStageLayout(43f, 48f, 33f, 29.5f, 66f, 1.02f, 7.8f, 5.6f, 13.5f, 98f)
    PetStage.ELITE -> PhoenixStageLayout(46f, 56f, 32.5f, 29f, 84f, 1.18f, 7.5f, 5.4f, 13.2f, 108f)
    PetStage.LEGENDARY -> PhoenixStageLayout(49f, 62f, 33f, 29.5f, 98f, 1.34f, 7.5f, 5.4f, 13.5f, 116f)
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
            val weightX = (controller?.weightShiftX ?: 0f) * s
            val cx = w * 0.5f + weightX + (controller?.danceSwayX ?: 0f) * s + (controller?.purrJitter ?: 0f) * s
            val gy = h * 0.86f
            val layout = phoenixLayoutFor(stage)

            val accent = colors.accent
            val rimColor = PhoenixColors.flameYellow.copy(alpha = if (colors.isDark) 0.45f else 0.34f)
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
            val baseY = gy + hopY + curlSleep * 10f * s
            val bw = layout.bodyW * s * bodyScaleX
            val bh = layout.bodyH * s * bodyScaleY
            val bcy = baseY - bh + chestLift * 0.35f
            val hcx = cx + weightX * 0.35f + (controller?.headLeanDeg ?: 0f) * 0.30f * s
            val hcy = baseY - (bh * 1.88f + layout.headRy * 0.65f * s) + (if (stage == PetStage.BABY) 5f * s else 2f * s) +
                chestLift * 0.65f + headBob + stretch * 8f * s + curlSleep * bh * 0.7f
            val tilt = (controller?.headLeanDeg ?: 0f) + curlSleep * 10f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Layered Tail Plumes with coupled sway + tip lag
            val plumeCount = when (stage) {
                PetStage.BABY -> 2
                PetStage.YOUNG -> 3
                PetStage.ELITE -> 4
                PetStage.LEGENDARY -> 5
            }
            for (i in 0 until plumeCount) {
                val baseAng = -55f + (i / (plumeCount - 1).coerceAtLeast(1).toFloat()) * 42f
                val sway = sin(timeSec * 2.8f + i * 0.7f) * 4.5f + (controller?.tailSwayDeg ?: 0f) + (controller?.tailTipLagDeg ?: 0f) * 0.32f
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
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                listOf(PhoenixColors.crimsonDeep, PhoenixColors.crimson, PhoenixColors.flameOrange, PhoenixColors.flameYellow),
                                start = Offset(tx, ty),
                                end = Offset(tx - len, ty - 42f * s)
                            )
                        )
                        // Central feather rachis quill + barb striations
                        drawLine(
                            color = PhoenixColors.flameWhite.copy(alpha = 0.55f),
                            start = Offset(tx, ty + 2f * s),
                            end = Offset(tx - len * 0.94f, ty - 38f * s),
                            strokeWidth = 1.1f * s,
                            cap = StrokeCap.Round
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
                            // Layered primary & covert flight feathers with rachis shafts
                            for (f in 1..6) {
                                val fx = wx + side * wSpan * (0.14f * f)
                                drawLine(
                                    color = PhoenixColors.flameYellow.copy(alpha = 0.42f),
                                    start = Offset(fx, wy - 4f * s),
                                    end = Offset(fx + side * 8f * s, wy + 31f * s),
                                    strokeWidth = 1.5f * s,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = PhoenixColors.crimsonDeep.copy(alpha = 0.45f),
                                    start = Offset(fx + side * 2f * s, wy - 3f * s),
                                    end = Offset(fx + side * 10f * s, wy + 32f * s),
                                    strokeWidth = 0.9f * s,
                                    cap = StrokeCap.Round
                                )
                            }
                            drawFeatherPlumageTexture(
                                cx = wx + side * wSpan * 0.45f,
                                cy = wy + 12f * s,
                                rx = wSpan * 0.42f,
                                ry = 18f * s,
                                s = s,
                                quillColor = PhoenixColors.flameYellow,
                                barbHighlight = PhoenixColors.flameWhite,
                                barbShadow = PhoenixColors.crimsonDeep,
                                rows = 3,
                                cols = 4
                            )
                        }
                        drawUE5SoftRim(pathA, PhoenixColors.flameYellow, s, widthDp = 1.6f, alpha = 0.42f)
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
                    // Soft sunlit down-feather belly + overlapping scalloped breast plumage
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(PhoenixColors.bellyCream, PhoenixColors.bellyShade),
                            center = Offset(cx - bw * 0.12f, bcy - bh * 0.05f),
                            radius = bw * 0.85f
                        ),
                        topLeft = Offset(cx - bw * 0.56f, bcy - bh * 0.42f),
                        size = Size(bw * 1.12f, bh * 1.32f)
                    )
                    drawFeatherPlumageTexture(
                        cx = cx,
                        cy = bcy,
                        rx = bw * 0.88f,
                        ry = bh * 0.86f,
                        s = s,
                        quillColor = PhoenixColors.flameYellow,
                        barbHighlight = PhoenixColors.flameWhite,
                        barbShadow = PhoenixColors.crimsonDeep,
                        rows = 6,
                        cols = 7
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

            // Sculpted Gold Raptor Talons with tarsus scales & dark claw tips
            if (!useSilhouette) {
                for (side in listOf(-1f, 1f)) {
                    val tx = cx + side * 14f * s
                    val ty = baseY - 3f * s
                    drawLine(
                        brush = Brush.verticalGradient(listOf(PhoenixColors.beakHighlight, PhoenixColors.beakGold, PhoenixColors.beakShadow)),
                        start = Offset(tx, ty - 14f * s),
                        end = Offset(tx, ty - 4f * s),
                        strokeWidth = 3.8f * s,
                        cap = StrokeCap.Round
                    )
                    for (ang in listOf(-28f, 0f, 28f)) {
                        val rad = ((ang + 90f) * (PI / 180.0)).toFloat()
                        val endX = tx + cos(rad) * 11.5f * s
                        val endY = ty + sin(rad) * 4.5f * s
                        drawLine(
                            brush = Brush.verticalGradient(listOf(PhoenixColors.beakHighlight, PhoenixColors.beakGold, PhoenixColors.beakShadow)),
                            start = Offset(tx, ty - 5f * s),
                            end = Offset(endX, endY),
                            strokeWidth = 2.6f * s,
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color(0xFF2D1606), radius = 1.25f * s, center = Offset(endX, endY))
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
                        drawFeatherPlumageTexture(
                            cx = hcx,
                            cy = hcy,
                            rx = hw * 0.84f,
                            ry = hh * 0.84f,
                            s = s,
                            quillColor = PhoenixColors.flameYellow,
                            barbHighlight = PhoenixColors.flameWhite,
                            barbShadow = PhoenixColors.crimsonDeep,
                            rows = 4,
                            cols = 5
                        )
                    }
                    pathB.reset()
                    pathB.moveTo(hcx + hw * 0.28f, hcy - hh * 0.94f)
                    pathB.cubicTo(hcx + hw * 0.90f, hcy - hh * 0.66f, hcx + hw * 1.02f, hcy + hh * 0.06f, hcx + hw * 0.86f, hcy + hh * 0.62f)
                    drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.4f, alpha = 0.45f)

                    // Fierce Raptor Supraorbital Brow Ridges + Amber Almond Eyes
                    val ey = hcy - 1f * s
                    for (side in listOf(-1f, 1f)) {
                        val ex = hcx + side * layout.eyeX * s
                        drawUE5Eye(
                            path = pathB,
                            cx = ex,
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
                            eyelidColor = PhoenixColors.crimsonDeep,
                            pupilScale = controller?.pupilScale ?: 1f,
                            almondTiltDeg = side * -13f
                        )
                        // Sculpted supraorbital falcon brow ridge
                        pathB.reset()
                        pathB.moveTo(ex - side * layout.eyeRx * 0.95f * s, ey - layout.eyeRy * 0.45f * s)
                        pathB.quadraticTo(ex, ey - layout.eyeRy * 1.25f * s, ex + side * layout.eyeRx * 1.15f * s, ey - layout.eyeRy * 0.85f * s)
                        drawPath(pathB, color = PhoenixColors.flameOrange, style = Stroke(2.2f * s, cap = StrokeCap.Round))
                    }

                    // Hooked Raptor Beak with fleshy cere, nostrils, & lower mandible
                    val by = hcy + hh * 0.24f
                    // Upper cere (golden-amber base)
                    drawOval(
                        brush = Brush.verticalGradient(listOf(PhoenixColors.beakHighlight, PhoenixColors.beakGold)),
                        topLeft = Offset(hcx - 7.0f * s, by - 4.2f * s),
                        size = Size(14.0f * s, 5.8f * s)
                    )
                    // Lower mandible shadow
                    pathB.reset()
                    pathB.moveTo(hcx - 5.2f * s, by + 2.0f * s)
                    pathB.lineTo(hcx + 5.2f * s, by + 2.0f * s)
                    pathB.lineTo(hcx, by + 8.8f * s)
                    pathB.close()
                    drawPath(pathB, color = PhoenixColors.beakShadow)

                    // Sculpted hooked upper culmen
                    pathB.reset()
                    pathB.moveTo(hcx - 6.8f * s, by - 1.2f * s)
                    pathB.quadraticTo(hcx, by - 5.2f * s, hcx + 6.8f * s, by - 1.2f * s)
                    pathB.cubicTo(hcx + 5.5f * s, by + 4.8f * s, hcx + 2.2f * s, by + 8.8f * s, hcx, by + 12.4f * s)
                    pathB.cubicTo(hcx - 2.2f * s, by + 8.8f * s, hcx - 5.5f * s, by + 4.8f * s, hcx - 6.8f * s, by - 1.2f * s)
                    pathB.close()
                    drawPath(
                        pathB,
                        Brush.verticalGradient(
                            colors = listOf(PhoenixColors.beakHighlight, PhoenixColors.beakGold, PhoenixColors.beakShadow),
                            startY = by - 5f * s,
                            endY = by + 12.4f * s
                        )
                    )
                    // Central culmen ridge & nostrils
                    drawLine(Color.White.copy(alpha = 0.65f), Offset(hcx, by - 3.5f * s), Offset(hcx, by + 9.5f * s), 1.1f * s, StrokeCap.Round)
                    drawCircle(PhoenixColors.crimsonDeep.copy(alpha = 0.72f), 0.9f * s, Offset(hcx - 2.6f * s, by - 1.4f * s))
                    drawCircle(PhoenixColors.crimsonDeep.copy(alpha = 0.72f), 0.9f * s, Offset(hcx + 2.6f * s, by - 1.4f * s))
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
