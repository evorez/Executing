package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max

enum class GuidedRoutinePhase {
    IDLE,
    RUNNING_STEP,
    PAUSED_STEP,
    TRANSITION_COUNTDOWN,
    COMPLETED
}

@Serializable
data class GuidedRoutineStepSpec(
    val habitId: Long,
    val title: String,
    val description: String = "",
    val isTimed: Boolean,
    val plannedSeconds: Int,
    val iconKey: String = "check",
    val category: String = "Discipline",
    val emoji: String = "",
    val colorKey: String = "ACCENT",
    val customColorHex: Long? = null
)

@Serializable
data class GuidedRoutineSessionState(
    val sessionId: String = "",
    val routineId: Long = 0L,
    val routineName: String = "",
    val dateIso: String = "",
    val phase: GuidedRoutinePhase = GuidedRoutinePhase.IDLE,
    val steps: List<GuidedRoutineStepSpec> = emptyList(),
    val currentStepIndex: Int = 0,
    val stepAccumulatedMs: Long = 0L,
    val stepStartedRealtimeMs: Long = 0L,
    val stepStartedWallMs: Long = 0L,
    val extraStepSeconds: Int = 0,
    val autoNextStep: Boolean = true,
    val transitionCountdownSeconds: Int = 3,
    val transitionAccumulatedMs: Long = 0L,
    val transitionStartedRealtimeMs: Long = 0L,
    val transitionStartedWallMs: Long = 0L,
    val completedHabitIds: Set<Long> = emptySet(),
    val skippedHabitIds: Set<Long> = emptySet(),
    val timedOutHabitIds: Set<Long> = emptySet(),
    val creditedDurationSecondsByHabit: Map<Long, Int> = emptyMap(),
    val totalActiveDurationSeconds: Int = 0,
    val stepSoundEnabled: Boolean = true,
    val stepHapticsEnabled: Boolean = true
) {
    val currentStep: GuidedRoutineStepSpec? get() = steps.getOrNull(currentStepIndex)
    val nextStep: GuidedRoutineStepSpec? get() = steps.getOrNull(currentStepIndex + 1)
}

data class GuidedRoutineTickOutcome(
    val state: GuidedRoutineSessionState,
    val partialDurationCreditHabitId: Long? = null,
    val partialDurationDeltaSeconds: Int = 0,
    val stepTimerExpired: Boolean = false,
    val advancedToNextStep: Boolean = false,
    val routineCompleted: Boolean = false
)

/**
 * Pure deterministic monotonic state machine for Guided Routine execution.
 *
 * Timing invariants:
 * - Elapsed time uses monotonic `elapsedRealtimeMs` while the device stays in the same boot,
 *   with automatic wall-clock (`wallClockMs`) fallback if the device rebooted (`elapsedRealtimeMs < anchor`).
 * - Screen-off, rotation, and process-death recovery reconstruct exact progress from persisted anchors
 *   without requiring continuous background polling.
 * - Habit completion invariants:
 *   - Explicitly completed steps are recorded in [GuidedRoutineSessionState.completedHabitIds] so
 *     navigating back via Previous or resuming after recovery never double-credits XP, streaks, or logs.
 *   - Timer expiry may auto-advance to the next step, but NEVER silently completes Boolean habits;
 *     legitimate partial elapsed duration for timed steps is tracked via [creditedDurationSecondsByHabit].
 *   - Skipped steps remain in [skippedHabitIds] and are never marked complete.
 */
object GuidedRoutineEngine {

    /** Serializes guided routine state transitions across ViewModel and ForegroundService. */
    val sessionMutex = Mutex()

    private val codec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeState(state: GuidedRoutineSessionState?): String {
        if (state == null || state.phase == GuidedRoutinePhase.IDLE) return ""
        return runCatching { codec.encodeToString(state) }.getOrDefault("")
    }

    fun decodeState(raw: String): GuidedRoutineSessionState? {
        if (raw.isBlank()) return null
        return runCatching { codec.decodeFromString<GuidedRoutineSessionState>(raw) }.getOrNull()
    }

    fun buildSteps(
        routineWithHabits: RoutineWithHabits,
        crossRefs: List<RoutineHabitCrossRef>,
        alreadyCompletedHabitIdsToday: Set<Long> = emptySet()
    ): List<GuidedRoutineStepSpec> {
        val refsByHabit = crossRefs
            .filter { it.routineId == routineWithHabits.routine.id }
            .associateBy { it.habitId }
        val orderedHabits = routineWithHabits.habits.sortedBy { h ->
            refsByHabit[h.id]?.orderIndex ?: Int.MAX_VALUE
        }
        return orderedHabits.map { h ->
            val ref = refsByHabit[h.id]
            val isTimed = ref?.isTimedStep == true || (ref == null && h.type == `in`.evorez.executing.domain.model.HabitType.DURATION)
            val plannedSec = when {
                ref?.stepDurationSeconds != null && ref.stepDurationSeconds > 0 -> ref.stepDurationSeconds
                isTimed -> (h.durationMinutes.coerceAtLeast(1)) * 60
                else -> 0
            }
            GuidedRoutineStepSpec(
                habitId = h.id,
                title = h.name,
                description = h.description,
                isTimed = isTimed && plannedSec > 0,
                plannedSeconds = plannedSec,
                iconKey = h.iconKey,
                category = h.category,
                emoji = h.emoji,
                colorKey = h.colorKey,
                customColorHex = h.customColorHex
            )
        }
    }

    fun start(
        sessionId: String,
        routineWithHabits: RoutineWithHabits,
        crossRefs: List<RoutineHabitCrossRef>,
        dateIso: String,
        alreadyCompletedHabitIdsToday: Set<Long>,
        elapsedRealtimeMs: Long,
        wallClockMs: Long
    ): GuidedRoutineSessionState {
        val steps = buildSteps(routineWithHabits, crossRefs, alreadyCompletedHabitIdsToday)
        if (steps.isEmpty()) {
            return GuidedRoutineSessionState(
                sessionId = sessionId,
                routineId = routineWithHabits.routine.id,
                routineName = routineWithHabits.routine.name,
                dateIso = dateIso,
                phase = GuidedRoutinePhase.COMPLETED
            )
        }
        val firstIncompleteIdx = steps.indexOfFirst { it.habitId !in alreadyCompletedHabitIdsToday }
            .let { if (it >= 0) it else 0 }
        return GuidedRoutineSessionState(
            sessionId = sessionId,
            routineId = routineWithHabits.routine.id,
            routineName = routineWithHabits.routine.name,
            dateIso = dateIso,
            phase = GuidedRoutinePhase.RUNNING_STEP,
            steps = steps,
            currentStepIndex = firstIncompleteIdx,
            stepAccumulatedMs = 0L,
            stepStartedRealtimeMs = elapsedRealtimeMs,
            stepStartedWallMs = wallClockMs,
            autoNextStep = routineWithHabits.routine.autoNextStep,
            transitionCountdownSeconds = routineWithHabits.routine.transitionCountdownSeconds.coerceIn(0, 30),
            completedHabitIds = alreadyCompletedHabitIdsToday.intersect(steps.map { it.habitId }.toSet()),
            stepSoundEnabled = routineWithHabits.routine.stepSoundEnabled,
            stepHapticsEnabled = routineWithHabits.routine.stepHapticsEnabled
        )
    }

    fun computeSafeDeltaMs(
        startedRealtimeMs: Long,
        startedWallMs: Long,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Long {
        if (startedRealtimeMs <= 0L && startedWallMs <= 0L) return 0L
        return if (startedRealtimeMs > 0L && nowRealtimeMs >= startedRealtimeMs) {
            nowRealtimeMs - startedRealtimeMs
        } else if (startedWallMs > 0L && nowWallMs >= startedWallMs) {
            // Reboot-aware fallback when monotonic clock reset across device reboot
            nowWallMs - startedWallMs
        } else {
            0L
        }
    }

    fun currentStepElapsedMs(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Long {
        val activeDelta = if (state.phase == GuidedRoutinePhase.RUNNING_STEP) {
            computeSafeDeltaMs(state.stepStartedRealtimeMs, state.stepStartedWallMs, nowRealtimeMs, nowWallMs)
        } else {
            0L
        }
        return (state.stepAccumulatedMs + activeDelta).coerceAtLeast(0L)
    }

    fun currentStepTotalSeconds(state: GuidedRoutineSessionState): Int {
        val step = state.currentStep ?: return 0
        if (!step.isTimed) return 0
        return (step.plannedSeconds + state.extraStepSeconds).coerceAtLeast(1)
    }

    fun currentStepRemainingSeconds(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Int {
        val step = state.currentStep ?: return 0
        if (!step.isTimed) return 0
        val totalMs = currentStepTotalSeconds(state) * 1000L
        val elapsedMs = currentStepElapsedMs(state, nowRealtimeMs, nowWallMs)
        return max(0L, (totalMs - elapsedMs + 999L) / 1000L).toInt()
    }

    fun currentStepProgress(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Float {
        val step = state.currentStep ?: return 1f
        if (!step.isTimed) {
            return if (step.habitId in state.completedHabitIds) 1f else 0f
        }
        val totalMs = (currentStepTotalSeconds(state) * 1000L).coerceAtLeast(1L)
        val elapsedMs = currentStepElapsedMs(state, nowRealtimeMs, nowWallMs)
        return (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    }

    fun transitionRemainingSeconds(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Int {
        if (state.phase != GuidedRoutinePhase.TRANSITION_COUNTDOWN) return 0
        val totalMs = state.transitionCountdownSeconds.coerceAtLeast(0) * 1000L
        val elapsed = state.transitionAccumulatedMs +
            computeSafeDeltaMs(state.transitionStartedRealtimeMs, state.transitionStartedWallMs, nowRealtimeMs, nowWallMs)
        return max(0L, (totalMs - elapsed + 999L) / 1000L).toInt()
    }

    fun overallProgress(state: GuidedRoutineSessionState): Float {
        if (state.steps.isEmpty()) return 1f
        if (state.phase == GuidedRoutinePhase.COMPLETED) return 1f
        val settled = state.steps.count { it.habitId in state.completedHabitIds || it.habitId in state.skippedHabitIds }
        return max(settled, state.currentStepIndex).toFloat() / state.steps.size.toFloat()
    }

    fun remainingEstimatedDurationSeconds(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Int {
        if (state.phase == GuidedRoutinePhase.COMPLETED || state.steps.isEmpty()) return 0
        var total = currentStepRemainingSeconds(state, nowRealtimeMs, nowWallMs)
        if (state.phase == GuidedRoutinePhase.TRANSITION_COUNTDOWN) {
            total += transitionRemainingSeconds(state, nowRealtimeMs, nowWallMs)
        }
        for (idx in (state.currentStepIndex + 1) until state.steps.size) {
            val s = state.steps[idx]
            if (s.isTimed) total += s.plannedSeconds
        }
        return total.coerceAtLeast(0)
    }

    fun pause(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): GuidedRoutineSessionState {
        return when (state.phase) {
            GuidedRoutinePhase.RUNNING_STEP -> {
                val elapsedMs = currentStepElapsedMs(state, nowRealtimeMs, nowWallMs)
                state.copy(
                    phase = GuidedRoutinePhase.PAUSED_STEP,
                    stepAccumulatedMs = elapsedMs,
                    stepStartedRealtimeMs = 0L,
                    stepStartedWallMs = 0L
                )
            }
            GuidedRoutinePhase.TRANSITION_COUNTDOWN -> {
                val transElapsed = state.transitionAccumulatedMs +
                    computeSafeDeltaMs(state.transitionStartedRealtimeMs, state.transitionStartedWallMs, nowRealtimeMs, nowWallMs)
                state.copy(
                    phase = GuidedRoutinePhase.PAUSED_STEP,
                    transitionAccumulatedMs = transElapsed,
                    transitionStartedRealtimeMs = 0L,
                    transitionStartedWallMs = 0L
                )
            }
            else -> state
        }
    }

    fun resume(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): GuidedRoutineSessionState {
        if (state.phase != GuidedRoutinePhase.PAUSED_STEP) return state
        return if (state.transitionAccumulatedMs > 0L) {
            state.copy(
                phase = GuidedRoutinePhase.TRANSITION_COUNTDOWN,
                transitionStartedRealtimeMs = nowRealtimeMs,
                transitionStartedWallMs = nowWallMs
            )
        } else {
            state.copy(
                phase = GuidedRoutinePhase.RUNNING_STEP,
                stepStartedRealtimeMs = nowRealtimeMs,
                stepStartedWallMs = nowWallMs
            )
        }
    }

    fun addExtraSeconds(state: GuidedRoutineSessionState, extraSeconds: Int): GuidedRoutineSessionState {
        val step = state.currentStep ?: return state
        if (!step.isTimed || extraSeconds <= 0) return state
        return state.copy(extraStepSeconds = state.extraStepSeconds + extraSeconds)
    }

    /**
     * Explicitly marks the current step completed and returns whether the habit should be credited
     * (`newlyCreditedHabit = true` only once per habit per session).
     */
    fun completeCurrentStep(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): Pair<GuidedRoutineSessionState, Boolean> {
        val step = state.currentStep ?: return state to false
        val elapsedSec = (currentStepElapsedMs(state, nowRealtimeMs, nowWallMs) / 1000L).toInt().coerceAtLeast(0)
        val newlyCredited = step.habitId !in state.completedHabitIds
        val updatedCompleted = state.completedHabitIds + step.habitId
        val updatedSkipped = state.skippedHabitIds - step.habitId
        val nextTotalActive = state.totalActiveDurationSeconds + elapsedSec
        val nextCreditedDur = if (step.isTimed && elapsedSec > 0) {
            state.creditedDurationSecondsByHabit + (step.habitId to max(state.creditedDurationSecondsByHabit[step.habitId] ?: 0, elapsedSec))
        } else {
            state.creditedDurationSecondsByHabit
        }

        val hasNext = state.currentStepIndex < state.steps.lastIndex
        val nextState = if (!hasNext) {
            state.copy(
                phase = GuidedRoutinePhase.COMPLETED,
                stepAccumulatedMs = 0L,
                stepStartedRealtimeMs = 0L,
                stepStartedWallMs = 0L,
                extraStepSeconds = 0,
                completedHabitIds = updatedCompleted,
                skippedHabitIds = updatedSkipped,
                creditedDurationSecondsByHabit = nextCreditedDur,
                totalActiveDurationSeconds = nextTotalActive
            )
        } else if (state.autoNextStep && state.transitionCountdownSeconds > 0) {
            state.copy(
                phase = GuidedRoutinePhase.TRANSITION_COUNTDOWN,
                stepAccumulatedMs = 0L,
                stepStartedRealtimeMs = 0L,
                stepStartedWallMs = 0L,
                extraStepSeconds = 0,
                transitionAccumulatedMs = 0L,
                transitionStartedRealtimeMs = nowRealtimeMs,
                transitionStartedWallMs = nowWallMs,
                completedHabitIds = updatedCompleted,
                skippedHabitIds = updatedSkipped,
                creditedDurationSecondsByHabit = nextCreditedDur,
                totalActiveDurationSeconds = nextTotalActive
            )
        } else if (state.autoNextStep) {
            state.copy(
                phase = GuidedRoutinePhase.RUNNING_STEP,
                currentStepIndex = state.currentStepIndex + 1,
                stepAccumulatedMs = 0L,
                stepStartedRealtimeMs = nowRealtimeMs,
                stepStartedWallMs = nowWallMs,
                extraStepSeconds = 0,
                completedHabitIds = updatedCompleted,
                skippedHabitIds = updatedSkipped,
                creditedDurationSecondsByHabit = nextCreditedDur,
                totalActiveDurationSeconds = nextTotalActive
            )
        } else {
            state.copy(
                phase = GuidedRoutinePhase.PAUSED_STEP,
                currentStepIndex = state.currentStepIndex + 1,
                stepAccumulatedMs = 0L,
                stepStartedRealtimeMs = 0L,
                stepStartedWallMs = 0L,
                extraStepSeconds = 0,
                completedHabitIds = updatedCompleted,
                skippedHabitIds = updatedSkipped,
                creditedDurationSecondsByHabit = nextCreditedDur,
                totalActiveDurationSeconds = nextTotalActive
            )
        }
        return nextState to newlyCredited
    }

    /**
     * Skips the current step. Skipped steps remain incomplete and are never falsely credited.
     * Preserves any legitimate partial elapsed seconds on timed steps via [GuidedRoutineTickOutcome].
     */
    fun skipCurrentStep(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): GuidedRoutineTickOutcome {
        val step = state.currentStep ?: return GuidedRoutineTickOutcome(state)
        val elapsedSec = (currentStepElapsedMs(state, nowRealtimeMs, nowWallMs) / 1000L).toInt().coerceAtLeast(0)
        val prevCredited = state.creditedDurationSecondsByHabit[step.habitId] ?: 0
        val deltaSec = if (step.isTimed && elapsedSec > prevCredited) elapsedSec - prevCredited else 0
        val nextCreditedDur = if (deltaSec > 0) {
            state.creditedDurationSecondsByHabit + (step.habitId to elapsedSec)
        } else {
            state.creditedDurationSecondsByHabit
        }
        val updatedSkipped = if (step.habitId in state.completedHabitIds) state.skippedHabitIds else state.skippedHabitIds + step.habitId
        val hasNext = state.currentStepIndex < state.steps.lastIndex
        val nextState = if (hasNext) {
            state.copy(
                phase = GuidedRoutinePhase.RUNNING_STEP,
                currentStepIndex = state.currentStepIndex + 1,
                stepAccumulatedMs = 0L,
                stepStartedRealtimeMs = nowRealtimeMs,
                stepStartedWallMs = nowWallMs,
                extraStepSeconds = 0,
                transitionAccumulatedMs = 0L,
                transitionStartedRealtimeMs = 0L,
                transitionStartedWallMs = 0L,
                skippedHabitIds = updatedSkipped,
                creditedDurationSecondsByHabit = nextCreditedDur,
                totalActiveDurationSeconds = state.totalActiveDurationSeconds + elapsedSec
            )
        } else {
            state.copy(
                phase = GuidedRoutinePhase.COMPLETED,
                stepAccumulatedMs = 0L,
                stepStartedRealtimeMs = 0L,
                stepStartedWallMs = 0L,
                extraStepSeconds = 0,
                transitionAccumulatedMs = 0L,
                transitionStartedRealtimeMs = 0L,
                transitionStartedWallMs = 0L,
                skippedHabitIds = updatedSkipped,
                creditedDurationSecondsByHabit = nextCreditedDur,
                totalActiveDurationSeconds = state.totalActiveDurationSeconds + elapsedSec
            )
        }
        return GuidedRoutineTickOutcome(
            state = nextState,
            partialDurationCreditHabitId = if (deltaSec > 0) step.habitId else null,
            partialDurationDeltaSeconds = deltaSec,
            advancedToNextStep = hasNext,
            routineCompleted = !hasNext
        )
    }

    fun previousStep(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): GuidedRoutineSessionState {
        if (state.steps.isEmpty()) return state
        val prevIdx = (state.currentStepIndex - 1).coerceAtLeast(0)
        return state.copy(
            phase = GuidedRoutinePhase.RUNNING_STEP,
            currentStepIndex = prevIdx,
            stepAccumulatedMs = 0L,
            stepStartedRealtimeMs = nowRealtimeMs,
            stepStartedWallMs = nowWallMs,
            extraStepSeconds = 0,
            transitionAccumulatedMs = 0L,
            transitionStartedRealtimeMs = 0L,
            transitionStartedWallMs = 0L
        )
    }

    fun tick(
        state: GuidedRoutineSessionState,
        nowRealtimeMs: Long,
        nowWallMs: Long
    ): GuidedRoutineTickOutcome {
        return when (state.phase) {
            GuidedRoutinePhase.RUNNING_STEP -> {
                val step = state.currentStep ?: return GuidedRoutineTickOutcome(state)
                if (!step.isTimed) return GuidedRoutineTickOutcome(state)
                val totalMs = currentStepTotalSeconds(state) * 1000L
                val elapsedMs = currentStepElapsedMs(state, nowRealtimeMs, nowWallMs)
                if (elapsedMs < totalMs) return GuidedRoutineTickOutcome(state)

                // Timer expired: preserve partial duration credit, DO NOT silently complete Boolean habits!
                val elapsedSec = (totalMs / 1000L).toInt().coerceAtLeast(1)
                val prevCredited = state.creditedDurationSecondsByHabit[step.habitId] ?: 0
                val deltaSec = (elapsedSec - prevCredited).coerceAtLeast(0)
                val nextCredited = if (deltaSec > 0) {
                    state.creditedDurationSecondsByHabit + (step.habitId to elapsedSec)
                } else {
                    state.creditedDurationSecondsByHabit
                }
                val nextTimedOut = state.timedOutHabitIds + step.habitId
                val nextTotalActive = state.totalActiveDurationSeconds + elapsedSec

                val hasNext = state.currentStepIndex < state.steps.lastIndex
                val nextState = when {
                    !state.autoNextStep -> state.copy(
                        phase = GuidedRoutinePhase.PAUSED_STEP,
                        stepAccumulatedMs = totalMs,
                        stepStartedRealtimeMs = 0L,
                        stepStartedWallMs = 0L,
                        timedOutHabitIds = nextTimedOut,
                        creditedDurationSecondsByHabit = nextCredited
                    )
                    !hasNext -> state.copy(
                        phase = GuidedRoutinePhase.COMPLETED,
                        stepAccumulatedMs = 0L,
                        stepStartedRealtimeMs = 0L,
                        stepStartedWallMs = 0L,
                        extraStepSeconds = 0,
                        timedOutHabitIds = nextTimedOut,
                        creditedDurationSecondsByHabit = nextCredited,
                        totalActiveDurationSeconds = nextTotalActive
                    )
                    state.transitionCountdownSeconds > 0 -> state.copy(
                        phase = GuidedRoutinePhase.TRANSITION_COUNTDOWN,
                        stepAccumulatedMs = 0L,
                        stepStartedRealtimeMs = 0L,
                        stepStartedWallMs = 0L,
                        extraStepSeconds = 0,
                        transitionAccumulatedMs = 0L,
                        transitionStartedRealtimeMs = nowRealtimeMs,
                        transitionStartedWallMs = nowWallMs,
                        timedOutHabitIds = nextTimedOut,
                        creditedDurationSecondsByHabit = nextCredited,
                        totalActiveDurationSeconds = nextTotalActive
                    )
                    else -> state.copy(
                        phase = GuidedRoutinePhase.RUNNING_STEP,
                        currentStepIndex = state.currentStepIndex + 1,
                        stepAccumulatedMs = 0L,
                        stepStartedRealtimeMs = nowRealtimeMs,
                        stepStartedWallMs = nowWallMs,
                        extraStepSeconds = 0,
                        timedOutHabitIds = nextTimedOut,
                        creditedDurationSecondsByHabit = nextCredited,
                        totalActiveDurationSeconds = nextTotalActive
                    )
                }
                GuidedRoutineTickOutcome(
                    state = nextState,
                    partialDurationCreditHabitId = if (deltaSec > 0) step.habitId else null,
                    partialDurationDeltaSeconds = deltaSec,
                    stepTimerExpired = true,
                    advancedToNextStep = state.autoNextStep && hasNext && state.transitionCountdownSeconds == 0,
                    routineCompleted = state.autoNextStep && !hasNext
                )
            }
            GuidedRoutinePhase.TRANSITION_COUNTDOWN -> {
                val remaining = transitionRemainingSeconds(state, nowRealtimeMs, nowWallMs)
                if (remaining > 0) return GuidedRoutineTickOutcome(state)
                val hasNext = state.currentStepIndex < state.steps.lastIndex
                val nextState = if (hasNext) {
                    state.copy(
                        phase = GuidedRoutinePhase.RUNNING_STEP,
                        currentStepIndex = state.currentStepIndex + 1,
                        stepAccumulatedMs = 0L,
                        stepStartedRealtimeMs = nowRealtimeMs,
                        stepStartedWallMs = nowWallMs,
                        extraStepSeconds = 0,
                        transitionAccumulatedMs = 0L,
                        transitionStartedRealtimeMs = 0L,
                        transitionStartedWallMs = 0L
                    )
                } else {
                    state.copy(
                        phase = GuidedRoutinePhase.COMPLETED,
                        transitionAccumulatedMs = 0L,
                        transitionStartedRealtimeMs = 0L,
                        transitionStartedWallMs = 0L
                    )
                }
                GuidedRoutineTickOutcome(
                    state = nextState,
                    advancedToNextStep = hasNext,
                    routineCompleted = !hasNext
                )
            }
            else -> GuidedRoutineTickOutcome(state)
        }
    }

    fun shouldYieldToActiveFocus(isFocusRunning: Boolean): Boolean = isFocusRunning

    /**
     * Reconstructs elapsed progress safely across process death or device reboot.
     * - If the monotonic uptime clock reset (`elapsedRealtimeMs < anchor`), folds the wall-clock
     *   delta into `stepAccumulatedMs` / `transitionAccumulatedMs` and re-anchors to the new boot.
     * - Advances through any expired timed step or transition countdown without inflating XP or
     *   silently completing Boolean habits.
     */
    fun recoverOnProcessOrReboot(
        state: GuidedRoutineSessionState,
        elapsedRealtimeMs: Long,
        wallClockMs: Long
    ): GuidedRoutineSessionState {
        val reanchored = when (state.phase) {
            GuidedRoutinePhase.RUNNING_STEP -> {
                if (state.stepStartedRealtimeMs > 0L && elapsedRealtimeMs < state.stepStartedRealtimeMs) {
                    val safeDelta = computeSafeDeltaMs(
                        startedRealtimeMs = state.stepStartedRealtimeMs,
                        startedWallMs = state.stepStartedWallMs,
                        nowRealtimeMs = elapsedRealtimeMs,
                        nowWallMs = wallClockMs
                    )
                    state.copy(
                        stepAccumulatedMs = state.stepAccumulatedMs + safeDelta,
                        stepStartedRealtimeMs = elapsedRealtimeMs,
                        stepStartedWallMs = wallClockMs
                    )
                } else {
                    state
                }
            }
            GuidedRoutinePhase.TRANSITION_COUNTDOWN -> {
                if (state.transitionStartedRealtimeMs > 0L && elapsedRealtimeMs < state.transitionStartedRealtimeMs) {
                    val safeDelta = computeSafeDeltaMs(
                        startedRealtimeMs = state.transitionStartedRealtimeMs,
                        startedWallMs = state.transitionStartedWallMs,
                        nowRealtimeMs = elapsedRealtimeMs,
                        nowWallMs = wallClockMs
                    )
                    state.copy(
                        transitionAccumulatedMs = state.transitionAccumulatedMs + safeDelta,
                        transitionStartedRealtimeMs = elapsedRealtimeMs,
                        transitionStartedWallMs = wallClockMs
                    )
                } else {
                    state
                }
            }
            else -> return state
        }
        return tick(reanchored, elapsedRealtimeMs, wallClockMs).state
    }
}

fun formatDurationClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
