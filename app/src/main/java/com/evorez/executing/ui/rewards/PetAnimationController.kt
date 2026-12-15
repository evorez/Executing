package com.evorez.executing.ui.rewards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.evorez.executing.domain.rewards.PetStage
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class PetAnimState {
    IDLE,
    YAWN,
    STRETCH,
    PAW_LICK,
    LOOK_AROUND,
    SNIFF,
    SLOW_BLINK,
    WALK,
    HOWL,
    TAP,
    STROKE,
    DRAG,
    TASK_DONE,
    ALL_TASKS_DONE,
    REWARD_CLAIM,
    EVOLVE,
    NIGHT_SLEEPY,
    BROKEN_STREAK_SLEEP
}

enum class PetBurstKind {
    NONE,
    HEARTS,
    CONFETTI,
    GEMS,
    EVOLVE_PRISM
}

@Stable
class PetAnimationController {
    var animState by mutableStateOf(PetAnimState.IDLE)
        private set

    var timeSec by mutableFloatStateOf(0f)
        private set

    // Physiological asymmetric respiration & subtle chest/belly separation
    var breathPhase by mutableFloatStateOf(0f)
        private set
    var chestLiftDp by mutableFloatStateOf(0f)
        private set
    var weightShiftX by mutableFloatStateOf(0f)
        private set

    // Coupled multi-harmonic tail & ear radar
    var tailSwayDeg by mutableFloatStateOf(0f)
        private set
    var tailTipLagDeg by mutableFloatStateOf(0f)
        private set
    var leftEarTwitchDeg by mutableFloatStateOf(0f)
        private set
    var rightEarTwitchDeg by mutableFloatStateOf(0f)
        private set
    var earRelaxDeg by mutableFloatStateOf(0f)
        private set

    // Eye saccades, pupil dilation, realistic blinking & expressions
    var eyeOpenness by mutableFloatStateOf(1f)
        private set
    var pupilScale by mutableFloatStateOf(1f)
        private set
    var happyEyesMix by mutableFloatStateOf(0f)
        private set
    var sleepyMix by mutableFloatStateOf(0f)
        private set
    var curlSleepMix by mutableFloatStateOf(0f)
        private set
    var yawnOpenness by mutableFloatStateOf(0f)
        private set
    var stretchMix by mutableFloatStateOf(0f)
        private set
    var pawLickMix by mutableFloatStateOf(0f)
        private set
    var sniffPulse by mutableFloatStateOf(0f)
        private set

    // Real-world posture, crouch-jump squash/stretch, & paw kneading
    var lookOffset by mutableStateOf(Offset.Zero)
        private set
    var headLeanDeg by mutableFloatStateOf(0f)
        private set
    var headBobDp by mutableFloatStateOf(0f)
        private set
    var hopOffsetDp by mutableFloatStateOf(0f)
        private set
    var hopSquashX by mutableFloatStateOf(1f)
        private set
    var hopSquashY by mutableFloatStateOf(1f)
        private set
    var pawKneadLeft by mutableFloatStateOf(0f)
        private set
    var pawKneadRight by mutableFloatStateOf(0f)
        private set
    var danceSwayX by mutableFloatStateOf(0f)
        private set
    var purrJitter by mutableFloatStateOf(0f)
        private set
    var featherRuffleMix by mutableFloatStateOf(0f)
        private set
    var wingTakeOffMix by mutableFloatStateOf(0f)
        private set
    var walkMix by mutableFloatStateOf(0f)
        private set
    var howlMix by mutableFloatStateOf(0f)
        private set

    var evolveProgress by mutableFloatStateOf(0f)
        private set
    var evolveTargetStage by mutableStateOf<PetStage?>(null)
        private set

    // Kept for API compatibility; always NONE so zero artificial background particles appear
    var burstKind by mutableStateOf(PetBurstKind.NONE)
        private set
    var burstProgress by mutableFloatStateOf(0f)
        private set
    var burstSeed by mutableIntStateOf(0)
        private set

    private var stateTimerSec = 0f
    private var stateDurationSec = 0f
    private var nextIdleBehaviorCountdown = 6.5f
    private var nextBlinkCountdown = 2.4f
    private var blinkTimer = -1f
    private var doubleBlinkPending = false
    private var nextEarTwitchCountdown = 3.4f
    private var earTwitchTimer = -1f
    private var earTwitchSide = 1
    private var earSwivelTargetLeft = 0f
    private var earSwivelTargetRight = 0f
    private var nextEarSwivelCountdown = 4.2f
    private var saccadeTarget = Offset.Zero
    private var nextSaccadeCountdown = 1.8f
    private var idleHeadTiltTarget = 0f
    private var nextHeadTiltCountdown = 5.0f

    private var pointerTarget = Offset.Zero
    private var isNightMode = false
    private var isBrokenStreakSleep = false
    var isManualSleep by mutableStateOf(false)
        private set

    fun updateEnvironment(
        isNight: Boolean,
        isBrokenStreak: Boolean
    ) {
        val wakingFromBroken = isBrokenStreakSleep && !isBrokenStreak
        isNightMode = isNight
        isBrokenStreakSleep = isBrokenStreak
        if (wakingFromBroken) {
            isManualSleep = false
            triggerTaskDone(fromBrokenWake = true)
        } else if (isBrokenStreak && animState == PetAnimState.IDLE) {
            animState = PetAnimState.BROKEN_STREAK_SLEEP
        } else if (!isBrokenStreak && animState == PetAnimState.BROKEN_STREAK_SLEEP && !isManualSleep) {
            animState = if (isNight) PetAnimState.NIGHT_SLEEPY else PetAnimState.IDLE
        }
    }

    @JvmName("applyManualSleep")
    fun setManualSleep(enabled: Boolean) {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = enabled
        animState = if (enabled) {
            PetAnimState.BROKEN_STREAK_SLEEP
        } else {
            restingState()
        }
        stateTimerSec = 0f
    }

    fun triggerStretch() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.STRETCH
        stateTimerSec = 0f
        stateDurationSec = 2.5f
    }

    fun triggerSlowBlink() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.SLOW_BLINK
        stateTimerSec = 0f
        stateDurationSec = 1.45f
    }

    fun triggerLookAround() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.LOOK_AROUND
        stateTimerSec = 0f
        stateDurationSec = 2.4f
    }

    fun triggerFeatherRuffle() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.PAW_LICK
        stateTimerSec = 0f
        stateDurationSec = 2.2f
    }

    fun triggerWingTakeOff() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.TASK_DONE
        stateTimerSec = 0f
        stateDurationSec = 1.9f
    }

    fun triggerWalk() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.WALK
        stateTimerSec = 0f
        stateDurationSec = 2.6f
    }

    fun triggerHowl() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.HOWL
        stateTimerSec = 0f
        stateDurationSec = 2.4f
    }

    fun triggerTap() {
        if (animState == PetAnimState.EVOLVE) return
        isManualSleep = false
        animState = PetAnimState.TAP
        stateTimerSec = 0f
        stateDurationSec = 1.35f
    }

    fun beginOrUpdateStroke(normalizedOffset: Offset) {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.STROKE
        pointerTarget = Offset(
            normalizedOffset.x.coerceIn(-1f, 1f),
            normalizedOffset.y.coerceIn(-1f, 1f)
        )
        stateTimerSec = 0f
        stateDurationSec = 0.48f
    }

    fun beginOrUpdateDrag(normalizedOffset: Offset) {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.DRAG
        pointerTarget = Offset(
            normalizedOffset.x.coerceIn(-1f, 1f),
            normalizedOffset.y.coerceIn(-1f, 1f)
        )
        stateTimerSec = 0f
        stateDurationSec = 0.42f
    }

    fun endPointerInteraction() {
        if (animState == PetAnimState.STROKE || animState == PetAnimState.DRAG) {
            animState = restingState()
            pointerTarget = Offset.Zero
        }
    }

    fun triggerTaskDone(@Suppress("UNUSED_PARAMETER") fromBrokenWake: Boolean = false) {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.TASK_DONE
        stateTimerSec = 0f
        stateDurationSec = 1.45f
    }

    fun triggerAllTasksDone() {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.ALL_TASKS_DONE
        stateTimerSec = 0f
        stateDurationSec = 2.6f
    }

    fun triggerRewardClaim() {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.REWARD_CLAIM
        stateTimerSec = 0f
        stateDurationSec = 2.0f
    }

    fun triggerEvolution(targetStage: PetStage) {
        evolveTargetStage = targetStage
        evolveProgress = 0f
        animState = PetAnimState.EVOLVE
        stateTimerSec = 0f
        stateDurationSec = 2.8f
    }

    fun skipEvolution() {
        if (animState == PetAnimState.EVOLVE) {
            evolveProgress = 1f
            evolveTargetStage = null
            animState = restingState()
        }
    }

    fun moodLabel(defaultMood: String): String = when (animState) {
        PetAnimState.TAP -> "Playful & Alert"
        PetAnimState.STROKE -> "Content & Purring"
        PetAnimState.DRAG -> "Curious Gaze"
        PetAnimState.TASK_DONE -> "Energized!"
        PetAnimState.ALL_TASKS_DONE -> "Overjoyed!"
        PetAnimState.REWARD_CLAIM -> "Excited!"
        PetAnimState.EVOLVE -> "Growing..."
        PetAnimState.YAWN -> "Cozy Yawn"
        PetAnimState.STRETCH -> "Stretching"
        PetAnimState.PAW_LICK -> "Grooming"
        PetAnimState.LOOK_AROUND -> "Observant"
        PetAnimState.SNIFF -> "Sniffing Air"
        PetAnimState.SLOW_BLINK -> "Trusting Gaze"
        PetAnimState.WALK -> "Pacing Steadily"
        PetAnimState.HOWL -> "Calling the Moon"
        PetAnimState.NIGHT_SLEEPY -> "Drowsy Tonight"
        PetAnimState.BROKEN_STREAK_SLEEP -> if (isManualSleep) "Sleeping Peacefully" else "Resting · Complete 1 task to wake"
        PetAnimState.IDLE -> defaultMood
    }

    private fun restingState(): PetAnimState = when {
        isManualSleep || isBrokenStreakSleep -> PetAnimState.BROKEN_STREAK_SLEEP
        isNightMode -> PetAnimState.NIGHT_SLEEPY
        else -> PetAnimState.IDLE
    }

    /**
     * Natural asymmetric animal breathing curve:
     * 0.00..0.38 smooth inhale, 0.38..0.46 brief peak hold, 0.46..0.88 relaxed exhale, 0.88..1.00 pause.
     */
    private fun naturalRespirationWave(cyclePhase: Float): Float {
        val p = cyclePhase - kotlin.math.floor(cyclePhase)
        return when {
            p < 0.38f -> {
                val u = p / 0.38f
                sin(u * PI.toFloat() * 0.5f).pow(1.45f)
            }
            p < 0.46f -> 1f
            p < 0.88f -> {
                val u = (p - 0.46f) / 0.42f
                1f - sin(u * PI.toFloat() * 0.5f).pow(0.85f)
            }
            else -> 0f
        }
    }

    /**
     * Realistic anticipation-crouch -> parabolic spring -> soft landing squash curve.
     * Returns Triple(hopOffsetDp, squashX, squashY).
     */
    private fun crouchSpringJump(progress: Float, peakDp: Float): Triple<Float, Float, Float> {
        val u = progress.coerceIn(0f, 1f)
        return when {
            u < 0.16f -> {
                // Anticipation crouch down before leaping
                val c = sin((u / 0.16f) * PI.toFloat())
                Triple(c * 4.5f, 1f + c * 0.07f, 1f - c * 0.09f)
            }
            u < 0.72f -> {
                // Air arc with gentle stretch on ascent
                val a = (u - 0.16f) / 0.56f
                val h = sin(a * PI.toFloat())
                val stretchAir = sin(a * PI.toFloat()) * 0.06f
                Triple(-h * peakDp, 1f - stretchAir * 0.65f, 1f + stretchAir)
            }
            else -> {
                // Landing squash & dampened bounce settle
                val l = (u - 0.72f) / 0.28f
                val settle = sin(l * PI.toFloat()) * (1f - l * 0.4f)
                Triple(settle * 3.8f, 1f + settle * 0.08f, 1f - settle * 0.10f)
            }
        }
    }

    fun step(dtSec: Float, reducedMotion: Boolean) {
        val dt = dtSec.coerceIn(0f, 0.05f)
        timeSec += dt
        burstKind = PetBurstKind.NONE
        burstProgress = 0f

        if (reducedMotion) {
            breathPhase = 0f
            chestLiftDp = 0f
            weightShiftX = 0f
            tailSwayDeg = 0f
            tailTipLagDeg = 0f
            leftEarTwitchDeg = 0f
            rightEarTwitchDeg = 0f
            earRelaxDeg = 0f
            eyeOpenness = if (isBrokenStreakSleep) 0f else if (isNightMode) 0.48f else 1f
            pupilScale = 1f
            happyEyesMix = 0f
            sleepyMix = if (isNightMode) 0.7f else 0f
            curlSleepMix = if (isBrokenStreakSleep) 1f else 0f
            yawnOpenness = 0f
            stretchMix = 0f
            pawLickMix = 0f
            sniffPulse = 0f
            hopOffsetDp = 0f
            hopSquashX = 1f
            hopSquashY = 1f
            pawKneadLeft = 0f
            pawKneadRight = 0f
            danceSwayX = 0f
            purrJitter = 0f
            featherRuffleMix = 0f
            wingTakeOffMix = 0f
            walkMix = 0f
            howlMix = 0f
            headLeanDeg = 0f
            headBobDp = 0f
            if (animState == PetAnimState.EVOLVE) {
                skipEvolution()
            } else if (animState != restingState() && animState != PetAnimState.STROKE && animState != PetAnimState.DRAG) {
                stateTimerSec += dt
                if (stateTimerSec >= stateDurationSec) animState = restingState()
            }
            return
        }

        stateTimerSec += dt
        if (animState in setOf(
                PetAnimState.TAP,
                PetAnimState.TASK_DONE,
                PetAnimState.ALL_TASKS_DONE,
                PetAnimState.REWARD_CLAIM,
                PetAnimState.YAWN,
                PetAnimState.STRETCH,
                PetAnimState.PAW_LICK,
                PetAnimState.LOOK_AROUND,
                PetAnimState.SNIFF,
                PetAnimState.SLOW_BLINK,
                PetAnimState.WALK,
                PetAnimState.HOWL
            ) && stateTimerSec >= stateDurationSec
        ) {
            animState = restingState()
            pointerTarget = Offset.Zero
        }

        if (animState == PetAnimState.EVOLVE) {
            evolveProgress = (stateTimerSec / 2.8f).coerceIn(0f, 1f)
            if (stateTimerSec >= 2.8f) {
                skipEvolution()
            }
        }

        // Rich realistic idle micro-behaviors every 5.5-12s
        if (animState == PetAnimState.IDLE) {
            nextIdleBehaviorCountdown -= dt
            if (nextIdleBehaviorCountdown <= 0f) {
                nextIdleBehaviorCountdown = 5.5f + Random.nextFloat() * 6.5f
                val pick = when (Random.nextInt(6)) {
                    0 -> PetAnimState.YAWN
                    1 -> PetAnimState.STRETCH
                    2 -> PetAnimState.PAW_LICK
                    3 -> PetAnimState.SNIFF
                    4 -> PetAnimState.SLOW_BLINK
                    else -> PetAnimState.LOOK_AROUND
                }
                animState = pick
                stateTimerSec = 0f
                stateDurationSec = when (pick) {
                    PetAnimState.YAWN -> 2.3f
                    PetAnimState.STRETCH -> 2.5f
                    PetAnimState.PAW_LICK -> 2.6f
                    PetAnimState.SNIFF -> 1.85f
                    PetAnimState.SLOW_BLINK -> 1.45f
                    else -> 2.4f
                }
            }
        }

        // Natural eye saccades (quick micro-glances around room)
        nextSaccadeCountdown -= dt
        if (nextSaccadeCountdown <= 0f) {
            nextSaccadeCountdown = 1.4f + Random.nextFloat() * 2.4f
            saccadeTarget = if (Random.nextFloat() < 0.35f) {
                Offset.Zero
            } else {
                Offset(
                    (Random.nextFloat() * 2f - 1f) * 0.58f,
                    (Random.nextFloat() * 2f - 1f) * 0.28f
                )
            }
        }

        // Subtle head curiosity tilt shifts
        nextHeadTiltCountdown -= dt
        if (nextHeadTiltCountdown <= 0f) {
            nextHeadTiltCountdown = 3.8f + Random.nextFloat() * 4.5f
            idleHeadTiltTarget = if (Random.nextFloat() < 0.4f) 0f else (Random.nextFloat() * 2f - 1f) * 4.5f
        }

        // Independent ear radar swivels (animal listening to ambient sounds)
        nextEarSwivelCountdown -= dt
        if (nextEarSwivelCountdown <= 0f) {
            nextEarSwivelCountdown = 3.2f + Random.nextFloat() * 4.2f
            val which = Random.nextInt(3)
            earSwivelTargetLeft = if (which == 0) (Random.nextFloat() * 11f - 3f) else 0f
            earSwivelTargetRight = if (which == 1) -(Random.nextFloat() * 11f - 3f) else 0f
        }

        // Natural blink + occasional rapid double-blink
        if (blinkTimer >= 0f) {
            blinkTimer += dt
            if (blinkTimer >= 0.16f) {
                blinkTimer = -1f
                if (doubleBlinkPending) {
                    doubleBlinkPending = false
                    blinkTimer = 0f
                }
            }
        } else if (animState in setOf(PetAnimState.IDLE, PetAnimState.LOOK_AROUND, PetAnimState.SNIFF)) {
            nextBlinkCountdown -= dt
            if (nextBlinkCountdown <= 0f) {
                blinkTimer = 0f
                doubleBlinkPending = Random.nextFloat() < 0.24f
                nextBlinkCountdown = 2.1f + Random.nextFloat() * 3.2f
            }
        }

        // Fast natural ear flicks
        if (earTwitchTimer >= 0f) {
            earTwitchTimer += dt
            if (earTwitchTimer >= 0.32f) earTwitchTimer = -1f
        } else if (animState in setOf(PetAnimState.IDLE, PetAnimState.NIGHT_SLEEPY, PetAnimState.SNIFF, PetAnimState.LOOK_AROUND)) {
            nextEarTwitchCountdown -= dt
            if (nextEarTwitchCountdown <= 0f) {
                earTwitchTimer = 0f
                earTwitchSide = if (Random.nextBoolean()) 1 else -1
                nextEarTwitchCountdown = 3.0f + Random.nextFloat() * 4.2f
            }
        }

        // Exponential damping factors
        val dampSnap = 1f - exp(-22f * dt)
        val dampFast = 1f - exp(-14f * dt)
        val dampMed = 1f - exp(-8f * dt)
        val dampSlow = 1f - exp(-4.2f * dt)

        // Asymmetric physiological breathing
        val breathRateHz = when {
            isBrokenStreakSleep || isNightMode -> 0.24f
            animState == PetAnimState.TAP || animState == PetAnimState.TASK_DONE || animState == PetAnimState.ALL_TASKS_DONE -> 0.56f
            animState == PetAnimState.SNIFF -> 0.45f
            else -> 0.34f
        }
        val rawBreath = naturalRespirationWave(timeSec * breathRateHz)
        breathPhase = rawBreath * 2f - 0.85f // normalized smooth chest/belly wave
        chestLiftDp = lerp(chestLiftDp, -rawBreath * 2.1f, dampMed)

        // Subtle organic weight shift from paw to paw
        val targetWeightX = if (animState in setOf(PetAnimState.IDLE, PetAnimState.LOOK_AROUND, PetAnimState.SNIFF)) {
            sin(timeSec * 0.65f) * 1.8f + sin(timeSec * 0.29f) * 1.1f
        } else 0f
        weightShiftX = lerp(weightShiftX, targetWeightX, dampSlow)

        // Coupled multi-harmonic tail sway + delayed tip whip
        val tailFreq = when (animState) {
            PetAnimState.TAP, PetAnimState.TASK_DONE, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM -> 6.2f
            PetAnimState.STROKE -> 3.4f
            PetAnimState.SNIFF -> 4.2f
            PetAnimState.BROKEN_STREAK_SLEEP -> 0.65f
            else -> 1.85f
        }
        val tailAmp = when (animState) {
            PetAnimState.TAP, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM -> 11.5f
            PetAnimState.STROKE -> 8.5f
            PetAnimState.BROKEN_STREAK_SLEEP -> 1.6f
            else -> 5.8f
        }
        val targetTailBase = sin(timeSec * tailFreq) * tailAmp + sin(timeSec * tailFreq * 0.47f) * (tailAmp * 0.32f)
        val targetTailTip = sin(timeSec * tailFreq - 0.68f) * (tailAmp * 1.18f)
        tailSwayDeg = lerp(tailSwayDeg, targetTailBase, dampMed)
        tailTipLagDeg = lerp(tailTipLagDeg, targetTailTip, dampMed * 0.85f)

        // Ear flick + radar swivel + affectionate relaxed ear drop when stroked/yawning
        val twitchEnv = if (earTwitchTimer >= 0f) {
            val u = earTwitchTimer / 0.32f
            sin(u * PI.toFloat() * 2.2f) * (1f - u) * 10.5f
        } else 0f
        leftEarTwitchDeg = lerp(
            leftEarTwitchDeg,
            earSwivelTargetLeft + (if (earTwitchSide < 0) twitchEnv else 0f),
            dampFast
        )
        rightEarTwitchDeg = lerp(
            rightEarTwitchDeg,
            earSwivelTargetRight + (if (earTwitchSide > 0) -twitchEnv else 0f),
            dampFast
        )
        val targetEarRelax = when (animState) {
            PetAnimState.STROKE -> 7.5f
            PetAnimState.YAWN -> 9.0f * yawnOpenness
            PetAnimState.HOWL -> 6.5f * howlMix
            PetAnimState.NIGHT_SLEEPY -> 4.5f
            else -> 0f
        }
        earRelaxDeg = lerp(earRelaxDeg, targetEarRelax, dampMed)

        // Blink / slow-blink / sleepy eyelid aperture
        val blinkVal = if (blinkTimer >= 0f) {
            val u = blinkTimer / 0.16f
            if (u < 0.45f) 1f - (u / 0.45f) else (u - 0.45f) / 0.55f
        } else 1f

        val slowBlinkAperture = if (animState == PetAnimState.SLOW_BLINK) {
            val u = (stateTimerSec / 1.45f).coerceIn(0f, 1f)
            1f - sin(u * PI.toFloat()).pow(1.4f) * 0.96f
        } else 1f

        val targetOpenness = when (animState) {
            PetAnimState.STROKE, PetAnimState.BROKEN_STREAK_SLEEP -> 0f
            PetAnimState.YAWN -> (1f - yawnOpenness * 0.88f).coerceIn(0.12f, 1f)
            PetAnimState.HOWL -> (1f - howlMix * 0.62f).coerceIn(0.32f, 1f)
            PetAnimState.SLOW_BLINK -> slowBlinkAperture
            PetAnimState.NIGHT_SLEEPY -> 0.42f * blinkVal
            else -> blinkVal
        }
        eyeOpenness = lerp(eyeOpenness, targetOpenness, dampSnap)

        val targetPupilScale = when (animState) {
            PetAnimState.TAP, PetAnimState.TASK_DONE, PetAnimState.REWARD_CLAIM, PetAnimState.DRAG -> 1.18f
            PetAnimState.STROKE -> 1.22f
            PetAnimState.NIGHT_SLEEPY -> 1.14f
            else -> if (isNightMode) 1.12f else 0.94f
        }
        pupilScale = lerp(pupilScale, targetPupilScale, dampMed)

        happyEyesMix = lerp(
            happyEyesMix,
            if (animState == PetAnimState.STROKE || animState == PetAnimState.TAP || animState == PetAnimState.ALL_TASKS_DONE) 1f else 0f,
            dampFast
        )
        sleepyMix = lerp(sleepyMix, if (animState == PetAnimState.NIGHT_SLEEPY) 1f else 0f, dampSlow)
        curlSleepMix = lerp(curlSleepMix, if (animState == PetAnimState.BROKEN_STREAK_SLEEP) 1f else 0f, dampSlow)

        yawnOpenness = lerp(
            yawnOpenness,
            if (animState == PetAnimState.YAWN) sin((stateTimerSec / 2.3f).coerceIn(0f, 1f) * PI.toFloat()).pow(0.85f) else 0f,
            dampMed
        )
        stretchMix = lerp(
            stretchMix,
            if (animState == PetAnimState.STRETCH) sin((stateTimerSec / 2.5f).coerceIn(0f, 1f) * PI.toFloat()) else 0f,
            dampMed
        )
        pawLickMix = lerp(
            pawLickMix,
            if (animState == PetAnimState.PAW_LICK) sin((stateTimerSec / 2.6f).coerceIn(0f, 1f) * PI.toFloat()) else 0f,
            dampMed
        )
        val targetRuffle = when (animState) {
            PetAnimState.PAW_LICK -> sin((stateTimerSec / stateDurationSec.coerceAtLeast(0.5f)).coerceIn(0f, 1f) * PI.toFloat())
            PetAnimState.STRETCH -> stretchMix * 0.72f
            PetAnimState.TAP -> 0.55f
            else -> 0f
        }
        featherRuffleMix = lerp(featherRuffleMix, targetRuffle, dampFast)
        val targetTakeOff = when (animState) {
            PetAnimState.TASK_DONE, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM -> 1f
            PetAnimState.EVOLVE -> sin(evolveProgress.coerceIn(0f, 1f) * PI.toFloat())
            PetAnimState.TAP -> 0.65f
            else -> 0f
        }
        wingTakeOffMix = lerp(wingTakeOffMix, targetTakeOff, dampFast)
        walkMix = lerp(
            walkMix,
            if (animState == PetAnimState.WALK) sin((stateTimerSec / stateDurationSec.coerceAtLeast(0.5f)).coerceIn(0f, 1f) * PI.toFloat()) else 0f,
            dampFast
        )
        howlMix = lerp(
            howlMix,
            if (animState == PetAnimState.HOWL) sin((stateTimerSec / stateDurationSec.coerceAtLeast(0.5f)).coerceIn(0f, 1f) * PI.toFloat()).pow(0.8f) else 0f,
            dampFast
        )

        val targetSniff = if (animState == PetAnimState.SNIFF) {
            val u = (stateTimerSec / 1.85f).coerceIn(0f, 1f)
            sin(u * PI.toFloat()) * (0.5f + 0.5f * sin(stateTimerSec * 22f))
        } else 0f
        sniffPulse = lerp(sniffPulse, targetSniff, dampSnap)

        // Gaze tracking with crisp natural saccades
        val targetLook = when (animState) {
            PetAnimState.DRAG, PetAnimState.STROKE -> pointerTarget
            PetAnimState.LOOK_AROUND -> Offset(sin(stateTimerSec * 2.4f) * 0.78f, -0.14f + sin(stateTimerSec * 1.3f) * 0.12f)
            PetAnimState.SNIFF -> Offset(sin(stateTimerSec * 3.1f) * 0.24f, -0.22f)
            PetAnimState.IDLE -> saccadeTarget
            else -> Offset.Zero
        }
        lookOffset = Offset(
            lerp(lookOffset.x, targetLook.x, dampSnap),
            lerp(lookOffset.y, targetLook.y, dampSnap)
        )

        // Head tilt & rhythmic bobbing during grooming / sniffing / stroking
        val targetLean = when (animState) {
            PetAnimState.STROKE -> pointerTarget.x * 12f + sin(timeSec * 1.8f) * 2.5f
            PetAnimState.DRAG -> pointerTarget.x * 7f
            PetAnimState.ALL_TASKS_DONE -> sin(timeSec * 6.5f) * 6.5f
            PetAnimState.LOOK_AROUND -> sin(stateTimerSec * 2.4f) * 6.5f
            PetAnimState.YAWN -> -4.5f * yawnOpenness
            PetAnimState.PAW_LICK -> 6f * pawLickMix
            PetAnimState.SNIFF -> sin(stateTimerSec * 4.5f) * 3.5f
            PetAnimState.WALK -> sin(timeSec * 8.5f) * 2.5f * walkMix
            PetAnimState.HOWL -> -19.5f * howlMix
            PetAnimState.IDLE -> idleHeadTiltTarget
            else -> 0f
        }
        headLeanDeg = lerp(headLeanDeg, targetLean, dampMed)

        val targetHeadBob = when (animState) {
            PetAnimState.PAW_LICK -> pawLickMix * (6.5f + sin(stateTimerSec * 11f) * 3.5f)
            PetAnimState.SNIFF -> -sniffPulse * 2.8f
            PetAnimState.YAWN -> -yawnOpenness * 2.6f
            PetAnimState.WALK -> sin(timeSec * 17f) * 2.4f * walkMix
            PetAnimState.HOWL -> -7.5f * howlMix
            else -> rawBreath * 1.4f
        }
        headBobDp = lerp(headBobDp, targetHeadBob, dampFast)

        // Realistic anticipation crouch -> spring -> landing squash
        when (animState) {
            PetAnimState.TAP -> {
                val (hy, sx, sy) = crouchSpringJump(stateTimerSec / 0.85f, 17f)
                hopOffsetDp = hy
                hopSquashX = sx
                hopSquashY = sy
            }
            PetAnimState.TASK_DONE -> {
                val (hy, sx, sy) = crouchSpringJump(stateTimerSec / 0.95f, 22f)
                hopOffsetDp = hy
                hopSquashX = sx
                hopSquashY = sy
            }
            PetAnimState.REWARD_CLAIM -> {
                val (hy, sx, sy) = crouchSpringJump(stateTimerSec / 1.05f, 20f)
                hopOffsetDp = hy
                hopSquashX = sx
                hopSquashY = sy
            }
            PetAnimState.ALL_TASKS_DONE -> {
                val cyc = (stateTimerSec * 1.55f) % 1f
                val (hy, sx, sy) = crouchSpringJump(cyc, 15f)
                hopOffsetDp = hy
                hopSquashX = sx
                hopSquashY = sy
            }
            else -> {
                hopOffsetDp = lerp(hopOffsetDp, 0f, dampFast)
                hopSquashX = lerp(hopSquashX, 1f, dampFast)
                hopSquashY = lerp(hopSquashY, 1f, dampFast)
            }
        }

        // Happy paw knead ("making biscuits" when stroked or excited)
        val kneadActive = animState == PetAnimState.STROKE || animState == PetAnimState.TAP
        val targetKneadL = if (kneadActive) ((sin(timeSec * 7.2f) * 0.5f + 0.5f) * 4.5f) else 0f
        val targetKneadR = if (kneadActive) ((sin(timeSec * 7.2f + PI.toFloat()) * 0.5f + 0.5f) * 4.5f) else 0f
        pawKneadLeft = lerp(pawKneadLeft, targetKneadL, dampFast)
        pawKneadRight = lerp(pawKneadRight, targetKneadR, dampFast)

        val targetDanceX = if (animState == PetAnimState.ALL_TASKS_DONE) sin(timeSec * 5.2f) * 8f else 0f
        danceSwayX = lerp(danceSwayX, targetDanceX, dampMed)

        // Subtle realistic purr chest resonance (tiny natural tremor, not jerky jitter)
        val targetPurr = when (animState) {
            PetAnimState.STROKE -> sin(timeSec * 42f) * 0.45f
            PetAnimState.HOWL -> sin(timeSec * 36f) * 0.55f * howlMix
            else -> 0f
        }
        purrJitter = targetPurr
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

@Composable
fun rememberPetAnimationController(
    isVisibleOnScreen: Boolean,
    reducedMotion: Boolean,
    isNight: Boolean,
    isBrokenStreak: Boolean
): PetAnimationController {
    val controller = remember { PetAnimationController() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var lifecycleResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            lifecycleResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> lifecycleResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    androidx.compose.runtime.LaunchedEffect(isNight, isBrokenStreak) {
        controller.updateEnvironment(isNight = isNight, isBrokenStreak = isBrokenStreak)
    }

    androidx.compose.runtime.LaunchedEffect(isVisibleOnScreen, reducedMotion, lifecycleResumed) {
        if (!isVisibleOnScreen || !lifecycleResumed) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                lastNanos = frameNanos
                controller.step(dt, reducedMotion = reducedMotion)
            }
        }
    }
    return controller
}
