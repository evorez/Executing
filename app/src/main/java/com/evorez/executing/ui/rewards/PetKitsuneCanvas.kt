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

private object KitsuneColors {
    val furWhite = Color(0xFFFFFDFB)
    val furCream = Color(0xFFF5EFEA)
    val furWarm = Color(0xFFE5DAD3)
    val furShade = Color(0xFFB8A59C)
    val outline = Color(0xFF5C4742)
    val shrineRed = Color(0xFFB91C1C)
    val shrineBright = Color(0xFFDC2626)
    val earTip = Color(0xFF5C1216)
    val earInner = Color(0xFFD99696)
    val noseDark = Color(0xFF2A1216)
    val irisDark = Color(0xFF5C0B0E)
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
    PetStage.BABY -> KitsuneStageLayout(1, 36f, 32f, 54f, 44f, 43f, 32f, 12.2f, 13.6f, 22f, 86f)
    PetStage.YOUNG -> KitsuneStageLayout(3, 41f, 45f, 53f, 43f, 48f, 32f, 11.4f, 12.8f, 21f, 96f)
    PetStage.ELITE -> KitsuneStageLayout(5, 42f, 54f, 51f, 42f, 52f, 31f, 10.8f, 12.0f, 20f, 106f)
    PetStage.LEGENDARY -> KitsuneStageLayout(9, 44f, 60f, 51f, 42f, 55f, 32f, 10.8f, 12.0f, 20f, 116f)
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

            val s = minOf(w / 280f, h / 325f)
            val cx = w * 0.5f + (controller?.danceSwayX ?: 0f) * s + (controller?.purrJitter ?: 0f) * s
            val gy = h * (if (showPlatform) 0.825f else 0.86f)
            val layout = kitsuneLayoutFor(stage)
            val timeSec = controller?.timeSec ?: 0f

            val accent = colors.accent
            val rimColor = accent.copy(alpha = if (colors.isDark) 0.85f else 0.70f)
            val gold = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val useSilhouette = silhouetteMode || (evolveP in 0.25f..0.56f)

            if (showScenicBackdrop && !silhouetteMode) {
                drawSakuraShrineBackdrop(pathA, w, h, s, colors.isDark, timeSec)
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
            val hcy = baseY - (bh * 2f + layout.headRy * 0.68f * s) + (if (stage == PetStage.BABY) 4f * s else 1f * s) + curlSleep * bh * 0.8f
            val tilt = (if (stage == PetStage.BABY) -3f else if (stage == PetStage.YOUNG) -1f else 0f) +
                (controller?.headLeanDeg ?: 0f) + curlSleep * 12f

            val silCol = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Multi-tail fan (1 -> 3 -> 5 -> 9 tails with rhythmic ripple)
            drawKitsuneTails(
                path = pathA,
                auxPath = pathB,
                bcx = cx,
                bcy = bcy,
                bh = bh,
                s = s,
                tailCount = layout.tailCount,
                tailSwayDeg = controller?.tailSwayDeg ?: 0f,
                timeSec = timeSec,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = silCol
            )

            // Body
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
                silhouetteColor = silCol,
                isDark = colors.isDark
            )

            // Paws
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

            // Ears, Head, Eyes, Snout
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
                    leftTwitch = controller?.leftEarTwitchDeg ?: 0f,
                    rightTwitch = controller?.rightEarTwitchDeg ?: 0f,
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
                    drawKitsuneEyesAndNose(
                        path = pathA,
                        hcx = hcx,
                        hcy = hcy,
                        layout = layout,
                        s = s,
                        eyeOpenness = controller?.eyeOpenness ?: 1f,
                        happyMix = controller?.happyEyesMix ?: 0f,
                        sleepyMix = controller?.sleepyMix ?: 0f,
                        curlSleep = curlSleep,
                        yawnOpenness = controller?.yawnOpenness ?: 0f,
                        lookOffset = controller?.lookOffset ?: Offset.Zero
                    )
                }
            }

            if (!useSilhouette) {
                val neckY = bcy - bh * 0.68f
                // Twin red shrine tassels on Young collar (matching 1715.gif!)
                if (stage == PetStage.YOUNG || PetAccessoryId.BELL in activeAccessories) {
                    for (side in listOf(-1f, 1f)) {
                        val tx = cx + side * 11f * s
                        pathA.reset()
                        pathA.moveTo(tx, neckY + 9f * s)
                        pathA.lineTo(tx - 3.2f * s, neckY + 25f * s)
                        pathA.lineTo(tx + 3.2f * s, neckY + 25f * s)
                        pathA.close()
                        drawPath(pathA, color = KitsuneColors.shrineRed)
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
                    hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f),
                    timeSec = timeSec,
                    customCollarColor = KitsuneColors.shrineRed,
                    haloExtraClearanceDp = 54f
                )

                // Orbiting Kitsune-bi foxfire wisps on Elite & Legendary
                if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                    val wispCount = if (stage == PetStage.LEGENDARY) 3 else 2
                    for (i in 0 until wispCount) {
                        val ang = timeSec * 0.9f + i * (PI.toFloat() * 2f / wispCount)
                        val wx = cx + cos(ang) * (if (i == 2) 96f else 90f) * s
                        val wy = hcy + sin(ang * 1.3f) * 26f * s + (if (i == 2) 48f * s else 0f)
                        drawCircle(color = accent.copy(alpha = 0.28f), radius = 12f * s, center = Offset(wx, wy))
                        pathA.reset()
                        pathA.moveTo(wx, wy - 12f * s)
                        pathA.quadraticTo(wx + 9f * s, wy, wx, wy + 8f * s)
                        pathA.quadraticTo(wx - 9f * s, wy, wx, wy - 12f * s)
                        pathA.close()
                        drawPath(pathA, color = rimColor)
                        drawCircle(color = Color.White, radius = 3.2f * s, center = Offset(wx, wy + 1.5f * s))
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

private fun DrawScope.drawSakuraShrineBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF161A2B) else Color(0xFFF9EEF2)
        val skyBot = if (isDark) Color(0xFF282236) else Color(0xFFFBE3EC)
        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyBot)),
            size = Size(w, h)
        )

        // Warm misty horizon glow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDBA74).copy(alpha = if (isDark) 0.16f else 0.34f), Color.Transparent),
                center = Offset(w * 0.65f, h * 0.35f),
                radius = w * 0.5f
            ),
            topLeft = Offset(w * 0.15f, 0f),
            size = Size(w, h * 0.7f)
        )

        // Distant hills
        val hillFar = if (isDark) Color(0xFF1A2334) else Color(0xFFB5C4B7)
        val hillNear = if (isDark) Color(0xFF131E25) else Color(0xFF6E8971)
        path.reset()
        path.moveTo(0f, h * 0.56f)
        path.quadraticTo(w * 0.30f, h * 0.44f, w * 0.62f, h * 0.53f)
        path.quadraticTo(w * 0.84f, h * 0.45f, w, h * 0.54f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = hillFar)

        path.reset()
        path.moveTo(0f, h * 0.66f)
        path.quadraticTo(w * 0.26f, h * 0.56f, w * 0.56f, h * 0.64f)
        path.quadraticTo(w * 0.82f, h * 0.55f, w, h * 0.65f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = hillNear)

        // Torii Gate (right background)
        val tx = w * 0.74f
        val ty = h * 0.36f
        val toriiCol = if (isDark) Color(0xFF8C1D24) else Color(0xFFB8282E)
        val toriiHi = if (isDark) Color(0xFFB92B32) else Color(0xFFDC3C42)
        drawRect(toriiCol, topLeft = Offset(tx - 28f * s, ty), size = Size(7.5f * s, 80f * s))
        drawRect(toriiCol, topLeft = Offset(tx + 20.5f * s, ty), size = Size(7.5f * s, 80f * s))
        path.reset()
        path.moveTo(tx - 44f * s, ty - 4f * s)
        path.quadraticTo(tx, ty + 3f * s, tx + 44f * s, ty - 4f * s)
        path.lineTo(tx + 41f * s, ty + 4f * s)
        path.quadraticTo(tx, ty + 9f * s, tx - 41f * s, ty + 4f * s)
        path.close()
        drawPath(path, color = toriiHi)
        drawRect(toriiCol, topLeft = Offset(tx - 34f * s, ty + 14f * s), size = Size(68f * s, 6f * s))

        // Glowing Stone Lantern (tōrō) on left
        val lx = w * 0.16f
        val ly = h * 0.48f
        val stoneCol = if (isDark) Color(0xFF333A48) else Color(0xFF8A8E96)
        val lanternGlow = 0.28f + 0.08f * sin(timeSec * 3.1f)
        drawCircle(color = Color(0xFFFBBF24).copy(alpha = lanternGlow), radius = 28f * s, center = Offset(lx, ly + 10f * s))
        drawRect(stoneCol, topLeft = Offset(lx - 5f * s, ly + 22f * s), size = Size(10f * s, 50f * s))
        drawRect(stoneCol, topLeft = Offset(lx - 12f * s, ly + 17f * s), size = Size(24f * s, 6f * s))
        drawRect(Color(0xFFF59E0B), topLeft = Offset(lx - 8f * s, ly + 3f * s), size = Size(16f * s, 14f * s))
        drawCircle(Color(0xFFFEF08A), radius = 5f * s, center = Offset(lx, ly + 10f * s))
        path.reset()
        path.moveTo(lx - 16f * s, ly + 4f * s)
        path.quadraticTo(lx, ly - 10f * s, lx + 16f * s, ly + 4f * s)
        path.close()
        drawPath(path, color = stoneCol)

        // Stream & mossy ledge
        val streamCol = if (isDark) Color(0xFF1A3A52) else Color(0xFF79B3CF)
        val mossCol = if (isDark) Color(0xFF1B3529) else Color(0xFF4B7A4E)
        path.reset()
        path.moveTo(w * 0.56f, h * 0.72f)
        path.quadraticTo(w * 0.80f, h * 0.76f, w, h * 0.74f)
        path.lineTo(w, h)
        path.lineTo(w * 0.42f, h)
        path.close()
        drawPath(path, color = streamCol)
        val rippleShift = sin(timeSec * 1.8f) * 4f * s
        drawOval(Color(0xFFE0F2FE).copy(alpha = 0.36f), topLeft = Offset(w * 0.76f + rippleShift, h * 0.85f), size = Size(26f * s, 4f * s))
        drawOval(Color(0xFFE0F2FE).copy(alpha = 0.28f), topLeft = Offset(w * 0.68f - rippleShift, h * 0.92f), size = Size(32f * s, 4.5f * s))

        path.reset()
        path.moveTo(0f, h * 0.74f)
        path.quadraticTo(w * 0.28f, h * 0.70f, w * 0.60f, h * 0.80f)
        path.quadraticTo(w * 0.74f, h * 0.88f, w * 0.64f, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = mossCol)

        // Sakura branch & blossoms (top left)
        val branchCol = if (isDark) Color(0xFF362328) else Color(0xFF5E3D37)
        path.reset()
        path.moveTo(-6f * s, h * 0.14f)
        path.quadraticTo(w * 0.24f, h * 0.12f, w * 0.46f, h * 0.04f)
        drawPath(path, color = branchCol, style = Stroke(width = 6.5f * s, cap = StrokeCap.Round))
        val blossoms = listOf(
            Triple(0.08f, 0.08f, 20f), Triple(0.18f, 0.06f, 23f), Triple(0.30f, 0.05f, 19f),
            Triple(0.15f, 0.14f, 18f), Triple(0.26f, 0.13f, 20f)
        )
        for ((bx, by, br) in blossoms) {
            drawCircle(Color(0xFFF472B6).copy(alpha = 0.70f), radius = br * s, center = Offset(w * bx, h * by))
            drawCircle(Color(0xFFFBCFE8).copy(alpha = 0.82f), radius = br * 0.62f * s, center = Offset(w * bx + 3f * s, h * by - 2f * s))
        }

        // Animated drifting cherry blossom petals
        for (i in 0..6) {
            val u = ((timeSec * 0.14f + i * 0.17f) % 1f)
            val px = (w * (0.14f + i * 0.13f) + sin(timeSec * 1.4f + i) * 14f * s) % w
            val py = u * h * 0.88f
            withTransform({ rotate(degrees = timeSec * 40f + i * 50f, pivot = Offset(px, py)) }) {
                drawOval(
                    color = Color(0xFFFBCFE8).copy(alpha = (1f - u * 0.6f) * 0.85f),
                    topLeft = Offset(px - 4.5f * s, py - 2.5f * s),
                    size = Size(9f * s, 5f * s)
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
            val fillCol = if (idx % 2 == 0) KitsuneColors.furWhite else KitsuneColors.furCream
            drawPath(path, color = fillCol)
            // Crimson swirl cloud marking on snowy tail
            val mx = rootX + dx * len * 0.62f + px * (wid * 0.08f * sign)
            val my = rootY + dy * len * 0.62f + py * (wid * 0.08f * sign)
            val swTipX = rootX + dx * len * 0.84f
            val swTipY = rootY + dy * len * 0.84f
            auxPath.reset()
            auxPath.moveTo(mx - px * wid * 0.30f, my - py * wid * 0.30f)
            auxPath.quadraticTo(mx + px * wid * 0.44f * sign, my + py * wid * 0.44f * sign, swTipX, swTipY)
            auxPath.quadraticTo(mx - px * wid * 0.24f * sign, my - py * wid * 0.24f * sign, mx - px * wid * 0.30f, my - py * wid * 0.30f)
            auxPath.close()
            drawPath(auxPath, color = KitsuneColors.shrineRed.copy(alpha = 0.82f))
            drawCircle(color = fillCol, radius = wid * 0.18f, center = Offset(mx, my))
            drawPath(path, color = KitsuneColors.outline.copy(alpha = 0.30f), style = Stroke(width = 1.2f * s))
            drawPath(path, color = rimColor.copy(alpha = 0.32f), style = Stroke(width = 1.4f * s))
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
    silhouetteColor: Color,
    isDark: Boolean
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

    clipPath(path) {
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furWarm),
                center = Offset(bcx - bw * 0.24f, bcy - bh * 0.24f),
                radius = maxOf(bw, bh) * 1.6f
            )
        )
        drawOval(
            color = KitsuneColors.furShade.copy(alpha = 0.36f),
            topLeft = Offset(bcx - bw * 0.65f, hcy + headRy * 0.74f),
            size = Size(bw * 1.3f, 20f * s)
        )
        if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
            auxPath.reset()
            auxPath.moveTo(bcx + bw * 0.44f, bcy + bh * 0.24f)
            auxPath.quadraticTo(bcx + bw * 0.74f, bcy + bh * 0.14f, bcx + bw * 0.84f, bcy + bh * 0.38f)
            auxPath.quadraticTo(bcx + bw * 0.64f, bcy + bh * 0.36f, bcx + bw * 0.44f, bcy + bh * 0.24f)
            auxPath.close()
            drawPath(auxPath, color = KitsuneColors.shrineRed.copy(alpha = 0.74f))
        }
        auxPath.reset()
        auxPath.moveTo(bcx + bw * 0.44f, bcy - bh * 0.80f)
        auxPath.cubicTo(bcx + bw * 0.88f, bcy - bh * 0.20f, bcx + bw * 0.90f, bcy + bh * 0.45f, bcx + bw * 0.64f, bcy + bh * 0.88f)
        drawPath(auxPath, color = rimColor.copy(alpha = if (isDark) 0.58f else 0.40f), style = Stroke(width = 3.2f * s, cap = StrokeCap.Round))
    }

    // Fluffy chest ruff
    auxPath.reset()
    auxPath.moveTo(bcx - 24f * s, bcy - bh * 0.58f)
    auxPath.quadraticTo(bcx - 16f * s, bcy - bh * 0.16f, bcx - 7f * s, bcy - bh * 0.25f)
    auxPath.quadraticTo(bcx, bcy - bh * 0.02f, bcx + 7f * s, bcy - bh * 0.25f)
    auxPath.quadraticTo(bcx + 16f * s, bcy - bh * 0.16f, bcx + 24f * s, bcy - bh * 0.58f)
    auxPath.close()
    drawPath(auxPath, color = KitsuneColors.furWhite)
    drawPath(auxPath, color = KitsuneColors.outline.copy(alpha = 0.22f), style = Stroke(width = 1.1f * s))
    drawPath(path, color = KitsuneColors.outline.copy(alpha = 0.28f), style = Stroke(width = 1.2f * s))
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
            drawOval(KitsuneColors.furWarm, Offset(hxP - 9.5f * s, py - 9f * s), Size(19f * s, 14f * s))
            drawOval(KitsuneColors.furWhite, Offset(hxP - 6.2f * s, py - 7.5f * s), Size(12.4f * s, 9.2f * s))
        }
    }

    val topY = bcy - bh * 0.16f
    for (side in listOf(-1f, 1f)) {
        val px = bcx + side * spread + (if (side > 0f) -pawLickMix * 10f * s else 0f)
        val liftY = if (side > 0f) -pawLickMix * 32f * s else 0f
        if (!silhouette) {
            drawRoundRect(
                color = KitsuneColors.furCream,
                topLeft = Offset(px - 7.2f * s, topY + liftY * 0.45f),
                size = Size(14.4f * s, (py + liftY - (topY + liftY * 0.45f)).coerceAtLeast(8f * s)),
                cornerRadius = CornerRadius(7f * s, 7f * s)
            )
            drawOval(KitsuneColors.furWhite, Offset(px - 10.2f * s, py + liftY - 7.5f * s), Size(20.4f * s, 15f * s))
            drawOval(KitsuneColors.outline.copy(alpha = 0.26f), Offset(px - 10.2f * s, py + liftY - 7.5f * s), Size(20.4f * s, 15f * s), style = Stroke(1.1f * s))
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
                    drawPath(path, color = KitsuneColors.furWhite)
                    // Dark crimson ear tip
                    auxPath.reset()
                    auxPath.moveTo(hcx + side * es * 0.88f, ty + eh * 0.34f)
                    auxPath.lineTo(tx - side * 10f * s, ty - 4f * s)
                    auxPath.lineTo(tx + side * 10f * s, ty - 4f * s)
                    auxPath.lineTo(hcx + side * hw * 0.92f, ty + eh * 0.38f)
                    auxPath.close()
                    drawPath(auxPath, color = KitsuneColors.earTip)
                    if (side > 0f) {
                        auxPath.reset()
                        auxPath.moveTo(tx, ty)
                        auxPath.quadraticTo(hcx + side * hw * 0.94f, ty + eh * 0.50f, ox, oy)
                        drawPath(auxPath, color = rimColor, style = Stroke(width = 2.8f * s, cap = StrokeCap.Round))
                    }
                }
                drawPath(path, color = KitsuneColors.outline.copy(alpha = 0.28f), style = Stroke(width = 1.2f * s))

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
                drawPath(auxPath, color = KitsuneColors.earInner)
                drawOval(KitsuneColors.furWhite, Offset(hcx + side * es * 0.64f - 7.5f * s, hcy - hh * 0.34f - 11f * s), Size(15f * s, 22f * s))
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
    path.cubicTo(hcx + hw * 0.64f, hcy - hh, hcx + hw * 1.06f, hcy - hh * 0.35f, hcx + hw * 1.05f, hcy + hh * 0.18f)
    path.cubicTo(hcx + hw * 0.98f, hcy + hh * 0.68f, hcx + hw * 0.42f, hcy + hh * 0.96f, hcx, hcy + hh * 1.04f)
    path.cubicTo(hcx - hw * 0.42f, hcy + hh * 0.96f, hcx - hw * 0.98f, hcy + hh * 0.68f, hcx - hw * 1.05f, hcy + hh * 0.18f)
    path.cubicTo(hcx - hw * 1.06f, hcy - hh * 0.35f, hcx - hw * 0.64f, hcy - hh, hcx, hcy - hh)
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    clipPath(path) {
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(KitsuneColors.furWhite, KitsuneColors.furCream, KitsuneColors.furWarm),
                center = Offset(hcx - hw * 0.25f, hcy - hh * 0.30f),
                radius = hw * 1.55f
            )
        )
        auxPath.reset()
        auxPath.moveTo(hcx + hw * 0.26f, hcy - hh * 0.96f)
        auxPath.cubicTo(hcx + hw * 0.92f, hcy - hh * 0.65f, hcx + hw * 1.04f, hcy + hh * 0.08f, hcx + hw * 0.82f, hcy + hh * 0.68f)
        drawPath(auxPath, color = rimColor, style = Stroke(width = 3.8f * s, cap = StrokeCap.Round))
    }
    drawPath(path, color = KitsuneColors.outline.copy(alpha = 0.28f), style = Stroke(width = 1.3f * s))

    // Crimson eye-corner cheek swooshes
    for (side in listOf(-1f, 1f)) {
        val mx = hcx + side * hw * 0.56f
        val my = hcy + hh * 0.24f
        auxPath.reset()
        auxPath.moveTo(mx - side * 6f * s, my)
        auxPath.quadraticTo(mx + side * 12f * s, my - 5f * s, mx + side * 17f * s, my + 7f * s)
        auxPath.quadraticTo(mx + side * 5f * s, my + 3.5f * s, mx - side * 6f * s, my)
        auxPath.close()
        drawPath(auxPath, color = KitsuneColors.shrineRed.copy(alpha = 0.88f))
        drawOval(KitsuneColors.shrineRed.copy(alpha = 0.68f), Offset(mx + side * 7f * s - 6.5f * s, my + 8.5f * s), Size(13f * s, 4f * s))
    }

    // Crimson forehead flame rune + Legendary gold crest
    val fy = hcy - hh * 0.50f
    auxPath.reset()
    auxPath.moveTo(hcx, fy - 11f * s)
    auxPath.quadraticTo(hcx + 7f * s, fy - 2f * s, hcx + 4f * s, fy + 9f * s)
    auxPath.quadraticTo(hcx, fy + 4f * s, hcx - 4f * s, fy + 9f * s)
    auxPath.quadraticTo(hcx - 7f * s, fy - 2f * s, hcx, fy - 11f * s)
    auxPath.close()
    drawPath(auxPath, color = KitsuneColors.shrineRed.copy(alpha = 0.86f))

    if (stage == PetStage.LEGENDARY) {
        drawCircle(gold.copy(alpha = 0.42f), radius = 12.5f * s, center = Offset(hcx, fy))
        auxPath.reset()
        auxPath.moveTo(hcx, fy - 10f * s)
        auxPath.lineTo(hcx + 6.5f * s, fy)
        auxPath.lineTo(hcx, fy + 10f * s)
        auxPath.lineTo(hcx - 6.5f * s, fy)
        auxPath.close()
        drawPath(auxPath, color = gold)
        auxPath.reset()
        auxPath.moveTo(hcx, fy - 5.5f * s)
        auxPath.lineTo(hcx + 3.6f * s, fy)
        auxPath.lineTo(hcx, fy + 5.5f * s)
        auxPath.lineTo(hcx - 3.6f * s, fy)
        auxPath.close()
        drawPath(auxPath, color = KitsuneColors.shrineBright)
    }
}

private fun DrawScope.drawKitsuneEyesAndNose(
    path: Path,
    hcx: Float,
    hcy: Float,
    layout: KitsuneStageLayout,
    s: Float,
    eyeOpenness: Float,
    happyMix: Float,
    sleepyMix: Float,
    curlSleep: Float,
    yawnOpenness: Float,
    lookOffset: Offset
) {
    val ey = hcy + 1f * s
    val erx = layout.eyeRx * s
    val ery = layout.eyeRy * s
    val exOff = layout.eyeX * s

    for (side in listOf(-1f, 1f)) {
        val ex = hcx + side * exOff
        if (eyeOpenness < 0.16f || curlSleep > 0.7f) {
            path.reset()
            val dir = if (happyMix > 0.4f) -1f else 0.45f
            path.moveTo(ex - erx * 0.85f, ey)
            path.quadraticTo(ex, ey + dir * ery * 0.62f, ex + erx * 0.85f, ey)
            drawPath(path, color = Color(0xFF2B0B10), style = Stroke(2.6f * s, cap = StrokeCap.Round))
            continue
        }

        val curRy = (ery * eyeOpenness).coerceAtLeast(3f * s)
        val gx = lookOffset.x * erx * 0.24f
        val gyOff = lookOffset.y * curRy * 0.20f

        drawOval(Color(0xFFF7F4FF), Offset(ex + side * 1.5f * s - erx * 1.04f, ey - curRy * 0.92f), Size(erx * 2.08f, curRy * 1.84f))
        drawOval(KitsuneColors.irisDark, Offset(ex - erx, ey - curRy), Size(erx * 2f, curRy * 2f))
        drawOval(
            brush = Brush.verticalGradient(listOf(KitsuneColors.irisMid, KitsuneColors.irisGlow)),
            topLeft = Offset(ex - erx * 0.90f, ey - curRy * 0.88f),
            size = Size(erx * 1.80f, curRy * 1.76f)
        )
        drawOval(Color(0xFF18080A), Offset(ex + gx - erx * 0.46f, ey + gyOff - curRy * 0.64f), Size(erx * 0.92f, curRy * 1.28f))
        drawOval(Color.White, Offset(ex + gx * 0.4f - erx * 0.56f, ey + gyOff * 0.4f - curRy * 0.58f), Size(erx * 0.52f, curRy * 0.46f))
        drawOval(Color.White.copy(alpha = 0.85f), Offset(ex + gx * 0.4f + erx * 0.14f, ey + gyOff * 0.4f + curRy * 0.16f), Size(erx * 0.24f, curRy * 0.22f))

        if (sleepyMix > 0.1f) {
            path.reset()
            path.moveTo(ex - erx, ey - curRy * 0.15f)
            path.quadraticTo(ex, ey - curRy * (1f - sleepyMix * 0.65f), ex + erx, ey - curRy * 0.15f)
            path.lineTo(ex + erx, ey - curRy * 1.05f)
            path.lineTo(ex - erx, ey - curRy * 1.05f)
            path.close()
            drawPath(path, color = KitsuneColors.furCream.copy(alpha = sleepyMix * 0.88f))
        }

        path.reset()
        path.moveTo(ex - erx, ey - curRy * 0.05f)
        path.quadraticTo(ex, ey - curRy * 1.12f, ex + erx * 1.14f, ey - curRy * 0.20f)
        drawPath(path, color = Color(0xFF2B0B10), style = Stroke(2.5f * s, cap = StrokeCap.Round))
    }

    val ny = hcy + layout.headRy * 0.42f * s
    path.reset()
    path.moveTo(hcx - 4f * s, ny - 2f * s)
    path.quadraticTo(hcx, ny - 4f * s, hcx + 4f * s, ny - 2f * s)
    path.quadraticTo(hcx + 2f * s, ny + 4f * s, hcx, ny + 4f * s)
    path.quadraticTo(hcx - 2f * s, ny + 4f * s, hcx - 4f * s, ny - 2f * s)
    path.close()
    drawPath(path, color = KitsuneColors.noseDark)
    drawOval(Color.White.copy(alpha = 0.72f), Offset(hcx - 2.3f * s, ny - 2.1f * s), Size(2.4f * s, 1.4f * s))

    val my = ny + 4.5f * s
    if (yawnOpenness > 0.15f) {
        drawOval(Color(0xFF9F394D), Offset(hcx - 5.5f * s, my), Size(11f * s, 12f * s * yawnOpenness))
    } else {
        path.reset()
        path.moveTo(hcx - 7.2f * s, my + 1f * s)
        path.quadraticTo(hcx - 3.6f * s, my + 5f * s, hcx, my + 1f * s)
        path.quadraticTo(hcx + 3.6f * s, my + 5f * s, hcx + 7.2f * s, my + 1f * s)
        drawPath(path, color = Color(0xFF4C2430), style = Stroke(1.7f * s, cap = StrokeCap.Round))
    }
}
