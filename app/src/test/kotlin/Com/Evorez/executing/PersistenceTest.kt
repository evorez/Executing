package Com.Evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.BackupCodec
import Com.Evorez.executing.core.BackupPayload
import Com.Evorez.executing.core.BlockColorTag
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.GoalScope
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.core.SettingsSnapshot
import Com.Evorez.executing.core.TaskSlot
import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.ExecutingDatabase
import Com.Evorez.executing.data.ExecutingRepository
import Com.Evorez.executing.data.GoalEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.data.SeedTemplate
import Com.Evorez.executing.data.SettingsRepository
import Com.Evorez.executing.data.TimeBlockTemplateEntity
import Com.Evorez.executing.data.WeeklyReviewEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersistenceTest {
    private lateinit var database: ExecutingDatabase
    private lateinit var dao: Com.Evorez.executing.data.ExecutingDao

    @Before
    fun openInMemoryDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun habitLogUpsertReadBackSupportsCheckCrossAndTimeValue() = runTest {
        val day = LocalDate.of(2026, 12, 9).toEpochDay()
        val checkHabit = HabitEntity(
            id = 1,
            title = "Meditate",
            sortOrder = 0,
            cellMode = HabitCellMode.CHECK_CROSS,
            createdAtEpochDay = day,
        )
        val valueHabit = HabitEntity(
            id = 2,
            title = "Wake up",
            sortOrder = 1,
            cellMode = HabitCellMode.TIME_OR_VALUE,
            valueFirst = true,
            createdAtEpochDay = day,
        )
        dao.upsertHabits(listOf(checkHabit, valueHabit))
        dao.upsertHabitLog(HabitLogEntity(1, day, HabitStatus.DONE))
        dao.upsertHabitLog(HabitLogEntity(2, day, HabitStatus.DONE, "6:30"))

        assertEquals(HabitStatus.DONE, dao.habitLogOnce(1, day)?.status)
        assertEquals("6:30", dao.habitLogOnce(2, day)?.shortValue)

        dao.upsertHabitLog(HabitLogEntity(2, day, HabitStatus.MISSED, "7:15"))
        assertEquals(HabitStatus.MISSED, dao.habitLogOnce(2, day)?.status)
        assertEquals("7:15", dao.habitLogOnce(2, day)?.shortValue)
    }

    @Test
    fun dailyNoteUpsertReadsBackMoodSleepAndWater() = runTest {
        val day = LocalDate.of(2026, 12, 9).toEpochDay()
        dao.upsertNote(
            DailyNoteEntity(
                epochDay = day,
                notesText = "Steady day",
                moodScore = 4,
                sleepHours = 7.5,
                waterGlasses = 9,
            ),
        )

        val stored = requireNotNull(dao.noteOnce(day))
        assertEquals(4, stored.moodScore)
        assertEquals(7.5, stored.sleepHours ?: 0.0, 0.001)
        assertEquals(9, stored.waterGlasses)
        assertEquals("Steady day", stored.notesText)
    }

    @Test
    fun appearanceChoicesPersistInLocalSettings() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsRepository = SettingsRepository(context)

        settingsRepository.setFontStyle(AppFontStyle.SERIF)
        settingsRepository.setTextSize(AppTextSize.LARGE)
        val stored = settingsRepository.current()

        assertEquals(AppFontStyle.SERIF, stored.fontStyle)
        assertEquals(AppTextSize.LARGE, stored.textSize)
        settingsRepository.restore(SettingsSnapshot())
    }

    @Test
    fun fullDisciplineOnboardingSeedsTodayAndNeverOverwritesEditedDays() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = ExecutingRepository(dao, SettingsRepository(context))
        val saturday = LocalDate.of(2026, 12, 12)
        val wednesday = LocalDate.of(2026, 12, 9)

        repository.seedFullDisciplineTemplate(saturday)

        val saturdayBlocks = dao.timeBlocksOnce(saturday.toEpochDay())
        assertEquals(SeedTemplate.weekendBlocks().size, saturdayBlocks.size)
        assertTrue(DateLedger.isWeekend(saturday.toEpochDay()))
        assertTrue(repository.loadTemplateForDay(wednesday.toEpochDay()))
        assertEquals(SeedTemplate.weekdayBlocks().size, dao.timeBlocksOnce(wednesday.toEpochDay()).size)

        val edited = saturdayBlocks.first().copy(title = "My edited Saturday", isCompleted = true)
        dao.upsertTimeBlock(edited)
        assertFalse(repository.loadTemplateForDay(saturday.toEpochDay(), overwrite = false))
        repository.seedFullDisciplineTemplate(saturday)

        val reread = dao.timeBlocksOnce(saturday.toEpochDay())
        assertEquals(SeedTemplate.weekendBlocks().size, reread.size)
        assertEquals("My edited Saturday", reread.first { it.id == edited.id }.title)
        assertTrue(reread.first { it.id == edited.id }.isCompleted)
    }

    @Test
    fun jsonExportImportRoundTripReplacesRoomContents() = runTest {
        val day = LocalDate.of(2026, 12, 9).toEpochDay()
        val payload = BackupPayload(
            exportedAtEpochMilli = 1_800_000_000_000L,
            settings = SettingsSnapshot(
                moodScale = MoodScale.RAW_6,
                waterGoal = 11,
                onboardingDone = true,
            ),
            habits = listOf(
                HabitEntity(
                    id = 1,
                    title = "Wake up",
                    cellMode = HabitCellMode.TIME_OR_VALUE,
                    valueFirst = true,
                    createdAtEpochDay = day,
                ),
            ),
            habitLogs = listOf(HabitLogEntity(1, day, HabitStatus.DONE, "6:30")),
            timeBlockTemplates = listOf(
                TimeBlockTemplateEntity(1, false, "05:00", "05:30", "Wake up", BlockColorTag.ROUTINE.name, 0),
            ),
            dailyTimeBlocks = listOf(
                DailyTimeBlockEntity(1, day, "05:00", "05:30", "Wake up", BlockColorTag.ROUTINE.name, false, 0),
            ),
            dailyTasks = listOf(
                DailyTaskEntity(1, day, TaskSlot.TOP3_1, "Ship fix pack", true, 0),
            ),
            dailyNotes = listOf(DailyNoteEntity(day, "Round trip", 5, 8.0, 10)),
            weeklyReviews = listOf(
                WeeklyReviewEntity(2026, 50, workedWell = "Consistency", customMetricsJson = "[]"),
            ),
            goals = listOf(
                GoalEntity(1, GoalScope.MONTHLY, "2026-12", "Income", 100000.0, 50000.0, "₹", false, 0),
            ),
        )

        val json = BackupCodec.encode(payload)
        val imported = BackupCodec.decode(json)
        dao.replaceAll(imported)

        val exported = BackupPayload(
            exportedAtEpochMilli = imported.exportedAtEpochMilli,
            settings = imported.settings,
            habits = dao.allHabits(),
            habitLogs = dao.allHabitLogs(),
            timeBlockTemplates = dao.allTemplates(),
            dailyTimeBlocks = dao.allTimeBlocks(),
            dailyTasks = dao.allTasks(),
            dailyNotes = dao.allNotes(),
            weeklyReviews = dao.allWeeklyReviews(),
            goals = dao.allGoals(),
        )
        assertEquals(imported, exported)
        assertEquals(imported, BackupCodec.decode(BackupCodec.encode(exported)))
        assertEquals("6:30", dao.habitLogOnce(1, day)?.shortValue)
        assertEquals(5, dao.noteOnce(day)?.moodScore)
    }
}
