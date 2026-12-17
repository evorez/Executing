package `in`.evorez.executing

import `in`.evorez.executing.data.backup.BackupDataBody
import `in`.evorez.executing.data.backup.BackupEnvelope
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.CompletionCelebrationPolicy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class Phase1ConsistencyAndStatsTest {

    private fun habit(
        id: Long,
        startDateIso: String = "2026-12-01",
        scheduleType: ScheduleType = ScheduleType.DAILY,
        archived: Boolean = false,
        type: HabitType = HabitType.BOOLEAN,
        target: Double = 1.0,
        startTimeMinutes: Int? = null,
        reminderTimeMinutes: Int? = null,
        reminderMode: ReminderMode = ReminderMode.NONE
    ) = HabitEntity(
        id = id,
        name = "Habit $id",
        type = type,
        targetValue = target,
        scheduleType = scheduleType,
        scheduleDaysMask = 0b1111111,
        startDateIso = startDateIso,
        startTimeMinutes = startTimeMinutes,
        reminderTimeMinutes = reminderTimeMinutes,
        reminderMode = reminderMode,
        reminderEnabled = reminderMode != ReminderMode.NONE && (reminderTimeMinutes ?: startTimeMinutes) != null,
        isArchived = archived,
        createdAtMillis = 0L
    )

    @Test
    fun normalizeHabitForSave_preservesIndependentStartTimeAndReminderTime() {
        val input = habit(
            id = 1L,
            startTimeMinutes = 9 * 60,
            reminderTimeMinutes = 8 * 60 + 45,
            reminderMode = ReminderMode.NOTIFICATION
        )
        val saved = ExecutingRepository.normalizeHabitForSave(input)
        assertEquals(9 * 60, saved.startTimeMinutes)
        assertEquals(8 * 60 + 45, saved.reminderTimeMinutes)
        assertTrue(saved.reminderEnabled)

        val reminderOnly = habit(
            id = 2L,
            startTimeMinutes = null,
            reminderTimeMinutes = 19 * 60,
            reminderMode = ReminderMode.ALARM
        )
        val savedReminderOnly = ExecutingRepository.normalizeHabitForSave(reminderOnly)
        assertNull(savedReminderOnly.startTimeMinutes)
        assertEquals(19 * 60, savedReminderOnly.reminderTimeMinutes)
        assertTrue(savedReminderOnly.reminderEnabled)
    }

    @Test
    fun habitsForDate_includesFutureStartDateOnTargetDay_andArchivedWithHistoricalLog() {
        val dec11 = LocalDate.of(2026, 12, 11)
        val dec15 = LocalDate.of(2026, 12, 15)
        val futureOnce = habit(1L, startDateIso = "2026-12-15", scheduleType = ScheduleType.ONCE)
        val archivedDoneOnDec11 = habit(2L, startDateIso = "2026-12-01", archived = true)
        val archivedUnlogged = habit(3L, startDateIso = "2026-12-01", archived = true)

        val dec11Logs = mapOf(
            2L to HabitLogEntity(habitId = 2L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val onDec11 = HabitScheduleEngine.habitsForDate(
            listOf(futureOnce, archivedDoneOnDec11, archivedUnlogged),
            dec11Logs,
            dec11
        )
        assertEquals(listOf(2L), onDec11.map { it.id })

        val onDec15 = HabitScheduleEngine.habitsForDate(
            listOf(futureOnce, archivedDoneOnDec11, archivedUnlogged),
            emptyMap(),
            dec15
        )
        assertEquals(listOf(1L), onDec15.map { it.id })
    }

    @Test
    fun summarizeDay_exposesActualCompletionOnDayOne_evenWhenHistoryThresholdNotMet() {
        val today = LocalDate.of(2026, 12, 11)
        val h1 = habit(1L, startDateIso = "2026-12-11")
        val h2 = habit(2L, startDateIso = "2026-12-11")
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        assertFalse(ExecutionStatsCalculator.hasSufficientAppHistory(listOf(h1, h2), logs, today))
        val daySummary = ExecutionStatsCalculator.summarizeDay(listOf(h1, h2), logs.associateBy { it.habitId }, today, today)
        assertEquals(2, daySummary.scheduledCount)
        assertEquals(1, daySummary.completedCount)
        assertEquals(50, daySummary.ratePercent)
    }

    @Test
    fun summarizeDay_matchesSummarizeRangeForSingleDay_includingArchivedLogs() {
        val today = LocalDate.of(2026, 12, 11)
        val target = LocalDate.of(2026, 12, 9)
        val h1 = habit(1L, startDateIso = "2026-12-01", archived = false)
        val h2 = habit(2L, startDateIso = "2026-12-01", archived = true)
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val daySummary = ExecutionStatsCalculator.summarizeDay(listOf(h1, h2), logs.associateBy { it.habitId }, target, today)
        val rangeSummary = ExecutionStatsCalculator.summarizeRange(listOf(h1, h2), logs, target, target, today)

        assertEquals(2, daySummary.scheduledCount)
        assertEquals(2, daySummary.completedCount)
        assertEquals(rangeSummary.scheduledCount, daySummary.scheduledCount)
        assertEquals(rangeSummary.completedCount, daySummary.completedCount)
        assertEquals(100, daySummary.ratePercent)
    }

    @Test
    fun summarizeFocus_aggregatesMultipleShortWorkSessionsBeforeDividingBy60() {
        val d1 = LocalDate.of(2026, 12, 10)
        val d2 = LocalDate.of(2026, 12, 11)
        val sessions = listOf(
            FocusSessionEntity(
                id = 1L,
                dateIso = "2026-12-10",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = 40,
                startedAtMillis = 1000L,
                endedAtMillis = 41000L,
                completed = true
            ),
            FocusSessionEntity(
                id = 2L,
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.SHORT_BREAK,
                plannedSeconds = 300,
                elapsedSeconds = 300,
                startedAtMillis = 2000L,
                endedAtMillis = 302000L,
                completed = true
            ),
            FocusSessionEntity(
                id = 3L,
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = 40,
                startedAtMillis = 3000L,
                endedAtMillis = 43000L,
                completed = true
            )
        )

        val total = ExecutionStatsCalculator.summarizeFocus(sessions, d1, d2)
        // 40s + 40s = 80s -> 1 whole minute (breaks excluded; short sessions aggregated before / 60)
        assertEquals(1, total.totalMinutes)
        assertEquals(2, total.totalSessions)
        assertEquals(2, total.completedSessions)
    }

    @Test
    fun computeBestTimeWindow_returnsNullWithoutEvidence_andComputesBucketWithEvidence() {
        val zone = ZoneId.of("UTC")
        val morningHabits = listOf(habit(1L, startTimeMinutes = 9 * 60), habit(2L), habit(3L))
        assertNull(
            ExecutionStatsCalculator.computeBestTimeWindow(
                habits = morningHabits,
                logs = listOf(
                    HabitLogEntity(
                        habitId = 1L,
                        dateIso = "2026-12-11",
                        state = HabitDayState.COMPLETED,
                        updatedAtMillis = ZonedDateTime.of(2026, 12, 11, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
                    )
                ),
                focusSessions = emptyList(),
                minEvidenceCount = 3,
                zoneId = zone
            )
        )

        val afternoonHabits = (1L..3L).map { id -> habit(id, startTimeMinutes = 14 * 60 + 30) }
        val afternoonLogs = (1..3).map { idx ->
            HabitLogEntity(
                habitId = idx.toLong(),
                dateIso = "2026-12-11",
                state = HabitDayState.COMPLETED,
                updatedAtMillis = ZonedDateTime.of(2026, 12, 11, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
            )
        }
        assertEquals(
            "Afternoons",
            ExecutionStatsCalculator.computeBestTimeWindow(
                habits = afternoonHabits,
                logs = afternoonLogs,
                focusSessions = emptyList(),
                minEvidenceCount = 3,
                zoneId = zone
            )
        )
    }

    @Test
    fun compareWeekly_usesAuthoritativeFocusSummary() {
        val today = LocalDate.of(2026, 12, 11)
        val h = habit(1L, type = HabitType.DURATION, target = 60.0)
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 60.0)
        )
        val sessions = listOf(
            FocusSessionEntity(
                id = 1L,
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1200,
                elapsedSeconds = 1200,
                startedAtMillis = 1000L,
                endedAtMillis = 1201000L,
                completed = true
            )
        )
        val comparison = AnalyticsCalculator.compareWeekly(listOf(h), logs, sessions, today)
        assertEquals(20, comparison.focusMinutesCurrent)
    }

    @Test
    fun defaultAppSettings_hasCloudSyncDisabledByDefault() {
        val defaults = AppSettings()
        assertFalse(defaults.cloudSyncEnabled)
        assertEquals("", defaults.cloudSyncUri)
        assertEquals(0L, defaults.lastCloudSyncAtMillis)
    }

    @Test
    fun backupValidation_rejectsBlankChecksumAndCorruptedHabitIds() {
        val canonical = Json { prettyPrint = false; ignoreUnknownKeys = false; encodeDefaults = true }
        val pretty = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

        val badChecksumEnvelope = BackupEnvelope(checksumSha256 = "", data = BackupDataBody())
        assertTrue(BackupManager.validateAndPreview(pretty.encodeToString(badChecksumEnvelope)) is BackupValidationResult.Invalid)

        val duplicateBody = BackupDataBody(
            habits = listOf(habit(10L), habit(10L))
        )
        val dupDigest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.encodeToString(duplicateBody).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val dupEnvelope = BackupEnvelope(checksumSha256 = dupDigest, data = duplicateBody)
        assertTrue(BackupManager.validateAndPreview(pretty.encodeToString(dupEnvelope)) is BackupValidationResult.Invalid)
    }

    @Test
    fun completionCelebrationPolicy_triggersOnlyOncePerDay() {
        // Initial transition from incomplete -> all done triggers celebration
        assertTrue(
            CompletionCelebrationPolicy.shouldTrigger(
                onboardingCompleted = true,
                previous = 2 to 3,
                current = 3 to 3,
                alreadyCelebratedToday = false
            )
        )
        // Re-completing after unchecking on the same day does NOT re-trigger full celebration
        assertFalse(
            CompletionCelebrationPolicy.shouldTrigger(
                onboardingCompleted = true,
                previous = 2 to 3,
                current = 3 to 3,
                alreadyCelebratedToday = true
            )
        )
    }

    @Test
    fun focusTimerEngine_detectsCountdownCompletionInPomodoroAndCountdown() {
        assertFalse(FocusTimerEngine.isCountdownFinished(FocusModeType.POMODORO, 1500, 1499_000L))
        assertTrue(FocusTimerEngine.isCountdownFinished(FocusModeType.POMODORO, 1500, 1500_000L))
        assertTrue(FocusTimerEngine.isCountdownFinished(FocusModeType.COUNTDOWN, 900, 901_000L))
        assertFalse(FocusTimerEngine.isCountdownFinished(FocusModeType.STOPWATCH, 900, 900_000L))
    }

    @Test
    fun defaultAppSettings_hidesJournalPreviewsByDefault_andResolvesWeekStart() {
        val defaults = AppSettings()
        assertFalse(defaults.showJournalPreviews)
        assertFalse(defaults.canShowJournalPreviews())
        assertEquals(DayOfWeek.MONDAY, defaults.resolvedFirstDayOfWeek())

        // Respects App Lock even when preview toggle is enabled
        val lockedWithToggle = AppSettings(showJournalPreviews = true, appLockEnabled = true)
        assertFalse(lockedWithToggle.canShowJournalPreviews())

        val unlockedWithToggle = AppSettings(showJournalPreviews = true, appLockEnabled = false)
        assertTrue(unlockedWithToggle.canShowJournalPreviews())

        assertEquals(DayOfWeek.SUNDAY, AppSettings(weekStartDay = 7).resolvedFirstDayOfWeek())
        assertEquals(DayOfWeek.SUNDAY, AppSettings(weekStartDay = 0).resolvedFirstDayOfWeek(Locale.US))
    }

    @Test
    fun focusSummary_aggregatesShortFocusSessionsCorrectly() {
        val today = LocalDate.of(2026, 12, 11)
        val sessions = listOf(
            FocusSessionEntity(
                id = 1L,
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 900,
                elapsedSeconds = 45,
                startedAtMillis = 1000L,
                endedAtMillis = 46000L,
                completed = false
            ),
            FocusSessionEntity(
                id = 2L,
                dateIso = "2026-12-11",
                mode = FocusModeType.STOPWATCH,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 0,
                elapsedSeconds = 45,
                startedAtMillis = 50000L,
                endedAtMillis = 95000L,
                completed = true
            )
        )
        val summary = ExecutionStatsCalculator.summarizeFocus(sessions, today, today)
        assertEquals(2, summary.totalSessions)
        assertEquals(90, summary.totalSeconds)
        assertEquals(1, summary.totalMinutes)
    }

    @Test
    fun completionCelebrationPolicy_suppressesAfterPersistedRestart() {
        val persisted = AppSettings(lastCelebratedAllDoneDateIso = "2026-12-11")
        assertFalse(
            CompletionCelebrationPolicy.shouldTrigger(
                onboardingCompleted = true,
                previous = 2 to 3,
                current = 3 to 3,
                alreadyCelebratedToday = persisted.lastCelebratedAllDoneDateIso == "2026-12-11"
            )
        )
        assertTrue(
            CompletionCelebrationPolicy.shouldTrigger(
                onboardingCompleted = true,
                previous = 2 to 3,
                current = 3 to 3,
                alreadyCelebratedToday = persisted.lastCelebratedAllDoneDateIso == "2026-12-12"
            )
        )
    }

    @Test
    fun futureDates_doNotCountAsMissedOrZeroPercentFailure() {
        val today = LocalDate.of(2026, 12, 11)
        val future = LocalDate.of(2026, 12, 14)
        val h = habit(1L, startDateIso = "2026-12-01")
        val state = HabitScheduleEngine.resolveDayState(h, future, null, today)
        assertEquals(HabitDayState.PENDING, state)
        assertNull(AnalyticsCalculator.completionRateForRange(listOf(h), emptyList(), future, future, today))
    }
}
