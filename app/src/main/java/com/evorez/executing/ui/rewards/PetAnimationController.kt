package com.evorez.executing.ui.rewards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class PetAnimState {
    IDLE,
    YAWN,
    STRETCH,
    PAW_LICK,
    LOOK_AROUND,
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

    var breathPhase by mutableFloatStateOf(0f)
        private set
    var tailSwayDeg by mutableFloatStateOf(0f)
        private set
    var leftEarTwitchDeg by mutableFloatStateOf(0f)
        private set
    var rightEarTwitchDeg by mutableFloatStateOf(0f)
        private set
    var eyeOpenness by mutableFloatStateOf(1f)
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

    var lookOffset by mutableStateOf(Offset.Zero)
        private set
    var headLeanDeg by mutableFloatStateOf(0f)
        private set
    var hopOffsetDp by mutableFloatStateOf(0f)
        private set
    var danceSwayX by mutableFloatStateOf(0f)
        private set
    var purrJitter by mutableFloatStateOf(0f)
        private set

    var evolveProgress by mutableFloatStateOf(0f)
        private set
    var evolveTargetStage by mutableStateOf<PetStage?>(null)
        private set

    var burstKind by mutableStateOf(PetBurstKind.NONE)
        private set
    var burstProgress by mutableFloatStateOf(0f)
        private set
    var burstSeed by mutableIntStateOf(0)
        private set

    private var stateTimerSec = 0f
    private var stateDurationSec = 0f
    private var nextIdleBehaviorCountdown = 12f
    private var nextBlinkCountdown = 3.2f
    private var blinkTimer = -1f
    private var nextEarTwitchCountdown = 4.6f
    private var earTwitchTimer = -1f
    private var earTwitchSide = 1

    private var pointerTarget = Offset.Zero
    private var isNightMode = false
    private var isBrokenStreakSleep = false

    fun updateEnvironment(
        isNight: Boolean,
        isBrokenStreak: Boolean
    ) {
        val wakingFromBroken = isBrokenStreakSleep && !isBrokenStreak
        isNightMode = isNight
        isBrokenStreakSleep = isBrokenStreak
        if (wakingFromBroken) {
            triggerTaskDone(fromBrokenWake = true)
        } else if (isBrokenStreak && animState == PetAnimState.IDLE) {
            animState = PetAnimState.BROKEN_STREAK_SLEEP
        } else if (!isBrokenStreak && animState == PetAnimState.BROKEN_STREAK_SLEEP) {
            animState = if (isNight) PetAnimState.NIGHT_SLEEPY else PetAnimState.IDLE
        }
    }

    fun triggerTap() {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.TAP
        stateTimerSec = 0f
        stateDurationSec = 1.25f
        triggerBurst(PetBurstKind.HEARTS)
    }

    fun beginOrUpdateStroke(normalizedOffset: Offset) {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.STROKE
        pointerTarget = Offset(
            normalizedOffset.x.coerceIn(-1f, 1f),
            normalizedOffset.y.coerceIn(-1f, 1f)
        )
        stateTimerSec = 0f
        stateDurationSec = 0.45f
    }

    fun beginOrUpdateDrag(normalizedOffset: Offset) {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.DRAG
        pointerTarget = Offset(
            normalizedOffset.x.coerceIn(-1f, 1f),
            normalizedOffset.y.coerceIn(-1f, 1f)
        )
        stateTimerSec = 0f
        stateDurationSec = 0.4f
    }

    fun endPointerInteraction() {
        if (animState == PetAnimState.STROKE || animState == PetAnimState.DRAG) {
            animState = restingState()
            pointerTarget = Offset.Zero
        }
    }

    fun triggerTaskDone(fromBrokenWake: Boolean = false) {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.TASK_DONE
        stateTimerSec = 0f
        stateDurationSec = 1.35f
        if (fromBrokenWake) {
            triggerBurst(PetBurstKind.HEARTS)
        }
    }

    fun triggerAllTasksDone() {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.ALL_TASKS_DONE
        stateTimerSec = 0f
        stateDurationSec = 2.6f
        triggerBurst(PetBurstKind.CONFETTI)
    }

    fun triggerRewardClaim() {
        if (animState == PetAnimState.EVOLVE) return
        animState = PetAnimState.REWARD_CLAIM
        stateTimerSec = 0f
        stateDurationSec = 2.1f
        triggerBurst(PetBurstKind.GEMS)
    }

    fun triggerEvolution(targetStage: PetStage) {
        evolveTargetStage = targetStage
        evolveProgress = 0f
        animState = PetAnimState.EVOLVE
        stateTimerSec = 0f
        stateDurationSec = 3.0f
        triggerBurst(PetBurstKind.EVOLVE_PRISM)
    }

    fun skipEvolution() {
        if (animState == PetAnimState.EVOLVE) {
            evolveProgress = 1f
            evolveTargetStage = null
            animState = restingState()
            burstKind = PetBurstKind.NONE
            burstProgress = 0f
        }
    }

    fun moodLabel(defaultMood: String): String = when (animState) {
        PetAnimState.TAP -> "Purring & Happy"
        PetAnimState.STROKE -> "Blissful Purr"
        PetAnimState.DRAG -> "Curious Gaze"
        PetAnimState.TASK_DONE -> "Energized!"
        PetAnimState.ALL_TASKS_DONE -> "Celebrating 100%!"
        PetAnimState.REWARD_CLAIM -> "Thrilled!"
        PetAnimState.EVOLVE -> "Evolving..."
        PetAnimState.YAWN -> "Cozy Yawn"
        PetAnimState.STRETCH -> "Big Stretch"
        PetAnimState.PAW_LICK -> "Grooming"
        PetAnimState.LOOK_AROUND -> "Observant"
        PetAnimState.NIGHT_SLEEPY -> "Sleepy Tonight"
        PetAnimState.BROKEN_STREAK_SLEEP -> "Resting · Complete 1 task to wake"
        PetAnimState.IDLE -> defaultMood
    }

    private fun triggerBurst(kind: PetBurstKind) {
        burstKind = kind
        burstProgress = 0f
        burstSeed++
    }

    private fun restingState(): PetAnimState = when {
        isBrokenStreakSleep -> PetAnimState.BROKEN_STREAK_SLEEP
        isNightMode -> PetAnimState.NIGHT_SLEEPY
        else -> PetAnimState.IDLE
    }

    fun step(dtSec: Float, reducedMotion: Boolean) {
        val dt = dtSec.coerceIn(0f, 0.05f)
        timeSec += dt
        if (reducedMotion) {
            // Keep clean calm pose when reducedMotion is enabled
            breathPhase = 0f
            tailSwayDeg = 0f
            leftEarTwitchDeg = 0f
            rightEarTwitchDeg = 0f
            eyeOpenness = if (isBrokenStreakSleep) 0f else if (isNightMode) 0.45f else 1f
            happyEyesMix = 0f
            sleepyMix = if (isNightMode) 0.7f else 0f
            curlSleepMix = if (isBrokenStreakSleep) 1f else 0f
            yawnOpenness = 0f
            stretchMix = 0f
            pawLickMix = 0f
            hopOffsetDp = 0f
            danceSwayX = 0f
            purrJitter = 0f
            headLeanDeg = 0f
            if (animState == PetAnimState.EVOLVE) {
                stateTimerSec += dt
                evolveProgress = (stateTimerSec / 3.0f).coerceIn(0f, 1f)
                if (stateTimerSec >= 3.0f) skipEvolution()
            } else if (animState != restingState() && animState != PetAnimState.STROKE && animState != PetAnimState.DRAG) {
                stateTimerSec += dt
                if (stateTimerSec >= stateDurationSec) animState = restingState()
            }
            if (burstKind != PetBurstKind.NONE) {
                burstProgress = (burstProgress + dt / 1.4f).coerceIn(0f, 1f)
                if (burstProgress >= 1f) burstKind = PetBurstKind.NONE
            }
            return
        }

        // Timed states auto-transition back to resting state
        stateTimerSec += dt
        if (animState in setOf(
                PetAnimState.TAP,
                PetAnimState.TASK_DONE,
                PetAnimState.ALL_TASKS_DONE,
                PetAnimState.REWARD_CLAIM,
                PetAnimState.YAWN,
                PetAnimState.STRETCH,
                PetAnimState.PAW_LICK,
                PetAnimState.LOOK_AROUND
            ) && stateTimerSec >= stateDurationSec
        ) {
            animState = restingState()
            pointerTarget = Offset.Zero
        }

        // Evolve 3s sequence
        if (animState == PetAnimState.EVOLVE) {
            evolveProgress = (stateTimerSec / 3.0f).coerceIn(0f, 1f)
            if (stateTimerSec >= 3.0f) {
                skipEvolution()
            }
        }

        // Every 10-20s random idle micro-behavior when resting in IDLE
        if (animState == PetAnimState.IDLE) {
            nextIdleBehaviorCountdown -= dt
            if (nextIdleBehaviorCountdown <= 0f) {
                nextIdleBehaviorCountdown = 10f + Random.nextFloat() * 10f
                val pick = when (Random.nextInt(4)) {
                    0 -> PetAnimState.YAWN
                    1 -> PetAnimState.STRETCH
                    2 -> PetAnimState.PAW_LICK
                    else -> PetAnimState.LOOK_AROUND
                }
                animState = pick
                stateTimerSec = 0f
                stateDurationSec = when (pick) {
                    PetAnimState.YAWN -> 2.1f
                    PetAnimState.STRETCH -> 2.4f
                    PetAnimState.PAW_LICK -> 2.5f
                    else -> 2.2f
                }
            }
        }

        // Random blink (disabled while sleeping/stroking/yawning)
        if (blinkTimer >= 0f) {
            blinkTimer += dt
            if (blinkTimer >= 0.18f) blinkTimer = -1f
        } else if (animState == PetAnimState.IDLE || animState == PetAnimState.LOOK_AROUND) {
            nextBlinkCountdown -= dt
            if (nextBlinkCountdown <= 0f) {
                blinkTimer = 0f
                nextBlinkCountdown = 2.6f + Random.nextFloat() * 3.0f
            }
        }

        // Random ear twitch
        if (earTwitchTimer >= 0f) {
            earTwitchTimer += dt
            if (earTwitchTimer >= 0.34f) earTwitchTimer = -1f
        } else if (animState == PetAnimState.IDLE || animState == PetAnimState.NIGHT_SLEEPY) {
            nextEarTwitchCountdown -= dt
            if (nextEarTwitchCountdown <= 0f) {
                earTwitchTimer = 0f
                earTwitchSide = if (Random.nextBoolean()) 1 else -1
                nextEarTwitchCountdown = 3.8f + Random.nextFloat() * 4.5f
            }
        }

        // Smooth blend targets
        val dampFast = 1f - exp(-14f * dt)
        val dampMed = 1f - exp(-8f * dt)
        val dampSlow = 1f - exp(-4.5f * dt)

        val breathSpeed = if (isBrokenStreakSleep || isNightMode) 1.4f else 2.2f
        breathPhase = sin(timeSec * breathSpeed)

        val tailFreq = when (animState) {
            PetAnimState.TAP, PetAnimState.TASK_DONE, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM -> 6.8f
            PetAnimState.STROKE -> 3.6f
            PetAnimState.BROKEN_STREAK_SLEEP -> 0.7f
            else -> 1.9f
        }
        val tailAmp = when (animState) {
            PetAnimState.TAP, PetAnimState.ALL_TASKS_DONE, PetAnimState.REWARD_CLAIM -> 12f
            PetAnimState.BROKEN_STREAK_SLEEP -> 1.8f
            else -> 5.5f
        }
        tailSwayDeg = lerp(tailSwayDeg, sin(timeSec * tailFreq) * tailAmp, dampMed)

        val twitchEnv = if (earTwitchTimer >= 0f) {
            val u = earTwitchTimer / 0.34f
            sin(u * PI.toFloat() * 2f) * (1f - u) * 9f
        } else 0f
        leftEarTwitchDeg = if (earTwitchSide < 0) twitchEnv else 0f
        rightEarTwitchDeg = if (earTwitchSide > 0) -twitchEnv else 0f

        val blinkVal = if (blinkTimer >= 0f) {
            val u = blinkTimer / 0.18f
            if (u < 0.5f) 1f - (u * 2f) else (u - 0.5f) * 2f
        } else 1f

        val targetOpenness = when (animState) {
            PetAnimState.STROKE, PetAnimState.BROKEN_STREAK_SLEEP -> 0f
            PetAnimState.YAWN -> 0.22f
            PetAnimState.NIGHT_SLEEPY -> 0.42f * blinkVal
            else -> blinkVal
        }
        eyeOpenness = lerp(eyeOpenness, targetOpenness, dampFast)
        happyEyesMix = lerp(
            happyEyesMix,
            if (animState == PetAnimState.STROKE || animState == PetAnimState.TAP || animState == PetAnimState.ALL_TASKS_DONE) 1f else 0f,
            dampFast
        )
        sleepyMix = lerp(
            sleepyMix,
            if (animState == PetAnimState.NIGHT_SLEEPY) 1f else 0f,
            dampSlow
        )
        curlSleepMix = lerp(
            curlSleepMix,
            if (animState == PetAnimState.BROKEN_STREAK_SLEEP) 1f else 0f,
            dampSlow
        )
        yawnOpenness = lerp(
            yawnOpenness,
            if (animState == PetAnimState.YAWN) sin((stateTimerSec / 2.1f).coerceIn(0f, 1f) * PI.toFloat()) else 0f,
            dampMed
        )
        stretchMix = lerp(
            stretchMix,
            if (animState == PetAnimState.STRETCH) sin((stateTimerSec / 2.4f).coerceIn(0f, 1f) * PI.toFloat()) else 0f,
            dampMed
        )
        pawLickMix = lerp(
            pawLickMix,
            if (animState == PetAnimState.PAW_LICK) sin((stateTimerSec / 2.5f).coerceIn(0f, 1f) * PI.toFloat()) else 0f,
            dampMed
        )

        val targetLook = when (animState) {
            PetAnimState.DRAG, PetAnimState.STROKE -> pointerTarget
            PetAnimState.LOOK_AROUND -> Offset(sin(stateTimerSec * 2.6f) * 0.75f, -0.15f)
            else -> Offset.Zero
        }
        lookOffset = Offset(
            lerp(lookOffset.x, targetLook.x, dampFast),
            lerp(lookOffset.y, targetLook.y, dampFast)
        )

        val targetLean = when (animState) {
            PetAnimState.STROKE -> pointerTarget.x * 11f
            PetAnimState.DRAG -> pointerTarget.x * 6f
            PetAnimState.ALL_TASKS_DONE -> sin(timeSec * 8f) * 7f
            PetAnimState.LOOK_AROUND -> sin(stateTimerSec * 2.6f) * 5f
            else -> 0f
        }
        headLeanDeg = lerp(headLeanDeg, targetLean, dampMed)

        val targetHop = when (animState) {
            PetAnimState.TAP -> {
                val u = (stateTimerSec / 0.55f).coerceIn(0f, 1f)
                if (u < 1f) -sin(u * PI.toFloat()) * 18f else 0f
            }
            PetAnimState.TASK_DONE -> {
                val u = (stateTimerSec / 0.72f).coerceIn(0f, 1f)
                if (u < 1f) -sin(u * PI.toFloat()) * 24f else 0f
            }
            PetAnimState.ALL_TASKS_DONE -> -kotlin.math.abs(sin(timeSec * 6.5f)) * 16f
            PetAnimState.REWARD_CLAIM -> {
                val u = (stateTimerSec / 0.85f).coerceIn(0f, 1f)
                if (u < 1f) -sin(u * PI.toFloat()) * 22f else 0f
            }
            else -> 0f
        }
        hopOffsetDp = lerp(hopOffsetDp, targetHop, dampFast)

        val targetDanceX = if (animState == PetAnimState.ALL_TASKS_DONE) sin(timeSec * 6.5f) * 10f else 0f
        danceSwayX = lerp(danceSwayX, targetDanceX, dampMed)

        val targetPurr = if (animState == PetAnimState.STROKE || animState == PetAnimState.TAP) {
            sin(timeSec * 48f) * 0.9f
        } else 0f
        purrJitter = targetPurr

        if (burstKind != PetBurstKind.NONE) {
            val dur = if (burstKind == PetBurstKind.EVOLVE_PRISM) 2.8f else 1.55f
            burstProgress = (burstProgress + dt / dur).coerceIn(0f, 1f)
            if (burstProgress >= 1f) {
                burstKind = PetBurstKind.NONE
                burstProgress = 0f
            }
        }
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

    // Pauses automatically when off-screen or backgrounded!
    androidx.compose.runtime.LaunchedEffect(isVisibleOnScreen, lifecycleResumed, reducedMotion) {
        if (!isVisibleOnScreen || !lifecycleResumed) return@LaunchedEffect
        var lastNs = 0L
        while (isActive) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    controller.step(dt, reducedMotion)
                }
                lastNs = frameNs
            }
        }
    }

    return controller
}
