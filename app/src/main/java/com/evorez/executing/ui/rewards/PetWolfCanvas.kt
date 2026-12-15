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
import kotlin.math.sin

private object WolfColors {
    val cream = Color(0xFFF3F6FA)
    val silverLight = Color(0xFFD0DAE6)
    val silverMid = Color(0xFF94A3B8)
    val slateDark = Color(0xFF475569)
    val charcoal = Color(0xFF1E293B)
    val iceTop = Color(0xFF0284C7)
    val iceBot = Color(0xFF7DD3FC)
    val earInner = Color(0xFFCBD5E1)
    val tongue = Color(0xFFFB7185)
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
            val layout = wolfLayoutFor(stage)

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.86f else 0.72f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            if (showScenicBackdrop && !silhouetteMode) {
                drawSnowMoonBackdrop(pathA, w, h, s, colors.isDark, timeSec)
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
            val hcx = cx + (controller?.headLeanDeg ?: 0f) * 0.34f * s + curlSleep * 10f * s
            val hcy = baseY - (bh * 1.98f + layout.headRy * 0.68f * s) + (if (stage == PetStage.BABY) 5f * s else 1f * s) + curlSleep * bh * 0.8f
            val tilt = (if (stage == PetStage.BABY) -4f else -2f) + (controller?.headLeanDeg ?: 0f) + curlSleep * 12f
            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Bushy curled Wolf Tail with lively brisk wag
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
                        drawPath(pathA, Brush.linearGradient(listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark)))
                        drawCircle(WolfColors.cream, radius = 15f * s, center = Offset(cx + bw * 1.38f, bcy - bh * 0.74f))
                    }
                    drawPath(pathA, color = WolfColors.charcoal.copy(alpha = 0.28f), style = Stroke(1.3f * s))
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
                clipPath(pathA) {
                    drawPath(
                        pathA,
                        Brush.radialGradient(
                            colors = listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark),
                            center = Offset(cx - bw * 0.24f, bcy - bh * 0.20f),
                            radius = maxOf(bw, bh) * 1.6f
                        )
                    )
                    // Fluffy cream chest ruff
                    drawOval(
                        color = WolfColors.cream,
                        topLeft = Offset(cx - bw * 0.62f, bcy - bh * 0.80f),
                        size = Size(bw * 1.24f, bh * 1.44f)
                    )
                    drawOval(
                        color = WolfColors.slateDark.copy(alpha = 0.34f),
                        topLeft = Offset(cx - bw * 0.65f, hcy + layout.headRy * 0.72f * s),
                        size = Size(bw * 1.3f, 20f * s)
                    )
                    pathB.reset()
                    pathB.moveTo(cx + bw * 0.44f, bcy - bh * 0.80f)
                    pathB.cubicTo(cx + bw * 0.90f, bcy - bh * 0.20f, cx + bw * 0.92f, bcy + bh * 0.45f, cx + bw * 0.66f, bcy + bh * 0.88f)
                    drawPath(pathB, color = rimColor.copy(alpha = 0.6f), style = Stroke(3.4f * s, cap = StrokeCap.Round))
                }
                drawPath(pathA, color = WolfColors.charcoal.copy(alpha = 0.28f), style = Stroke(1.3f * s))
            }

            // Wolf Paws (sturdy snow-cream paws with slate forelegs)
            val py = baseY - 4f * s
            val spread = (14.5f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f)
            val topY = bcy - bh * 0.16f
            for (side in listOf(-1f, 1f)) {
                val hxP = cx + side * bw * 0.80f
                if (useSilhouette) {
                    drawOval(silCol, Offset(hxP - 10f * s, py - 9f * s), Size(20f * s, 14f * s))
                } else {
                    drawOval(WolfColors.slateDark, Offset(hxP - 10f * s, py - 9f * s), Size(20f * s, 14f * s))
                    drawOval(WolfColors.cream, Offset(hxP - 7f * s, py - 7.5f * s), Size(14f * s, 9.5f * s))
                }
                val px = cx + side * spread + (if (side > 0f) -(controller?.pawLickMix ?: 0f) * 10f * s else 0f)
                val liftY = if (side > 0f) -(controller?.pawLickMix ?: 0f) * 30f * s else 0f
                if (!useSilhouette) {
                    drawRoundRect(
                        color = WolfColors.silverMid,
                        topLeft = Offset(px - 8.5f * s, topY + liftY * 0.45f),
                        size = Size(17f * s, (py + liftY - (topY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                        cornerRadius = CornerRadius(8f * s, 8f * s)
                    )
                    drawOval(WolfColors.cream, Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s))
                    drawOval(WolfColors.charcoal.copy(alpha = 0.28f), Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s), style = Stroke(1.2f * s))
                } else {
                    drawOval(silCol, Offset(px - 11.5f * s, py + liftY - 8.5f * s), Size(23f * s, 17f * s))
                }
            }

            // Head, Tufted Wolf Ears, Husky/Wolf Facial Mask, Icy Blue Eyes & Happy Smile (1717.gif!)
            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                val hw = layout.headRx * s
                val hh = layout.headRy * s
                val eh = layout.earH * s
                val es = layout.earSpread * s

                // Upright wolf ears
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
                            drawPath(pathA, Brush.linearGradient(listOf(WolfColors.silverLight, WolfColors.slateDark)))
                            drawPath(pathA, WolfColors.charcoal.copy(alpha = 0.28f), style = Stroke(1.2f * s))
                            pathB.reset()
                            pathB.moveTo(hcx + side * es * 0.58f, hcy - hh * 0.44f)
                            pathB.lineTo(hcx + side * es * 0.98f, ty + 14f * s)
                            pathB.lineTo(hcx + side * hw * 0.72f, hcy - hh * 0.14f)
                            pathB.close()
                            drawPath(pathB, color = WolfColors.earInner)
                            if (side > 0f) {
                                pathB.reset()
                                pathB.moveTo(tx, ty)
                                pathB.quadraticTo(hcx + side * hw * 0.96f, ty + eh * 0.44f, ox, oy)
                                drawPath(pathB, color = rimColor, style = Stroke(3.0f * s, cap = StrokeCap.Round))
                            }
                        }
                    }
                }

                // Wolf head contour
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
                    clipPath(pathA) {
                        drawPath(
                            pathA,
                            Brush.radialGradient(
                                colors = listOf(WolfColors.silverLight, WolfColors.silverMid, WolfColors.slateDark),
                                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.34f),
                                radius = hw * 1.55f
                            )
                        )
                        // Cream wolf facial mask (cheeks & muzzle + twin brow pips!)
                        drawOval(WolfColors.cream, Offset(hcx - hw * 0.86f, hcy + hh * 0.04f), Size(hw * 1.72f, hh * 1.08f))
                        drawOval(WolfColors.cream, Offset(hcx - hw * 0.32f, hcy - hh * 0.56f), Size(hw * 0.24f, hh * 0.32f))
                        drawOval(WolfColors.cream, Offset(hcx + hw * 0.08f, hcy - hh * 0.56f), Size(hw * 0.24f, hh * 0.32f))
                        pathB.reset()
                        pathB.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
                        pathB.cubicTo(hcx + hw * 0.88f, hcy - hh * 0.70f, hcx + hw * 1.02f, hcy + hh * 0.02f, hcx + hw * 0.86f, hcy + hh * 0.60f)
                        drawPath(pathB, color = rimColor, style = Stroke(3.8f * s, cap = StrokeCap.Round))
                    }
                    drawPath(pathA, color = WolfColors.charcoal.copy(alpha = 0.28f), style = Stroke(1.3f * s))

                    // Lunar Crescent Forehead Mark on Legendary (or Elite)
                    if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                        val fy = hcy - hh * 0.68f
                        drawCircle(if (stage == PetStage.LEGENDARY) gold else WolfColors.iceBot, 7f * s, Offset(hcx, fy))
                        drawCircle(WolfColors.slateDark, 5.5f * s, Offset(hcx + 2.5f * s, fy - 1.5f * s))
                    }

                    // Icy-blue Wolf Eyes (1717.gif!)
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
                            drawPath(pathB, color = WolfColors.charcoal, style = Stroke(2.6f * s, cap = StrokeCap.Round))
                        } else {
                            val curRy = (ery * openness).coerceAtLeast(3f * s)
                            val gx = (controller?.lookOffset?.x ?: 0f) * erx * 0.24f
                            val gyOff = (controller?.lookOffset?.y ?: 0f) * curRy * 0.20f
                            drawOval(Color(0xFFF8FAFC), Offset(ex + side * 1.5f * s - erx * 1.04f, ey - curRy * 0.94f), Size(erx * 2.08f, curRy * 1.88f))
                            drawOval(
                                brush = Brush.verticalGradient(listOf(WolfColors.iceTop, WolfColors.iceBot)),
                                topLeft = Offset(ex - erx, ey - curRy),
                                size = Size(erx * 2f, curRy * 2f)
                            )
                            drawOval(Color(0xFF0B1320), Offset(ex + gx - erx * 0.56f, ey + gyOff - curRy * 0.62f), Size(erx * 1.12f, curRy * 1.24f))
                            drawOval(Color.White, Offset(ex + gx * 0.4f - erx * 0.54f, ey + gyOff * 0.4f - curRy * 0.54f), Size(erx * 0.50f, curRy * 0.44f))
                            drawOval(Color.White.copy(alpha = 0.84f), Offset(ex + gx * 0.4f + erx * 0.14f, ey + gyOff * 0.4f + curRy * 0.18f), Size(erx * 0.22f, curRy * 0.20f))
                            pathB.reset()
                            pathB.moveTo(ex - erx, ey - curRy * 0.06f)
                            pathB.quadraticTo(ex, ey - curRy * 1.08f, ex + erx, ey - curRy * 0.06f)
                            drawPath(pathB, color = WolfColors.charcoal, style = Stroke(2.4f * s, cap = StrokeCap.Round))
                        }
                    }

                    // Cute dark wolf nose & playful open smile (1717.gif!)
                    val ny = hcy + hh * 0.34f
                    drawOval(WolfColors.charcoal, Offset(hcx - 6f * s, ny - 3.5f * s), Size(12f * s, 8f * s))
                    drawOval(Color.White.copy(alpha = 0.5f), Offset(hcx - 3.2f * s, ny - 2.4f * s), Size(4f * s, 2f * s))

                    val my = ny + 5.5f * s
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
                    hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f),
                    timeSec = timeSec,
                    customCollarColor = WolfColors.iceTop,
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

private fun DrawScope.drawSnowMoonBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF0A162B) else Color(0xFFDBEAFE)
        val skyBot = if (isDark) Color(0xFF1A2D4A) else Color(0xFFBFDBFE)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        // Full Moon top-right + moonlight halo
        val mx = w * 0.80f
        val my = h * 0.16f
        drawCircle(Color(0xFFE0F2FE).copy(alpha = if (isDark) 0.18f else 0.35f), 42f * s, Offset(mx, my))
        drawCircle(Color(0xFFF8FAFC), 21f * s, Offset(mx, my))
        drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.35f), 5f * s, Offset(mx - 6f * s, my - 3f * s))

        // Twinkling stars (in dark themes or crisp alpine sky)
        for (i in 0..9) {
            val sx = w * (0.08f + (i * 0.092f) % 0.85f)
            val sy = h * (0.06f + ((i * 7) % 10) * 0.028f)
            val tw = 0.35f + 0.55f * (0.5f + 0.5f * sin(timeSec * 2.2f + i * 1.4f))
            drawCircle(Color.White.copy(alpha = tw), (1.4f + (i % 2) * 0.8f) * s, Offset(sx, sy))
        }

        // Snowy alpine peaks
        val peakCol = if (isDark) Color(0xFF1E324F) else Color(0xFF93C5FD)
        val snowCap = if (isDark) Color(0xFFCBD5E1) else Color(0xFFF8FAFC)
        path.reset()
        path.moveTo(0f, h * 0.62f)
        path.lineTo(w * 0.22f, h * 0.36f)
        path.lineTo(w * 0.44f, h * 0.54f)
        path.lineTo(w * 0.68f, h * 0.34f)
        path.lineTo(w, h * 0.58f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = peakCol)

        // Snow caps on peak ridges
        path.reset()
        path.moveTo(w * 0.14f, h * 0.45f)
        path.lineTo(w * 0.22f, h * 0.36f)
        path.lineTo(w * 0.30f, h * 0.44f)
        path.close()
        drawPath(path, color = snowCap.copy(alpha = 0.72f))

        path.reset()
        path.moveTo(w * 0.58f, h * 0.43f)
        path.lineTo(w * 0.68f, h * 0.34f)
        path.lineTo(w * 0.78f, h * 0.42f)
        path.close()
        drawPath(path, color = snowCap.copy(alpha = 0.72f))

        // Snow-dusted ground slope + pine silhouettes
        val groundCol = if (isDark) Color(0xFF1E3148) else Color(0xFFEFF6FF)
        path.reset()
        path.moveTo(0f, h * 0.74f)
        path.quadraticTo(w * 0.50f, h * 0.68f, w, h * 0.74f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = groundCol)

        val pineCol = if (isDark) Color(0xFF0F2233) else Color(0xFF475569)
        for (px in listOf(0.08f, 0.92f)) {
            val tx = w * px
            path.reset()
            path.moveTo(tx, h * 0.46f)
            path.lineTo(tx - 18f * s, h * 0.74f)
            path.lineTo(tx + 18f * s, h * 0.74f)
            path.close()
            drawPath(path, color = pineCol)
        }

        // Animated falling snowflakes
        for (i in 0..8) {
            val u = ((timeSec * 0.16f + i * 0.13f) % 1f)
            val fx = (w * (0.06f + i * 0.11f) + sin(timeSec * 1.2f + i) * 10f * s) % w
            val fy = u * h * 0.90f
            drawCircle(Color.White.copy(alpha = (1f - u * 0.4f) * 0.75f), (1.8f + (i % 2) * 0.9f) * s, Offset(fx, fy))
        }
    }
}
