package com.evorez.executing

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.evorez.executing.data.db.ExecutingDatabase
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.demo.DemoDataSeeder
import com.evorez.executing.data.preferences.PreferencesRepository
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.rewards.PetRewardsEngine
import com.evorez.executing.domain.rewards.PetRewardsStorageCodec
import com.evorez.executing.domain.rewards.PetStage
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class DemoDataSeederTest {

    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(ctx)
        kotlinx.coroutines.runBlocking {
            prefs.clearDemo100SeededForTest()
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `demo seeder creates 100-day streak across habits, stats, and legendary pet rewards`() = runTest {
        val today = LocalDate.of(2026, 12, 11)

        val seededFirst = DemoDataSeeder.seedIfNeeded(db, prefs, today)
        assertThat(seededFirst).isTrue()

        // Second call is an idempotent no-op
        val seededSecond = DemoDataSeeder.seedIfNeeded(db, prefs, today)
        assertThat(seededSecond).isFalse()

        val habits = db.habitDao().getAllHabits()
        val logs = db.habitLogDao().getAllLogs()
        val tasks = db.taskDao().getAllTasks()
        val settings = prefs.getSnapshot()

        assertThat(settings.onboardingCompleted).isTrue()
        assertThat(habits).hasSize(4)

        val deepWorkStats = ExecutionStatsCalculator.computeHabitStats(
            habit = habits.first { it.name == "Morning Deep Work" },
            logs = logs.filter { it.habitId == habits.first { h -> h.name == "Morning Deep Work" }.id },
            today = today
        )
        assertThat(deepWorkStats.currentStreak).isEqualTo(100)
        assertThat(deepWorkStats.longestStreak).isEqualTo(100)

        val snapshot = PetRewardsEngine.evaluate(
            persisted = PetRewardsStorageCodec.decode(settings.petRewardsStateJson),
            habitLogs = logs,
            tasks = tasks,
            deviceToday = today
        )
        assertThat(snapshot.currentStreak).isEqualTo(100)
        assertThat(snapshot.bestStreak).isEqualTo(100)
        assertThat(snapshot.stage).isEqualTo(PetStage.LEGENDARY)
        assertThat(snapshot.premiumEntitlement.isActive).isTrue()
        assertThat(snapshot.unclaimedBadgeDays).containsExactly(90)
    }

    @Test
    fun `demo seeder leaves existing user habits untouched`() = runTest {
        val today = LocalDate.of(2026, 12, 11)
        db.habitDao().insert(
            HabitEntity(
                name = "Existing User Habit",
                startDateIso = today.toString()
            )
        )

        val seeded = DemoDataSeeder.seedIfNeeded(db, prefs, today)
        assertThat(seeded).isFalse()
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.habitDao().getAllHabits().first().name).isEqualTo("Existing User Habit")
    }
}
