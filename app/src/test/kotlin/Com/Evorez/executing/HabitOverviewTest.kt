package Com.Evorez.executing

import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.ui.screens.habitOverviewForMonth
import Com.Evorez.executing.ui.screens.habitStreakEndingAt
import Com.Evorez.executing.ui.screens.monthlyProgressFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HabitOverviewTest {
    private val march = YearMonth.of(2026, 3)

    private fun habit(
        id: Long,
        sortOrder: Int = id.toInt(),
        created: LocalDate = LocalDate.of(2026, 3, 1),
        archivedAt: LocalDate? = null,
    ) = HabitEntity(
        id = id,
        title = "Habit $id",
        sortOrder = sortOrder,
        createdAtEpochDay = created.toEpochDay(),
        isArchived = archivedAt != null,
        archivedAtEpochDay = archivedAt?.toEpochDay(),
    )

    private fun done(habitId: Long, day: LocalDate) = HabitLogEntity(
        habitId = habitId,
        epochDay = day.toEpochDay(),
        status = HabitStatus.DONE,
    )

    @Test
    fun overviewUsesSelectedMonthHistoryAndSortsByCompletion() {
        val alpha = habit(1)
        val beta = habit(2)
        val future = habit(3, created = LocalDate.of(2026, 4, 1))
        val archived = habit(
            id = 4,
            created = LocalDate.of(2026, 3, 10),
            archivedAt = LocalDate.of(2026, 3, 19),
        )
        val logs = buildList {
            for (day in 1..31) add(done(alpha.id, LocalDate.of(2026, 3, day)))
            for (day in 1..15) add(done(beta.id, LocalDate.of(2026, 3, day)))
            for (day in 10..19) add(done(archived.id, LocalDate.of(2026, 3, day)))
        }

        val rows = habitOverviewForMonth(
            habits = listOf(alpha, beta, future, archived),
            logs = logs,
            month = march,
            today = LocalDate.of(2026, 4, 10),
        )

        assertEquals(listOf(1L, 4L, 2L), rows.map { it.habit.id })
        assertEquals(listOf(31, 10, 15), rows.map { it.done })
        assertEquals(listOf(31, 10, 31), rows.map { it.days })
        assertEquals(listOf(100, 100, 48), rows.map { it.percent })
        assertEquals(31, rows[0].streak)
        assertEquals(10, rows[1].streak)
    }

    @Test
    fun currentMonthStopsAtTodayAndUsesRealStreak() {
        val month = YearMonth.of(2026, 4)
        val row = habitOverviewForMonth(
            habits = listOf(habit(1, created = LocalDate.of(2026, 4, 1))),
            logs = listOf(
                done(1, LocalDate.of(2026, 4, 8)),
                done(1, LocalDate.of(2026, 4, 9)),
                done(1, LocalDate.of(2026, 4, 10)),
            ),
            month = month,
            today = LocalDate.of(2026, 4, 10),
        ).single()

        assertEquals(3, row.done)
        assertEquals(10, row.days)
        assertEquals(30, row.percent)
        assertEquals(3, row.streak)
    }

    @Test
    fun streakStopsAtMissingDayAndUsesArchiveDate() {
        val archived = habit(
            id = 5,
            created = LocalDate.of(2026, 3, 1),
            archivedAt = LocalDate.of(2026, 3, 12),
        )
        val logs = listOf(
            done(5, LocalDate.of(2026, 3, 11)),
            done(5, LocalDate.of(2026, 3, 12)),
        )
        val byDay = HabitStats.doneIdsByDay(logs)

        assertEquals(2, habitStreakEndingAt(archived, byDay, LocalDate.of(2026, 3, 31).toEpochDay()))
        assertEquals(
            0,
            habitStreakEndingAt(
                archived,
                byDay,
                LocalDate.of(2026, 3, 10).toEpochDay(),
            ),
        )
    }

    @Test
    fun futureMonthDoesNotFabricateOverviewRows() {
        val rows = habitOverviewForMonth(
            habits = listOf(habit(1)),
            logs = emptyList(),
            month = YearMonth.of(2026, 4),
            today = LocalDate.of(2026, 3, 31),
        )
        assertEquals(emptyList<Long>(), rows.map { it.habit.id })
    }

    @Test
    fun monthlyProgressIsNullWithoutAMeaningfulDenominator() {
        assertNull(monthlyProgressFor(emptyList(), emptyList(), march, march.atEndOfMonth().toEpochDay()))
        val april = YearMonth.of(2026, 4)
        assertNull(
            monthlyProgressFor(
                habits = listOf(habit(1, created = LocalDate.of(2026, 4, 1))),
                logs = emptyList(),
                month = april,
                throughDay = LocalDate.of(2026, 3, 31).toEpochDay(),
            ),
        )
        assertEquals(
            100,
            monthlyProgressFor(
                habits = listOf(habit(1)),
                logs = listOf(done(1, LocalDate.of(2026, 3, 1))),
                month = march,
                throughDay = LocalDate.of(2026, 3, 1).toEpochDay(),
            ),
        )
    }
}