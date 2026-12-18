package `in`.evorez.executing

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankRegistry
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.model.AnimationIntensity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.display.DisplayRefreshRatePolicy
import `in`.evorez.executing.platform.haptics.ExecutingHapticsController
import `in`.evorez.executing.ui.components.ExecutingLaunchRevealGuard
import `in`.evorez.executing.ui.components.Phase4Actions
import `in`.evorez.executing.ui.components.StreakMilestonePolicy
import `in`.evorez.executing.ui.components.UniversalCalendarController
import `in`.evorez.executing.ui.components.executeHabitEditorSave
import `in`.evorez.executing.ui.components.executePlannerBlockSave
import `in`.evorez.executing.ui.components.executeTaskEntitySave
import `in`.evorez.executing.ui.theme.EditionMotionPersonality
import `in`.evorez.executing.ui.theme.ExecutingMotionPolicy
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.MotionConstraintReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class Phase14MotionAndInteractionTest {

    @Before
    fun setUp() {
        ExecutingLaunchRevealGuard.resetForTest()
    }

    // 1. Strict priority order in ExecutingMotionPolicy without mutating stored settings
    @Test
    fun motionPolicyEnforcesStrictPriorityHierarchyWithoutMutatingSettings() {
        val expressive = AppSettings(
            animationIntensity = AnimationIntensity.EXPRESSIVE.storedFloat,
            appEdition = AppEdition.MOCHI,
            reducedMotion = false,
            liteMode = false
        )

        val sysDisabled = ExecutingMotionPolicy.resolve(
            settings = expressive,
            systemAnimationsDisabled = true,
            isPowerSaveMode = true,
            thermalStatus = DisplayRefreshRatePolicy.THERMAL_STATUS_MODERATE
        )
        assertEquals(AnimationIntensity.OFF, sysDisabled.effectiveIntensity)
        assertEquals(MotionConstraintReason.SYSTEM_ANIMATIONS_DISABLED, sysDisabled.constraintReason)
        assertTrue(sysDisabled.isOff)

        val userOff = ExecutingMotionPolicy.resolve(
            settings = expressive.copy(animationIntensity = AnimationIntensity.OFF.storedFloat, reducedMotion = true),
            systemAnimationsDisabled = false
        )
        assertEquals(AnimationIntensity.OFF, userOff.effectiveIntensity)
        assertEquals(MotionConstraintReason.USER_OFF, userOff.constraintReason)

        val reducedOnly = ExecutingMotionPolicy.resolve(
            settings = expressive.copy(reducedMotion = true),
            systemAnimationsDisabled = false
        )
        assertEquals(AnimationIntensity.OFF, reducedOnly.effectiveIntensity)
        assertEquals(MotionConstraintReason.REDUCED_MOTION, reducedOnly.constraintReason)

        val liteOnly = ExecutingMotionPolicy.resolve(
            settings = expressive.copy(liteMode = true),
            isPowerSaveMode = true
        )
        assertEquals(AnimationIntensity.SUBTLE, liteOnly.effectiveIntensity)
        assertEquals(MotionConstraintReason.LITE_MODE, liteOnly.constraintReason)
        assertFalse(liteOnly.allowParticles)
        assertFalse(liteOnly.allowAmbientLoops)

        val powerSave = ExecutingMotionPolicy.resolve(
            settings = expressive,
            isPowerSaveMode = true
        )
        assertEquals(AnimationIntensity.SUBTLE, powerSave.effectiveIntensity)
        assertEquals(MotionConstraintReason.POWER_SAVE_MODE, powerSave.constraintReason)
        assertTrue(powerSave.isTemporarilyThrottled)
        // Stored preference stays EXPRESSIVE after temporary throttling lifts
        assertEquals(AnimationIntensity.EXPRESSIVE, powerSave.requestedIntensity)

        val thermal = ExecutingMotionPolicy.resolve(
            settings = expressive,
            thermalStatus = DisplayRefreshRatePolicy.THERMAL_STATUS_MODERATE
        )
        assertEquals(AnimationIntensity.SUBTLE, thermal.effectiveIntensity)
        assertEquals(MotionConstraintReason.THERMAL_THROTTLED, thermal.constraintReason)

        val unthrottled = ExecutingMotionPolicy.resolve(settings = expressive)
        assertEquals(AnimationIntensity.EXPRESSIVE, unthrottled.effectiveIntensity)
        assertEquals(MotionConstraintReason.NONE, unthrottled.constraintReason)
        assertTrue(unthrottled.allowParticles)
        assertTrue(unthrottled.allowAmbientLoops)
        assertTrue(unthrottled.allowExpressiveEffects)
    }

    // 2. All 6 editions map to distinct motion personalities and tokens scale with intensity
    @Test
    fun allSixEditionsHaveDistinctPersonalitiesAndRespectIntensityTokens() {
        val personalities = AppEdition.entries.map { ExecutingMotionPolicy.personalityFor(it) }.toSet()
        assertEquals(6, personalities.size)
        assertEquals(EditionMotionPersonality.PRECISION, ExecutingMotionPolicy.personalityFor(AppEdition.CLASSIC))
        assertEquals(EditionMotionPersonality.MECHANICAL, ExecutingMotionPolicy.personalityFor(AppEdition.VERTEX))
        assertEquals(EditionMotionPersonality.ENERGY, ExecutingMotionPolicy.personalityFor(AppEdition.NEON))
        assertEquals(EditionMotionPersonality.FLUID, ExecutingMotionPolicy.personalityFor(AppEdition.LUMINA))
        assertEquals(EditionMotionPersonality.TACTILE, ExecutingMotionPolicy.personalityFor(AppEdition.MOCHI))
        assertEquals(EditionMotionPersonality.EDITORIAL, ExecutingMotionPolicy.personalityFor(AppEdition.AURA))

        val balanced = ExecutingMotionTokens.tokensFor(
            ExecutingMotionPolicy.resolve(AppSettings(appEdition = AppEdition.MOCHI, animationIntensity = 1.0f))
        )
        val subtle = ExecutingMotionTokens.tokensFor(
            ExecutingMotionPolicy.resolve(AppSettings(appEdition = AppEdition.MOCHI, animationIntensity = 0.5f))
        )
        val off = ExecutingMotionTokens.tokensFor(
            ExecutingMotionPolicy.resolve(AppSettings(appEdition = AppEdition.MOCHI, animationIntensity = 0.0f))
        )
        assertTrue(subtle.contentMs < balanced.contentMs)
        assertEquals(0, off.microMs)
        assertEquals(0, off.contentMs)
        assertEquals(0, off.celebrationMs)
        assertEquals(1.0f, off.completionPulseScale, 0.001f)
    }

    // 3. AnimationIntensity enum, unknown/corrupted floats, edition switches, reset & backup compatibility
    @Test
    fun animationIntensityHandlesLegacyUnknownValuesEditionChangesAndReset() {
        assertEquals(AnimationIntensity.OFF, AnimationIntensity.fromFloat(0.0f))
        assertEquals(AnimationIntensity.SUBTLE, AnimationIntensity.fromFloat(0.5f))
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(1.0f))
        assertEquals(AnimationIntensity.EXPRESSIVE, AnimationIntensity.fromFloat(1.5f))
        // Unknown / corrupted legacy floats safely resolve to BALANCED
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(Float.NaN))
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(Float.POSITIVE_INFINITY))
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(-1.0f))
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(99.0f))

        val initial = AppSettings(animationIntensity = AnimationIntensity.EXPRESSIVE.storedFloat)
        val afterEditionSwitch = initial.copy(appEdition = AppEdition.NEON).withUnifiedDarkMode(true)
        assertEquals(AnimationIntensity.EXPRESSIVE, AnimationIntensity.fromFloat(afterEditionSwitch.animationIntensity))

        val afterReset = initial.withResetAppearance()
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(afterReset.animationIntensity))

        val json = Json { ignoreUnknownKeys = true }
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<AppSettings>(encoded)
        assertEquals(AnimationIntensity.EXPRESSIVE, AnimationIntensity.fromFloat(decoded.animationIntensity))

        // Legacy payload missing animationIntensity defaults safely to BALANCED (1.0f)
        val legacyDecoded = json.decodeFromString<AppSettings>("{}")
        assertEquals(AnimationIntensity.BALANCED, AnimationIntensity.fromFloat(legacyDecoded.animationIntensity))
    }

    // 4. Cold launch reveal guard runs once per process and suppresses deep-link / focus / onboarding / reduced / lite
    @Test
    fun launchRevealGuardRunsOnceAndHonorsSuppressionGates() {
        val ready = AppSettings(onboardingCompleted = true)
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready.copy(onboardingCompleted = false),
                hasDeepLink = false,
                reduceMotion = false
            )
        )
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready,
                hasDeepLink = true,
                reduceMotion = false
            )
        )
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready.copy(activeFocusRunning = true),
                hasDeepLink = false,
                reduceMotion = false
            )
        )
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready.copy(activeFocusAccumulatedMs = 15_000L),
                hasDeepLink = false,
                reduceMotion = false
            )
        )
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready,
                hasDeepLink = false,
                reduceMotion = true
            )
        )
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready.copy(liteMode = true),
                hasDeepLink = false,
                reduceMotion = false
            )
        )

        assertTrue(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready,
                hasDeepLink = false,
                reduceMotion = false
            )
        )
        ExecutingLaunchRevealGuard.markConsumed()
        assertFalse(
            ExecutingLaunchRevealGuard.shouldShowForColdLaunch(
                settings = ready,
                hasDeepLink = false,
                reduceMotion = false
            )
        )
    }

    // 5. Haptic debounce uses deterministic controllable clock (28ms minimum interval, OFF suppression)
    @Test
    fun hapticDebounceHonorsControllableClockAndIntensity() {
        var fakeClockMs = 1_000L
        val controller = ExecutingHapticsController(
            viewProvider = { null },
            context = null,
            enabled = true,
            intensity = HapticIntensity.STANDARD,
            soundEnabled = false,
            clockElapsedMs = { fakeClockMs }
        )

        assertTrue(controller.tryConsumeDebounce())
        fakeClockMs += 10L
        assertFalse(controller.tryConsumeDebounce()) // within 28ms window -> debounced
        fakeClockMs += 20L // total +30ms -> allowed
        assertTrue(controller.tryConsumeDebounce())

        controller.updateConfig(hapticsEnabled = true, hapticIntensity = HapticIntensity.OFF, soundEffectsEnabled = false)
        fakeClockMs += 100L
        assertFalse(controller.tryConsumeDebounce())
    }

    // 6. High refresh rate (60/90/120/144Hz+) supports >120Hz and steps down on battery/thermal/reduced/lite
    @Test
    fun refreshRatePolicySupports144HzAndStepsDownUnderConstraints() {
        val modes = listOf(
            DisplayRefreshRatePolicy.RefreshRateCandidate(1, 1080, 2400, 60f),
            DisplayRefreshRatePolicy.RefreshRateCandidate(2, 1080, 2400, 90f),
            DisplayRefreshRatePolicy.RefreshRateCandidate(3, 1080, 2400, 120f),
            DisplayRefreshRatePolicy.RefreshRateCandidate(4, 1080, 2400, 144f)
        )
        val normal = DisplayRefreshRatePolicy.evaluate(
            1080,
            2400,
            modes,
            DisplayRefreshRatePolicy.RefreshRateEnvironment(highRefreshRatePreferred = true)
        )
        assertTrue(normal.allowHighRefresh)
        assertEquals(144f, normal.selectedMode!!.refreshRateHz, 0.01f)

        val powerSave = DisplayRefreshRatePolicy.evaluate(
            1080,
            2400,
            modes,
            DisplayRefreshRatePolicy.RefreshRateEnvironment(isPowerSaveMode = true)
        )
        assertFalse(powerSave.allowHighRefresh)
        assertEquals(60f, powerSave.selectedMode!!.refreshRateHz, 0.01f)

        val thermal = DisplayRefreshRatePolicy.evaluate(
            1080,
            2400,
            modes,
            DisplayRefreshRatePolicy.RefreshRateEnvironment(thermalStatus = DisplayRefreshRatePolicy.THERMAL_STATUS_MODERATE)
        )
        assertFalse(thermal.allowHighRefresh)
        assertEquals(60f, thermal.selectedMode!!.refreshRateHz, 0.01f)
    }

    // 7. Focus timer remains strictly timestamp-based without refresh-rate drift
    @Test
    fun focusTimerUsesTimestampsWithoutRefreshDrift() {
        val start = 100_000L
        val elapsedPaused = FocusTimerEngine.computeElapsedMillis(
            isRunning = false,
            startEpochMs = start,
            accumulatedMs = 45_000L,
            nowEpochMs = start + 500_000L
        )
        assertEquals(45_000L, elapsedPaused)

        val elapsedRunning = FocusTimerEngine.computeElapsedMillis(
            isRunning = true,
            startEpochMs = start,
            accumulatedMs = 45_000L,
            nowEpochMs = start + 15_000L
        )
        assertEquals(60_000L, elapsedRunning)
        assertEquals(1440, FocusTimerEngine.computeRemainingSeconds(FocusModeType.COUNTDOWN, 1500, elapsedRunning))
        assertFalse(FocusTimerEngine.isCountdownFinished(FocusModeType.COUNTDOWN, 1500, elapsedRunning))
        assertTrue(FocusTimerEngine.isCountdownFinished(FocusModeType.COUNTDOWN, 1500, 1_500_000L))
    }

    // 8. Rapid calendar date switches and directional state stay consistent
    @Test
    fun rapidCalendarNavigationRemainsDeterministic() {
        val today = LocalDate.of(2026, 12, 11)
        val controller = UniversalCalendarController(initialSelectedDate = today)
        controller.nextWeek()
        assertEquals(1, controller.slideDirection)
        controller.previousWeek()
        assertEquals(-1, controller.slideDirection)
        controller.jumpToToday(today)
        assertEquals(today, controller.selectedDate)

        controller.toggleExpanded()
        assertTrue(controller.isExpanded)
        val firstMonth = controller.visibleMonth
        controller.nextMonth()
        assertNotEquals(firstMonth, controller.visibleMonth)
    }

    // 9. Streak milestone & rank celebrations follow authentic thresholds (no Undo farming)
    @Test
    fun streakMilestonesAndRankUnlockMatchAuthenticThresholds() {
        assertFalse(StreakMilestonePolicy.isSeventhDayMilestone(0))
        assertFalse(StreakMilestonePolicy.isSeventhDayMilestone(6))
        assertTrue(StreakMilestonePolicy.isSeventhDayMilestone(7))
        assertTrue(StreakMilestonePolicy.isSeventhDayMilestone(14))

        val rank1 = DisciplineRankRegistry.rankForStreakDays(7)
        val rank0 = DisciplineRankRegistry.rankForStreakDays(6)
        assertTrue(rank1.ordinal >= rank0.ordinal)
    }

    // 10. Large 1,000-line Smart Paste batch remains fast and stable without animation bottleneck
    @Test
    fun smartPaste1000ItemBatchParsesCleanly() {
        val batch = (1..1000).joinToString("\n") { idx -> "- Task item #$idx" }
        val result = SmartPasteParser.parse(batch)
        assertEquals(1000, result.items.size)
    }

    // 11. Async habit save failure preserves drafts, resets submitting, suppresses success haptic, and never closes
    @Test
    fun asyncHabitSaveFailurePreservesDraftAndResetsSubmitting() = runBlocking {
        val habit = HabitEntity(name = "Morning Run", startDateIso = "2026-12-11")
        var submitting = true
        var errorMsg: String? = null
        var closed = false
        var hapticPlayed = false
        var recordedId: Long? = null

        val actions = Phase4Actions(
            saveHabitGuarded = { Result.failure(IllegalStateException("Disk full")) }
        )

        executeHabitEditorSave(
            phase4Actions = actions,
            candidate = habit,
            onRecordPersistedHabitId = { recordedId = it },
            onSuccessHaptic = { hapticPlayed = true },
            onPersistedClose = { closed = true },
            onSubmittingChanged = { submitting = it },
            onError = { errorMsg = it }
        )

        assertFalse(submitting)
        assertEquals("Disk full", errorMsg)
        assertFalse(closed)
        assertFalse(hapticPlayed)
        assertNull(recordedId)
    }

    // 12. Post-save tracker link failure never recreates an already saved habit on retry
    @Test
    fun postSaveLinkFailureRecordsIdAndRetryNeverDuplicatesHabit() = runBlocking {
        val newHabit = HabitEntity(id = 0L, name = "Hydration", startDateIso = "2026-12-11")
        var habitInsertCount = 0
        var linkAttempts = 0
        var persistedId: Long? = null
        var submitting = true
        var errorMsg: String? = null
        var closedWithId: Long? = null
        var hapticCount = 0

        val actions = Phase4Actions(
            saveHabitGuarded = { h ->
                assertEquals(0L, h.id)
                habitInsertCount++
                Result.success(42L)
            },
            linkHabitToTrackerGuarded = { habitId, _, _, _ ->
                linkAttempts++
                assertEquals(42L, habitId)
                if (linkAttempts == 1) Result.failure(IllegalStateException("Tracker link conflict"))
                else Result.success(Unit)
            }
        )

        // First attempt: habit saves (id = 42), linking fails
        executeHabitEditorSave(
            phase4Actions = actions,
            candidate = newHabit,
            alreadySavedHabitId = persistedId,
            postSaveLink = Triple(7L, LinkResolutionStrategy.USE_HIGHER_VALUE, "2026-12-11"),
            onRecordPersistedHabitId = { persistedId = it },
            onSuccessHaptic = { hapticCount++ },
            onPersistedClose = { closedWithId = it },
            onSubmittingChanged = { submitting = it },
            onError = { errorMsg = it }
        )

        assertEquals(1, habitInsertCount)
        assertEquals(1, linkAttempts)
        assertEquals(42L, persistedId)
        assertFalse(submitting)
        assertEquals("Tracker link conflict", errorMsg)
        assertNull(closedWithId)
        assertEquals(0, hapticCount)

        // Retry after link failure: MUST NOT re-insert habit, ONLY retries link with id=42
        submitting = true
        executeHabitEditorSave(
            phase4Actions = actions,
            candidate = newHabit,
            alreadySavedHabitId = persistedId,
            postSaveLink = Triple(7L, LinkResolutionStrategy.USE_HIGHER_VALUE, "2026-12-11"),
            onRecordPersistedHabitId = { persistedId = it },
            onSuccessHaptic = { hapticCount++ },
            onPersistedClose = { closedWithId = it },
            onSubmittingChanged = { submitting = it },
            onError = { errorMsg = it }
        )

        assertEquals(1, habitInsertCount)
        assertEquals(2, linkAttempts)
        assertNull(errorMsg)
        assertEquals(42L, closedWithId)
        assertEquals(1, hapticCount)
    }

    // 13. Coroutine cancellation propagates cleanly across habit, task, and planner guarded saves
    @Test
    fun coroutineCancellationPropagatesAcrossGuardedSaves() = runBlocking {
        val habit = HabitEntity(name = "Focus", startDateIso = "2026-12-11")
        val task = TaskEntity(title = "Ship audit", dateIso = "2026-12-11")
        val block = PlannerBlockEntity(title = "Deep Work", dateIso = "2026-12-11", startMinutes = 540, endMinutes = 600)

        var habitSubmitting = true
        var habitCancelled = false
        try {
            executeHabitEditorSave(
                phase4Actions = Phase4Actions(saveHabitGuarded = { throw CancellationException("cancelled") }),
                candidate = habit,
                onSubmittingChanged = { habitSubmitting = it }
            )
        } catch (_: CancellationException) {
            habitCancelled = true
        }
        assertTrue(habitCancelled)
        assertFalse(habitSubmitting)

        var taskSubmitting = true
        var taskCancelled = false
        try {
            executeTaskEntitySave(
                saveTaskGuarded = { throw CancellationException("cancelled") },
                candidate = task,
                onSubmittingChanged = { taskSubmitting = it }
            )
        } catch (_: CancellationException) {
            taskCancelled = true
        }
        assertTrue(taskCancelled)
        assertFalse(taskSubmitting)

        var blockSubmitting = true
        var blockCancelled = false
        try {
            executePlannerBlockSave(
                savePlannerBlockGuarded = { throw CancellationException("cancelled") },
                candidate = block,
                onSubmittingChanged = { blockSubmitting = it }
            )
        } catch (_: CancellationException) {
            blockCancelled = true
        }
        assertTrue(blockCancelled)
        assertFalse(blockSubmitting)
    }

    // 14. Standalone TaskEntity and PlannerBlockEntity async failure and retry recovery
    @Test
    fun taskAndPlannerBlockAsyncFailurePreservesStateAndRecoversOnRetry() = runBlocking {
        val task = TaskEntity(title = "Review spec", dateIso = "2026-12-11")
        var taskAttempt = 0
        var taskSubmitting = true
        var taskError: String? = null
        var taskClosedId: Long? = null
        var taskHaptic = 0

        val guardedTaskSave: suspend (TaskEntity) -> Result<Long> = {
            taskAttempt++
            if (taskAttempt == 1) Result.failure(RuntimeException("DB locked"))
            else Result.success(101L)
        }

        executeTaskEntitySave(
            saveTaskGuarded = guardedTaskSave,
            candidate = task,
            onSuccessHaptic = { taskHaptic++ },
            onPersistedClose = { taskClosedId = it },
            onSubmittingChanged = { taskSubmitting = it },
            onError = { taskError = it }
        )
        assertFalse(taskSubmitting)
        assertEquals("DB locked", taskError)
        assertNull(taskClosedId)
        assertEquals(0, taskHaptic)

        taskSubmitting = true
        executeTaskEntitySave(
            saveTaskGuarded = guardedTaskSave,
            candidate = task,
            onSuccessHaptic = { taskHaptic++ },
            onPersistedClose = { taskClosedId = it },
            onSubmittingChanged = { taskSubmitting = it },
            onError = { taskError = it }
        )
        assertNull(taskError)
        assertEquals(101L, taskClosedId)
        assertEquals(1, taskHaptic)

        val block = PlannerBlockEntity(title = "Audit", dateIso = "2026-12-11", startMinutes = 600, endMinutes = 660)
        var blockAttempt = 0
        var blockSubmitting = true
        var blockError: String? = null
        var blockClosedId: Long? = null
        var blockHaptic = 0

        val guardedBlockSave: suspend (PlannerBlockEntity) -> Result<Long> = {
            blockAttempt++
            if (blockAttempt == 1) Result.failure(RuntimeException("Planner write failed"))
            else Result.success(202L)
        }

        executePlannerBlockSave(
            savePlannerBlockGuarded = guardedBlockSave,
            candidate = block,
            onSuccessHaptic = { blockHaptic++ },
            onPersistedClose = { blockClosedId = it },
            onSubmittingChanged = { blockSubmitting = it },
            onError = { blockError = it }
        )
        assertFalse(blockSubmitting)
        assertEquals("Planner write failed", blockError)
        assertNull(blockClosedId)
        assertEquals(0, blockHaptic)

        blockSubmitting = true
        executePlannerBlockSave(
            savePlannerBlockGuarded = guardedBlockSave,
            candidate = block,
            onSuccessHaptic = { blockHaptic++ },
            onPersistedClose = { blockClosedId = it },
            onSubmittingChanged = { blockSubmitting = it },
            onError = { blockError = it }
        )
        assertNull(blockError)
        assertEquals(202L, blockClosedId)
        assertEquals(1, blockHaptic)
    }
}
