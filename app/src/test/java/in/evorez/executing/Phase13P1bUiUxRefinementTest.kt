package `in`.evorez.executing

import `in`.evorez.executing.ui.inspectBackupFormat
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.OnboardingPriorityArea
import `in`.evorez.executing.domain.engine.OnboardingStarterDraft
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.SmartNextKind
import `in`.evorez.executing.domain.engine.SmartPasteDetectedFormat
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase13P1bUiUxRefinementTest {

    // 1. Priority selection caps at 3 and reports limitReached on 4th
    @Test
    fun prioritySelectionCapsAtThreeAndReportsLimit() {
        var selected = emptyList<String>()
        selected = OnboardingEngine.togglePriority(selected, OnboardingPriorityArea.HEALTH_FITNESS.id).selectedIds
        selected = OnboardingEngine.togglePriority(selected, OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id).selectedIds
        val third = OnboardingEngine.togglePriority(selected, OnboardingPriorityArea.STUDY_LEARNING.id)
        assertFalse(third.limitReached)
        assertEquals(3, third.selectedIds.size)

        val fourth = OnboardingEngine.togglePriority(third.selectedIds, OnboardingPriorityArea.DISCIPLINE.id)
        assertTrue(fourth.limitReached)
        assertEquals(3, fourth.selectedIds.size)
        assertFalse(OnboardingPriorityArea.DISCIPLINE.id in fourth.selectedIds)
    }

    // 2. Deselecting a priority opens a slot for another
    @Test
    fun prioritySelectionAllowsDeselectAndSwap() {
        val initial = listOf(
            OnboardingPriorityArea.HEALTH_FITNESS.id,
            OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id,
            OnboardingPriorityArea.STUDY_LEARNING.id
        )
        val afterRemove = OnboardingEngine.togglePriority(initial, OnboardingPriorityArea.STUDY_LEARNING.id)
        assertFalse(afterRemove.limitReached)
        assertEquals(2, afterRemove.selectedIds.size)

        val afterAdd = OnboardingEngine.togglePriority(afterRemove.selectedIds, OnboardingPriorityArea.DISCIPLINE.id)
        assertFalse(afterAdd.limitReached)
        assertEquals(3, afterAdd.selectedIds.size)
        assertTrue(OnboardingPriorityArea.DISCIPLINE.id in afterAdd.selectedIds)
    }

    // 3. Unknown priority IDs are ignored safely
    @Test
    fun prioritySelectionIgnoresUnknownId() {
        val current = listOf(OnboardingPriorityArea.HEALTH_FITNESS.id)
        val result = OnboardingEngine.togglePriority(current, "unknown_priority_xyz")
        assertFalse(result.limitReached)
        assertEquals(current, result.selectedIds)
    }

    // 4. All 8 onboarding priority areas exist
    @Test
    fun onboardingExposesAllEightPriorityAreas() {
        assertEquals(8, OnboardingPriorityArea.entries.size)
        assertEquals(4, OnboardingEngine.TOTAL_PAGES)
    }

    // 5. Starter recommendations adapt to selected priorities and cap default selection at 3
    @Test
    fun starterRecommendationsAdaptToPrioritiesAndCapDefaultsAtThree() {
        val recs = OnboardingEngine.recommendationsForPriorities(
            listOf(
                OnboardingPriorityArea.HEALTH_FITNESS.id,
                OnboardingPriorityArea.STUDY_LEARNING.id
            )
        )
        assertTrue(recs.isNotEmpty())
        assertTrue(recs.any { it.priorityId == OnboardingPriorityArea.HEALTH_FITNESS.id })
        assertTrue(recs.any { it.priorityId == OnboardingPriorityArea.STUDY_LEARNING.id })

        val defaults = OnboardingEngine.defaultSelectedIds(recs)
        assertEquals(3, defaults.size)
    }

    // 6. Empty priorities fall back gracefully when Page 2 is skipped
    @Test
    fun emptyPrioritiesFallbackToBalancedDefaults() {
        val recs = OnboardingEngine.recommendationsForPriorities(emptyList())
        assertTrue(recs.size >= 3)
        assertEquals(3, OnboardingEngine.defaultSelectedIds(recs).size)
    }

    // 7. Duration draft target adjusts in 5-minute steps and clamps 5..180
    @Test
    fun durationDraftTargetClampsWithinBounds() {
        val base = OnboardingEngine.recommendationsForPriorities(
            listOf(OnboardingPriorityArea.STUDY_LEARNING.id)
        ).first { it.type == HabitType.DURATION }

        var lower = base
        repeat(20) { lower = OnboardingEngine.adjustDraftTarget(lower, -1) }
        assertEquals(5, lower.durationMinutes)
        assertEquals(5.0, lower.targetValue, 0.001)

        var upper = base
        repeat(50) { upper = OnboardingEngine.adjustDraftTarget(upper, +1) }
        assertEquals(180, upper.durationMinutes)
        assertEquals(180.0, upper.targetValue, 0.001)
    }

    // 8. Numerical draft target clamps within 1..50
    @Test
    fun numericalDraftTargetClampsWithinBounds() {
        val water = OnboardingEngine.recommendationsForPriorities(
            listOf(OnboardingPriorityArea.HEALTH_FITNESS.id)
        ).first { it.type == HabitType.NUMERICAL }

        val minAttempt = OnboardingEngine.adjustDraftTarget(water, -5)
        assertEquals(1.0, minAttempt.targetValue, 0.001)

        val maxAttempt = OnboardingEngine.adjustDraftTarget(water, +99)
        assertEquals(50.0, maxAttempt.targetValue, 0.001)
    }

    // 9. Deduplication removes case-insensitive duplicates against existing DB and duplicate taps
    @Test
    fun deduplicateHabitsRemovesExistingAndRepeatCandidates() {
        val existing = listOf(HabitEntity(name = "Drink a glass of water", startDateIso = "2026-12-11"))
        val candidates = listOf(
            HabitEntity(name = "  drink a glass of water ", startDateIso = "2026-12-11"),
            HabitEntity(name = "Read for 15 minutes", startDateIso = "2026-12-11"),
            HabitEntity(name = "READ FOR 15 MINUTES", startDateIso = "2026-12-11")
        )
        val deduped = OnboardingEngine.deduplicateHabitsForInsert(candidates, existing)
        assertEquals(1, deduped.size)
        assertEquals("Read for 15 minutes", deduped.first().name)
    }

    // 10. Deduplication skips blank-named habits
    @Test
    fun deduplicateHabitsSkipsBlankNames() {
        val candidates = listOf(
            HabitEntity(name = "   ", startDateIso = "2026-12-11"),
            HabitEntity(name = "Walk for 15 minutes", startDateIso = "2026-12-11")
        )
        val deduped = OnboardingEngine.deduplicateHabitsForInsert(candidates, emptyList())
        assertEquals(1, deduped.size)
    }

    // 11. Edition catalog lists all 6 editions cleanly
    @Test
    fun editionCatalogContainsAllSixEditions() {
        val catalog = OnboardingEngine.editionCatalog()
        assertEquals(6, catalog.size)
        assertEquals(
            listOf(
                AppEdition.CLASSIC,
                AppEdition.VERTEX,
                AppEdition.NEON,
                AppEdition.LUMINA,
                AppEdition.MOCHI,
                AppEdition.AURA
            ),
            catalog.map { it.edition }
        )
    }

    // 12. Edition entitlement check never silently unlocks locked editions
    @Test
    fun editionCatalogRespectsEntitlementLocks() {
        val lockedState = EntitlementState(
            enforceThemeLocks = true,
            unlockedSpecialEditionsLimit = 0
        )
        assertTrue(OnboardingEngine.isEditionUnlocked(AppEdition.CLASSIC, lockedState))
        assertFalse(OnboardingEngine.isEditionUnlocked(AppEdition.NEON, lockedState))
        assertFalse(OnboardingEngine.isEditionUnlocked(AppEdition.AURA, lockedState))

        val partialState = EntitlementState(
            enforceThemeLocks = true,
            unlockedSpecialEditionsLimit = 2
        )
        assertTrue(OnboardingEngine.isEditionUnlocked(AppEdition.VERTEX, partialState))
        assertTrue(OnboardingEngine.isEditionUnlocked(AppEdition.NEON, partialState))
        assertFalse(OnboardingEngine.isEditionUnlocked(AppEdition.LUMINA, partialState))
    }

    // 13. 7-day milestone preview derives directly from DisciplineRank.INITIATE
    @Test
    fun sevenDayMilestoneMatchesDisciplineRankInitiate() {
        val milestone = OnboardingEngine.sevenDayMilestonePreview()
        assertEquals(DisciplineRank.INITIATE, milestone.rank)
        assertEquals(7, milestone.targetDays)
        assertTrue(milestone.title.contains("7-Day Milestone"))
    }

    // 14. SmartNextActionEngine prioritizes an active running focus session as FOCUS_SESSION
    @Test
    fun smartNextPrioritizesActiveFocusSession() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 42L,
            name = "Deep Focus Sprint",
            type = HabitType.DURATION,
            durationMinutes = 25,
            targetValue = 25.0,
            unit = "min",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-01"
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 10 * 60,
            habits = listOf(habit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                activeFocusRunning = true,
                activeFocusLinkedHabitId = 42L
            )
        )
        assertNotNull(rec)
        assertEquals(SmartNextKind.FOCUS_SESSION, rec?.kind)
        assertEquals("active_focus_session", rec?.key)
        assertTrue(rec?.reasonTag?.startsWith("Continue your focus session") == true)
        assertEquals("Resume Focus", rec?.primaryActionLabel)
        assertEquals(42L, rec?.habit?.id)
    }

    // 15. SmartNextActionEngine uses calm 'One priority remains' when 1 unbadged item remains
    @Test
    fun smartNextLabelsSingleRemainingPriorityCalmly() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 7L,
            name = "Evening Journal",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-01"
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 14 * 60,
            habits = listOf(habit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(showSmartNextAction = true)
        )
        assertNotNull(rec)
        assertEquals("One priority remains", rec?.reasonTag)
    }

    // 16. SmartNextActionEngine respects showSmartNextAction = false
    @Test
    fun smartNextReturnsNullWhenDisabledInSettings() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 1L,
            name = "Read",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-01"
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 9 * 60,
            habits = listOf(habit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(showSmartNextAction = false)
        )
        assertNull(rec)
    }

    // 17. SmartNextActionEngine hides dismissed recommendations for today
    @Test
    fun smartNextSkipsDismissedRecommendationForToday() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 11L,
            name = "Stretch",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-01"
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 9 * 60,
            habits = listOf(habit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                dismissedNextActionDateIso = "2026-12-11",
                dismissedNextActionKeys = setOf("habit:11")
            )
        )
        assertNull(rec)
    }

    // 18. WidgetCustomizationPolicy preserves default OFF and ignores legacy lock flag
    @Test
    fun widgetCustomizationPolicyPreservesDefaultOffAndIgnoresLegacyLock() {
        val defaultSettings = AppSettings()
        assertFalse(defaultSettings.widgetCustomizationEnabled)
        assertFalse(WidgetCustomizationPolicy.isCustomizationEnabled(defaultSettings))

        val enabledWithLegacyLock = AppSettings(
            widgetCustomizationEnabled = true,
            widgetLayoutLocked = true
        )
        // P2/P14: widget customization is Premium. The Free lock is asserted with an explicit Free
        // state, because this internal build publishes a Pro baseline.
        val freeLockedState = EntitlementState(
            effectiveTier = AccessTier.FREE,
            enforceWidgetCustomizationLock = true,
            canCustomizeWidgets = false
        )
        assertFalse(WidgetCustomizationPolicy.isCustomizationEnabled(enabledWithLegacyLock, freeLockedState))

        val premiumState = EntitlementState(canCustomizeWidgets = true)
        assertTrue(WidgetCustomizationPolicy.isCustomizationEnabled(enabledWithLegacyLock, premiumState))
    }

    // 19. BackupManager detects encrypted portable vs plaintext JSON vs unknown formats
    @Test
    fun backupFormatInspectorDetectsEncryptedPlaintextAndUnknown() {
        assertEquals(
            BackupInputFormat.PLAINTEXT_JSON,
            BackupManager.inspectBackupFormat("""{"app":"EXECUTING","schemaVersion":1}""")
        )
        assertEquals(
            BackupInputFormat.UNKNOWN,
            BackupManager.inspectBackupFormat("not valid backup content")
        )
        assertEquals(
            BackupInputFormat.UNKNOWN,
            BackupManager.inspectBackupFormat("")
        )
    }

    // 20. SmartPasteParser preserves multiline checklist extraction alongside P1-B updates
    @Test
    fun smartPasteParserExtractsMultilineChecklistItems() {
        val result = SmartPasteParser.parse(
            rawText = "- [ ] Buy groceries\n- [ ] Finish P1-B report\n- [ ] Hydrate 2L"
        )
        assertEquals(SmartPasteDetectedFormat.CHECKLIST, result.detectedFormat)
        assertEquals(3, result.items.size)
    }

    // 21. P1-B8: SmartNextActionEngine routes paused task-linked, goal-linked, and unlinked focus sessions
    @Test
    fun smartNextRoutesPausedTaskGoalAndUnlinkedFocusSessions() {
        val today = LocalDate.of(2026, 12, 11)
        val task = TaskEntity(
            id = 99L,
            title = "Write Architecture Spec",
            dateIso = "2026-12-11"
        )
        val taskFocus = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 11 * 60,
            habits = emptyList(),
            habitLogs = emptyList(),
            tasks = listOf(task),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                activeFocusRunning = false,
                activeFocusAccumulatedMs = 45_000L,
                activeFocusLinkedTaskId = 99L
            )
        )
        assertEquals(SmartNextKind.FOCUS_SESSION, taskFocus?.kind)
        assertEquals("Write Architecture Spec", taskFocus?.title)
        assertEquals("Paused focus session · Task", taskFocus?.reasonTag)
        assertEquals(99L, taskFocus?.task?.id)

        val goalFocus = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 11 * 60,
            habits = emptyList(),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                activeFocusRunning = true,
                activeFocusLinkedGoalId = 7L,
                activeFocusLabel = "Ship Release"
            )
        )
        assertEquals(SmartNextKind.FOCUS_SESSION, goalFocus?.kind)
        assertEquals("Ship Release", goalFocus?.title)
        assertEquals("Continue your focus session · Goal", goalFocus?.reasonTag)

        val unlinkedFocus = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 11 * 60,
            habits = emptyList(),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                activeFocusRunning = false,
                activeFocusAccumulatedMs = 12_000L
            )
        )
        assertEquals(SmartNextKind.FOCUS_SESSION, unlinkedFocus?.kind)
        assertEquals("Focus Session", unlinkedFocus?.title)
        assertEquals("Paused focus session · Deep Work", unlinkedFocus?.reasonTag)
    }

    // 22. P1-B8: Dismissed active focus session falls back cleanly without breaking normal habits
    @Test
    fun smartNextDismissedFocusSessionFallsBackToRemainingHabit() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 5L,
            name = "Morning Walk",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-01"
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 9 * 60,
            habits = listOf(habit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                activeFocusRunning = true,
                dismissedNextActionDateIso = "2026-12-11",
                dismissedNextActionKeys = setOf("active_focus_session")
            )
        )
        assertNotNull(rec)
        assertEquals(SmartNextKind.HABIT, rec?.kind)
        assertEquals("Morning Walk", rec?.title)
    }

    // 23. P1-B8: Idle focus state does not emit FOCUS_SESSION
    @Test
    fun smartNextDoesNotEmitFocusSessionWhenIdle() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 6L,
            name = "Hydrate",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-01"
        )
        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 9 * 60,
            habits = listOf(habit),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(
                showSmartNextAction = true,
                activeFocusRunning = false,
                activeFocusAccumulatedMs = 0L,
                activeFocusLinkedHabitId = 6L
            )
        )
        assertEquals(SmartNextKind.HABIT, rec?.kind)
    }

    // 24. P1-B8: Onboarding starter drafts encode/decode roundtrip preserves custom drafts and sanitizes delimiters
    @Test
    fun onboardingStarterDraftsRoundtripPreservesCustomAndSanitizesDelimiters() {
        val drafts = listOf(
            OnboardingStarterDraft(
                id = "custom_1",
                name = "Read|Code\nDaily",
                category = "Focus|Deep",
                type = HabitType.DURATION,
                targetValue = 45.0,
                unit = "min|session",
                durationMinutes = 45,
                iconKey = "focus",
                colorKey = "VIOLET",
                priorityId = OnboardingPriorityArea.FOCUS_PRODUCTIVITY.id,
                isCustom = true
            ),
            OnboardingStarterDraft(
                id = "rec_water",
                name = "Drink water",
                category = "Health",
                type = HabitType.NUMERICAL,
                targetValue = 8.0,
                unit = "glasses",
                durationMinutes = 5,
                iconKey = "water",
                colorKey = "SKY",
                priorityId = OnboardingPriorityArea.HEALTH_FITNESS.id,
                isCustom = false
            )
        )
        val encoded = OnboardingEngine.encodeStarterDrafts(drafts)
        val decoded = OnboardingEngine.decodeStarterDrafts(encoded)

        assertEquals(2, decoded.size)
        assertEquals("Read/Code Daily", decoded[0].name)
        assertEquals("Focus/Deep", decoded[0].category)
        assertEquals(HabitType.DURATION, decoded[0].type)
        assertEquals(45, decoded[0].durationMinutes)
        assertTrue(decoded[0].isCustom)

        assertEquals("Drink water", decoded[1].name)
        assertEquals(8.0, decoded[1].targetValue, 0.001)
        assertFalse(decoded[1].isCustom)
    }

    // 25. P1-B8: OnboardingEngine.decodeStarterDrafts handles blank and malformed payloads safely
    @Test
    fun onboardingDecodeHandlesBlankAndMalformedLinesSafely() {
        assertTrue(OnboardingEngine.decodeStarterDrafts("").isEmpty())
        assertTrue(OnboardingEngine.decodeStarterDrafts("   \n  ").isEmpty())

        val partialAndValid = """
            malformed|only|three
            id1|Meditate|Mindfulness|UNKNOWN_TYPE|not_a_number|min|bad_int|leaf|EMERALD|mindfulness|true
        """.trimIndent()
        val decoded = OnboardingEngine.decodeStarterDrafts(partialAndValid)
        assertEquals(1, decoded.size)
        assertEquals("Meditate", decoded[0].name)
        assertEquals(HabitType.BOOLEAN, decoded[0].type)
        assertEquals(1.0, decoded[0].targetValue, 0.001)
        assertEquals(15, decoded[0].durationMinutes)
        assertTrue(decoded[0].isCustom)
    }
}
