package com.evorez.executing

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.evorez.executing.data.backup.BackupManager
import com.evorez.executing.data.backup.BackupValidationResult
import com.evorez.executing.data.backup.CsvExporter
import com.evorez.executing.data.db.ExecutingDatabase
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.RoutineEntity
import com.evorez.executing.data.preferences.PreferencesRepository
import com.evorez.executing.data.repository.ExecutingRepository
import com.evorez.executing.data.templates.BuiltInTemplates
import com.evorez.executing.domain.model.HabitType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ExecutingDatabaseAndBackupTest {

    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db)
        prefs = PreferencesRepository(ctx)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `backup export, tamper rejection, and full restore roundtrip preserve data integrity`() = runTest {
        val todayIso = LocalDate.now().toString()
        val hid = repo.saveHabit(HabitEntity(name = "Deep Code", type = HabitType.DURATION, targetValue = 60.0, unit = "min", startDateIso = todayIso))
        val habit = db.habitDao().getHabit(hid)!!
        repo.toggleHabitCompletion(habit, todayIso)
        val rid = repo.saveRoutine(RoutineEntity(name = "Morning Stack"), listOf(hid))
        assertThat(rid).isGreaterThan(0L)

        // Export valid backup
        val exportedJson = BackupManager.createBackupJson(db, prefs)
        val validation = BackupManager.validateAndPreview(exportedJson)
        assertThat(validation).isInstanceOf(BackupValidationResult.Valid::class.java)

        // Corrupt checksum / payload -> rejected safely
        val tampered = exportedJson.replace("Deep Code", "Tampered Name")
        val tamperedResult = BackupManager.validateAndPreview(tampered)
        assertThat(tamperedResult).isInstanceOf(BackupValidationResult.Invalid::class.java)

        // Wipe and restore -> data comes back intact
        BackupManager.clearAllUserData(db, prefs)
        assertThat(db.habitDao().getAllHabits()).isEmpty()

        val restoreRes = BackupManager.restoreFromJson(exportedJson, db, prefs)
        assertThat(restoreRes.isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.habitDao().getAllHabits().first().name).isEqualTo("Deep Code")
        assertThat(db.habitLogDao().getAllLogs()).hasSize(1)
        assertThat(db.routineDao().getAllRoutines()).hasSize(1)

        val csv = CsvExporter.exportHabitsAndLogsCsv(db)
        assertThat(csv).contains("Deep Code")
    }

    @Test
    fun `applying template day blocks twice does not duplicate planner blocks`() = runTest {
        val todayIso = LocalDate.now().toString()
        val template = BuiltInTemplates.ALL.first { it.timeBlocks.isNotEmpty() }

        val firstAdded = repo.applyTemplateDayBlocks(template, todayIso)
        assertThat(firstAdded).isEqualTo(template.timeBlocks.size)

        val secondAdded = repo.applyTemplateDayBlocks(template, todayIso)
        assertThat(secondAdded).isEqualTo(0)

        val blocks = db.plannerBlockDao().getBlocksForDate(todayIso)
        assertThat(blocks).hasSize(template.timeBlocks.size)
    }
}
