package `in`.evorez.executing

import `in`.evorez.executing.data.backup.BackupDataBody
import `in`.evorez.executing.data.backup.BackupEnvelope
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class Phase1ConsistencyAndStatsTest {

    private fun habit(
        id: Long,
        startDateIso: String = "2026-12-01",
        scheduleType: ScheduleType = ScheduleType.DAILY,
        archived: Boolean = false,
        type: HabitType = HabitType.BOOLEAN,
        target: Double = 1.0
    ) = HabitEntity(
        id = id,
        name = "Habit $id",
        type = type,
        targetValue = target,
        scheduleType = scheduleType,
        scheduleDaysMask = 0b1111111,
        startDateIso = startDateIso,
        isArchived = archived,
        createdAtMillis = 0L
    )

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
    fun summarizeDay_matchesSummarizeRangeForSingleDay_includingArchivedLogs() {
        val today = LocalDate.of(2026, 12, 11)
        val target = LocalDate.of(2026, 12, 9)
        val h1 = habit(1L, startDateIso = "2026-12-01", archived = false)
        val h2 = habit(2L, startDateIso = "2026-12-01", archived = true)
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val daySummary = ExecutionStatsCalculator.summarizeDay(listOf(h1, h2), logs, target, today)
        val rangeSummary = ExecutionStatsCalculator.summarizeRange(listOf(h1, h2), logs, target, target, today)

        assertEquals(2, daySummary.scheduledCount)
        assertEquals(2, daySummary.completedCount)
        assertEquals(rangeSummary.scheduledCount, daySummary.scheduledCount)
        assertEquals(rangeSummary.completedCount, daySummary.completedCount)
        assertEquals(100, daySummary.ratePercent)
    }

    @Test
    fun summarizeFocus_countsOnlyWorkPhaseAndExactWholeMinutes() {
        val d1 = LocalDate.of(2026, 12, 10)
        val d2 = LocalDate.of(2026, 12, 11)
        val sessions = listOf(
            FocusSessionEntity(
                id = 1L,
                dateIso = "2026-12-10",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = 1500,
                startedAtMillis = 1000L,
                endedAtMillis = 1501000L,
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
                elapsedSeconds = 30,
                startedAtMillis = 3000L,
                endedAtMillis = 33000L,
                completed = true
            )
        )

        val total = ExecutionStatsCalculator.summarizeFocus(sessions, d1, d2)
        // 1500s + 30s = 1530s -> 25 whole minutes (breaks excluded, 30s not inflated to 1m)
        assertEquals(25, total.totalMinutes)
        assertEquals(2, total.sessionCount)
        assertEquals(2, total.completedSessionCount)
    }

    @Test
    fun computeBestTimeWindow_returnsNullWithoutEvidence_andComputesBucketWithEvidence() {
        val zone = ZoneId.of("UTC")
        assertNull(
            ExecutionStatsCalculator.computeBestTimeWindow(
                logs = listOf(
                    HabitLogEntity(
                        habitId = 1L,
                        dateIso = "2026-12-11",
                        state = HabitDayState.COMPLETED,
                        completedAtMillis = ZonedDateTime.of(2026, 12, 11, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
                    )
                ),
                focusSessions = emptyList(),
                minEvidenceCount = 3,
                zoneId = zone
            )
        )

        val afternoonLogs = (1..3).map { idx ->
            HabitLogEntity(
                habitId = idx.toLong(),
                dateIso = "2026-12-11",
                state = HabitDayState.COMPLETED,
                completedAtMillis = ZonedDateTime.of(2026, 12, 11, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
            )
        }
        assertEquals(
            "Afternoons",
            ExecutionStatsCalculator.computeBestTimeWindow(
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
        // Must be 20 focus minutes from FocusSessionEntity, not 20 + 60 duration habit minutes
        assertEquals(20, comparison.currentFocusMinutes)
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
}
