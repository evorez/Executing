package `in`.evorez.executing

import `in`.evorez.executing.ui.saveRoutineWithSteps
import `in`.evorez.executing.ui.*
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.ExecutionFlexCardGenerator
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.backup.FlexThemeMode
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.domain.engine.AtRiskHabitEngine
import `in`.evorez.executing.domain.engine.ComebackEngine
import `in`.evorez.executing.domain.engine.DailyQuoteCatalog
import `in`.evorez.executing.domain.engine.DailyQuoteEngine
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.GuidedRoutinePhase
import `in`.evorez.executing.domain.engine.MetricDeltaDirection
import `in`.evorez.executing.domain.engine.MissedQuietReminder
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.QuietHoursAndSummaryEngine
import `in`.evorez.executing.domain.engine.QuoteCategory
import `in`.evorez.executing.domain.engine.RiskTier
import `in`.evorez.executing.domain.engine.VsPastYouEngine
import `in`.evorez.executing.domain.engine.VsPastYouPeriod
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.notifications.HabitSoundCatalog
import `in`.evorez.executing.ui.components.HabitCustomizationCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class P1b1006SmartIntelligenceTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db, clock = FixedExecutingClock(fixedDate))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun guidedRoutine_monotonicTimingPauseRebootFallbackAndNoDoubleCredit() {
        val h1 = HabitEntity(id = 10L, name = "Breathwork", type = HabitType.DURATION, targetValue = 3.0, durationMinutes = 3, startDateIso = "2026-12-01")
        val h2 = HabitEntity(id = 11L, name = "Cold Shower", type = HabitType.BOOLEAN, startDateIso = "2026-12-01")
        val routine = RoutineEntity(
            id = 1L,
            name = "Morning Flow",
            guidedModeEnabled = true,
            autoNextStep = true,
            transitionCountdownSeconds = 3
        )
        val crossRefs = listOf(
            RoutineHabitCrossRef(routineId = 1L, habitId = 10L, orderIndex = 0, stepDurationSeconds = 120, isTimedStep = true),
            RoutineHabitCrossRef(routineId = 1L, habitId = 11L, orderIndex = 1, stepDurationSeconds = 0, isTimedStep = false)
        )
        val steps = GuidedRoutineEngine.buildSteps(
            routineWithHabits = RoutineWithHabits(routine, listOf(h1, h2)),
            crossRefs = crossRefs,
            alreadyCompletedHabitIdsToday = emptySet()
        )
        assertThat(steps).hasSize(2)
        assertThat(steps[0].isTimed).isTrue()
        assertThat(steps[0].plannedSeconds).isEqualTo(120)
        assertThat(steps[1].isTimed).isFalse()

        var state = GuidedRoutineEngine.start(
            sessionId = "s1",
            routineWithHabits = RoutineWithHabits(routine, listOf(h1, h2)),
            crossRefs = crossRefs,
            dateIso = fixedDate.toString(),
            alreadyCompletedHabitIdsToday = emptySet(),
            elapsedRealtimeMs = 1_000L,
            wallClockMs = 100_000L
        )
        assertThat(state.phase).isEqualTo(GuidedRoutinePhase.RUNNING_STEP)

        // Add +60s and advance 30s
        state = GuidedRoutineEngine.addExtraSeconds(state, 60)
        assertThat(GuidedRoutineEngine.currentStepTotalSeconds(state)).isEqualTo(180)
        state = GuidedRoutineEngine.pause(state, nowRealtimeMs = 31_000L, nowWallMs = 130_000L)
        assertThat(state.phase).isEqualTo(GuidedRoutinePhase.PAUSED_STEP)
        assertThat(GuidedRoutineEngine.currentStepElapsedMs(state, 50_000L, 150_000L)).isEqualTo(30_000L)

        // Simulate reboot fallback when realtime < anchor
        state = GuidedRoutineEngine.resume(state, nowRealtimeMs = 50_000L, nowWallMs = 200_000L)
        val afterRebootElapsed = GuidedRoutineEngine.currentStepElapsedMs(state, nowRealtimeMs = 1_000L, nowWallMs = 215_000L)
        assertThat(afterRebootElapsed).isEqualTo(45_000L)

        // Complete step 0 -> records completedHabitIds and never double-credits on previous/revisit
        val (completedStep, newlyCredited) = GuidedRoutineEngine.completeCurrentStep(state, 60_000L, 210_000L)
        assertThat(newlyCredited).isTrue()
        assertThat(10L in completedStep.completedHabitIds).isTrue()
        val revisited = GuidedRoutineEngine.previousStep(completedStep, 61_000L, 211_000L)
        assertThat(revisited.currentStepIndex).isEqualTo(0)
        assertThat(10L in revisited.completedHabitIds).isTrue()
        val (_, secondCreditAttempt) = GuidedRoutineEngine.completeCurrentStep(revisited, 62_000L, 212_000L)
        assertThat(secondCreditAttempt).isFalse()

        // Focus coordination
        assertThat(GuidedRoutineEngine.shouldYieldToActiveFocus(true)).isTrue()
        assertThat(GuidedRoutineEngine.shouldYieldToActiveFocus(false)).isFalse()
    }

    @Test
    fun vsPastYouEngine_handlesInsufficientDataZeroDenominatorsAndEquivalentPeriodDelta() {
        val habit = HabitEntity(
            id = 1L,
            name = "Deep Reading",
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(1).toString()
        )
        val insufficient = VsPastYouEngine.compare(
            period = VsPastYouPeriod.ROLLING_7_DAYS,
            allHabits = listOf(habit),
            allLogs = emptyList(),
            today = fixedDate
        )
        assertThat(insufficient.hasSufficientData).isFalse()

        val establishedHabit = habit.copy(startDateIso = fixedDate.minusDays(20).toString())
        val logs = (0..6).map { offset ->
            HabitLogEntity(habitId = 1L, dateIso = fixedDate.minusDays(offset.toLong()).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        }
        val comparison = VsPastYouEngine.compare(
            period = VsPastYouPeriod.ROLLING_7_DAYS,
            allHabits = listOf(establishedHabit),
            allLogs = logs,
            focusSessions = listOf(
                FocusSessionEntity(
                    id = 1L,
                    dateIso = fixedDate.toString(),
                    mode = FocusModeType.COUNTDOWN,
                    phase = FocusSessionPhase.WORK,
                    plannedSeconds = 1800,
                    elapsedSeconds = 1800,
                    startedAtMillis = 1_000L,
                    endedAtMillis = 1_801_000L,
                    completed = true
                )
            ),
            today = fixedDate
        )
        assertThat(comparison.hasSufficientData).isTrue()
        val focusMetric = comparison.metrics.first { it.id == "focus_minutes" }
        // Previous focus was 0m -> NO_BASELINE rather than divide-by-zero crash or fake infinity
        assertThat(focusMetric.direction).isEqualTo(MetricDeltaDirection.NO_BASELINE)

        // Habit Consistency (scheduled days hitting >=50%) is genuinely distinct from Completion Rate
        // 2 daily habits over 7 days (14 scheduled reps):
        // - Previous window: complete 1 habit on day 1, 2 habits on day 2, 0 on days 3..7 -> 3/14 = 21% completion rate, 2/7 = 29% consistent days
        // - Current window: complete 1 of 2 habits every day for 7 days -> 7/14 = 50% completion rate, 7/7 = 100% consistent days!
        val hA = HabitEntity(id = 10L, name = "A", scheduleType = ScheduleType.DAILY, startDateIso = fixedDate.minusDays(20).toString())
        val hB = HabitEntity(id = 11L, name = "B", scheduleType = ScheduleType.DAILY, startDateIso = fixedDate.minusDays(20).toString())
        val distinctLogs = (0..6).map { d ->
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.minusDays(d.toLong()).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        } + listOf(
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.minusDays(13).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 10L, dateIso = fixedDate.minusDays(12).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 11L, dateIso = fixedDate.minusDays(12).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val distinctCmp = VsPastYouEngine.compare(
            period = VsPastYouPeriod.ROLLING_7_DAYS,
            allHabits = listOf(hA, hB),
            allLogs = distinctLogs,
            journalEntries = listOf(
                JournalEntryEntity(id = 1L, dateIso = fixedDate.toString(), title = "T", content = "C")
            ),
            today = fixedDate
        )
        val completionMetric = distinctCmp.metrics.first { it.id == "completion_rate" }
        val consistencyMetric = distinctCmp.metrics.first { it.id == "consistency" }
        val journalMetric = distinctCmp.metrics.first { it.id == "journal_entries" }
        assertThat(completionMetric.currentValue).isEqualTo(50)
        assertThat(consistencyMetric.currentValue).isEqualTo(100)
        assertThat(completionMetric.currentValue).isNotEqualTo(consistencyMetric.currentValue)
        assertThat(journalMetric.currentValue).isEqualTo(1)
    }

    @Test
    fun atRiskHabitEngine_scoresDropExcludesCompletedAndRespectsDismissal() {
        val activeAtRisk = HabitEntity(
            id = 1L,
            name = "Mobility",
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(25).toString(),
            reminderEnabled = true,
            reminderTimeMinutes = 8 * 60
        )
        val alreadyDone = HabitEntity(
            id = 2L,
            name = "Journal",
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(25).toString()
        )
        val archived = HabitEntity(
            id = 3L,
            name = "Old Habit",
            scheduleType = ScheduleType.DAILY,
            startDateIso = fixedDate.minusDays(25).toString(),
            isArchived = true
        )
        // High baseline (days 8..21 completed), missed last 3 days (days 1..3), not done today
        val logs = (8..21).map { offset ->
            HabitLogEntity(habitId = 1L, dateIso = fixedDate.minusDays(offset.toLong()).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        } + HabitLogEntity(habitId = 2L, dateIso = fixedDate.toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)

        val results = AtRiskHabitEngine.evaluate(
            habits = listOf(activeAtRisk, alreadyDone, archived),
            logs = logs,
            today = fixedDate,
            nowMinutesOfDay = 15 * 60
        )
        assertThat(results.map { it.habit.id }).containsExactly(1L)
        assertThat(results.first().tier).isEqualTo(RiskTier.AT_RISK)

        val dismissed = AtRiskHabitEngine.evaluate(
            habits = listOf(activeAtRisk),
            logs = logs,
            today = fixedDate,
            nowMinutesOfDay = 15 * 60,
            dismissedRiskHabitKeys = setOf(AtRiskHabitEngine.dismissKey(1L, fixedDate.toString()))
        )
        assertThat(dismissed).isEmpty()
    }

    @Test
    fun comebackEngine_welcomeBackRespectsSevenDaysTimezoneAndSinglePromptGuard() {
        val zone = ZoneId.of("UTC")
        val nowMs = fixedDate.atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
        val sixDaysAgoMs = fixedDate.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val eightDaysAgoMs = fixedDate.minusDays(8).atStartOfDay(zone).toInstant().toEpochMilli()
        val futureClockJumpMs = fixedDate.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val habits = listOf(
            HabitEntity(id = 1L, name = "Read", scheduleType = ScheduleType.DAILY, startDateIso = "2026-11-01", isTopThree = true),
            HabitEntity(id = 2L, name = "Walk", scheduleType = ScheduleType.DAILY, startDateIso = "2026-11-01", sortOrder = 1),
            HabitEntity(id = 3L, name = "Stretch", scheduleType = ScheduleType.DAILY, startDateIso = "2026-11-01", sortOrder = 2)
        )

        assertThat(
            ComebackEngine.evaluateWelcomeBack(sixDaysAgoMs, nowMs, zone, habits, emptyList())
        ).isNull()
        assertThat(
            ComebackEngine.evaluateWelcomeBack(futureClockJumpMs, nowMs, zone, habits, emptyList())
        ).isNull()

        val prompt = ComebackEngine.evaluateWelcomeBack(eightDaysAgoMs, nowMs, zone, habits, emptyList())
        assertThat(prompt).isNotNull()
        assertThat(prompt!!.daysInactive).isEqualTo(8)
        assertThat(prompt.simplifyCandidateHabitIds).containsExactly(3L)
        assertThat(prompt.simplifyCandidates.map { it.name }).containsExactly("Stretch")
        assertThat(prompt.message).contains("choose")

        // Single prompt per inactivity gap
        assertThat(
            ComebackEngine.evaluateWelcomeBack(
                eightDaysAgoMs,
                nowMs,
                zone,
                habits,
                emptyList(),
                promptedInactivityKey = prompt.inactivityKey
            )
        ).isNull()

        // Disabled setting suppresses prompt
        assertThat(
            ComebackEngine.evaluateWelcomeBack(eightDaysAgoMs, nowMs, zone, habits, emptyList(), welcomeBackEnabled = false)
        ).isNull()
    }

    @Test
    fun personaPacks_provideFiveProfilesAndTransactionalDuplicateSafeImport() = runTest {
        assertThat(BuiltInTemplates.PERSONA_PACKS.map { it.id })
            .containsAtLeast("student", "developer", "fitness", "creator", "minimalist")

        val devPack = BuiltInTemplates.PERSONA_PACKS.first { it.id == "developer" }
        val drafts = OnboardingEngine.starterDraftsForPersonaPack("developer")
        assertThat(drafts).isNotEmpty()

        val selected = devPack.habits.take(2).map { it.name }.toSet()
        val firstImport = repo.importTemplateSelection(
            template = devPack,
            selectedHabitNames = selected,
            selectedBlockTitles = emptySet(),
            importRoutine = true,
            targetDateIso = fixedDate.toString()
        )
        assertThat(firstImport).isEqualTo(3)
        assertThat(db.routineDao().getAllRoutines()).hasSize(1)

        // Re-importing same names and routine must not create duplicates
        val secondImport = repo.importTemplateSelection(
            template = devPack,
            selectedHabitNames = selected,
            selectedBlockTitles = emptySet(),
            importRoutine = true,
            targetDateIso = fixedDate.toString()
        )
        assertThat(secondImport).isEqualTo(0)
        assertThat(db.habitDao().getActiveHabits()).hasSize(2)
        assertThat(db.routineDao().getAllRoutines()).hasSize(1)
    }

    @Test
    fun quietHoursAndMorningSummary_handlesOvernightWeekdaysAndExcludesCompletedItems() {
        // Overnight 22:30 -> 07:00 active only on Monday (bit 0)
        val settings = AppSettings(
            quietHoursEnabled = true,
            quietHoursStartMinutes = 22 * 60 + 30,
            quietHoursEndMinutes = 7 * 60,
            quietHoursWeekdaysMask = 1 shl (DayOfWeek.MONDAY.value - 1)
        )
        val mondayNight = LocalDateTime.of(2026, 12, 7, 23, 15) // Monday
        val tuesdayEarly = LocalDateTime.of(2026, 12, 8, 2, 0) // Belongs to Monday overnight window
        val tuesdayNight = LocalDateTime.of(2026, 12, 8, 23, 15) // Tuesday bit is off
        assertThat(QuietHoursAndSummaryEngine.isInsideQuietHours(settings, mondayNight)).isTrue()
        assertThat(QuietHoursAndSummaryEngine.isInsideQuietHours(settings, tuesdayEarly)).isTrue()
        assertThat(QuietHoursAndSummaryEngine.isInsideQuietHours(settings, tuesdayNight)).isFalse()

        val missedRaw = QuietHoursAndSummaryEngine.appendMissedQuietReminder(
            "",
            MissedQuietReminder("h_1", "Read", fixedDate.toString(), "23:00")
        )
        val doneHabit = HabitEntity(id = 1L, name = "Done Habit", scheduleType = ScheduleType.DAILY, startDateIso = "2026-12-01")
        val openHabit = HabitEntity(id = 2L, name = "Open Habit", scheduleType = ScheduleType.DAILY, startDateIso = "2026-12-01")
        val archivedHabit = HabitEntity(id = 3L, name = "Archived Habit", scheduleType = ScheduleType.DAILY, startDateIso = "2026-12-01", isArchived = true)
        val summary = QuietHoursAndSummaryEngine.buildMorningSummary(
            today = fixedDate,
            activeHabits = listOf(doneHabit, openHabit, archivedHabit),
            logsToday = listOf(HabitLogEntity(habitId = 1L, dateIso = fixedDate.toString(), state = HabitDayState.COMPLETED)),
            tasks = emptyList(),
            missedQuietRaw = missedRaw,
            hideSensitiveContent = false
        )
        assertThat(summary).isNotNull()
        assertThat(summary!!.openHabitCount).isEqualTo(1)
        assertThat(summary.body).contains("Open Habit")
        assertThat(summary.body).doesNotContain("Done Habit")
        assertThat(summary.body).doesNotContain("Archived Habit")
        assertThat(summary.quietDigestCount).isEqualTo(1)

        val masked = QuietHoursAndSummaryEngine.buildMorningSummary(
            today = fixedDate,
            activeHabits = listOf(openHabit),
            logsToday = emptyList(),
            tasks = emptyList(),
            missedQuietRaw = missedRaw,
            hideSensitiveContent = true
        )
        assertThat(masked!!.body).doesNotContain("Open Habit")
    }

    @Test
    fun executionFlexCard_rendersAllFormatsEditionsWithPrivacyDefaults() {
        val base = ExecutionFlexCardData(
            category = FlexCardCategory.WEEKLY_RECAP,
            edition = AppEdition.NEON,
            themeMode = FlexThemeMode.AMOLED,
            currentStreakDays = 14,
            weeklyRatePercent = 92,
            optionalHabitLabels = listOf("Secret Habit Name")
        )
        assertThat(base.showHabitNames).isFalse()
        FlexCardFormat.entries.forEach { fmt ->
            val bmp = ExecutionFlexCardGenerator.renderBitmap(base, fmt, scaleDivisor = 2)
            assertThat(bmp.width).isEqualTo(fmt.widthPx / 2)
            assertThat(bmp.height).isEqualTo(fmt.heightPx / 2)
            bmp.recycle()
        }

        val dir = File(context.cacheDir, "flex_cleanup_test").apply { mkdirs() }
        val stale = File(dir, "executing_flex_old.png").apply {
            writeText("x")
            setLastModified(System.currentTimeMillis() - 48L * 3600L * 1000L)
        }
        val deleted = ExecutionFlexCardGenerator.cleanupOldFlexCards(dir)
        assertThat(deleted).isEqualTo(1)
        assertThat(stale.exists()).isFalse()
        dir.deleteRecursively()
    }

    @Test
    fun dailyQuoteCatalog_hasAtLeast365UniqueOriginalQuotesAcrossAll8Categories() {
        val all = DailyQuoteCatalog.ALL_QUOTES
        assertThat(all.size).isAtLeast(365)
        assertThat(all.map { it.id }.distinct().size).isEqualTo(all.size)
        assertThat(all.map { it.text.trim().lowercase() }.distinct().size).isEqualTo(all.size)
        assertThat(all.map { it.category }.toSet()).containsExactlyElementsIn(QuoteCategory.entries)

        val yearIds = (0 until 365).map { d -> DailyQuoteEngine.quoteForDate(fixedDate.plusDays(d.toLong())).id }
        assertThat(yearIds.distinct().size).isEqualTo(365)
        for (i in 1 until yearIds.size) {
            assertThat(yearIds[i]).isNotEqualTo(yearIds[i - 1])
        }

        // Refresh offset advances only for matching date
        val todayQuote = DailyQuoteEngine.quoteForDate(fixedDate, refreshOffset = 0, refreshDateIso = "")
        val refreshedQuote = DailyQuoteEngine.quoteForDate(fixedDate, refreshOffset = 1, refreshDateIso = fixedDate.toString())
        val nextDayDefault = DailyQuoteEngine.quoteForDate(fixedDate.plusDays(1), refreshOffset = 1, refreshDateIso = fixedDate.toString())
        val nextDayReset = DailyQuoteEngine.quoteForDate(fixedDate.plusDays(1), refreshOffset = 0, refreshDateIso = "")
        assertThat(refreshedQuote.id).isNotEqualTo(todayQuote.id)
        assertThat(nextDayDefault.id).isEqualTo(nextDayReset.id)

        // Content-derived stable quote IDs >= 10_000 & legacy 1..N ID resolution
        assertThat(all.all { it.id >= 10_000 }).isTrue()
        val firstQuote = all.first()
        val legacyResolved = DailyQuoteCatalog.resolveFavoriteQuotes(setOf(1, todayQuote.id))
        assertThat(legacyResolved.map { it.text }).containsAtLeast(firstQuote.text, todayQuote.text)
        val normalized = DailyQuoteCatalog.normalizeFavoriteIds(setOf(1))
        assertThat(normalized).containsExactly(firstQuote.id)
        val toggledOff = DailyQuoteCatalog.toggleFavoriteIds(setOf(1), firstQuote.id)
        assertThat(toggledOff).isEmpty()
    }

    @Test
    fun habitCustomizationAndBackupSanitization_preserveCustomizationAndStripTransientState() = runTest {
        val searchResults = HabitCustomizationCatalog.filterEmojis("water")
        assertThat(searchResults).isNotEmpty()
        assertThat(
            HabitCustomizationCatalog.resolveHabitColor(
                colorKey = "EMERALD",
                customColorHex = null,
                iconKey = "water",
                category = "Health",
                isDark = true,
                themeAccent = androidx.compose.ui.graphics.Color.Gray
            )
        ).isNotEqualTo(androidx.compose.ui.graphics.Color.Gray)

        val prefs = PreferencesRepository(context)
        prefs.replaceAll(AppSettings())
        val stableQuoteId = DailyQuoteCatalog.ALL_QUOTES[1].id
        prefs.update {
            it.copy(
                showDailyQuotes = false,
                favoriteQuoteIds = setOf(1, stableQuoteId),
                guidedRoutineStateJson = "{\"phase\":\"RUNNING_STEP\"}",
                missedQuietRemindersJson = "[{\"key\":\"x\"}]",
                welcomeBackPromptedInactivityKey = "2026-11-01_10",
                lastForegroundVisitEpochMs = 99999999L
            )
        }
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Hydrate",
                emoji = "💧",
                colorKey = "SKY",
                customColorHex = 0xFF00AAFFL,
                reminderSoundUri = "file:///storage/emulated/0/custom.mp3",
                reminderVibrationEnabled = false,
                startDateIso = fixedDate.toString()
            )
        )
        val bellHabitId = repo.saveHabit(
            HabitEntity(
                name = "Breathwork",
                emoji = "🧘",
                reminderSoundUri = HabitSoundCatalog.TOKEN_BELL,
                reminderVibrationEnabled = true,
                startDateIso = fixedDate.toString()
            )
        )
        val routineId = repo.saveRoutineWithSteps(
            RoutineEntity(
                name = "Morning Flow",
                guidedModeEnabled = true,
                autoNextStep = false,
                transitionCountdownSeconds = 5,
                stepSoundEnabled = false,
                stepHapticsEnabled = true
            ),
            listOf(
                RoutineHabitCrossRef(routineId = 0L, habitId = habitId, orderIndex = 0, stepDurationSeconds = 90, isTimedStep = true),
                RoutineHabitCrossRef(routineId = 0L, habitId = bellHabitId, orderIndex = 1, stepDurationSeconds = 180, isTimedStep = true)
            )
        )
        assertThat(routineId).isGreaterThan(0L)

        // Unencrypted backup round-trip
        val exportedJson = BackupManager.createBackupJson(db, prefs)
        val restored = BackupManager.restoreFromJson(exportedJson, db, prefs)
        assertThat(restored.isSuccess).isTrue()

        // Encrypted portable backup round-trip
        val encryptedText = BackupManager.createEncryptedBackup(
            db = db,
            prefs = prefs,
            passwordChars = "TestPass123!".toCharArray(),
            iterations = 100_000
        )
        val encryptedRestored = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = encryptedText,
            passwordChars = "TestPass123!".toCharArray(),
            db = db,
            prefs = prefs
        )
        assertThat(encryptedRestored.isSuccess).isTrue()

        val postSnap = prefs.getSnapshot()
        assertThat(postSnap.showDailyQuotes).isFalse()
        assertThat(postSnap.favoriteQuoteIds).containsExactly(DailyQuoteCatalog.ALL_QUOTES[0].id, stableQuoteId)
        assertThat(postSnap.guidedRoutineStateJson).isEmpty()
        assertThat(postSnap.missedQuietRemindersJson).isEmpty()
        assertThat(postSnap.welcomeBackPromptedInactivityKey).isEmpty()
        assertThat(postSnap.lastForegroundVisitEpochMs).isEqualTo(0L)

        // Non-portable file:// URI sanitized safely to default ""; bundled tokens & customization preserved
        val restoredHabit = db.habitDao().getAllHabits().first { it.name == "Hydrate" }
        assertThat(restoredHabit.emoji).isEqualTo("💧")
        assertThat(restoredHabit.customColorHex).isEqualTo(0xFF00AAFFL)
        assertThat(restoredHabit.reminderSoundUri).isEqualTo(HabitSoundCatalog.TOKEN_DEFAULT)
        assertThat(restoredHabit.reminderVibrationEnabled).isFalse()
        val restoredBell = db.habitDao().getAllHabits().first { it.name == "Breathwork" }
        assertThat(restoredBell.reminderSoundUri).isEqualTo(HabitSoundCatalog.TOKEN_BELL)
        val restoredRoutine = db.routineDao().getAllRoutines().first { it.name == "Morning Flow" }
        assertThat(restoredRoutine.guidedModeEnabled).isTrue()
        assertThat(restoredRoutine.autoNextStep).isFalse()
        assertThat(restoredRoutine.transitionCountdownSeconds).isEqualTo(5)
        assertThat(restoredRoutine.stepSoundEnabled).isFalse()
        val restoredRefs = db.routineDao().getAllCrossRefs()
        assertThat(restoredRefs.first { it.habitId == restoredHabit.id }.isTimedStep).isTrue()
        assertThat(restoredRefs.first { it.habitId == restoredHabit.id }.stepDurationSeconds).isEqualTo(90)
    }

    private fun createLegacyV1Tables(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `horizon` TEXT NOT NULL, `targetDateIso` TEXT, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT NOT NULL, `notes` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isArchived` ON `goals` (`isArchived`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `title` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_milestones_goalId` ON `milestones` (`goalId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `type` TEXT NOT NULL, `targetValue` REAL NOT NULL, `unit` TEXT NOT NULL, `scheduleType` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `restDaysMask` INTEGER NOT NULL, `frequencyTarget` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, `customDatesCsv` TEXT NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT, `reminderEnabled` INTEGER NOT NULL, `reminderTimeMinutes` INTEGER, `notes` TEXT NOT NULL, `linkedGoalId` INTEGER, `sortOrder` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_linkedGoalId` ON `habits` (`linkedGoalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_isArchived` ON `habits` (`isArchived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_sortOrder` ON `habits` (`sortOrder`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `habitId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `state` TEXT NOT NULL, `recordedValue` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_dateIso` ON `habit_logs` (`habitId`, `dateIso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_dateIso` ON `habit_logs` (`dateIso`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `routines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `preferredTimeMinutes` INTEGER, `sequentialExecution` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `routine_habit_cross_ref` (`routineId` INTEGER NOT NULL, `habitId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, PRIMARY KEY(`routineId`, `habitId`), FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_habit_cross_ref_habitId` ON `routine_habit_cross_ref` (`habitId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `priorityOrder` INTEGER NOT NULL, `deadlineIso` TEXT, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `linkedHabitId` INTEGER, `linkedGoalId` INTEGER, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedHabitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dateIso` ON `tasks` (`dateIso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isTopThree` ON `tasks` (`isTopThree`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedHabitId` ON `tasks` (`linkedHabitId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedGoalId` ON `tasks` (`linkedGoalId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `planner_blocks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `startMinutes` INTEGER NOT NULL, `endMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderOffsetMinutes` INTEGER NOT NULL, `recurrenceMask` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `isCompleted` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_dateIso` ON `planner_blocks` (`dateIso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_startMinutes` ON `planner_blocks` (`startMinutes`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `style` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `moodLevel` INTEGER, `promptUsed` TEXT, `isDailyDebrief` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateIso` ON `journal_entries` (`dateIso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_isDailyDebrief` ON `journal_entries` (`isDailyDebrief`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `personal_trackers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `dailyTarget` REAL, `minScale` REAL NOT NULL, `maxScale` REAL NOT NULL, `step` REAL NOT NULL, `isBuiltIn` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_trackers_key` ON `personal_trackers` (`key`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `tracker_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackerId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `value` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`trackerId`) REFERENCES `personal_trackers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tracker_logs_trackerId_dateIso` ON `tracker_logs` (`trackerId`, `dateIso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_dateIso` ON `tracker_logs` (`dateIso`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `mode` TEXT NOT NULL, `phase` TEXT NOT NULL, `plannedSeconds` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `linkedBlockId` INTEGER, `label` TEXT NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_dateIso` ON `focus_sessions` (`dateIso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedHabitId` ON `focus_sessions` (`linkedHabitId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedGoalId` ON `focus_sessions` (`linkedGoalId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `custom_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `isBuiltInOverride` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `review_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `periodKey` TEXT NOT NULL, `reviewType` TEXT NOT NULL, `summaryJson` TEXT NOT NULL, `reflectionText` TEXT NOT NULL, `nextPrioritiesText` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_review_records_periodKey_reviewType` ON `review_records` (`periodKey`, `reviewType`)")
    }

    @Test
    fun migration5To6_andOlderChainsPassRealRoomSchemaValidationAndPreserveRelations() = runTest {
        // 1) Genuine Room schema validation on v5 -> v6 with populated habits, logs, routines & cross-refs
        val v5File = File(context.cacheDir, "room_val_5_6_${System.currentTimeMillis()}.db")
        val v5Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(v5File.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        createLegacyV1Tables(sqLiteDb)
                        DatabaseMigrations.MIGRATION_1_2.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_2_3.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_3_4.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_4_5.migrate(sqLiteDb)
                    }
                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v5Helper.writableDatabase.use { v5Db ->
            v5Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 1L)
                put("name", "Morning Walk")
                put("description", "")
                put("category", "Health")
                put("iconKey", "walk")
                put("colorKey", "ACCENT")
                put("type", "BOOLEAN")
                put("targetValue", 1.0)
                put("unit", "")
                put("scheduleType", "DAILY")
                put("scheduleDaysMask", 127)
                put("restDaysMask", 0)
                put("frequencyTarget", 1)
                put("intervalDays", 2)
                put("customDatesCsv", "")
                put("startDateIso", "2026-12-01")
                put("durationMinutes", 20)
                put("reminderEnabled", 0)
                put("reminderMode", "NONE")
                put("isTopThree", 0)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
            })
            v5Db.insert("habit_logs", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("habitId", 1L)
                put("dateIso", "2026-12-10")
                put("state", "COMPLETED")
                put("recordedValue", 1.0)
                put("note", "")
                put("updatedAtMillis", 2000L)
            })
            v5Db.insert("routines", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 10L)
                put("name", "Morning Flow")
                put("description", "")
                put("scheduleDaysMask", 127)
                put("sequentialExecution", 1)
                put("sortOrder", 0)
                put("createdAtMillis", 1000L)
            })
            v5Db.insert("routine_habit_cross_ref", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("routineId", 10L)
                put("habitId", 1L)
                put("orderIndex", 0)
            })
        }
        v5Helper.close()

        val roomV6FromV5 = Room.databaseBuilder(context, ExecutingDatabase::class.java, v5File.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val habits = roomV6FromV5.habitDao().getAllHabits()
            assertThat(habits).hasSize(1)
            assertThat(habits.first().name).isEqualTo("Morning Walk")
            assertThat(habits.first().emoji).isEmpty()
            assertThat(habits.first().customColorHex).isNull()
            assertThat(habits.first().reminderSoundUri).isEmpty()
            assertThat(habits.first().reminderVibrationEnabled).isTrue()

            val routinesWithHabits = roomV6FromV5.routineDao().observeRoutinesWithHabits().first()
            assertThat(routinesWithHabits).hasSize(1)
            assertThat(routinesWithHabits.first().routine.guidedModeEnabled).isFalse()
            assertThat(routinesWithHabits.first().routine.autoNextStep).isTrue()
            assertThat(routinesWithHabits.first().routine.transitionCountdownSeconds).isEqualTo(3)
            assertThat(routinesWithHabits.first().habits.map { it.id }).containsExactly(1L)
            assertThat(roomV6FromV5.habitLogDao().getAllLogs()).hasSize(1)
        } finally {
            roomV6FromV5.close()
            v5File.delete()
        }

        // 2) Older migration chain v4 -> v5 -> v6 through real Room onValidateSchema
        val v4File = File(context.cacheDir, "room_val_4_6_${System.currentTimeMillis()}.db")
        val v4Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(v4File.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        createLegacyV1Tables(sqLiteDb)
                        DatabaseMigrations.MIGRATION_1_2.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_2_3.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_3_4.migrate(sqLiteDb)
                    }
                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v4Helper.writableDatabase.use { v4Db ->
            v4Db.insert("goals", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 7L)
                put("title", "Consistency Goal")
                put("description", "")
                put("horizon", "MONTHLY")
                put("currentValue", 0.0)
                put("unit", "")
                put("notes", "")
                put("isCompleted", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
            })
        }
        v4Helper.close()

        val roomV6FromV4 = Room.databaseBuilder(context, ExecutingDatabase::class.java, v4File.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            assertThat(roomV6FromV4.goalDao().getAllGoals().map { it.title }).containsExactly("Consistency Goal")
            assertThat(roomV6FromV4.inboxDao().getAllItems()).isEmpty()
            assertThat(roomV6FromV4.timetableDao().getAllBatches()).isEmpty()
        } finally {
            roomV6FromV4.close()
            v4File.delete()
        }
    }

    @Test
    fun guidedRoutineRecovery_handlesRebootWallClockFallbackAndNotificationSoundChannelsDifferentiateHabits() {
        val h1 = HabitEntity(id = 1L, name = "Focus", type = HabitType.DURATION, durationMinutes = 2, startDateIso = fixedDate.toString())
        val h2 = HabitEntity(id = 2L, name = "Journal", type = HabitType.BOOLEAN, startDateIso = fixedDate.toString())
        val rwh = RoutineWithHabits(
            routine = RoutineEntity(id = 5L, name = "Morning", guidedModeEnabled = true, autoNextStep = true, transitionCountdownSeconds = 0),
            habits = listOf(h1, h2)
        )
        val refs = listOf(
            RoutineHabitCrossRef(5L, 1L, 0, stepDurationSeconds = 30, isTimedStep = true),
            RoutineHabitCrossRef(5L, 2L, 1, stepDurationSeconds = null, isTimedStep = false)
        )
        val started = GuidedRoutineEngine.start("s_rec", rwh, refs, fixedDate.toString(), emptySet(), 50_000L, 1_000_000L)
        // Simulate reboot: uptime dropped to 5_000L while wall clock moved +35s (beyond 30s timed step)
        val recovered = GuidedRoutineEngine.recoverOnProcessOrReboot(started, elapsedRealtimeMs = 5_000L, wallClockMs = 1_035_000L)
        assertThat(recovered.currentStepIndex).isEqualTo(1)
        assertThat(recovered.phase).isEqualTo(GuidedRoutinePhase.RUNNING_STEP)
        assertThat(recovered.completedHabitIds).isEmpty() // Timed expiry never auto-completes habit

        // Sound catalog exposes 4 distinct options (no duplicate Warm Chime), maps legacy TOKEN_CHIME to Default,
        // differentiates dynamic channels, and surfaces fallback notice for unreadable URIs
        assertThat(HabitSoundCatalog.BUNDLED_SOUNDS.map { it.token })
            .containsExactly(
                HabitSoundCatalog.TOKEN_DEFAULT,
                HabitSoundCatalog.TOKEN_SILENT,
                HabitSoundCatalog.TOKEN_BELL,
                HabitSoundCatalog.TOKEN_PULSE
            )
            .inOrder()
        assertThat(HabitSoundCatalog.resolveChannelIdForHabit(context, HabitSoundCatalog.TOKEN_CHIME, true))
            .isEqualTo(HabitSoundCatalog.resolveChannelIdForHabit(context, HabitSoundCatalog.TOKEN_DEFAULT, true))
        val bellChan = HabitSoundCatalog.dynamicChannelIdFor(HabitSoundCatalog.TOKEN_BELL, true)
        val pulseChan = HabitSoundCatalog.dynamicChannelIdFor(HabitSoundCatalog.TOKEN_PULSE, true)
        assertThat(bellChan).isNotEqualTo(pulseChan)
        assertThat(
            HabitSoundCatalog.resolveChannelIdForHabit(context, "content://nonexistent.provider/sound/999", true)
        ).isEqualTo(`in`.evorez.executing.platform.notifications.NotificationChannels.HABITS_CHANNEL_ID)
        assertThat(
            HabitSoundCatalog.fallbackNoticeOrNull(context, "content://nonexistent.provider/sound/999", true)
        ).isNotNull()
    }

    @Test
    fun atRiskExcludesWeeklyQuotaMetAndMorningSummaryExcludesStaleTasksAndFlexEditionsRender() {
        val weeklyHabit = HabitEntity(
            id = 99L,
            name = "Gym",
            scheduleType = ScheduleType.WEEKLY_FREQUENCY,
            frequencyTarget = 3,
            startDateIso = fixedDate.minusDays(20).toString()
        )
        // Completed 3 times earlier this week (Mon..Wed of Dec 7..9, 2026 before Fri Dec 11)
        val logs = listOf(
            HabitLogEntity(habitId = 99L, dateIso = "2026-12-07", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 99L, dateIso = "2026-12-08", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 99L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 99L, dateIso = "2026-11-25", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 99L, dateIso = "2026-11-27", state = HabitDayState.COMPLETED)
        )
        val risks = AtRiskHabitEngine.evaluate(listOf(weeklyHabit), logs, today = fixedDate, nowMinutesOfDay = 18 * 60)
        assertThat(risks).isEmpty()

        val staleTask = `in`.evorez.executing.data.db.TaskEntity(
            id = 1L,
            title = "Old Unfinished Task",
            dateIso = fixedDate.minusDays(14).toString(),
            isCompleted = false
        )
        val todayTask = `in`.evorez.executing.data.db.TaskEntity(
            id = 2L,
            title = "Today Priority",
            dateIso = fixedDate.toString(),
            isCompleted = false
        )
        val summary = QuietHoursAndSummaryEngine.buildMorningSummary(
            today = fixedDate,
            activeHabits = emptyList(),
            logsToday = emptyList(),
            tasks = listOf(staleTask, todayTask),
            missedQuietRaw = ""
        )
        assertThat(summary).isNotNull()
        assertThat(summary!!.openTaskCount).isEqualTo(1)
        assertThat(summary.body).contains("Today Priority")
        assertThat(summary.body).doesNotContain("Old Unfinished Task")

        // All 7 categories, 6 editions, 3 ratios, 3 theme modes, and showRankAndXp=false render cleanly
        FlexCardCategory.entries.forEach { cat ->
            val bmp = ExecutionFlexCardGenerator.renderBitmap(
                ExecutionFlexCardData(
                    category = cat,
                    edition = AppEdition.entries[cat.ordinal % AppEdition.entries.size],
                    themeMode = FlexThemeMode.entries[cat.ordinal % FlexThemeMode.entries.size],
                    showRankAndXp = false,
                    monthlyRatePercent = 81,
                    displayName = "Aria",
                    showQuote = true,
                    quoteText = "Execution is respect paid to your own intentions.",
                    showBranding = false,
                    currentStreakDays = 10,
                    weeklyRatePercent = 88
                ),
                FlexCardFormat.entries[cat.ordinal % FlexCardFormat.entries.size],
                scaleDivisor = 2
            )
            assertThat(bmp.width).isGreaterThan(0)
            bmp.recycle()
        }
    }
}
