package com.evorez.executing.ui.rewards

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.ui.theme.ExecutingColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal const val PET_MESH_COLS = 16
internal const val PET_MESH_ROWS = 18
internal const val PET_MESH_VERTEX_COUNT = (PET_MESH_COLS + 1) * (PET_MESH_ROWS + 1)

internal data class PetRigSample(
    val timeSec: Float = 0f,
    val breathPhase: Float = 0f,
    val chestLiftDp: Float = 0f,
    val weightShiftX: Float = 0f,
    val tailSwayDeg: Float = 0f,
    val tailTipLagDeg: Float = 0f,
    val leftEarTwitchDeg: Float = 0f,
    val rightEarTwitchDeg: Float = 0f,
    val earRelaxDeg: Float = 0f,
    val eyeOpenness: Float = 1f,
    val happyEyesMix: Float = 0f,
    val sleepyMix: Float = 0f,
    val curlSleepMix: Float = 0f,
    val yawnOpenness: Float = 0f,
    val stretchMix: Float = 0f,
    val pawLickMix: Float = 0f,
    val lookOffset: Offset = Offset.Zero,
    val headLeanDeg: Float = 0f,
    val headBobDp: Float = 0f,
    val hopOffsetDp: Float = 0f,
    val hopSquashX: Float = 1f,
    val hopSquashY: Float = 1f,
    val danceSwayX: Float = 0f,
    val purrJitter: Float = 0f,
    val featherRuffleMix: Float = 0f,
    val wingTakeOffMix: Float = 0f,
    val walkMix: Float = 0f,
    val howlMix: Float = 0f,
    val animState: PetAnimState = PetAnimState.IDLE,
    val evolveProgress: Float = 0f
)

private fun PetAnimationController?.toRigSample(): PetRigSample = if (this == null) {
    PetRigSample()
} else {
    PetRigSample(
        timeSec = timeSec,
        breathPhase = breathPhase,
        chestLiftDp = chestLiftDp,
        weightShiftX = weightShiftX,
        tailSwayDeg = tailSwayDeg,
        tailTipLagDeg = tailTipLagDeg,
        leftEarTwitchDeg = leftEarTwitchDeg,
        rightEarTwitchDeg = rightEarTwitchDeg,
        earRelaxDeg = earRelaxDeg,
        eyeOpenness = eyeOpenness,
        happyEyesMix = happyEyesMix,
        sleepyMix = sleepyMix,
        curlSleepMix = curlSleepMix,
        yawnOpenness = yawnOpenness,
        stretchMix = stretchMix,
        pawLickMix = pawLickMix,
        lookOffset = lookOffset,
        headLeanDeg = headLeanDeg,
        headBobDp = headBobDp,
        hopOffsetDp = hopOffsetDp,
        hopSquashX = hopSquashX,
        hopSquashY = hopSquashY,
        danceSwayX = danceSwayX,
        purrJitter = purrJitter,
        featherRuffleMix = featherRuffleMix,
        wingTakeOffMix = wingTakeOffMix,
        walkMix = walkMix,
        howlMix = howlMix,
        animState = animState,
        evolveProgress = evolveProgress
    )
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val span = edge1 - edge0
    if (abs(span) < 1e-5f) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / span).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Computes anatomical vertex displacements for [spec] given [rig] into [outVerts].
 * Keeping this pure lets unit tests verify paw anchoring, breathing, ear twitching,
 * tail wave propagation, head tracking, and stretching directly.
 */
internal fun computePetSkeletalMesh(
    spec: PetStageVisualSpec,
    rig: PetRigSample,
    drawLeft: Float,
    drawTop: Float,
    drawW: Float,
    drawH: Float,
    density: Float,
    outVerts: FloatArray
) {
    val breathNorm = (rig.breathPhase + 0.85f) * 0.5f // ~0..1
    val sleepFactor = max(rig.sleepyMix * 0.55f, rig.curlSleepMix)
    val headShiftX = rig.lookOffset.x * 0.026f + rig.weightShiftX * 0.0025f
    val headShiftY = rig.lookOffset.y * 0.018f + rig.headBobDp * 0.0022f + sleepFactor * 0.042f + rig.stretchMix * 0.032f - rig.howlMix * 0.028f
    val headAngleRad = (rig.headLeanDeg + sleepFactor * 5.5f) * (PI.toFloat() / 180f)
    val cosH = cos(headAngleRad)
    val sinH = sin(headAngleRad)

    val groundPxY = drawTop + drawH * spec.pawBaselineY
    val groundPxX = drawLeft + drawW * 0.5f + rig.danceSwayX * density * 0.55f
    val wingRig = spec.wingRig
    val airborneHoverNorm = if (wingRig != null && (wingRig.isAirborneHover || rig.wingTakeOffMix > 0.02f)) {
        val hoverCycle = sin(rig.timeSec * (wingRig.flapFrequencyHz * 2f * PI.toFloat()) - 0.55f) * 0.016f
        val takeOffLift = rig.wingTakeOffMix * (0.028f + sin(rig.timeSec * 14f) * 0.008f)
        if (wingRig.isAirborneHover) hoverCycle - takeOffLift * 0.6f else -takeOffLift
    } else 0f
    val hopPx = rig.hopOffsetDp * density * 0.65f + airborneHoverNorm * drawH

    val tailRect = spec.tailRig.region
    val tailPivot = spec.tailRig.pivot
    val tailSpanY = max(0.08f, tailPivot.y - tailRect.top)
    val tailSpanX = max(0.08f, if (spec.tailRig.tipOnRight) tailRect.right - tailPivot.x else tailPivot.x - tailRect.left)

    // Precompute independent left & right articulated wing angles (shoulder + primary feather tip flex)
    val leftWingDeg: Float
    val rightWingDeg: Float
    if (wingRig != null) {
        val baseFreqRad = wingRig.flapFrequencyHz * 2f * PI.toFloat()
        val takeOffBeat = rig.wingTakeOffMix * sin(rig.timeSec * 16.5f) * (wingRig.flapAmplitudeDeg * 1.45f)
        val idleScale = if (wingRig.isAirborneHover) 1f else 0.48f
        leftWingDeg = sin(rig.timeSec * baseFreqRad) * wingRig.flapAmplitudeDeg * idleScale + takeOffBeat
        rightWingDeg = -(sin(rig.timeSec * baseFreqRad + 0.16f) * wingRig.flapAmplitudeDeg * idleScale + takeOffBeat * 0.94f)
    } else {
        leftWingDeg = 0f
        rightWingDeg = 0f
    }

    var idx = 0
    for (row in 0..PET_MESH_ROWS) {
        val ny = row.toFloat() / PET_MESH_ROWS.toFloat()
        for (col in 0..PET_MESH_COLS) {
            val nx = col.toFloat() / PET_MESH_COLS.toFloat()

            // Anchor paws/talons firmly when perched; release anchor smoothly during airborne hover / take-off
            val anchorStrength = if (wingRig != null && (wingRig.isAirborneHover || rig.wingTakeOffMix > 0.25f)) {
                (1f - rig.wingTakeOffMix).coerceIn(0f, if (wingRig.isAirborneHover) 0f else 1f)
            } else 1f
            val groundAnchor = 1f - smoothstep(spec.pawBaselineY - 0.12f, spec.pawBaselineY - 0.02f, ny) * anchorStrength

            var dx = 0f
            var dy = 0f

            // 1. Breathing chest & ribcage expansion
            val cDistX = (nx - spec.chestCenter.x) / 0.24f
            val cDistY = (ny - spec.chestCenter.y) / 0.20f
            val chestWeight = exp(-(cDistX * cDistX + cDistY * cDistY) * 1.45f) * groundAnchor
            dx += (nx - spec.chestCenter.x) * breathNorm * 0.052f * chestWeight
            dy += (-breathNorm * 0.015f + rig.purrJitter * 0.0022f) * chestWeight

            // Subtle torso weight shift
            val torsoWeight = smoothstep(spec.neckY - 0.04f, spec.neckY + 0.14f, ny) * groundAnchor
            dx += rig.weightShiftX * 0.0022f * torsoWeight

            // 2. Stretch deformation: shoulders & chest dip forward/wide while paws stay planted
            if (rig.stretchMix > 0.001f) {
                val upperTorso = smoothstep(spec.neckY - 0.10f, spec.chestCenter.y, ny) * groundAnchor
                dy += rig.stretchMix * 0.052f * upperTorso
                dx += (nx - spec.chestCenter.x) * rig.stretchMix * 0.055f * torsoWeight
            }

            // 3. Head tracking, lean, sleep droop, and subtle yawn jaw drop
            val headMask = smoothstep(spec.neckY + 0.06f, spec.neckY - 0.13f, ny) *
                (1f - smoothstep(0.66f, 0.78f, abs(nx - spec.headCenter.x) / 0.30f))
            if (headMask > 0.001f) {
                val relX = nx - spec.headCenter.x
                val relY = ny - spec.headCenter.y
                val rotX = relX * cosH - relY * sinH - relX
                val rotY = relX * sinH + relY * cosH - relY
                dx += (rotX + headShiftX) * headMask
                dy += (rotY + headShiftY) * headMask

                // Yawn lower-muzzle extension
                if (rig.yawnOpenness > 0.001f) {
                    val jawDist = hypot((nx - spec.headCenter.x) / 0.09f, (ny - (spec.headCenter.y + 0.08f)) / 0.07f)
                    val jawW = exp(-jawDist * jawDist * 1.6f)
                    dy += rig.yawnOpenness * 0.022f * jawW
                }
            }

            // 4. Independent left/right ear twitching & sleepy ear relax
            val lEarDist = hypot((nx - spec.leftEarTip.x) / 0.11f, (ny - spec.leftEarTip.y) / 0.12f)
            val rEarDist = hypot((nx - spec.rightEarTip.x) / 0.11f, (ny - spec.rightEarTip.y) / 0.12f)
            val lEarW = exp(-lEarDist * lEarDist * 1.75f)
            val rEarW = exp(-rEarDist * rEarDist * 1.75f)
            dx += (rig.leftEarTwitchDeg * 0.0022f - (rig.earRelaxDeg + sleepFactor * 7f) * 0.0016f) * lEarW
            dy += (abs(rig.leftEarTwitchDeg) * 0.0018f + (rig.earRelaxDeg + sleepFactor * 7f) * 0.0024f) * lEarW
            dx += (rig.rightEarTwitchDeg * 0.0022f + (rig.earRelaxDeg + sleepFactor * 7f) * 0.0016f) * rEarW
            dy += (abs(rig.rightEarTwitchDeg) * 0.0018f + (rig.earRelaxDeg + sleepFactor * 7f) * 0.0024f) * rEarW

            // 5. Natural tail movement (travelling wave along tail region)
            val tailMaskX = smoothstep(tailRect.left - 0.04f, tailRect.left + 0.04f, nx) *
                (1f - smoothstep(tailRect.right - 0.04f, tailRect.right + 0.05f, nx))
            val tailMaskY = smoothstep(tailRect.top - 0.05f, tailRect.top + 0.04f, ny) *
                (1f - smoothstep(tailRect.bottom - 0.04f, tailRect.bottom + 0.05f, ny))
            val tailMask = tailMaskX * tailMaskY
            if (tailMask > 0.001f) {
                val progY = ((tailPivot.y - ny) / tailSpanY).coerceIn(0f, 1f)
                val progX = (abs(nx - tailPivot.x) / tailSpanX).coerceIn(0f, 1f)
                val tailProg = max(progY, progX)
                val wave = rig.tailSwayDeg * 0.0025f * tailProg + rig.tailTipLagDeg * 0.0024f * tailProg * tailProg
                val perkY = -abs(rig.tailSwayDeg) * 0.0008f * tailProg
                dx += wave * tailMask
                dy += perkY * tailMask
            }

            // 6. Independent articulated wing movements & feather ruffling (Phoenix / winged companions)
            if (wingRig != null) {
                val lRect = wingRig.leftRegion
                val lMask = smoothstep(lRect.left - 0.04f, lRect.left + 0.04f, nx) *
                    (1f - smoothstep(lRect.right - 0.03f, lRect.right + 0.04f, nx)) *
                    smoothstep(lRect.top - 0.04f, lRect.top + 0.04f, ny) *
                    (1f - smoothstep(lRect.bottom - 0.04f, lRect.bottom + 0.04f, ny))
                if (lMask > 0.001f) {
                    val rx = nx - wingRig.leftPivot.x
                    val ry = ny - wingRig.leftPivot.y
                    val spanDist = hypot(rx, ry).coerceIn(0f, 0.65f)
                    val tipLag = (spanDist / 0.45f).coerceIn(0f, 1.3f)
                    val ang = leftWingDeg * (0.65f + 0.45f * tipLag) * (PI.toFloat() / 180f)
                    val cW = cos(ang); val sW = sin(ang)
                    dx += (rx * cW - ry * sW - rx) * lMask
                    dy += (rx * sW + ry * cW - ry) * lMask
                    if (rig.featherRuffleMix > 0.01f) {
                        val ruffle = sin(rig.timeSec * 28f + nx * 24f + ny * 18f) * 0.009f * rig.featherRuffleMix
                        dx += ruffle * lMask
                        dy += ruffle * 0.7f * lMask
                    }
                }

                val rRect = wingRig.rightRegion
                val rPivot = wingRig.rightPivot
                if (rRect != null && rPivot != null) {
                    val rMask = smoothstep(rRect.left - 0.04f, rRect.left + 0.03f, nx) *
                        (1f - smoothstep(rRect.right - 0.04f, rRect.right + 0.04f, nx)) *
                        smoothstep(rRect.top - 0.04f, rRect.top + 0.04f, ny) *
                        (1f - smoothstep(rRect.bottom - 0.04f, rRect.bottom + 0.04f, ny))
                    if (rMask > 0.001f) {
                        val rx = nx - rPivot.x
                        val ry = ny - rPivot.y
                        val spanDist = hypot(rx, ry).coerceIn(0f, 0.65f)
                        val tipLag = (spanDist / 0.45f).coerceIn(0f, 1.3f)
                        val ang = rightWingDeg * (0.65f + 0.45f * tipLag) * (PI.toFloat() / 180f)
                        val cW = cos(ang); val sW = sin(ang)
                        dx += (rx * cW - ry * sW - rx) * rMask
                        dy += (rx * sW + ry * cW - ry) * rMask
                        if (rig.featherRuffleMix > 0.01f) {
                            val ruffle = sin(rig.timeSec * 26f + nx * 22f - ny * 16f) * 0.009f * rig.featherRuffleMix
                            dx += ruffle * rMask
                            dy += ruffle * 0.7f * rMask
                        }
                    }
                }

                // Chest & crest feather ruffling ripple
                if (rig.featherRuffleMix > 0.01f) {
                    val bodyRuffle = sin(rig.timeSec * 24f + ny * 26f) * 0.0055f * rig.featherRuffleMix * (chestWeight + headMask * 0.6f)
                    dx += bodyRuffle
                }
            }

            // 7. Quadruped walking leg stride (diagonal pair cadence for standing wolves)
            if (rig.walkMix > 0.01f && spec.supportsQuadrupedWalk) {
                val legWeight = smoothstep(spec.chestCenter.y + 0.05f, spec.pawBaselineY - 0.04f, ny)
                if (legWeight > 0.001f) {
                    val frontBackSplit = if (nx < spec.chestCenter.x + 0.14f) 1f else -1f
                    val leftRightPhase = if ((nx < spec.chestCenter.x) || (nx in (spec.chestCenter.x + 0.14f)..(spec.chestCenter.x + 0.28f))) 0f else PI.toFloat()
                    val stride = sin(rig.timeSec * 8.8f + leftRightPhase) * rig.walkMix * legWeight
                    val lift = max(0f, cos(rig.timeSec * 8.8f + leftRightPhase)) * rig.walkMix * legWeight
                    dx += stride * 0.022f * frontBackSplit
                    dy -= lift * 0.024f
                }
            }

            // Convert to destination pixel space with squash/stretch & hop around paw baseline
            val rawPxX = drawLeft + (nx + dx) * drawW
            val rawPxY = drawTop + (ny + dy) * drawH
            val finalX = groundPxX + (rawPxX - groundPxX) * rig.hopSquashX
            val finalY = groundPxY + (rawPxY - groundPxY) * rig.hopSquashY + hopPx

            outVerts[idx++] = finalX
            outVerts[idx++] = finalY
        }
    }
}

/**
 * Computes transformed eye center in canvas pixel coordinates so eyelid overlays stay
 * locked onto the cat's head across breathing, head tracking, stretching, and sleeping.
 */
private fun transformFacePoint(
    normPt: Offset,
    spec: PetStageVisualSpec,
    rig: PetRigSample,
    drawLeft: Float,
    drawTop: Float,
    drawW: Float,
    drawH: Float,
    density: Float
): Offset {
    val sleepFactor = max(rig.sleepyMix * 0.55f, rig.curlSleepMix)
    val headShiftX = rig.lookOffset.x * 0.026f + rig.weightShiftX * 0.0025f
    val headShiftY = rig.lookOffset.y * 0.018f + rig.headBobDp * 0.0022f + sleepFactor * 0.042f + rig.stretchMix * 0.032f - rig.howlMix * 0.028f
    val headAngleRad = (rig.headLeanDeg + sleepFactor * 5.5f) * (PI.toFloat() / 180f)
    val cosH = cos(headAngleRad)
    val sinH = sin(headAngleRad)

    val relX = normPt.x - spec.headCenter.x
    val relY = normPt.y - spec.headCenter.y
    val dx = relX * cosH - relY * sinH - relX + headShiftX
    val dy = relX * sinH + relY * cosH - relY + headShiftY

    val groundPxY = drawTop + drawH * spec.pawBaselineY
    val groundPxX = drawLeft + drawW * 0.5f + rig.danceSwayX * density * 0.55f
    val wingRig = spec.wingRig
    val airborneHoverNorm = if (wingRig != null && (wingRig.isAirborneHover || rig.wingTakeOffMix > 0.02f)) {
        val hoverCycle = sin(rig.timeSec * (wingRig.flapFrequencyHz * 2f * PI.toFloat()) - 0.55f) * 0.016f
        val takeOffLift = rig.wingTakeOffMix * (0.028f + sin(rig.timeSec * 14f) * 0.008f)
        if (wingRig.isAirborneHover) hoverCycle - takeOffLift * 0.6f else -takeOffLift
    } else 0f
    val hopPx = rig.hopOffsetDp * density * 0.65f + airborneHoverNorm * drawH
    val rawPxX = drawLeft + (normPt.x + dx) * drawW
    val rawPxY = drawTop + (normPt.y + dy) * drawH
    return Offset(
        groundPxX + (rawPxX - groundPxX) * rig.hopSquashX,
        groundPxY + (rawPxY - groundPxY) * rig.hopSquashY + hopPx
    )
}

@Composable
fun PetPhotorealisticRenderer(
    spec: PetStageVisualSpec,
    colors: ExecutingColors,
    auraLevel: Float,
    activeAccessories: Set<PetAccessoryId>,
    controller: PetAnimationController? = null,
    silhouetteMode: Boolean = false,
    interactive: Boolean = false,
    orbitYawDeg: Float = 0f,
    orbitPitchDeg: Float = 0f,
    zoomScale: Float = 1f,
    lightingBoost: Float = 1f,
    onTapPet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density

    val bitmap = remember(spec.spriteRes) {
        BitmapFactory.decodeResource(context.resources, spec.spriteRes)
    }

    val meshVerts = remember { FloatArray(PET_MESH_VERTEX_COUNT * 2) }
    val bitmapPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    }
    val rearColorFilter = remember(spec.rearCoatColor) {
        // Rear turntable hemisphere coat shading (avoids showing inverted front face when rotated 90°..270°)
        val r = spec.rearCoatColor.red
        val g = spec.rearCoatColor.green
        val b = spec.rearCoatColor.blue
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    r * 0.36f, r * 0.36f, r * 0.24f, 0f, r * 38f,
                    g * 0.36f, g * 0.36f, g * 0.24f, 0f, g * 28f,
                    b * 0.36f, b * 0.36f, b * 0.24f, 0f, b * 24f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    val silhouetteFilter = remember(colors.surfaceMuted) {
        val c = colors.surfaceMuted
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0f, 0f, 0f, 0f, c.red * 255f,
                    0f, 0f, 0f, 0f, c.green * 255f,
                    0f, 0f, 0f, 0f, c.blue * 255f,
                    0f, 0f, 0f, 0.72f, 0f
                )
            )
        )
    }
    val auxPath = remember { Path() }

    val wrappedYaw = ((orbitYawDeg % 360f) + 360f) % 360f
    val yawRad = wrappedYaw * (PI.toFloat() / 180f)
    val cosYaw = cos(yawRad)
    val sinYaw = sin(yawRad)
    val isRearHemisphere = cosYaw < 0f
    // Edge-on foreshortening guard so the 2.5D card never collapses completely to a 0px sliver at 90°/270°
    val effectiveYaw = if (abs(cosYaw) < 0.16f) {
        val edgeSign = if (sinYaw >= 0f) 1f else -1f
        if (cosYaw >= 0f) 80.5f * edgeSign else 99.5f * edgeSign
    } else {
        wrappedYaw
    }

    val gestureMod = modifier.petInteractiveGestures(
        interactive = interactive,
        controller = controller,
        onTapPet = onTapPet
    )

    Box(modifier = gestureMod) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    rotationY = effectiveYaw
                    rotationX = orbitPitchDeg.coerceIn(-24f, 24f)
                    cameraDistance = 16f * density
                }
        ) {
            if (bitmap == null || size.width <= 1f || size.height <= 1f) return@Canvas

            val rig = controller.toRigSample()
            val w = size.width
            val h = size.height

            // Preserve bitmap aspect ratio centered in canvas
            val bmpRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
            val canvasRatio = w / h
            val drawW: Float
            val drawH: Float
            if (canvasRatio > bmpRatio) {
                drawH = h * 0.96f
                drawW = drawH * bmpRatio
            } else {
                drawW = w * 0.96f
                drawH = drawW / bmpRatio
            }
            val drawLeft = (w - drawW) * 0.5f
            val drawTop = (h - drawH) * 0.5f

            val evolveP = if (rig.animState == PetAnimState.EVOLVE) rig.evolveProgress else -1f
            val evolveScale = if (evolveP >= 0f) {
                val burst = sin(evolveP * PI.toFloat())
                1f + burst * 0.08f
            } else 1f
            val evolveAlpha = if (evolveP >= 0f) {
                when {
                    evolveP < 0.42f -> 1f - evolveP * 0.65f
                    evolveP < 0.58f -> 0.58f
                    else -> (0.58f + (evolveP - 0.58f) * 1.0f).coerceAtMost(1f)
                }
            } else 1f

            // 1. Soft studio ambient occlusion contact shadow under paws (shifts slightly with orbit light)
            val groundY = drawTop + drawH * spec.pawBaselineY + rig.hopOffsetDp * density * 0.65f * 0.25f
            val shadowCenterX = drawLeft + drawW * 0.5f + rig.danceSwayX * density * 0.55f - sinYaw * drawW * 0.05f
            val shadowRx = drawW * (if (spec.stage == PetStage.LEGENDARY) 0.38f else 0.27f) / max(1f, 1f + (-rig.hopOffsetDp * 0.015f))
            val shadowAlpha = (if (colors.isDark) 0.48f else 0.22f) * (1f - (-rig.hopOffsetDp / 40f).coerceIn(0f, 0.5f))
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent),
                    center = Offset(shadowCenterX, groundY),
                    radius = shadowRx
                ),
                topLeft = Offset(shadowCenterX - shadowRx, groundY - shadowRx * 0.14f),
                size = Size(shadowRx * 2f, shadowRx * 0.28f)
            )

            // 2. Cinematic golden halo / aura & evolution prism behind character
            val happyBoost = when (rig.animState) {
                PetAnimState.TASK_DONE, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM -> 1f
                PetAnimState.STROKE, PetAnimState.TAP -> 0.55f
                else -> 0f
            }
            val totalGlow = ((auraLevel * 0.22f + happyBoost * 0.55f) * spec.goldenLightingBoost * lightingBoost).coerceIn(0f, 1.1f)
            if (totalGlow > 0.05f || evolveP >= 0f) {
                val auraCenter = Offset(drawLeft + drawW * 0.5f, drawTop + drawH * 0.52f)
                val auraR = max(drawW, drawH) * (0.48f + (if (evolveP >= 0f) sin(evolveP * PI.toFloat()) * 0.24f else 0f))
                val auraAlpha = if (evolveP >= 0f) 0.55f * sin(evolveP * PI.toFloat()) else totalGlow * 0.26f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFD670).copy(alpha = auraAlpha),
                            Color(0xFFF59E0B).copy(alpha = auraAlpha * 0.4f),
                            Color.Transparent
                        ),
                        center = auraCenter,
                        radius = auraR
                    ),
                    radius = auraR,
                    center = auraCenter
                )
            }

            // 3. Skeletal-mesh deformed photorealistic sprite
            computePetSkeletalMesh(
                spec = spec,
                rig = rig,
                drawLeft = drawLeft,
                drawTop = drawTop,
                drawW = drawW,
                drawH = drawH,
                density = density,
                outVerts = meshVerts
            )

            withTransform({
                if (evolveScale != 1f) {
                    scale(evolveScale, evolveScale, pivot = Offset(drawLeft + drawW * 0.5f, groundY))
                }
            }) {
                bitmapPaint.reset()
                bitmapPaint.isAntiAlias = true
                bitmapPaint.isFilterBitmap = true
                val sleepDim = max(rig.sleepyMix * 0.14f, rig.curlSleepMix * 0.20f)
                bitmapPaint.alpha = (evolveAlpha * 255f).toInt().coerceIn(0, 255)
                bitmapPaint.colorFilter = when {
                    silhouetteMode -> silhouetteFilter
                    isRearHemisphere -> rearColorFilter
                    sleepDim > 0.01f -> {
                        val k = 1f - sleepDim
                        ColorMatrixColorFilter(
                            ColorMatrix(
                                floatArrayOf(
                                    k, 0f, 0f, 0f, 0f,
                                    0f, k, 0f, 0f, 0f,
                                    0f, 0f, k + sleepDim * 0.25f, 0f, 0f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                        )
                    }
                    else -> null
                }

                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawBitmapMesh(
                        bitmap,
                        PET_MESH_COLS,
                        PET_MESH_ROWS,
                        meshVerts,
                        0,
                        null,
                        0,
                        bitmapPaint
                    )
                }

                // 4. Eyelids, blinking, happy eye curves, and live gaze catchlight (front hemisphere only)
                if (!silhouetteMode && !isRearHemisphere) {
                    drawCatEyelidsAndCatchlights(
                        spec = spec,
                        rig = rig,
                        drawLeft = drawLeft,
                        drawTop = drawTop,
                        drawW = drawW,
                        drawH = drawH,
                        density = density,
                        auxPath = auxPath
                    )

                    // Optional subtle unlocked milestone accessories (never forehead markings)
                    drawUnlockedAccessoriesOverlay(
                        spec = spec,
                        rig = rig,
                        activeAccessories = activeAccessories,
                        drawLeft = drawLeft,
                        drawTop = drawTop,
                        drawW = drawW,
                        drawH = drawH,
                        density = density,
                        auxPath = auxPath
                    )
                }

                // 5. Dynamic directional natural lighting + golden rim highlight responding to 360° orbit
                if (!silhouetteMode) {
                    val lightX = drawLeft + drawW * (0.5f + sinYaw * 0.32f)
                    val lightY = drawTop + drawH * (0.28f - (orbitPitchDeg / 24f) * 0.14f)
                    val lightAlpha = ((0.12f * spec.goldenLightingBoost * lightingBoost) + (if (isRearHemisphere) 0.10f else 0f)).coerceIn(0f, 0.34f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFDF8E).copy(alpha = lightAlpha),
                                Color.Transparent
                            ),
                            center = Offset(lightX, lightY),
                            radius = drawW * 0.56f
                        ),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH * 0.85f),
                        blendMode = BlendMode.Screen
                    )
                }

                // 6. Animated Phoenix fire wisps & rising glowing embers
                if (spec.fireEmbersIntensity > 0.05f && !silhouetteMode) {
                    val fireBoost = spec.fireEmbersIntensity * (1f + rig.wingTakeOffMix * 0.65f + happyBoost * 0.55f)
                    drawPhoenixFireAndEmbers(
                        center = Offset(drawLeft + drawW * 0.5f, drawTop + drawH * 0.55f),
                        drawW = drawW,
                        drawH = drawH,
                        timeSec = rig.timeSec,
                        intensity = fireBoost
                    )
                }

                // 6b. Subtle Lavender energy wisps & howling breath aura (Wolf Legendary / Howl)
                if ((spec.lavenderEnergyIntensity > 0.05f || rig.howlMix > 0.12f) && !silhouetteMode) {
                    val headPx = transformFacePoint(spec.headCenter, spec, rig, drawLeft, drawTop, drawW, drawH, density)
                    drawWolfLavenderEnergy(
                        maneCenter = Offset(drawLeft + drawW * spec.chestCenter.x, drawTop + drawH * (spec.chestCenter.y - 0.06f)),
                        tailCenter = Offset(drawLeft + drawW * spec.tailRig.pivot.x, drawTop + drawH * (spec.tailRig.pivot.y + 0.12f)),
                        snoutCenter = Offset(headPx.x + drawW * 0.06f, headPx.y - drawH * 0.02f),
                        drawW = drawW,
                        drawH = drawH,
                        timeSec = rig.timeSec,
                        energyIntensity = spec.lavenderEnergyIntensity * (1f + happyBoost * 0.4f + rig.howlMix * 0.45f),
                        howlMix = rig.howlMix,
                        auxPath = auxPath
                    )
                }

                // 7. Happy task-completion golden sparkles
                if (happyBoost > 0.3f && !silhouetteMode) {
                    drawGoldenSparkles(
                        center = Offset(drawLeft + drawW * 0.5f, drawTop + drawH * 0.42f),
                        radius = drawW * 0.44f,
                        timeSec = rig.timeSec,
                        intensity = happyBoost
                    )
                }

                // 7. Sleeping floating 'zZz' motes
                val sleepIntensity = max(rig.curlSleepMix, rig.sleepyMix * 0.65f)
                if (sleepIntensity > 0.35f && !silhouetteMode && !isRearHemisphere) {
                    drawSleepMotes(
                        origin = transformFacePoint(
                            normPt = Offset(spec.headCenter.x + 0.14f, spec.headCenter.y - 0.14f),
                            spec = spec,
                            rig = rig,
                            drawLeft = drawLeft,
                            drawTop = drawTop,
                            drawW = drawW,
                            drawH = drawH,
                            density = density
                        ),
                        timeSec = rig.timeSec,
                        alpha = sleepIntensity * 0.78f,
                        scale = drawW * 0.032f
                    )
                }

                // 8. Cinematic evolution beam & rising prism motes
                if (evolveP >= 0f && !silhouetteMode) {
                    drawEvolutionCinematicFx(
                        center = Offset(drawLeft + drawW * 0.5f, drawTop + drawH * 0.50f),
                        width = drawW,
                        height = drawH,
                        progress = evolveP
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCatEyelidsAndCatchlights(
    spec: PetStageVisualSpec,
    rig: PetRigSample,
    drawLeft: Float,
    drawTop: Float,
    drawW: Float,
    drawH: Float,
    density: Float,
    auxPath: Path
) {
    val leftEyePx = transformFacePoint(spec.leftEye, spec, rig, drawLeft, drawTop, drawW, drawH, density)
    val rightEyePx = spec.rightEye?.let { transformFacePoint(it, spec, rig, drawLeft, drawTop, drawW, drawH, density) }
    val rx = drawW * spec.eyeRadiusX
    val ry = drawH * spec.eyeRadiusY

    val aperture = rig.eyeOpenness.coerceIn(0f, 1f)
    val closedAmount = 1f - aperture
    val lashColor = Color(0xFF4F2810)
    val lidTopCol = spec.eyelidFurColor
    val lidBotCol = spec.eyelidFurColor.copy(
        red = (spec.eyelidFurColor.red * 0.86f).coerceIn(0f, 1f),
        green = (spec.eyelidFurColor.green * 0.84f).coerceIn(0f, 1f),
        blue = (spec.eyelidFurColor.blue * 0.82f).coerceIn(0f, 1f)
    )

    for (eyeCenter in listOfNotNull(leftEyePx, rightEyePx)) {
        // Subtle live catchlight dot that tracks lookOffset when eye is open
        if (aperture > 0.38f && rig.happyEyesMix < 0.5f) {
            val glintOffset = Offset(
                rx * 0.22f + rig.lookOffset.x * rx * 0.16f,
                -ry * 0.20f + rig.lookOffset.y * ry * 0.14f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.42f * aperture),
                radius = max(1.1f, rx * 0.13f),
                center = eyeCenter + glintOffset
            )
        }

        // Eyelid closure overlay matched to fur color around the eye
        if (closedAmount > 0.03f) {
            val coverTopY = eyeCenter.y - ry * 1.15f
            val coverBotY = coverTopY + (ry * 2.30f) * closedAmount.coerceIn(0f, 1f)
            auxPath.reset()
            auxPath.moveTo(eyeCenter.x - rx * 1.18f, coverTopY)
            auxPath.quadraticTo(eyeCenter.x, coverTopY - ry * 0.35f, eyeCenter.x + rx * 1.18f, coverTopY)
            auxPath.lineTo(eyeCenter.x + rx * 1.12f, coverBotY)
            auxPath.quadraticTo(
                eyeCenter.x,
                coverBotY + (if (rig.happyEyesMix > 0.3f) -ry * 0.35f else ry * 0.25f),
                eyeCenter.x - rx * 1.12f,
                coverBotY
            )
            auxPath.close()

            drawPath(
                auxPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lidTopCol, lidBotCol),
                    startY = coverTopY,
                    endY = coverBotY
                )
            )

            // Crisp natural upper lash line along closing eyelid edge
            auxPath.reset()
            auxPath.moveTo(eyeCenter.x - rx * 1.05f, coverBotY)
            val arcSag = if (rig.happyEyesMix > 0.35f) -ry * 0.42f else ry * 0.24f
            auxPath.quadraticTo(eyeCenter.x, coverBotY + arcSag, eyeCenter.x + rx * 1.05f, coverBotY)
            drawPath(
                auxPath,
                color = lashColor.copy(alpha = (0.45f + closedAmount * 0.45f).coerceIn(0f, 0.90f)),
                style = Stroke(width = max(1.4f, rx * 0.15f), cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawUnlockedAccessoriesOverlay(
    spec: PetStageVisualSpec,
    rig: PetRigSample,
    activeAccessories: Set<PetAccessoryId>,
    drawLeft: Float,
    drawTop: Float,
    drawW: Float,
    drawH: Float,
    density: Float,
    auxPath: Path
) {
    if (activeAccessories.isEmpty()) return
    val headPx = transformFacePoint(spec.headCenter, spec, rig, drawLeft, drawTop, drawW, drawH, density)
    val neckPx = transformFacePoint(Offset(spec.headCenter.x, spec.neckY), spec, rig, drawLeft, drawTop, drawW, drawH, density)

    // Celestial Halo floats gently above the ears (never touching the forehead)
    if (PetAccessoryId.HALO in activeAccessories) {
        val haloCenter = Offset(headPx.x, drawTop + drawH * (spec.leftEarTip.y - 0.055f))
        val haloRx = drawW * 0.12f
        val haloRy = drawH * 0.024f
        drawOval(
            brush = Brush.linearGradient(listOf(Color(0xFFFFF3B0), Color(0xFFF59E0B))),
            topLeft = Offset(haloCenter.x - haloRx, haloCenter.y - haloRy),
            size = Size(haloRx * 2f, haloRy * 2f),
            style = Stroke(width = max(2f, drawW * 0.008f))
        )
    }

    // Golden Bell / Collar rests cleanly at the neck ruff (only for non-caped stages so it never clashes with Legendary cape)
    if ((PetAccessoryId.BELL in activeAccessories || PetAccessoryId.GOLDEN_COLLAR in activeAccessories) &&
        spec.stage != PetStage.LEGENDARY
    ) {
        val bellY = neckPx.y + drawH * 0.025f
        val collarHalfW = drawW * 0.105f
        auxPath.reset()
        auxPath.moveTo(neckPx.x - collarHalfW, bellY - drawH * 0.014f)
        auxPath.quadraticTo(neckPx.x, bellY + drawH * 0.018f, neckPx.x + collarHalfW, bellY - drawH * 0.014f)
        drawPath(
            auxPath,
            color = Color(0xFFD97706),
            style = Stroke(width = max(2.2f, drawW * 0.011f), cap = StrokeCap.Round)
        )
        if (PetAccessoryId.BELL in activeAccessories) {
            val r = max(3.5f, drawW * 0.019f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFF1A8), Color(0xFFD97706))),
                radius = r,
                center = Offset(neckPx.x, bellY + drawH * 0.016f)
            )
        }
    }
}

private fun DrawScope.drawGoldenSparkles(
    center: Offset,
    radius: Float,
    timeSec: Float,
    intensity: Float
) {
    val count = 7
    for (i in 0 until count) {
        val phase = (timeSec * 1.15f + i * 0.37f) % 1f
        val angle = i * (2f * PI.toFloat() / count) + timeSec * 0.45f
        val dist = radius * (0.45f + phase * 0.55f)
        val pos = Offset(
            center.x + cos(angle) * dist,
            center.y + sin(angle) * dist * 0.72f - phase * radius * 0.18f
        )
        val alpha = sin(phase * PI.toFloat()) * intensity * 0.85f
        val r = (3.0f + (i % 3) * 1.4f) * (radius / 120f).coerceIn(0.45f, 1.4f)
        drawCircle(
            color = Color(0xFFFFE58F).copy(alpha = alpha),
            radius = r,
            center = pos
        )
    }
}

private fun DrawScope.drawSleepMotes(
    origin: Offset,
    timeSec: Float,
    alpha: Float,
    scale: Float
) {
    if (scale < 1.8f) return
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFEBD9FF).copy(alpha = alpha).toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    drawIntoCanvas { canvas ->
        for (i in 0 until 3) {
            val phase = (timeSec * 0.42f + i * 0.33f) % 1f
            val x = origin.x + sin(phase * PI.toFloat() * 2f) * scale * 0.55f + i * scale * 0.35f
            val y = origin.y - phase * scale * 4.2f
            val a = (sin(phase * PI.toFloat()) * alpha * 255f).toInt().coerceIn(0, 255)
            paint.alpha = a
            paint.textSize = scale * (0.85f + i * 0.24f)
            canvas.nativeCanvas.drawText("z", x, y, paint)
        }
    }
}

private fun DrawScope.drawEvolutionCinematicFx(
    center: Offset,
    width: Float,
    height: Float,
    progress: Float
) {
    val env = sin(progress.coerceIn(0f, 1f) * PI.toFloat())
    // Vertical golden evolution light pillar
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFFFD859).copy(alpha = 0.28f * env),
                Color(0xFFFFF5D6).copy(alpha = 0.48f * env),
                Color(0xFFFFD859).copy(alpha = 0.28f * env),
                Color.Transparent
            ),
            startX = center.x - width * 0.36f,
            endX = center.x + width * 0.36f
        ),
        topLeft = Offset(center.x - width * 0.36f, 0f),
        size = Size(width * 0.72f, height)
    )

    // Expanding golden prism rings
    val ringR = max(width, height) * (0.14f + progress * 0.46f)
    drawCircle(
        color = Color(0xFFFFE58F).copy(alpha = (1f - progress) * 0.70f),
        radius = ringR,
        center = center,
        style = Stroke(width = max(2f, width * 0.012f))
    )

    // Rising golden motes
    for (i in 0 until 10) {
        val seed = (i * 0.618f) % 1f
        val localP = (progress * 1.4f + seed) % 1f
        val px = center.x + (seed - 0.5f) * width * 0.68f
        val py = height * (0.88f - localP * 0.78f)
        drawCircle(
            color = Color(0xFFFFF3B0).copy(alpha = sin(localP * PI.toFloat()) * env * 0.9f),
            radius = max(1.8f, width * 0.010f),
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawPhoenixFireAndEmbers(
    center: Offset,
    drawW: Float,
    drawH: Float,
    timeSec: Float,
    intensity: Float
) {
    val pulse = 0.78f + 0.22f * sin(timeSec * 3.6f)
    val glowAlpha = (0.14f * intensity * pulse).coerceIn(0f, 0.34f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFB347).copy(alpha = glowAlpha),
                Color(0xFFFF5E1A).copy(alpha = glowAlpha * 0.45f),
                Color.Transparent
            ),
            center = center,
            radius = drawW * 0.56f
        ),
        topLeft = Offset(center.x - drawW * 0.55f, center.y - drawH * 0.48f),
        size = Size(drawW * 1.10f, drawH * 0.96f),
        blendMode = BlendMode.Screen
    )

    val emberCount = if (intensity > 1.0f) 14 else 9
    for (i in 0 until emberCount) {
        val speed = 0.28f + (i % 4) * 0.08f
        val phase = (timeSec * speed + i * 0.31f) % 1f
        val env = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
        val spreadX = sin(i * 2.17f + timeSec * 1.45f) * drawW * 0.38f
        val emberX = center.x + spreadX + sin(phase * 6f + i) * drawW * 0.03f
        val emberY = center.y + drawH * (0.28f - phase * 0.76f)
        val emberR = max(1.4f, drawW * (0.0055f + (i % 3) * 0.0028f) * (1f - phase * 0.45f))
        val emberAlpha = (env * 0.78f * min(1.25f, intensity)).coerceIn(0f, 0.92f)
        val coreColor = if (i % 2 == 0) Color(0xFFFFE57F) else Color(0xFFFF7A29)
        drawCircle(
            color = coreColor.copy(alpha = emberAlpha * 0.35f),
            radius = emberR * 2.4f,
            center = Offset(emberX, emberY),
            blendMode = BlendMode.Screen
        )
        drawCircle(
            color = coreColor.copy(alpha = emberAlpha),
            radius = emberR,
            center = Offset(emberX, emberY),
            blendMode = BlendMode.Screen
        )
    }
}

private fun DrawScope.drawWolfLavenderEnergy(
    maneCenter: Offset,
    tailCenter: Offset,
    snoutCenter: Offset,
    drawW: Float,
    drawH: Float,
    timeSec: Float,
    energyIntensity: Float,
    howlMix: Float,
    auxPath: Path
) {
    if (energyIntensity > 0.05f) {
        val pulse = 0.78f + 0.22f * sin(timeSec * 2.4f)
        val glowAlpha = (0.13f * energyIntensity * pulse).coerceIn(0f, 0.28f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFC084FC).copy(alpha = glowAlpha), Color.Transparent),
                center = maneCenter,
                radius = drawW * 0.34f
            ),
            radius = drawW * 0.34f,
            center = maneCenter,
            blendMode = BlendMode.Screen
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA855F7).copy(alpha = glowAlpha * 0.9f), Color.Transparent),
                center = tailCenter,
                radius = drawW * 0.30f
            ),
            radius = drawW * 0.30f,
            center = tailCenter,
            blendMode = BlendMode.Screen
        )

        // Subtle flowing lavender energy ribbons around mane & sweeping tail
        for (i in 0 until 3) {
            val anchor = if (i == 0) maneCenter else tailCenter
            val phase = timeSec * (1.25f + i * 0.22f) + i * 2.1f
            val rX = drawW * (0.16f + i * 0.03f)
            val rY = drawH * (0.12f + i * 0.025f)
            auxPath.reset()
            auxPath.moveTo(anchor.x - rX * 0.7f, anchor.y + sin(phase) * rY * 0.4f)
            auxPath.cubicTo(
                anchor.x - rX * 0.15f,
                anchor.y - rY * 0.85f + cos(phase * 1.2f) * rY * 0.25f,
                anchor.x + rX * 0.35f,
                anchor.y + rY * 0.75f + sin(phase * 0.9f) * rY * 0.25f,
                anchor.x + rX * 0.85f,
                anchor.y - rY * 0.35f + cos(phase) * rY * 0.35f
            )
            drawPath(
                auxPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFE9D5FF).copy(alpha = 0.28f * energyIntensity * pulse),
                        Color(0xFFC084FC).copy(alpha = 0.36f * energyIntensity * pulse),
                        Color.Transparent
                    ),
                    startX = anchor.x - rX,
                    endX = anchor.x + rX
                ),
                style = Stroke(width = max(1.8f, drawW * 0.008f), cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
        }

        // Delicate drifting lavender motes
        for (i in 0 until 6) {
            val phase = (timeSec * (0.24f + (i % 3) * 0.07f) + i * 0.41f) % 1f
            val env = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
            val base = if (i % 2 == 0) maneCenter else tailCenter
            val mx = base.x + sin(i * 1.9f + timeSec * 1.1f) * drawW * 0.16f
            val my = base.y + drawH * (0.10f - phase * 0.28f)
            drawCircle(
                color = Color(0xFFE9D5FF).copy(alpha = env * 0.55f * min(1.2f, energyIntensity)),
                radius = max(1.2f, drawW * 0.0045f),
                center = Offset(mx, my),
                blendMode = BlendMode.Screen
            )
        }
    }

    // Subtle lunar breath shimmer when howling
    if (howlMix > 0.12f) {
        val wavePhase = (timeSec * 1.6f) % 1f
        val ringR = drawW * (0.04f + wavePhase * 0.16f)
        val ringA = ((1f - wavePhase) * 0.38f * howlMix).coerceIn(0f, 0.42f)
        drawCircle(
            color = Color(0xFFE0E7FF).copy(alpha = ringA),
            radius = ringR,
            center = Offset(snoutCenter.x + drawW * 0.02f, snoutCenter.y - drawH * 0.05f - wavePhase * drawH * 0.08f),
            style = Stroke(width = max(1.5f, drawW * 0.006f)),
            blendMode = BlendMode.Screen
        )
    }
}

