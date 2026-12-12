package Com.Evorez.executing

import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HabitStatsTest {
    private val april1 = LocalDate.of(2026, 4, 1).toEpochDay()
    private val march1 = LocalDate.of(2026, 3, 1).toEpochDay()

    private fun habit(
        id: Long,
        mode: String = HabitCellMode.CHECK_CROSS,
        createdAt: Long = april1,
        archivedAt: Long? = null,
    ) = HabitEntity(
        id = id,
        title = "Habit $id",
        icon = "✅",
        sortOrder = id.toInt(),
        cellMode = mode,
        createdAtEpochDay = createdAt,
        isArchived = archivedAt != null,
        archivedAtEpochDay = archivedAt,
        valueFirst = mode == HabitCellMode.TIME_OR_VALUE,
    )

    @Test
    fun monthlyCompletionCountsBothCellModesAndMissedRowsAndRespectsArchiveDay() {
        val checkHabit = habit(1)
        val valueHabit = habit(2, HabitCellMode.TIME_OR_VALUE)
        val archivedHabit = habit(3, archivedAt = april1 + 2)
        val habits = listOf(checkHabit, valueHabit, archivedHabit)
        val logs = listOf(
            HabitLogEntity(1, april1, HabitStatus.DONE),
            HabitLogEntity(2, april1, HabitStatus.DONE, "5:00"),
            HabitLogEntity(3, april1, HabitStatus.DONE),
            HabitLogEntity(1, april1 + 1, HabitStatus.MISSED),
            HabitLogEntity(2, april1 + 1, HabitStatus.DONE, "6:30"),
            HabitLogEntity(3, april1 + 1, HabitStatus.MISSED),
            HabitLogEntity(1, april1 + 2, HabitStatus.DONE),
            HabitLogEntity(2, april1 + 2, HabitStatus.DONE, "7.5h"),
            HabitLogEntity(3, april1 + 2, HabitStatus.DONE),
            HabitLogEntity(1, april1 + 3, HabitStatus.DONE),
            HabitLogEntity(2, april1 + 3, HabitStatus.MISSED),
            HabitLogEntity(3, april1 + 3, HabitStatus.DONE),
        )
        // 3 active habits on days 1–3, 2 on day 4 after the archive day: 11 possible.
        // 8 DONE habit-days including compact TIME_OR_VALUE entries => 73%.
        assertEquals(
            73,
            HabitStats.monthlyCompletion(habits, logs, april1, april1 + 3, april1 + 3),
        )
    }

    @Test
    fun archivedHabitRemainsVisibleInEarlierMonthHistoryButNotAfterArchiveDay() {
        val archived = habit(9, createdAt = march1, archivedAt = april1 + 2)
        val march = YearMonth.of(2026, 3)
        assertTrue(HabitStats.habitsForMonth(listOf(archived), march).any { it.id == 9L })
        with(HabitStats) {
            assertTrue(archived.activeOn(march.atEndOfMonth().toEpochDay()))
            assertTrue(archived.activeOn(april1 + 2))
            assertFalse(archived.activeOn(april1 + 3))
        }
    }

    @Test
    fun currentDailyStreakRequiresAllActiveHabitsDoneAndIncludesValueCells() {
        val habits = listOf(habit(1), habit(2, HabitCellMode.TIME_OR_VALUE))
        val logs = buildList {
            for (day in april1..(april1 + 3)) {
                add(HabitLogEntity(1, day, HabitStatus.DONE))
                add(HabitLogEntity(2, day, HabitStatus.DONE, if (day == april1 + 1) "6:30" else "5:00"))
            }
            add(HabitLogEntity(1, april1 + 4, HabitStatus.MISSED))
            add(HabitLogEntity(2, april1 + 4, HabitStatus.DONE, "5:00"))
        }
        assertEquals(4, HabitStats.currentDailyStreak(habits, logs, april1 + 3))
        assertEquals(0, HabitStats.currentDailyStreak(habits, logs, april1 + 4))
    }

    @Test
    fun noActiveHabitsProducesZeroCompletion() {
        assertEquals(0, HabitStats.monthlyCompletion(emptyList(), emptyList(), april1, april1 + 30))
    }

    @Test
    fun skippedDaysAreNeutralForCompletionAndStreaks() {
        val habit = habit(1)
        val logs = listOf(
            HabitLogEntity(1, april1, HabitStatus.DONE),
            HabitLogEntity(1, april1 + 1, HabitStatus.SKIPPED),
            HabitLogEntity(1, april1 + 2, HabitStatus.DONE),
        )
        // The skipped day leaves the denominator: 2 possible, 2 done.
        assertEquals(100, HabitStats.monthlyCompletion(listOf(habit), logs, april1, april1 + 2))
        // A skipped day does not break a streak of done days around it.
        assertEquals(2, HabitStats.currentDailyStreak(listOf(habit), logs, april1 + 2))
        assertEquals(2, HabitStats.longestStreakInRange(listOf(habit), logs, april1, april1 + 2))
        // A missed day still breaks the streak. Logs are one row per habit-day (upsert), so the
        // skipped cell becomes MISSED rather than gaining a second row.
        val missed = logs.filter { it.epochDay != april1 + 1 } + HabitLogEntity(1, april1 + 1, HabitStatus.MISSED)
        assertEquals(1, HabitStats.currentDailyStreak(listOf(habit), missed, april1 + 2))
        assertEquals(1, HabitStats.longestStreakInRange(listOf(habit), missed, april1, april1 + 2))
    }
}
