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
import androidx.compose.ui.graphics.drawscope.withTransform
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object KitsuneColors {
    val furWhite = Color(0xFFFFFFFF)
    val furCream = Color(0xFFF6EFEA)
    val furWarm = Color(0xFFE3D5CE)
    val furShade = Color(0xFFB39F97)
    val shrineRed = Color(0xFFB91C1C)
    val shrineBright = Color(0xFFDC2626)
    val shrineDeep = Color(0xFF6B0F14)
    val earTip = Color(0xFF4B0E13)
    val earInnerGlow = Color(0xFFF4B6BA)
    val earInnerShade = Color(0xFFB86B74)
    val noseTop = Color(0xFF5D2B32)
    val noseMid = Color(0xFF2E1216)
    val noseShadow = Color(0xFF140608)
    val irisDark = Color(0xFF45070A)
    val irisMid = Color(0xFFC81E28)
    val irisGlow = Color(0xFFF59E0B)
}

private data class KitsuneStageLayout(
    val tailCount: Int,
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

private fun kitsuneLayoutFor(stage: PetStage): KitsuneStageLayout = when (stage) {
    PetStage.BABY -> KitsuneStageLayout(1, 39f, 36f, 40f, 34f, 34f, 25f, 9.2f, 7.2f, 16.5f, 86f)
    PetStage.YOUNG -> KitsuneStageLayout(3, 44f, 48f, 39f, 33f, 39f, 25f, 8.8f, 6.8f, 16.0f, 96f)
    PetStage.ELITE -> KitsuneStageLayout(5, 46f, 58f, 38.5f, 32f, 43f, 25f, 8.6f, 6.6f, 15.5f, 106f)
    PetStage.LEGENDARY -> KitsuneStageLayout(9, 49f, 64f, 39.5f, 32.5f, 46f, 26f, 8.6f, 6.6f, 15.8f, 116f)
}

@Composable
fun PetKitsuneCanvas(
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

            val s = minOf(w / 280f, h / 325f)
            val weightX = (controller?.weightShiftX ?: 0f) * s
            val cx = w * 0.5f + weightX + (controller?.danceSwayX ?: 0f) * s + (controller?.purrJitter ?: 0f) * s
            val gy = h * 0.86f
            val layout = kitsuneLayoutFor(stage)
            val timeSec = controller?.timeSec ?: 0f

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.45f else 0.34f)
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
            val earRelax = controller?.earRelaxDeg ?: 0f

            if (!silhouetteMode) {
                drawUE5ContactShadow(
                    cx = cx,
                    gy = gy + 2f * s,
                    rx = layout.bodyW * 1.18f * s * hopSquashX,
                    ry = 11f * s,
                    hopFraction = hopFraction,
                    intensity = if (colors.isDark) 0.92f else 0.62f
                )
            }

            val bodyScaleY = ((1f + breath * 0.022f - stretch * 0.14f - curlSleep * 0.24f) * hopSquashY).coerceIn(0.65f, 1.18f)
            val bodyScaleX = ((1f - breath * 0.014f + stretch * 0.12f + curlSleep * 0.22f) * hopSquashX).coerceIn(0.84f, 1.36f)
            val baseY = gy + hopY + curlSleep * 12f * s
            val bw = layout.bodyW * s * bodyScaleX
            val bh = layout.bodyH * s * bodyScaleY
            val bcy = baseY - bh + chestLift * 0.35f
            val hcx = cx + weightX * 0.35f + (controller?.headLeanDeg ?: 0f) * 0.32f * s + curlSleep * 10f * s
            val hcy = baseY - (bh * 2f + layout.headRy * 0.68f * s) + (if (stage == PetStage.BABY) 4f * s else 1f * s) +
                chestLift * 0.65f + headBob + stretch * 9f * s + curlSleep * bh * 0.8f
            val tilt = (if (stage == PetStage.BABY) -3f else if (stage == PetStage.YOUNG) -1f else 0f) +
                (controller?.headLeanDeg ?: 0f) + curlSleep * 12f

            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            drawKitsuneTails(
                path = pathA,
                auxPath = pathB,
                bcx = cx,
                bcy = bcy,
                bh = bh,
                s = s,
                tailCount = layout.tailCount,
                tailSwayDeg = (controller?.tailSwayDeg ?: 0f) + (controller?.tailTipLagDeg ?: 0f) * 0.30f,
                timeSec = timeSec,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = silCol
            )

            drawKitsuneBody(
                path = pathA,
                auxPath = pathB,
                bcx = cx,
                bcy = bcy,
                hcy = hcy,
                bw = bw,
                bh = bh,
                headRy = layout.headRy * s,
                s = s,
                stage = stage,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = silCol
            )

            drawKitsunePaws(
                bcx = cx,
                bcy = bcy,
                baseY = baseY,
                bw = bw,
                bh = bh,
                s = s,
                stage = stage,
                pawLickMix = controller?.pawLickMix ?: 0f,
                curlSleep = curlSleep,
                silhouette = useSilhouette,
                silhouetteColor = silCol
            )

            withTransform({
                rotate(degrees = tilt, pivot = Offset(hcx, hcy))
            }) {
                drawKitsuneEars(
                    path = pathA,
                    auxPath = pathB,
                    hcx = hcx,
                    hcy = hcy,
                    layout = layout,
                    s = s,
                    leftTwitch = (controller?.leftEarTwitchDeg ?: 0f) - earRelax,
                    rightTwitch = (controller?.rightEarTwitchDeg ?: 0f) + earRelax,
                    rimColor = rimColor,
                    silhouette = useSilhouette,
                    silhouetteColor = silCol
                )

                drawKitsuneHead(
                    path = pathA,
                    auxPath = pathB,
                    hcx = hcx,
                    hcy = hcy,
                    layout = layout,
                    s = s,
                    stage = stage,
                    gold = gold,
                    rimColor = rimColor,
                    silhouette = useSilhouette,
                    silhouetteColor = silCol
                )

                if (!useSilhouette) {
                    val ey = hcy - 1.5f * s
                    for (side in listOf(-1f, 1f)) {
                        drawUE5Eye(
                            path = pathA,
                            cx = hcx + side * layout.eyeX * s,
                            cy = ey,
                            rx = layout.eyeRx * s,
                            ry = layout.eyeRy * s,
                            s = s,
                            irisTop = KitsuneColors.irisDark,
                            irisMid = KitsuneColors.irisMid,
                            irisGlow = KitsuneColors.irisGlow,
                            eyeOpenness = controller?.eyeOpenness ?: 1f,
                            happyMix = controller?.happyEyesMix ?: 0f,
                            sleepyMix = controller?.sleepyMix ?: 0f,
                            curlSleep = curlSleep,
                            lookOffset = controller?.lookOffset ?: Offset.Zero,
                            lashSide = side,
                            slitPupil = true,
                            eyelidColor = Color(0xFF2B0B10),
                            pupilScale = controller?.pupilScale ?: 1f,
                            almondTiltDeg = side * -12f
                        )
                    }

                    drawKitsuneSnout(
                        path = pathA,
                        hcx = hcx,
                        hcy = hcy,
                        layout = layout,
                        s = s,
                        yawnOpenness = controller?.yawnOpenness ?: 0f
                    )
                }
            }

            if (!useSilhouette) {
                val neckY = bcy - bh * 0.68f
                if (stage == PetStage.YOUNG || PetAccessoryId.BELL in activeAccessories) {
                    for (side in listOf(-1f, 1f)) {
                        val tx = cx + side * 11f * s
                        pathA.reset()
                        pathA.moveTo(tx, neckY + 9f * s)
                        pathA.lineTo(tx - 3.4f * s, neckY + 25f * s)
                        pathA.lineTo(tx + 3.4f * s, neckY + 25f * s)
                        pathA.close()
                        drawPath(pathA, Brush.verticalGradient(listOf(KitsuneColors.shrineRed, KitsuneColors.shrineDeep)))
                    }
                }

                drawSharedAccessoriesLayer(
                    path = pathA,
                    auxPath = pathB,
                    cx = cx,
                    gy = baseY,
                    neckY = neckY,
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
                    customCollarColor = KitsuneColors.shrineRed,
                    haloExtraClearanceDp = 54f
                )

                // Volumetric Kitsune-bi foxfire orbs on Elite & Legendary
                if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                    val wispCount = if (stage == PetStage.LEGENDARY) 3 else 2
                    for (i in 0 until wispCount) {
                        val ang = timeSec * 0.9f + i * (PI.toFloat() * 2f / wispCount)
                        val wx = cx + cos(ang) * (if (i == 2) 96f else 90f) * s
                        val wy = hcy + sin(ang * 1.3f) * 26f * s + (if (i == 2) 48f * s else 0f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(rimColor.copy(alpha = 0.42f), accent.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(wx, wy),
                                radius = 16f * s
                            ),
                            radius = 16f * s,
                            center = Offset(wx, wy)
                        )
                        pathA.reset()
                        pathA.moveTo(wx, wy - 12f * s)
                        pathA.quadraticTo(wx + 9f * s, wy, wx, wy + 8f * s)
                        pathA.quadraticTo(wx - 9f * s, wy, wx, wy - 12f * s)
                        pathA.close()
                        drawPath(pathA, Brush.verticalGradient(listOf(Color.White, rimColor, accent)))
                        drawCircle(color = Color.White, radius = 3.0f * s, center = Offset(wx, wy + 1.5f * s))
                    }
                }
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

private fun DrawScope.drawKitsuneTails(
    path: Path,
    auxPath: Path,
    bcx: Float,
    bcy: Float,
    bh: Float,
    s: Float,
    tailCount: Int,
    tailSwayDeg: Float,
    timeSec: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val specs: List<Triple<Float, Float, Float>> = when (tailCount) {
        1 -> listOf(Triple(56f, 1.0f, 1.05f))
        3 -> listOf(Triple(-62f, 1.02f, 0.98f), Triple(34f, 1.08f, 1.02f), Triple(68f, 0.96f, 0.95f))
        5 -> listOf(
            Triple(-84f, 0.96f, 0.92f), Triple(-54f, 1.06f, 0.96f),
            Triple(30f, 1.12f, 0.98f), Triple(58f, 1.04f, 0.95f), Triple(86f, 0.94f, 0.90f)
        )
        else -> listOf(
            Triple(-98f, 0.86f, 0.80f), Triple(-78f, 0.96f, 0.84f), Triple(-58f, 1.05f, 0.88f), Triple(-36f, 1.12f, 0.90f),
            Triple(24f, 1.16f, 0.92f),
            Triple(42f, 1.10f, 0.90f), Triple(62f, 1.04f, 0.88f), Triple(80f, 0.95f, 0.84f), Triple(99f, 0.85f, 0.80f)
        )
    }

    val baseLen = (if (tailCount == 1) 76f else if (tailCount == 3) 94f else if (tailCount == 5) 104f else 110f) * s
    val baseWid = (if (tailCount <= 3) 21f else if (tailCount == 5) 17.5f else 14f) * s
    val rootX = bcx + (if (tailCount == 1) 14f * s else 0f)
    val rootY = bcy + bh * 0.46f

    val ordered = specs.sortedByDescending { kotlin.math.abs(it.first) }
    ordered.forEachIndexed { idx, (ang, lf, wf) ->
        val ripple = sin(timeSec * 2.1f + idx * 0.55f) * 3.2f + tailSwayDeg * 0.65f
        val rad = ((ang + ripple - 90f) * (PI / 180.0)).toFloat()
        val dx = cos(rad)
        val dy = sin(rad)
        val px = -dy
        val py = dx
        val len = baseLen * lf
        val wid = baseWid * wf
        val sign = if (ang >= 0f) 1f else -1f

        val tipX = rootX + dx * len
        val tipY = rootY + dy * len
        val c1x = rootX + dx * len * 0.34f + px * (wid * 1.15f * sign)
        val c1y = rootY + dy * len * 0.34f + py * (wid * 1.15f * sign)
        val c2x = rootX + dx * len * 0.72f + px * (wid * 0.85f * sign)
        val c2y = rootY + dy * len * 0.72f + py * (wid * 0.85f * sign)
        val d1x = rootX + dx * len * 0.72f - px * (wid * 0.70f * sign)
        val d1y = rootY + dy * len * 0.72f - py * (wid * 0.70f * sign)
        val d2x = rootX + dx * len * 0.32f - px * (wid * 0.55f * sign)
        val d2y = rootY + dy * len * 0.32f - py * (wid * 0.55f * sign)

        path.reset()
        path.moveTo(rootX, rootY)
        path.cubicTo(c1x, c1y, c2x, c2y, tipX, tipY)
        path.cubicTo(d1x, d1y, d2x, d2y, rootX, rootY)
        path.close()

        if (silhouette) {
            drawPath(path, color = silhouetteColor)
        } else {
            val depthDark = if (idx % 2 == 0) KitsuneColors.furCream else KitsuneColors.furWarm
            clipPath(path) {
                drawPath(
                    path,
                    brush = Brush.linearGradient(
                        colors = listOf(KitsuneColors.furShade, depthDark, KitsuneColors.furWhite),
                        start = Offset(rootX, rootY),
                        end = Offset(tipX, tipY)
                    )
                )
                // Softly blended crimson shrine flame crest & layered brush fur strokes
                val mx = rootX + dx * len * 0.62f + px * (wid * 0.08f * sign)
                val my = rootY + dy * len * 0.62f + py * (wid * 0.08f * sign)
                val swTipX = rootX + dx * len * 0.84f
                val swTipY = rootY + dy * len * 0.84f
                auxPath.reset()
                auxPath.moveTo(mx - px * wid * 0.30f, my - py * wid * 0.30f)
                auxPath.quadraticTo(mx + px * wid * 0.44f * sign, my + py * wid * 0.44f * sign, swTipX, swTipY)
                auxPath.quadraticTo(mx - px * wid * 0.24f * sign, my - py * wid * 0.24f * sign, mx - px * wid * 0.30f, my - py * wid * 0.30f)
                auxPath.close()
                drawPath(
                    auxPath,
                    brush = Brush.linearGradient(
                        colors = listOf(KitsuneColors.shrineDeep, KitsuneColors.shrineRed, KitsuneColors.shrineBright),
                        start = Offset(mx, my),
                        end = Offset(swTipX, swTipY)
                    )
                )
                for (f in 1..6) {
                    val t = f / 7f
                    val fx = rootX + dx * len * t
                    val fy = rootY + dy * len * t
                    drawLine(
                        color = (if (f % 2 == 0) KitsuneColors.furWhite else KitsuneColors.furShade).copy(alpha = 0.38f),
                        start = Offset(fx - px * wid * 0.35f, fy - py * wid * 0.35f),
                        end = Offset(fx + dx * 12f * s + px * wid * 0.25f, fy + dy * 12f * s + py * wid * 0.25f),
                        strokeWidth = 1.15f * s,
                        cap = StrokeCap.Round
                    )
                }
                // Root occlusion behind body
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent)),
                    radius = wid * 1.4f,
                    center = Offset(rootX, rootY)
                )
            }
            drawUE5SoftRim(path, rimColor, s, widthDp = 1.6f, alpha = 0.28f)
        }
    }
}

private fun DrawScope.drawKitsuneBody(
    path: Path,
    auxPath: Path,
    bcx: Float,
    bcy: Float,
    hcy: Float,
    bw: Float,
    bh: Float,
    headRy: Float,
    s: Float,
    stage: PetStage,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    path.reset()
    path.moveTo(bcx, bcy - bh)
    path.cubicTo(bcx + bw * 0.70f, bcy - bh, bcx + bw * 1.02f, bcy - bh * 0.20f, bcx + bw * 0.94f, bcy + bh * 0.56f)
    path.cubicTo(bcx + bw * 0.90f, bcy + bh * 0.94f, bcx + bw * 0.50f, bcy + bh, bcx, bcy + bh)
    path.cubicTo(bcx - bw * 0.50f, bcy + bh, bcx - bw * 0.90f, bcy + bh * 0.94f, bcx - bw * 0.94f, bcy + bh * 0.56f)
    path.cubicTo(bcx - bw * 1.02f, bcy - bh * 0.20f, bcx - bw * 0.70f, bcy - bh, bcx, bcy - bh)
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    for (side in listOf(-1f, 1f)) {
        drawUE5FurTuft(
            path = auxPath,
            baseX = bcx + side * bw * 0.86f,
            baseY = bcy + bh * 0.26f,
            tipX = bcx + side * bw * 1.06f,
            tipY = bcy + bh * 0.16f,
            width = 10f * s,
            lightColor = if (side < 0f) KitsuneColors.furWhite else KitsuneColors.furCream,
            shadowColor = KitsuneColors.furWarm
        )
    }

    clipPath(path) {
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furWarm, KitsuneColors.furShade),
                center = Offset(bcx - bw * 0.26f, bcy - bh * 0.26f),
                radius = maxOf(bw, bh) * 1.65f
            )
        )
        drawFurStrandField(
            cx = bcx,
            cy = bcy,
            rx = bw * 0.88f,
            ry = bh * 0.88f,
            s = s,
            highlightColor = KitsuneColors.furWhite,
            shadowColor = KitsuneColors.furShade,
            rows = 7,
            cols = 8,
            flowAngleDeg = 90f,
            strandLenDp = 9.5f,
            alpha = 0.36f
        )
        // Under-chin cast AO
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(KitsuneColors.furShade.copy(alpha = 0.52f), Color.Transparent),
                center = Offset(bcx, hcy + headRy * 0.82f),
                radius = bw * 0.78f
            ),
            topLeft = Offset(bcx - bw * 0.78f, hcy + headRy * 0.52f),
            size = Size(bw * 1.56f, 32f * s)
        )
        if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
            auxPath.reset()
            auxPath.moveTo(bcx + bw * 0.44f, bcy + bh * 0.24f)
            auxPath.quadraticTo(bcx + bw * 0.74f, bcy + bh * 0.14f, bcx + bw * 0.84f, bcy + bh * 0.38f)
            auxPath.quadraticTo(bcx + bw * 0.64f, bcy + bh * 0.36f, bcx + bw * 0.44f, bcy + bh * 0.24f)
            auxPath.close()
            drawPath(auxPath, color = KitsuneColors.shrineRed.copy(alpha = 0.78f))
        }
    }

    auxPath.reset()
    auxPath.moveTo(bcx + bw * 0.44f, bcy - bh * 0.80f)
    auxPath.cubicTo(bcx + bw * 0.88f, bcy - bh * 0.20f, bcx + bw * 0.90f, bcy + bh * 0.45f, bcx + bw * 0.64f, bcy + bh * 0.88f)
    drawUE5SoftRim(auxPath, rimColor, s, widthDp = 2.2f, alpha = 0.32f)

    // Layered plush volumetric chest ruff
    auxPath.reset()
    auxPath.moveTo(bcx - 24f * s, bcy - bh * 0.58f)
    auxPath.quadraticTo(bcx - 16f * s, bcy - bh * 0.16f, bcx - 7f * s, bcy - bh * 0.25f)
    auxPath.quadraticTo(bcx, bcy - bh * 0.02f, bcx + 7f * s, bcy - bh * 0.25f)
    auxPath.quadraticTo(bcx + 16f * s, bcy - bh * 0.16f, bcx + 24f * s, bcy - bh * 0.58f)
    auxPath.close()
    drawPath(
        auxPath,
        brush = Brush.verticalGradient(
            colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream),
            startY = bcy - bh * 0.58f,
            endY = bcy - bh * 0.02f
        )
    )
}

private fun DrawScope.drawKitsunePaws(
    bcx: Float,
    bcy: Float,
    baseY: Float,
    bw: Float,
    bh: Float,
    s: Float,
    stage: PetStage,
    pawLickMix: Float,
    curlSleep: Float,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val py = baseY - 4f * s
    val spread = (13f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f)

    for (side in listOf(-1f, 1f)) {
        val hxP = bcx + side * bw * 0.78f
        if (silhouette) {
            drawOval(silhouetteColor, Offset(hxP - 9.5f * s, py - 9f * s), Size(19f * s, 14f * s))
        } else {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furShade),
                    center = Offset(hxP - 2f * s, py - 4f * s),
                    radius = 12f * s
                ),
                topLeft = Offset(hxP - 9.5f * s, py - 9f * s),
                size = Size(19f * s, 14f * s)
            )
        }
    }

    val topY = bcy - bh * 0.16f
    for (side in listOf(-1f, 1f)) {
        val px = bcx + side * spread + (if (side > 0f) -pawLickMix * 10f * s else 0f)
        val liftY = if (side > 0f) -pawLickMix * 32f * s else 0f
        if (!silhouette) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furWarm),
                    startX = px - 7.5f * s,
                    endX = px + 7.5f * s
                ),
                topLeft = Offset(px - 7.5f * s, topY + liftY * 0.45f),
                size = Size(15f * s, (py + liftY - (topY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                cornerRadius = CornerRadius(7.5f * s, 7.5f * s)
            )
            drawAnatomicalPaw(
                cx = px,
                cy = py + liftY,
                rx = 10.4f * s,
                ry = 7.8f * s,
                s = s,
                furLight = KitsuneColors.furWhite,
                furMid = KitsuneColors.furCream,
                furShadow = KitsuneColors.furShade,
                clawColor = Color(0xFF4C2430).copy(alpha = 0.60f)
            )
        } else {
            drawOval(silhouetteColor, Offset(px - 10.2f * s, py + liftY - 7.5f * s), Size(20.4f * s, 15f * s))
        }
    }
}

private fun DrawScope.drawKitsuneEars(
    path: Path,
    auxPath: Path,
    hcx: Float,
    hcy: Float,
    layout: KitsuneStageLayout,
    s: Float,
    leftTwitch: Float,
    rightTwitch: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s
    val eh = layout.earH * s
    val es = layout.earSpread * s

    for (side in listOf(-1f, 1f)) {
        val bx = hcx + side * es * 0.42f
        val by = hcy - hh * 0.56f
        val tx = hcx + side * es * 1.16f
        val ty = hcy - hh - eh * 0.84f
        val ox = hcx + side * hw * 0.86f
        val oy = hcy - hh * 0.06f

        withTransform({
            rotate(degrees = if (side < 0f) leftTwitch else rightTwitch, pivot = Offset(bx, by))
        }) {
            path.reset()
            path.moveTo(bx, by)
            path.quadraticTo(hcx + side * es * 0.85f, ty + eh * 0.18f, tx, ty)
            path.quadraticTo(hcx + side * hw * 0.94f, ty + eh * 0.50f, ox, oy)
            path.close()

            if (silhouette) {
                drawPath(path, color = silhouetteColor)
            } else {
                clipPath(path) {
                    drawPath(
                        path,
                        brush = Brush.linearGradient(
                            colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furWarm),
                            start = Offset(bx, ty),
                            end = Offset(ox, oy)
                        )
                    )
                    auxPath.reset()
                    auxPath.moveTo(hcx + side * es * 0.88f, ty + eh * 0.34f)
                    auxPath.lineTo(tx - side * 10f * s, ty - 4f * s)
                    auxPath.lineTo(tx + side * 10f * s, ty - 4f * s)
                    auxPath.lineTo(hcx + side * hw * 0.92f, ty + eh * 0.38f)
                    auxPath.close()
                    drawPath(
                        auxPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(KitsuneColors.earTip, KitsuneColors.shrineRed.copy(alpha = 0.85f)),
                            startY = ty,
                            endY = ty + eh * 0.38f
                        )
                    )
                }
                if (side > 0f) {
                    auxPath.reset()
                    auxPath.moveTo(tx, ty)
                    auxPath.quadraticTo(hcx + side * hw * 0.94f, ty + eh * 0.50f, ox, oy)
                    drawUE5SoftRim(auxPath, rimColor, s, widthDp = 2.0f, alpha = 0.36f)
                }

                val ibx = hcx + side * es * 0.54f
                val iby = hcy - hh * 0.44f
                val itx = hcx + side * es * 1.00f
                val ity = ty + 16f * s
                val iox = hcx + side * hw * 0.70f
                val ioy = hcy - hh * 0.14f
                auxPath.reset()
                auxPath.moveTo(ibx, iby)
                auxPath.lineTo(itx, ity)
                auxPath.lineTo(iox, ioy)
                auxPath.close()
                drawPath(
                    auxPath,
                    brush = Brush.radialGradient(
                        colors = listOf(KitsuneColors.earInnerGlow, KitsuneColors.earInnerShade),
                        center = Offset((ibx + iox) * 0.5f, (ity + ioy) * 0.55f),
                        radius = eh * 0.75f
                    )
                )
                drawUE5FurTuft(
                    path = auxPath,
                    baseX = ibx + side * 3f * s,
                    baseY = iby - 3f * s,
                    tipX = (ibx + itx) * 0.54f + side * 2f * s,
                    tipY = (iby + ity) * 0.54f,
                    width = 9f * s,
                    lightColor = KitsuneColors.furWhite,
                    shadowColor = KitsuneColors.furWarm
                )
            }
        }
    }
}

private fun DrawScope.drawKitsuneHead(
    path: Path,
    auxPath: Path,
    hcx: Float,
    hcy: Float,
    layout: KitsuneStageLayout,
    s: Float,
    stage: PetStage,
    gold: Color,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s

    path.reset()
    path.moveTo(hcx, hcy - hh)
    path.cubicTo(hcx + hw * 0.62f, hcy - hh, hcx + hw * 1.02f, hcy - hh * 0.32f, hcx + hw * 1.04f, hcy + hh * 0.14f)
    path.cubicTo(hcx + hw * 0.90f, hcy + hh * 0.62f, hcx + hw * 0.32f, hcy + hh * 0.96f, hcx, hcy + hh * 1.12f)
    path.cubicTo(hcx - hw * 0.32f, hcy + hh * 0.96f, hcx - hw * 0.90f, hcy + hh * 0.62f, hcx - hw * 1.04f, hcy + hh * 0.14f)
    path.cubicTo(hcx - hw * 1.02f, hcy - hh * 0.32f, hcx - hw * 0.62f, hcy - hh, hcx, hcy - hh)
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    // Cheek fur tufts outside silhouette
    for (side in listOf(-1f, 1f)) {
        for ((dy, len) in listOf(0.22f to 11f, 0.38f to 9f)) {
            drawUE5FurTuft(
                path = auxPath,
                baseX = hcx + side * hw * 0.92f,
                baseY = hcy + hh * dy,
                tipX = hcx + side * (hw + len * s),
                tipY = hcy + hh * (dy + 0.06f),
                width = 10f * s,
                lightColor = if (side < 0f) KitsuneColors.furWhite else KitsuneColors.furCream,
                shadowColor = KitsuneColors.furWarm
            )
        }
    }

    clipPath(path) {
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furWarm, KitsuneColors.furShade),
                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.32f),
                radius = hw * 1.55f
            )
        )
        drawFurStrandField(
            cx = hcx,
            cy = hcy,
            rx = hw * 0.86f,
            ry = hh * 0.86f,
            s = s,
            highlightColor = KitsuneColors.furWhite,
            shadowColor = KitsuneColors.furShade,
            rows = 6,
            cols = 7,
            flowAngleDeg = 90f,
            strandLenDp = 7.5f,
            alpha = 0.34f
        )
        // Soft muzzle highlight cushion
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(KitsuneColors.furWhite, KitsuneColors.furWhite.copy(alpha = 0f)),
                center = Offset(hcx, hcy + hh * 0.46f),
                radius = hw * 0.56f
            ),
            topLeft = Offset(hcx - hw * 0.56f, hcy + hh * 0.14f),
            size = Size(hw * 1.12f, hh * 0.72f)
        )
    }

    auxPath.reset()
    auxPath.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
    auxPath.cubicTo(hcx + hw * 0.92f, hcy - hh * 0.65f, hcx + hw * 1.04f, hcy + hh * 0.08f, hcx + hw * 0.82f, hcy + hh * 0.68f)
    drawUE5SoftRim(auxPath, rimColor, s, widthDp = 2.4f, alpha = 0.35f)

    // Softly shaded crimson shrine markings
    for (side in listOf(-1f, 1f)) {
        val mx = hcx + side * hw * 0.56f
        val my = hcy + hh * 0.24f
        auxPath.reset()
        auxPath.moveTo(mx - side * 6f * s, my)
        auxPath.quadraticTo(mx + side * 12f * s, my - 5f * s, mx + side * 17f * s, my + 7f * s)
        auxPath.quadraticTo(mx + side * 5f * s, my + 3.5f * s, mx - side * 6f * s, my)
        auxPath.close()
        drawPath(
            auxPath,
            brush = Brush.linearGradient(
                colors = listOf(KitsuneColors.shrineDeep, KitsuneColors.shrineRed, KitsuneColors.shrineBright),
                start = Offset(mx, my),
                end = Offset(mx + side * 17f * s, my + 7f * s)
            )
        )
        drawOval(
            brush = Brush.radialGradient(listOf(KitsuneColors.shrineRed.copy(alpha = 0.62f), Color.Transparent)),
            topLeft = Offset(mx + side * 7f * s - 7f * s, my + 8f * s),
            size = Size(14f * s, 5f * s)
        )
    }

    val fy = hcy - hh * 0.50f
    auxPath.reset()
    auxPath.moveTo(hcx, fy - 11f * s)
    auxPath.quadraticTo(hcx + 7f * s, fy - 2f * s, hcx + 4f * s, fy + 9f * s)
    auxPath.quadraticTo(hcx, fy + 4f * s, hcx - 4f * s, fy + 9f * s)
    auxPath.quadraticTo(hcx - 7f * s, fy - 2f * s, hcx, fy - 11f * s)
    auxPath.close()
    drawPath(auxPath, Brush.verticalGradient(listOf(KitsuneColors.shrineBright, KitsuneColors.shrineDeep)))

    if (stage == PetStage.LEGENDARY) {
        drawCircle(
            brush = Brush.radialGradient(listOf(gold.copy(alpha = 0.45f), Color.Transparent)),
            radius = 15f * s,
            center = Offset(hcx, fy)
        )
        auxPath.reset()
        auxPath.moveTo(hcx, fy - 10f * s)
        auxPath.lineTo(hcx + 6.5f * s, fy)
        auxPath.lineTo(hcx, fy + 10f * s)
        auxPath.lineTo(hcx - 6.5f * s, fy)
        auxPath.close()
        drawPath(auxPath, Brush.linearGradient(listOf(Color(0xFFFFF8D6), gold, Color(0xFFB37412))))
        auxPath.reset()
        auxPath.moveTo(hcx, fy - 5.5f * s)
        auxPath.lineTo(hcx + 3.6f * s, fy)
        auxPath.lineTo(hcx, fy + 5.5f * s)
        auxPath.lineTo(hcx - 3.6f * s, fy)
        auxPath.close()
        drawPath(auxPath, color = KitsuneColors.shrineBright)
    }
}

private fun DrawScope.drawKitsuneSnout(
    path: Path,
    hcx: Float,
    hcy: Float,
    layout: KitsuneStageLayout,
    s: Float,
    yawnOpenness: Float
) {
    val ny = hcy + layout.headRy * 0.44f * s
    drawAnatomicalSnoutMuzzle(
        path = path,
        hx = hcx,
        ny = ny,
        s = s,
        bridgeHighlight = KitsuneColors.furWhite,
        muzzleLight = KitsuneColors.furWhite,
        muzzleShade = KitsuneColors.furShade,
        lipColor = Color(0xFF4C2430),
        yawnOpenness = yawnOpenness,
        whiskerAlpha = 0.72f,
        muzzleWidthDp = 12.2f
    )
    drawUE5WetNose(
        path = path,
        nx = hcx,
        ny = ny,
        halfW = 4.0f * s,
        height = 4.6f * s,
        s = s,
        topColor = KitsuneColors.noseTop,
        midColor = KitsuneColors.noseMid,
        shadowColor = KitsuneColors.noseShadow
    )
}
