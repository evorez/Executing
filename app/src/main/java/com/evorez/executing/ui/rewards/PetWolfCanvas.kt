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

private object WolfColors {
    val cream = Color(0xFFF6F8FC)
    val creamShade = Color(0xFFD5DEE8)
    val silverLight = Color(0xFFD6E0EC)
    val silverMid = Color(0xFF8E9FB3)
    val slateDark = Color(0xFF475569)
    val charcoal = Color(0xFF1E293B)
    val iceDark = Color(0xFF075985)
    val iceMid = Color(0xFF0284C7)
    val iceGlow = Color(0xFF7DD3FC)
    val earInnerGlow = Color(0xFFE2B8C4)
    val earInnerShade = Color(0xFF9E7B87)
    val tongue = Color(0xFFFB7185)
    val noseTop = Color(0xFF475569)
    val noseMid = Color(0xFF1E293B)
    val noseShadow = Color(0xFF090D16)
}

private data class WolfStageLayout(
    val bodyW: Float,
    val bodyH: Float,
    val headRx: Float,
    val headRy: Float,
    val earH: Float,
    val earSpread: Float,
    val eyeRx: Float,
    val eyeRy: Float,
    val eyeX: Float,
    val pedRx: Float
)

private fun wolfLayoutFor(stage: PetStage): WolfStageLayout = when (stage) {
    PetStage.BABY -> WolfStageLayout(38f, 34f, 56f, 46f, 38f, 34f, 12.2f, 13.6f, 22f, 88f)
    PetStage.YOUNG -> WolfStageLayout(44f, 46f, 55f, 45f, 44f, 34f, 11.4f, 12.8f, 21f, 98f)
    PetStage.ELITE -> WolfStageLayout(46f, 56f, 53f, 44f, 49f, 33f, 10.8f, 12.0f, 20f, 108f)
    PetStage.LEGENDARY -> WolfStageLayout(49f, 62f, 53f, 44f, 52f, 34f, 10.8f, 12.0f, 20f, 116f)
}

@Composable
fun PetWolfCanvas(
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
            val layout = wolfLayoutFor(stage)

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.72f else 0.56f)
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
            val hcx = cx + (controller?.headLeanDeg ?: 0f) * 0.34f * s + curlSleep * 10f * s
            val hcy = baseY - (bh * 1.98f + layout.headRy * 0.68f * s) + (if (stage == PetStage.BABY) 5f * s else 1f * s) + curlSleep * bh * 0.8f
            val tilt = (if (stage == PetStage.BABY) -4f else -2f) + (controller?.headLeanDeg ?: 0f) + curlSleep * 12f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Bushy curled Wolf Tail with layered fur + cream plume tip
            val tailPivot = Offset(cx + bw * 0.65f, bcy + bh * 0.36f)
            val wag = (controller?.tailSwayDeg ?: 0f) * 1.25f + sin(timeSec * 3.8f) * 4f
            withTransform({ rotate(degrees = wag, pivot = tailPivot) }) {
                pathA.reset()
                pathA.moveTo(cx + bw * 0.55f, bcy + bh * 0.42f)
                pathA.cubicTo(cx + bw * 1.6f, bcy + bh * 0.36f, cx + bw * 1.9f, bcy - bh * 0.36f, cx + bw * 1.45f, bcy - bh * 0.82f)
                pathA.cubicTo(cx + bw * 1.10f, bcy - bh * 0.96f, cx + bw * 0.88f, bcy - bh * 0.48f, cx + bw * 1.02f, bcy - bh * 0.10f)
                pathA.cubicTo(cx + bw * 1.05f, bcy + bh * 0.14f, cx + bw * 0.78f, bcy + bh * 0.22f, cx + bw * 0.50f, bcy + bh * 0.20f)
                pathA.close()
                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            Brush.linearGradient(
                                colors = listOf(WolfColors.charcoal, WolfColors.slateDark, WolfColors.silverMid, WolfColors.silverLight),
                                start = Offset(cx + bw * 0.50f, bcy + bh * 0.40f),
                                end = Offset(cx + bw * 1.55f, bcy - bh * 0.85f)
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(listOf(WolfColors.cream, WolfColors.creamShade.copy(alpha = 0f))),
                            radius = 18f * s,
                            center = Offset(cx + bw * 1.38f, bcy - bh * 0.74f)
                        )
                    }
                    drawUE5SoftRim(pathB.apply { set(pathA) }, rimColor, s, widthDp = 1.8f, alpha = 0.32f)
                }
            }

            // Wolf Body + Fluffy Frost Chest Mane
            pathA.reset()
            pathA.moveTo(cx, bcy - bh)
            pathA.cubicTo(cx + bw * 0.72f, bcy - bh, cx + bw * 1.04f, bcy - bh * 0.18f, cx + bw * 0.96f, bcy + bh * 0.56f)
            pathA.cubicTo(cx + bw * 0.90f, bcy + bh * 0.94f, cx + bw * 0.50f, bcy + bh, cx, bcy + bh)
            pathA.cubicTo(cx - bw * 0.50f, bcy + bh, cx - bw * 0.90f, bcy + bh * 0.94f, cx - bw * 0.96f, bcy + bh * 0.56f)
            pathA.cubicTo(cx - bw * 1.04f, bcy - bh * 0.18f, cx - bw * 0.72f, bcy - bh, cx, bcy - bh)
            pathA.close()

            if (useSilhouette) {
                drawPath(pathA, color = silCol)
            } else {
                for (side in listOf(-1f, 1f)) {
                    drawUE5FurTuft(
                        path = pathB,
                        baseX = cx + side * bw * 0.88f,
                        baseY = bcy + bh * 0.24f,
                        tipX = cx + side * bw * 1.08f,
                        tipY = bcy + bh * 0.14f,
                        width = 10f * s,
                        lightColor = WolfColors.silverLight,
                        shadowColor = WolfColors.slateDark
                    )
                }

                clipPath(pathA) {
                    drawPath(
                        pathA,
                        Brush.radialGradient(
                            colors = listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark, WolfColors.charcoal),
                            center = Offset(cx - bw * 0.24f, bcy - bh * 0.20f),
                            radius = maxOf(bw, bh) * 1.68f
                        )
                    )
                    // Fluffy cream chest ruff with soft ambient gradient
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(WolfColors.cream, WolfColors.creamShade),
                            center = Offset(cx - bw * 0.12f, bcy - bh * 0.15f),
                            radius = bw * 0.92f
                        ),
                        topLeft = Offset(cx - bw * 0.62f, bcy - bh * 0.80f),
                        size = Size(bw * 1.24f, bh * 1.44f)
                    )
                    // Under-chin cast AO
                    drawOval(
                        brush = Brush.radialGradient(listOf(WolfColors.charcoal.copy(alpha = 0.50f), Color.Transparent)),
                        topLeft = Offset(cx - bw * 0.72f, hcy + layout.headRy * 0.60f * s),
                        size = Size(bw * 1.44f, 26f * s)
                    )
                }
                pathB.reset()
                pathB.moveTo(cx + bw * 0.44f, bcy - bh * 0.80f)
                pathB.cubicTo(cx + bw * 0.90f, bcy - bh * 0.20f, cx + bw * 0.92f, bcy + bh * 0.45f, cx + bw * 0.66f, bcy + bh * 0.88f)
                drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.2f, alpha = 0.36f)
            }

            // Wolf Paws with PBR spherical shading
            val py = baseY - 4f * s
            val spread = (14.5f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f)
            val topY = bcy - bh * 0.16f
            for (side in listOf(-1f, 1f)) {
                val hxP = cx + side * bw * 0.80f
                if (useSilhouette) {
                    drawOval(silCol, Offset(hxP - 10f * s, py - 9f * s), Size(20f * s, 14f * s))
                } else {
                    drawOval(
                        brush = Brush.radialGradient(listOf(WolfColors.silverMid, WolfColors.slateDark, WolfColors.charcoal)),
                        topLeft = Offset(hxP - 10f * s, py - 9f * s),
                        size = Size(20f * s, 14f * s)
                    )
                    drawOval(WolfColors.cream, Offset(hxP - 7f * s, py - 7.5f * s), Size(14f * s, 9.5f * s))
                }
                val px = cx + side * spread + (if (side > 0f) -(controller?.pawLickMix ?: 0f) * 10f * s else 0f)
                val liftY = if (side > 0f) -(controller?.pawLickMix ?: 0f) * 30f * s else 0f
                if (!useSilhouette) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark)),
                        topLeft = Offset(px - 8.5f * s, topY + liftY * 0.45f),
                        size = Size(17f * s, (py + liftY - (topY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                        cornerRadius = CornerRadius(8f * s, 8f * s)
                    )
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(WolfColors.cream, WolfColors.creamShade),
                            center = Offset(px - 2f * s, py + liftY - 3f * s),
                            radius = 12f * s
                        ),
                        topLeft = Offset(px - 11.5f * s, py + liftY - 8.5f * s),
                        size = Size(23f * s, 17f * s)
                    )
                    for (toe in listOf(-0.32f, 0.32f)) {
                        drawLine(
                            color = WolfColors.slateDark.copy(alpha = 0.36f),
                            start = Offset(px + toe * 10f * s, py + liftY + 1f * s),
                            end = Offset(px + toe * 10f * s, py + liftY + 7f * s),
                            strokeWidth = 1.2f * s,
                            cap = StrokeCap.Round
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
                val eh = layout.earH * s
                val es = layout.earSpread * s

                // Upright wolf ears with SSS inner glow & fur tuft
                for (side in listOf(-1f, 1f)) {
                    val bx = hcx + side * es * 0.48f
                    val by = hcy - hh * 0.56f
                    val tx = hcx + side * es * 1.10f
                    val ty = hcy - hh - eh * 0.70f
                    val ox = hcx + side * hw * 0.88f
                    val oy = hcy - hh * 0.08f
                    val twitch = if (side < 0f) controller?.leftEarTwitchDeg ?: 0f else controller?.rightEarTwitchDeg ?: 0f
                    withTransform({ rotate(degrees = twitch, pivot = Offset(bx, by)) }) {
                        pathA.reset()
                        pathA.moveTo(bx, by)
                        pathA.quadraticTo(hcx + side * es * 0.88f, ty + eh * 0.14f, tx, ty)
                        pathA.quadraticTo(hcx + side * hw * 0.96f, ty + eh * 0.44f, ox, oy)
                        pathA.close()
                        if (useSilhouette) {
                            drawPath(pathA, color = silCol)
                        } else {
                            drawPath(pathA, Brush.linearGradient(listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark)))
                            pathB.reset()
                            pathB.moveTo(hcx + side * es * 0.58f, hcy - hh * 0.44f)
                            pathB.lineTo(hcx + side * es * 0.98f, ty + 14f * s)
                            pathB.lineTo(hcx + side * hw * 0.72f, hcy - hh * 0.14f)
                            pathB.close()
                            drawPath(
                                pathB,
                                Brush.radialGradient(
                                    colors = listOf(WolfColors.earInnerGlow, WolfColors.earInnerShade),
                                    center = Offset(hcx + side * es * 0.76f, hcy - hh * 0.36f),
                                    radius = eh * 0.72f
                                )
                            )
                            drawUE5FurTuft(
                                path = pathB,
                                baseX = bx + side * 3f * s,
                                baseY = by + 2f * s,
                                tipX = (bx + tx) * 0.54f,
                                tipY = (by + ty) * 0.54f,
                                width = 8f * s,
                                lightColor = WolfColors.cream,
                                shadowColor = WolfColors.silverMid
                            )
                            if (side > 0f) {
                                pathB.reset()
                                pathB.moveTo(tx, ty)
                                pathB.quadraticTo(hcx + side * hw * 0.96f, ty + eh * 0.44f, ox, oy)
                                drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.0f, alpha = 0.36f)
                            }
                        }
                    }
                }

                // Wolf head contour + cheek tufts
                pathA.reset()
                pathA.moveTo(hcx, hcy - hh)
                pathA.cubicTo(hcx + hw * 0.62f, hcy - hh, hcx + hw * 1.02f, hcy - hh * 0.42f, hcx + hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx + hw * 0.98f, hcy + hh * 0.72f, hcx + hw * 0.48f, hcy + hh, hcx, hcy + hh * 1.04f)
                pathA.cubicTo(hcx - hw * 0.48f, hcy + hh, hcx - hw * 0.98f, hcy + hh * 0.72f, hcx - hw, hcy + hh * 0.16f)
                pathA.cubicTo(hcx - hw * 1.02f, hcy - hh * 0.42f, hcx - hw * 0.62f, hcy - hh, hcx, hcy - hh)
                pathA.close()

                if (useSilhouette) {
                    drawPath(pathA, color = silCol)
                } else {
                    for (side in listOf(-1f, 1f)) {
                        for ((dy, len) in listOf(0.20f to 12f, 0.36f to 10f)) {
                            drawUE5FurTuft(
                                path = pathB,
                                baseX = hcx + side * hw * 0.92f,
                                baseY = hcy + hh * dy,
                                tipX = hcx + side * (hw + len * s),
                                tipY = hcy + hh * (dy + 0.06f),
                                width = 10f * s,
                                lightColor = WolfColors.cream,
                                shadowColor = WolfColors.silverMid
                            )
                        }
                    }

                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            Brush.radialGradient(
                                colors = listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark, WolfColors.charcoal),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.34f),
                                radius = hw * 1.6f
                            )
                        )
                        // Cream facial mask + twin husky/wolf brow pips
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(WolfColors.cream, WolfColors.creamShade),
                                center = Offset(hcx, hcy + hh * 0.48f),
                                radius = hw * 0.95f
                            ),
                            topLeft = Offset(hcx - hw * 0.86f, hcy + hh * 0.04f),
                            size = Size(hw * 1.72f, hh * 1.08f)
                        )
                        drawOval(WolfColors.cream, Offset(hcx - hw * 0.32f, hcy - hh * 0.56f), Size(hw * 0.24f, hh * 0.32f))
                        drawOval(WolfColors.cream, Offset(hcx + hw * 0.08f, hcy - hh * 0.56f), Size(hw * 0.24f, hh * 0.32f))
                    }
                    pathB.reset()
                    pathB.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
                    pathB.cubicTo(hcx + hw * 0.88f, hcy - hh * 0.70f, hcx + hw * 1.02f, hcy + hh * 0.02f, hcx + hw * 0.86f, hcy + hh * 0.60f)
                    drawUE5SoftRim(pathB, rimColor, s, widthDp = 2.4f, alpha = 0.38f)

                    // Luminous Lunar Crescent Forehead Mark on Elite & Legendary
                    if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                        val fy = hcy - hh * 0.68f
                        val moonCol = if (stage == PetStage.LEGENDARY) gold else WolfColors.iceGlow
                        drawCircle(
                            brush = Brush.radialGradient(listOf(moonCol.copy(alpha = 0.42f), Color.Transparent)),
                            radius = 12f * s,
                            center = Offset(hcx, fy)
                        )
                        drawCircle(moonCol, 7f * s, Offset(hcx, fy))
                        drawCircle(WolfColors.slateDark, 5.5f * s, Offset(hcx + 2.5f * s, fy - 1.5f * s))
                    }

                    // Raytraced Icy-Blue Wolf Eyes
                    val ey = hcy + 1f * s
                    for (side in listOf(-1f, 1f)) {
                        drawUE5Eye(
                            path = pathB,
                            cx = hcx + side * layout.eyeX * s,
                            cy = ey,
                            rx = layout.eyeRx * s,
                            ry = layout.eyeRy * s,
                            s = s,
                            irisTop = WolfColors.iceDark,
                            irisMid = WolfColors.iceMid,
                            irisGlow = WolfColors.iceGlow,
                            eyeOpenness = controller?.eyeOpenness ?: 1f,
                            happyMix = controller?.happyEyesMix ?: 0f,
                            sleepyMix = controller?.sleepyMix ?: 0f,
                            curlSleep = curlSleep,
                            lookOffset = controller?.lookOffset ?: Offset.Zero,
                            lashSide = side,
                            eyelidColor = WolfColors.charcoal
                        )
                    }

                    // Wet sculpted dark wolf nose + cheerful open smile
                    val ny = hcy + hh * 0.34f
                    drawUE5WetNose(
                        path = pathB,
                        nx = hcx,
                        ny = ny,
                        halfW = 5.4f * s,
                        height = 6.2f * s,
                        s = s,
                        topColor = WolfColors.noseTop,
                        midColor = WolfColors.noseMid,
                        shadowColor = WolfColors.noseShadow
                    )

                    val my = ny + 5.8f * s
                    val yawn = controller?.yawnOpenness ?: 0f
                    if (yawn > 0.15f) {
                        drawOval(Color(0xFF9F394D), Offset(hcx - 6f * s, my), Size(12f * s, 12f * s * yawn))
                    } else {
                        pathB.reset()
                        pathB.moveTo(hcx - 9f * s, my)
                        pathB.quadraticTo(hcx - 4.5f * s, my + 6f * s, hcx, my + 1.5f * s)
                        pathB.quadraticTo(hcx + 4.5f * s, my + 6f * s, hcx + 9f * s, my)
                        drawPath(pathB, color = WolfColors.charcoal, style = Stroke(1.9f * s, cap = StrokeCap.Round))
                        drawOval(WolfColors.tongue, Offset(hcx - 3.8f * s, my + 3f * s), Size(7.6f * s, 5.2f * s))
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
                    customCollarColor = WolfColors.iceMid,
                    haloExtraClearanceDp = 48f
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
