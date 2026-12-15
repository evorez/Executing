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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.domain.rewards.PremiumConfig
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.sin

private data class CatStageLayout(
    val bodyWidth: Float,
    val bodyHeight: Float,
    val headRx: Float,
    val headRy: Float,
    val earHeight: Float,
    val earSpread: Float,
    val eyeRx: Float,
    val eyeRy: Float,
    val eyeX: Float,
    val eyeYOffset: Float,
    val defaultTiltDeg: Float,
    val pedRx: Float
)

private fun catStageLayoutFor(stage: PetStage): CatStageLayout = when (stage) {
    PetStage.BABY -> CatStageLayout(
        bodyWidth = 42f,
        bodyHeight = 40f,
        headRx = 44f,
        headRy = 38f,
        earHeight = 29f,
        earSpread = 29f,
        eyeRx = 9.8f,
        eyeRy = 8.4f,
        eyeX = 17.5f,
        eyeYOffset = 2.5f,
        defaultTiltDeg = -3f,
        pedRx = 86f
    )
    PetStage.YOUNG -> CatStageLayout(
        bodyWidth = 47f,
        bodyHeight = 52f,
        headRx = 43f,
        headRy = 37f,
        earHeight = 33f,
        earSpread = 28f,
        eyeRx = 9.4f,
        eyeRy = 7.8f,
        eyeX = 16.8f,
        eyeYOffset = 2f,
        defaultTiltDeg = -1.5f,
        pedRx = 94f
    )
    PetStage.ELITE -> CatStageLayout(
        bodyWidth = 49f,
        bodyHeight = 64f,
        headRx = 42f,
        headRy = 36f,
        earHeight = 36f,
        earSpread = 28f,
        eyeRx = 9.0f,
        eyeRy = 7.2f,
        eyeX = 16.0f,
        eyeYOffset = 1.5f,
        defaultTiltDeg = 0f,
        pedRx = 102f
    )
    PetStage.LEGENDARY -> CatStageLayout(
        bodyWidth = 52f,
        bodyHeight = 70f,
        headRx = 43f,
        headRy = 36.5f,
        earHeight = 39f,
        earSpread = 29f,
        eyeRx = 9.0f,
        eyeRy = 7.2f,
        eyeX = 16.0f,
        eyeYOffset = 1.5f,
        defaultTiltDeg = 0f,
        pedRx = 112f
    )
}

private object CatCoatColors {
    val creamLight = Color(0xFFFFF4E3)
    val cream = Color(0xFFFDE2C0)
    val creamShadow = Color(0xFFDDAE7A)
    val warmHighlight = Color(0xFFFAC788)
    val midtone = Color(0xFFEA9343)
    val deepShade = Color(0xFFA14B12)
    val stripe = Color(0xFF9C4510)
    val stripeSoft = Color(0xFFBA5D1B)
    val earInnerGlow = Color(0xFFFFC1C4)
    val earInnerShade = Color(0xFFBD5B67)
    val noseTop = Color(0xFFFFB2B6)
    val noseMid = Color(0xFFE76F78)
    val noseShadow = Color(0xFFA23E4B)
    val irisDark = Color(0xFF422204)
    val irisMid = Color(0xFFD97E0E)
    val irisGlow = Color(0xFFFFD859)
}

@Composable
fun PetCatCanvas(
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
    val scratchPathA = remember { Path() }
    val scratchPathB = remember { Path() }
    val scratchPathC = remember { Path() }

    Box(modifier = modifier.petInteractiveGestures(interactive, controller, onTapPet)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val s = minOf(w / 280f, h / 310f)
            val weightX = (controller?.weightShiftX ?: 0f) * s
            val cx = w * 0.5f + weightX + (controller?.danceSwayX ?: 0f) * s + (controller?.purrJitter ?: 0f) * s
            val gy = h * 0.86f
            val layout = catStageLayoutFor(stage)

            val accent = colors.accent
            val rimColor = if (colors.isDark) accent.copy(alpha = 0.48f) else accent.copy(alpha = 0.34f)
            val goldAccent = Color(0xFFFFD859)

            val evolveP = if (controller?.animState == PetAnimState.EVOLVE) controller.evolveProgress else -1f
            val renderAsEvolveSilhouette = evolveP in 0.25f..0.56f
            val useSilhouette = silhouetteMode || renderAsEvolveSilhouette

            val hopY = (controller?.hopOffsetDp ?: 0f) * s
            val hopSquashX = controller?.hopSquashX ?: 1f
            val hopSquashY = controller?.hopSquashY ?: 1f
            val breath = controller?.breathPhase ?: 0f
            val chestLift = (controller?.chestLiftDp ?: 0f) * s
            val headBob = (controller?.headBobDp ?: 0f) * s
            val curlSleep = controller?.curlSleepMix ?: 0f
            val stretch = controller?.stretchMix ?: 0f
            val earRelax = controller?.earRelaxDeg ?: 0f
            val sniffPulse = controller?.sniffPulse ?: 0f
            val timeSec = controller?.timeSec ?: 0f
            val hopFraction = (-hopY / (24f * s)).coerceIn(0f, 1f)

            if (!silhouetteMode) {
                drawUE5ContactShadow(
                    cx = cx,
                    gy = gy + 2f * s,
                    rx = layout.bodyWidth * 1.18f * s * hopSquashX,
                    ry = 11f * s,
                    hopFraction = hopFraction,
                    intensity = if (colors.isDark) 0.92f else 0.62f
                )
            }

            val bodyScaleY = ((1f + breath * 0.022f - stretch * 0.14f - curlSleep * 0.26f) * hopSquashY).coerceIn(0.62f, 1.18f)
            val bodyScaleX = ((1f - breath * 0.014f + stretch * 0.12f + curlSleep * 0.24f) * hopSquashX).coerceIn(0.84f, 1.38f)
            val petBaseY = gy + hopY + curlSleep * 12f * s

            val bodyCx = cx
            val bodyCy = petBaseY - layout.bodyHeight * s * bodyScaleY + chestLift * 0.35f
            val headCx = cx + weightX * 0.35f + (controller?.headLeanDeg ?: 0f) * 0.35f * s + curlSleep * 12f * s
            val headCy = petBaseY - (layout.bodyHeight * 2f * bodyScaleY + layout.headRy * 0.72f) * s +
                (if (stage == PetStage.BABY) 6f * s else 2f * s) +
                chestLift * 0.65f + headBob +
                stretch * 10f * s +
                curlSleep * (layout.bodyHeight * 0.85f) * s

            val totalHeadTilt = layout.defaultTiltDeg +
                (controller?.headLeanDeg ?: 0f) +
                curlSleep * 12f
            val silColor = if (colors.isDark) Color(0xFF1D2230) else Color(0xFFCBD5E1)

            // Tail (behind body with coupled root + tip lag physics)
            drawCatTailLayer(
                path = scratchPathA,
                auxPath = scratchPathB,
                bodyCx = bodyCx,
                bodyCy = bodyCy,
                s = s,
                stage = stage,
                tailSwayDeg = (controller?.tailSwayDeg ?: 0f) + (controller?.tailTipLagDeg ?: 0f) * 0.35f,
                curlSleep = curlSleep,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = silColor
            )

            // 3D Plush Torso + Fur Tufts
            drawCatBodyLayer(
                path = scratchPathA,
                auxPath = scratchPathB,
                bodyCx = bodyCx,
                bodyCy = bodyCy,
                headCy = headCy,
                layout = layout,
                s = s,
                scaleX = bodyScaleX,
                scaleY = bodyScaleY,
                stage = stage,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = silColor
            )

            // Sculpted 3D Paws & Forearms (with natural paw knead + grooming lift)
            drawCatPawsLayer(
                path = scratchPathA,
                bodyCx = bodyCx,
                bodyCy = bodyCy,
                petBaseY = petBaseY,
                layout = layout,
                s = s,
                stage = stage,
                pawLickMix = controller?.pawLickMix ?: 0f,
                pawKneadLeft = (controller?.pawKneadLeft ?: 0f) * s,
                pawKneadRight = (controller?.pawKneadRight ?: 0f) * s,
                stretchMix = stretch,
                curlSleep = curlSleep,
                rimColor = rimColor,
                silhouette = useSilhouette,
                silhouetteColor = silColor
            )

            // Head Assembly (Ears + Head + UE5 Eyes + Nose + Whiskers)
            withTransform({
                rotate(degrees = totalHeadTilt, pivot = Offset(headCx, headCy))
            }) {
                drawCatEarsLayer(
                    path = scratchPathA,
                    auxPath = scratchPathB,
                    hx = headCx,
                    hy = headCy,
                    layout = layout,
                    s = s,
                    stage = stage,
                    leftTwitchDeg = (controller?.leftEarTwitchDeg ?: 0f) - earRelax,
                    rightTwitchDeg = (controller?.rightEarTwitchDeg ?: 0f) + earRelax,
                    rimColor = rimColor,
                    silhouette = useSilhouette,
                    silhouetteColor = silColor
                )

                drawCatHeadLayer(
                    path = scratchPathA,
                    auxPath = scratchPathB,
                    hx = headCx,
                    hy = headCy,
                    layout = layout,
                    s = s,
                    stage = stage,
                    accent = accent,
                    rimColor = rimColor,
                    silhouette = useSilhouette,
                    silhouetteColor = silColor
                )

                if (!useSilhouette) {
                    val ey = headCy + layout.eyeYOffset * s
                    for (side in listOf(-1f, 1f)) {
                        drawUE5Eye(
                            path = scratchPathA,
                            cx = headCx + side * layout.eyeX * s,
                            cy = ey,
                            rx = layout.eyeRx * s,
                            ry = layout.eyeRy * s,
                            s = s,
                            irisTop = CatCoatColors.irisDark,
                            irisMid = CatCoatColors.irisMid,
                            irisGlow = CatCoatColors.irisGlow,
                            eyeOpenness = controller?.eyeOpenness ?: 1f,
                            happyMix = controller?.happyEyesMix ?: 0f,
                            sleepyMix = controller?.sleepyMix ?: 0f,
                            curlSleep = curlSleep,
                            lookOffset = controller?.lookOffset ?: Offset.Zero,
                            lashSide = side,
                            slitPupil = true,
                            eyelidColor = Color(0xFF3E1E0B),
                            pupilScale = controller?.pupilScale ?: 1f,
                            almondTiltDeg = side * -9f
                        )
                    }

                    drawCatMouthAndWhiskers(
                        path = scratchPathA,
                        hx = headCx,
                        hy = headCy,
                        layout = layout,
                        s = s,
                        yawnOpenness = controller?.yawnOpenness ?: 0f,
                        sniffPulse = sniffPulse
                    )
                }
            }

            if (!useSilhouette) {
                val neckY = bodyCy - layout.bodyHeight * 0.68f * s
                drawSharedAccessoriesLayer(
                    path = scratchPathA,
                    auxPath = scratchPathB,
                    cx = bodyCx,
                    gy = petBaseY,
                    neckY = neckY,
                    hx = headCx,
                    hy = headCy,
                    headRy = layout.headRy,
                    s = s,
                    stage = stage,
                    headTiltDeg = totalHeadTilt,
                    activeAccessories = activeAccessories,
                    accent = accent,
                    goldAccent = goldAccent,
                    hopFraction = hopFraction,
                    timeSec = timeSec,
                    haloExtraClearanceDp = 44f
                )
            }

            if (!silhouetteMode && controller != null) {
                drawSharedEffectsLayer(
                    path = scratchPathC,
                    cx = cx,
                    hy = headCy,
                    headRy = layout.headRy,
                    s = s,
                    controller = controller,
                    accent = accent,
                    gold = goldAccent
                )
            }
        }
    }
}

private fun DrawScope.drawCatTailLayer(
    path: Path,
    auxPath: Path,
    bodyCx: Float,
    bodyCy: Float,
    s: Float,
    stage: PetStage,
    tailSwayDeg: Float,
    curlSleep: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val pivot = Offset(bodyCx + 28f * s, bodyCy + 24f * s)
    withTransform({
        rotate(degrees = tailSwayDeg * (1f - curlSleep * 0.7f), pivot = pivot)
    }) {
        path.reset()
        when (stage) {
            PetStage.BABY -> {
                path.moveTo(bodyCx + 24f * s, bodyCy + 22f * s)
                path.cubicTo(bodyCx + 58f * s, bodyCy + 22f * s, bodyCx + 72f * s, bodyCy + 4f * s, bodyCx + 64f * s, bodyCy - 12f * s)
                path.cubicTo(bodyCx + 58f * s, bodyCy - 22f * s, bodyCx + 44f * s, bodyCy - 16f * s, bodyCx + 46f * s, bodyCy - 4f * s)
                path.cubicTo(bodyCx + 48f * s, bodyCy + 6f * s, bodyCx + 36f * s, bodyCy + 10f * s, bodyCx + 22f * s, bodyCy + 10f * s)
                path.close()
            }
            PetStage.YOUNG -> {
                path.moveTo(bodyCx + 32f * s, bodyCy + 34f * s)
                path.cubicTo(bodyCx + 74f * s, bodyCy + 34f * s, bodyCx + 94f * s, bodyCy + 2f * s, bodyCx + 85f * s, bodyCy - 34f * s)
                path.cubicTo(bodyCx + 79f * s, bodyCy - 56f * s, bodyCx + 92f * s, bodyCy - 68f * s, bodyCx + 82f * s, bodyCy - 78f * s)
                path.cubicTo(bodyCx + 73f * s, bodyCy - 86f * s, bodyCx + 62f * s, bodyCy - 70f * s, bodyCx + 67f * s, bodyCy - 42f * s)
                path.cubicTo(bodyCx + 73f * s, bodyCy - 8f * s, bodyCx + 54f * s, bodyCy + 18f * s, bodyCx + 28f * s, bodyCy + 20f * s)
                path.close()
            }
            PetStage.ELITE -> {
                path.moveTo(bodyCx + 30f * s, bodyCy + 44f * s)
                path.cubicTo(bodyCx + 80f * s, bodyCy + 44f * s, bodyCx + 112f * s, bodyCy + 2f * s, bodyCx + 104f * s, bodyCy - 50f * s)
                path.cubicTo(bodyCx + 98f * s, bodyCy - 84f * s, bodyCx + 82f * s, bodyCy - 98f * s, bodyCx + 72f * s, bodyCy - 90f * s)
                path.cubicTo(bodyCx + 62f * s, bodyCy - 84f * s, bodyCx + 80f * s, bodyCy - 66f * s, bodyCx + 84f * s, bodyCy - 40f * s)
                path.cubicTo(bodyCx + 89f * s, bodyCy - 6f * s, bodyCx + 68f * s, bodyCy + 28f * s, bodyCx + 28f * s, bodyCy + 32f * s)
                path.close()
            }
            PetStage.LEGENDARY -> {
                path.moveTo(bodyCx + 32f * s, bodyCy + 50f * s)
                path.cubicTo(bodyCx + 84f * s, bodyCy + 48f * s, bodyCx + 118f * s, bodyCy + 4f * s, bodyCx + 108f * s, bodyCy - 50f * s)
                path.cubicTo(bodyCx + 100f * s, bodyCy - 92f * s, bodyCx + 124f * s, bodyCy - 126f * s, bodyCx + 98f * s, bodyCy - 156f * s)
                path.cubicTo(bodyCx + 82f * s, bodyCy - 170f * s, bodyCx + 64f * s, bodyCy - 158f * s, bodyCx + 78f * s, bodyCy - 138f * s)
                path.cubicTo(bodyCx + 92f * s, bodyCy - 118f * s, bodyCx + 78f * s, bodyCy - 88f * s, bodyCx + 88f * s, bodyCy - 48f * s)
                path.cubicTo(bodyCx + 96f * s, bodyCy - 6f * s, bodyCx + 72f * s, bodyCy + 30f * s, bodyCx + 30f * s, bodyCy + 34f * s)
                path.close()
            }
        }

        if (silhouette) {
            drawPath(path, color = silhouetteColor)
            return@withTransform
        }

        clipPath(path) {
            drawPath(
                path,
                brush = Brush.linearGradient(
                    colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                    start = Offset(bodyCx + 30f * s, bodyCy - 70f * s),
                    end = Offset(bodyCx + 98f * s, bodyCy + 45f * s)
                )
            )
            val tipCenter = when (stage) {
                PetStage.BABY -> Offset(bodyCx + 55f * s, bodyCy - 11f * s)
                PetStage.YOUNG -> Offset(bodyCx + 76f * s, bodyCy - 72f * s)
                PetStage.ELITE -> Offset(bodyCx + 76f * s, bodyCy - 86f * s)
                PetStage.LEGENDARY -> Offset(bodyCx + 86f * s, bodyCy - 148f * s)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CatCoatColors.creamLight, CatCoatColors.cream, Color.Transparent),
                    center = tipCenter,
                    radius = 15f * s
                ),
                radius = 15f * s,
                center = tipCenter
            )
            for (i in 1..3) {
                val rCenter = Offset(bodyCx + (50f + i * 14f) * s, bodyCy + (18f - i * 18f) * s)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(CatCoatColors.stripe.copy(alpha = 0.72f), Color.Transparent),
                        center = rCenter,
                        radius = 12f * s
                    ),
                    topLeft = Offset(rCenter.x - 11f * s, rCenter.y - 5f * s),
                    size = Size(22f * s, 10f * s)
                )
            }
            // Tail root AO behind torso
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(bodyCx + 28f * s, bodyCy + 18f * s),
                    radius = 20f * s
                ),
                radius = 20f * s,
                center = Offset(bodyCx + 28f * s, bodyCy + 18f * s)
            )
        }
        drawUE5SoftRim(path, rimColor, s, widthDp = 1.9f, alpha = 0.30f)
    }
}

private fun DrawScope.drawCatBodyLayer(
    path: Path,
    auxPath: Path,
    bodyCx: Float,
    bodyCy: Float,
    headCy: Float,
    layout: CatStageLayout,
    s: Float,
    scaleX: Float,
    scaleY: Float,
    stage: PetStage,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val bw = layout.bodyWidth * s * scaleX
    val bh = layout.bodyHeight * s * scaleY
    path.reset()
    path.moveTo(bodyCx, bodyCy - bh)
    path.cubicTo(bodyCx + bw * 0.72f, bodyCy - bh, bodyCx + bw * 1.04f, bodyCy - bh * 0.22f, bodyCx + bw * 0.98f, bodyCy + bh * 0.54f)
    path.cubicTo(bodyCx + bw * 0.94f, bodyCy + bh * 0.94f, bodyCx + bw * 0.52f, bodyCy + bh, bodyCx, bodyCy + bh)
    path.cubicTo(bodyCx - bw * 0.52f, bodyCy + bh, bodyCx - bw * 0.94f, bodyCy + bh * 0.94f, bodyCx - bw * 0.98f, bodyCy + bh * 0.54f)
    path.cubicTo(bodyCx - bw * 1.04f, bodyCy - bh * 0.22f, bodyCx - bw * 0.72f, bodyCy - bh, bodyCx, bodyCy - bh)
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    // Plush side hip fur tufts
    for (side in listOf(-1f, 1f)) {
        drawUE5FurTuft(
            path = auxPath,
            baseX = bodyCx + side * bw * 0.88f,
            baseY = bodyCy + bh * 0.25f,
            tipX = bodyCx + side * bw * 1.06f,
            tipY = bodyCy + bh * 0.16f,
            width = 11f * s,
            lightColor = if (side < 0f) CatCoatColors.warmHighlight else CatCoatColors.midtone,
            shadowColor = CatCoatColors.deepShade
        )
    }

    clipPath(path) {
        // Primary PBR 3D sphere shading
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                center = Offset(bodyCx - bw * 0.30f, bodyCy - bh * 0.26f),
                radius = maxOf(bw, bh) * 1.65f
            )
        )
        // Softly feathered tabby flank bands
        for (side in listOf(-1f, 1f)) {
            for (dy in listOf(-0.26f, 0.04f, 0.34f)) {
                val cyBand = bodyCy + bh * dy
                val cxBand = bodyCx + side * bw * 0.68f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(CatCoatColors.stripeSoft.copy(alpha = 0.62f), Color.Transparent),
                        center = Offset(cxBand, cyBand),
                        radius = bw * 0.36f
                    ),
                    topLeft = Offset(cxBand - bw * 0.36f, cyBand - 7f * s),
                    size = Size(bw * 0.72f, 14f * s)
                )
            }
        }
        // Plush cream chest ruff with soft radial blend & layered chest fur texture
        val chestW = bw * (if (stage == PetStage.LEGENDARY) 0.72f else 0.58f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.creamLight, CatCoatColors.cream, CatCoatColors.cream.copy(alpha = 0f)),
                center = Offset(bodyCx - chestW * 0.15f, bodyCy - bh * 0.20f),
                radius = maxOf(chestW, bh * 0.85f) * 1.05f
            ),
            topLeft = Offset(bodyCx - chestW, bodyCy - bh * 0.82f),
            size = Size(chestW * 2f, bh * 1.56f)
        )
        drawFurStrandField(
            cx = bodyCx,
            cy = bodyCy,
            rx = bw * 0.90f,
            ry = bh * 0.86f,
            s = s,
            highlightColor = CatCoatColors.creamLight,
            shadowColor = CatCoatColors.deepShade,
            rows = 7,
            cols = 9,
            flowAngleDeg = 90f,
            strandLenDp = 9.5f,
            alpha = 0.34f
        )
        // Deep under-chin cast AO shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF3E1904).copy(alpha = 0.50f), Color.Transparent),
                center = Offset(bodyCx, headCy + layout.headRy * 0.82f * s),
                radius = bw * 0.78f
            ),
            topLeft = Offset(bodyCx - bw * 0.78f, headCy + layout.headRy * 0.52f * s),
            size = Size(bw * 1.56f, 34f * s)
        )
        // Lower belly bounce ambient occlusion
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFF3C1804).copy(alpha = 0.28f)),
                startY = bodyCy + bh * 0.45f,
                endY = bodyCy + bh
            ),
            topLeft = Offset(bodyCx - bw, bodyCy + bh * 0.45f),
            size = Size(bw * 2f, bh * 0.55f)
        )
    }

    // Soft Fresnel rim along right shoulder
    auxPath.reset()
    auxPath.moveTo(bodyCx + bw * 0.48f, bodyCy - bh * 0.82f)
    auxPath.cubicTo(bodyCx + bw * 0.92f, bodyCy - bh * 0.25f, bodyCx + bw * 0.96f, bodyCy + bh * 0.42f, bodyCx + bw * 0.72f, bodyCy + bh * 0.88f)
    drawUE5SoftRim(auxPath, rimColor, s, widthDp = 2.4f, alpha = 0.34f)
}

private fun DrawScope.drawCatPawsLayer(
    path: Path,
    bodyCx: Float,
    bodyCy: Float,
    petBaseY: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    pawLickMix: Float,
    pawKneadLeft: Float,
    pawKneadRight: Float,
    stretchMix: Float,
    curlSleep: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val pawY = petBaseY - 4f * s
    val spread = (14.5f + (if (stage == PetStage.LEGENDARY) 2f else 0f)) * s * (1f - curlSleep * 0.3f) + stretchMix * 6f * s
    val pawRx = 11.8f * s
    val pawRy = 9.0f * s

    for (side in listOf(-1f, 1f)) {
        val hxP = bodyCx + side * (layout.bodyWidth * 0.82f * s)
        if (silhouette) {
            drawOval(silhouetteColor, Offset(hxP - 10f * s, pawY - 10f * s), Size(20f * s, 14f * s))
        } else {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(CatCoatColors.creamLight, CatCoatColors.cream, CatCoatColors.deepShade),
                    center = Offset(hxP - 3f * s, pawY - 5f * s),
                    radius = 12f * s
                ),
                topLeft = Offset(hxP - 10f * s, pawY - 10f * s),
                size = Size(20f * s, 14f * s)
            )
        }
    }

    val legTopY = bodyCy - layout.bodyHeight * 0.20f * s
    for (side in listOf(-1f, 1f)) {
        val px = bodyCx + side * spread
        val kneadLift = if (side < 0f) -pawKneadLeft else -pawKneadRight
        val liftY = (if (side > 0f) -pawLickMix * 34f * s else 0f) + kneadLift
        val liftX = if (side > 0f) -pawLickMix * 10f * s else 0f

        if (!silhouette) {
            val legLeft = px + liftX - 9f * s
            val legRight = px + liftX + 9f * s
            val legH = (pawY + liftY - (legTopY + liftY * 0.45f)).coerceAtLeast(8f * s)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                    startX = legLeft,
                    endX = legRight
                ),
                topLeft = Offset(legLeft, legTopY + liftY * 0.45f),
                size = Size(18f * s, legH),
                cornerRadius = CornerRadius(9f * s, 9f * s)
            )
            for (t in listOf(0.32f, 0.58f)) {
                val bandY = legTopY + legH * t + liftY * 0.65f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(CatCoatColors.stripe.copy(alpha = 0.56f), Color.Transparent),
                        center = Offset(px + liftX, bandY),
                        radius = 8f * s
                    ),
                    topLeft = Offset(legLeft + 1.5f * s, bandY - 2f * s),
                    size = Size(15f * s, 4.5f * s)
                )
            }
        }

        val pCx = px + liftX
        val pCy = pawY + liftY
        if (silhouette) {
            drawOval(silhouetteColor, Offset(pCx - pawRx, pCy - pawRy), Size(pawRx * 2f, pawRy * 2f))
        } else {
            drawAnatomicalPaw(
                cx = pCx,
                cy = pCy,
                rx = pawRx,
                ry = pawRy,
                s = s,
                furLight = CatCoatColors.creamLight,
                furMid = CatCoatColors.cream,
                furShadow = CatCoatColors.creamShadow,
                clawColor = CatCoatColors.creamShadow.copy(alpha = 0.65f)
            )
            if (stage == PetStage.LEGENDARY) {
                path.reset()
                path.moveTo(pCx - 7f * s, pCy - 11f * s)
                path.quadraticTo(pCx, pCy - 8f * s, pCx + 7f * s, pCy - 11f * s)
                drawUE5SoftRim(path, rimColor, s, widthDp = 1.4f, alpha = 0.55f)
            }
        }
    }
}

private fun DrawScope.drawCatEarsLayer(
    path: Path,
    auxPath: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    leftTwitchDeg: Float,
    rightTwitchDeg: Float,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s
    val earH = layout.earHeight * s
    val earSpread = layout.earSpread * s

    for (side in listOf(-1f, 1f)) {
        val baseX = hx + side * earSpread * 0.56f
        val baseY = hy - hh * 0.58f
        val tipX = hx + side * earSpread * 1.14f
        val tipY = hy - hh - earH * 0.60f
        val outerX = hx + side * hw * 0.90f
        val outerY = hy - hh * 0.08f
        val twitch = if (side < 0f) leftTwitchDeg else rightTwitchDeg

        withTransform({
            rotate(degrees = twitch, pivot = Offset(baseX, baseY))
        }) {
            path.reset()
            path.moveTo(baseX, baseY)
            path.quadraticTo(hx + side * earSpread * 0.95f, tipY - 4f * s, tipX, tipY)
            path.quadraticTo(hx + side * hw * 0.98f, tipY + earH * 0.42f, outerX, outerY)
            path.close()

            if (silhouette) {
                drawPath(path, color = silhouetteColor)
            } else {
                clipPath(path) {
                    drawPath(
                        path,
                        brush = Brush.linearGradient(
                            colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                            start = Offset(baseX, tipY),
                            end = Offset(outerX, outerY)
                        )
                    )
                }
                if (side > 0f) {
                    auxPath.reset()
                    auxPath.moveTo(tipX, tipY)
                    auxPath.quadraticTo(hx + side * hw * 0.98f, tipY + earH * 0.42f, outerX, outerY)
                    drawUE5SoftRim(auxPath, rimColor, s, widthDp = 2.0f, alpha = 0.40f)
                }

                // Translucent Subsurface-Scattered Pink Ear Shell
                val ibx = hx + side * earSpread * 0.66f
                val iby = hy - hh * 0.44f
                val itx = hx + side * earSpread * 1.06f
                val ity = tipY + 10.5f * s
                val iox = hx + side * hw * 0.78f
                val ioy = hy - hh * 0.16f
                auxPath.reset()
                auxPath.moveTo(ibx, iby)
                auxPath.quadraticTo(itx - side * 2f * s, ity, itx, ity)
                auxPath.quadraticTo(iox, ioy - 5f * s, iox, ioy)
                auxPath.close()
                drawPath(
                    auxPath,
                    brush = Brush.radialGradient(
                        colors = listOf(CatCoatColors.earInnerGlow, CatCoatColors.earInnerShade),
                        center = Offset((ibx + iox) * 0.5f, (ity + ioy) * 0.55f),
                        radius = earH * 0.85f
                    )
                )

                // Soft fluffy inner-ear cream hair tufts
                drawUE5FurTuft(
                    path = auxPath,
                    baseX = ibx + side * 4f * s,
                    baseY = iby - 4f * s,
                    tipX = (ibx + itx) * 0.52f + side * 3f * s,
                    tipY = (iby + ity) * 0.52f,
                    width = 8f * s,
                    lightColor = CatCoatColors.creamLight,
                    shadowColor = CatCoatColors.creamShadow
                )

                if (stage == PetStage.ELITE || stage == PetStage.LEGENDARY) {
                    val tuftLen = (if (stage == PetStage.ELITE) 9.5f else 14f) * s
                    drawUE5FurTuft(
                        path = auxPath,
                        baseX = tipX,
                        baseY = tipY + 4f * s,
                        tipX = tipX + side * tuftLen * 0.4f,
                        tipY = tipY - tuftLen,
                        width = 6.5f * s,
                        lightColor = CatCoatColors.creamLight,
                        shadowColor = CatCoatColors.midtone
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCatHeadLayer(
    path: Path,
    auxPath: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    stage: PetStage,
    accent: Color,
    rimColor: Color,
    silhouette: Boolean,
    silhouetteColor: Color
) {
    val hw = layout.headRx * s
    val hh = layout.headRy * s

    path.reset()
    path.moveTo(hx, hy - hh)
    path.cubicTo(hx + hw * 0.62f, hy - hh, hx + hw * 0.98f, hy - hh * 0.48f, hx + hw, hy + hh * 0.14f)
    path.cubicTo(hx + hw * 1.02f, hy + hh * 0.72f, hx + hw * 0.58f, hy + hh, hx, hy + hh)
    path.cubicTo(hx - hw * 0.58f, hy + hh, hx - hw * 1.02f, hy + hh * 0.72f, hx - hw, hy + hh * 0.14f)
    path.cubicTo(hx - hw * 0.98f, hy - hh * 0.48f, hx - hw * 0.62f, hy - hh, hx, hy - hh)
    path.close()

    if (silhouette) {
        drawPath(path, color = silhouetteColor)
        return
    }

    // Plush Cheek Fur Tufts outside silhouette for genuine volumetric fluffiness
    for (side in listOf(-1f, 1f)) {
        for ((dy, len) in listOf(0.18f to 10f, 0.34f to 11f, 0.50f to 8f)) {
            drawUE5FurTuft(
                path = auxPath,
                baseX = hx + side * hw * 0.90f,
                baseY = hy + hh * dy,
                tipX = hx + side * (hw + len * s),
                tipY = hy + hh * (dy + 0.08f),
                width = 10.5f * s,
                lightColor = if (side < 0f) CatCoatColors.warmHighlight else CatCoatColors.midtone,
                shadowColor = CatCoatColors.deepShade
            )
        }
    }

    clipPath(path) {
        // Primary 3D dome lighting (top-left studio key light + deep right/bottom bounce shadow)
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.warmHighlight, CatCoatColors.midtone, CatCoatColors.deepShade),
                center = Offset(hx - hw * 0.28f, hy - hh * 0.36f),
                radius = hw * 1.55f
            )
        )

        // Subtle crown specular sheen
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.creamLight.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(hx - hw * 0.22f, hy - hh * 0.55f),
                radius = hw * 0.52f
            ),
            topLeft = Offset(hx - hw * 0.74f, hy - hh * 0.95f),
            size = Size(hw * 1.04f, hh * 0.80f)
        )

        // Softly blended forehead tabby "M" stripes
        for (dx in listOf(-8f, 0f, 8f)) {
            val topX = hx + dx * s
            val hLen = (if (dx == 0f) 24f else 21f) * s
            auxPath.reset()
            auxPath.moveTo(topX - 3.2f * s, hy - hh + 3f * s)
            auxPath.quadraticTo(topX, hy - hh + hLen, topX + (if (dx == 0f) 0f else -dx * 0.3f * s), hy - hh + hLen + 3f * s)
            auxPath.quadraticTo(topX + 3.2f * s, hy - hh + hLen * 0.5f, topX + 3.2f * s, hy - hh + 3f * s)
            auxPath.close()
            drawPath(
                auxPath,
                brush = Brush.verticalGradient(
                    colors = listOf(CatCoatColors.stripe.copy(alpha = 0.72f), CatCoatColors.stripeSoft.copy(alpha = 0.15f)),
                    startY = hy - hh + 3f * s,
                    endY = hy - hh + hLen + 4f * s
                )
            )
        }

        // Softly blended cheek tabby marks
        for (side in listOf(-1f, 1f)) {
            for (row in listOf(0.04f, 0.26f)) {
                val cPos = Offset(hx + side * hw * 0.76f, hy + hh * (row + 0.08f))
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(CatCoatColors.stripe.copy(alpha = 0.56f), Color.Transparent),
                        center = cPos,
                        radius = hw * 0.26f
                    ),
                    topLeft = Offset(cPos.x - hw * 0.26f, cPos.y - 6f * s),
                    size = Size(hw * 0.52f, 12f * s)
                )
            }
        }

        // Real feline crown & cheek fur strand coat
        drawFurStrandField(
            cx = hx,
            cy = hy,
            rx = hw * 0.88f,
            ry = hh * 0.86f,
            s = s,
            highlightColor = CatCoatColors.creamLight,
            shadowColor = CatCoatColors.deepShade,
            rows = 6,
            cols = 8,
            flowAngleDeg = 90f,
            strandLenDp = 7.5f,
            alpha = 0.34f
        )

        // Subtle dark feline eyeliner / tear-line tabby markings from outer eye corners
        for (side in listOf(-1f, 1f)) {
            auxPath.reset()
            auxPath.moveTo(hx + side * (layout.eyeX + layout.eyeRx * 0.72f) * s, hy + (layout.eyeYOffset + 1f) * s)
            auxPath.quadraticTo(
                hx + side * hw * 0.74f,
                hy + hh * 0.24f,
                hx + side * hw * 0.86f,
                hy + hh * 0.38f
            )
            drawPath(
                auxPath,
                color = CatCoatColors.stripe.copy(alpha = 0.48f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.0f * s, cap = StrokeCap.Round)
            )
        }

        // Sculpted chin & lower cheek fur blend (muzzle pads drawn in drawAnatomicalSnoutMuzzle)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(CatCoatColors.creamLight.copy(alpha = 0.85f), CatCoatColors.cream.copy(alpha = 0f)),
                center = Offset(hx, hy + hh * 0.62f),
                radius = 19f * s
            ),
            topLeft = Offset(hx - 19f * s, hy + hh * 0.40f),
            size = Size(38f * s, 24f * s)
        )
    }

    // Soft Fresnel rim along right temple & cheek
    auxPath.reset()
    auxPath.moveTo(hx + hw * 0.26f, hy - hh * 0.96f)
    auxPath.cubicTo(hx + hw * 0.86f, hy - hh * 0.76f, hx + hw * 1.02f, hy - hh * 0.10f, hx + hw * 0.94f, hy + hh * 0.54f)
    drawUE5SoftRim(auxPath, rimColor, s, widthDp = 2.6f, alpha = 0.36f)

    if (stage == PetStage.LEGENDARY) {
        val mx = hx
        val my = hy - hh * 0.48f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(mx, my),
                radius = 15f * s
            ),
            radius = 15f * s,
            center = Offset(mx, my)
        )
        auxPath.reset()
        auxPath.moveTo(mx, my - 10.5f * s)
        auxPath.lineTo(mx + 6.2f * s, my)
        auxPath.lineTo(mx, my + 10.5f * s)
        auxPath.lineTo(mx - 6.2f * s, my)
        auxPath.close()
        drawPath(auxPath, Brush.linearGradient(listOf(Color(0xFFFFF8D6), Color(0xFFFFD859), Color(0xFFB37412))))

        auxPath.reset()
        auxPath.moveTo(mx, my - 6.2f * s)
        auxPath.lineTo(mx + 3.6f * s, my)
        auxPath.lineTo(mx, my + 6.2f * s)
        auxPath.lineTo(mx - 3.6f * s, my)
        auxPath.close()
        drawPath(auxPath, color = accent)
        drawCircle(color = Color.White, radius = 1.6f * s, center = Offset(mx - 1f * s, my - 2f * s))
    }
}

private fun DrawScope.drawCatMouthAndWhiskers(
    path: Path,
    hx: Float,
    hy: Float,
    layout: CatStageLayout,
    s: Float,
    yawnOpenness: Float,
    sniffPulse: Float = 0f
) {
    val hh = layout.headRy * s
    val ny = hy + hh * 0.29f - sniffPulse * 2.0f * s

    drawAnatomicalSnoutMuzzle(
        path = path,
        hx = hx,
        ny = ny,
        s = s,
        bridgeHighlight = CatCoatColors.warmHighlight,
        muzzleLight = CatCoatColors.creamLight,
        muzzleShade = CatCoatColors.creamShadow,
        lipColor = Color(0xFF5A2A1D),
        yawnOpenness = yawnOpenness,
        whiskerAlpha = 0.82f,
        muzzleWidthDp = 14.5f,
        sniffPulse = sniffPulse
    )

    // Wet sculpted pink feline rhinarium (nose) above muzzle cleft
    drawUE5WetNose(
        path = path,
        nx = hx,
        ny = ny,
        halfW = 4.6f * s * (1f + sniffPulse * 0.08f),
        height = 5.2f * s,
        s = s,
        topColor = CatCoatColors.noseTop,
        midColor = CatCoatColors.noseMid,
        shadowColor = CatCoatColors.noseShadow
    )
}
