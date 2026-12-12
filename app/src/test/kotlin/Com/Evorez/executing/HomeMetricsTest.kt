package Com.Evorez.executing

import Com.Evorez.executing.core.BackupCodec
import Com.Evorez.executing.core.BackupPayload
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.HomeMetrics
import Com.Evorez.executing.core.HomeWidgets
import Com.Evorez.executing.core.SettingsSnapshot
import Com.Evorez.executing.core.TaskSlot
import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.core.UiSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeMetricsTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val day = monday.toEpochDay()

    private val habits = listOf(
        HabitEntity(id = 1, title = "One", createdAtEpochDay = day - 30),
        HabitEntity(id = 2, title = "Two", createdAtEpochDay = day - 30),
        HabitEntity(id = 3, title = "Three", createdAtEpochDay = day - 30),
        HabitEntity(id = 4, title = "Four", createdAtEpochDay = day - 30),
    )

    @Test
    fun executionScoreUsesFiftyThirtyTwentyWeights() {
        val logs = listOf(
            HabitLogEntity(1, day, HabitStatus.DONE),
            HabitLogEntity(2, day, HabitStatus.DONE),
            HabitLogEntity(3, day, HabitStatus.MISSED),
        )
        val tasks = listOf(
            DailyTaskEntity(id = 1, epochDay = day, slotType = TaskSlot.TOP3_1, title = "A", isCompleted = true),
            DailyTaskEntity(id = 2, epochDay = day, slotType = TaskSlot.TOP3_2, title = "B", isCompleted = true),
            DailyTaskEntity(id = 3, epochDay = day, slotType = TaskSlot.TOP3_3, title = "C", isCompleted = false),
        )
        val note = DailyNoteEntity(epochDay = day, moodScore = 5, sleepHours = 8.0, waterGlasses = 0)
        val result = HomeMetrics.dailyExecution(habits, logs, tasks, note, waterGoal = 8, epochDay = day)

        assertEquals(50, result.habitPercent)
        assertEquals(67, result.topThreePercent)
        assertEquals(67, result.logsPercent)
        assertEquals(58, result.score)
        assertEquals(2, result.doneHabits)
        assertEquals(2, result.topThreeDone)
        assertEquals(2, result.logsDone)
        assertEquals("D", HomeMetrics.gradeFor(result.score))
    }

    @Test
    fun completionIgnoresFutureHabitsAndMissedCells() {
        val future = HabitEntity(id = 5, title = "Future", createdAtEpochDay = day + 1)
        val archived = HabitEntity(
            id = 6,
            title = "Archived",
            isArchived = true,
            archivedAtEpochDay = day - 1,
            createdAtEpochDay = day - 20,
        )
        val logs = listOf(
            HabitLogEntity(1, day, HabitStatus.DONE),
            HabitLogEntity(2, day, HabitStatus.MISSED),
        )
        assertEquals(
            0.25f,
            HomeMetrics.completionForDay(habits + future + archived, logs, day),
            0.001f,
        )
    }

    @Test
    fun weekScoreAveragesSevenDailyScores() {
        val logs = (0L..6L).flatMap { offset ->
            habits.map { HabitLogEntity(it.id, day + offset, HabitStatus.DONE) }
        }
        val note = DailyNoteEntity(epochDay = day, moodScore = 5, sleepHours = 8.0, waterGlasses = 8)
        val tasks = TaskSlot.TOP3.mapIndexed { index, slot ->
            DailyTaskEntity(
                id = index + 1L,
                epochDay = day,
                slotType = slot,
                title = "Task $index",
                isCompleted = true,
            )
        }
        val score = HomeMetrics.weekScore(
            habits = habits,
            logs = logs,
            tasks = tasks,
            notes = listOf(note),
            waterGoal = 8,
            weekStart = monday,
        )
        // Seven perfect habit days (350) plus one full day of priorities/logs (50).
        assertEquals(57, score)
    }

    @Test
    fun widgetLayoutNormalizesAndRoundTrips() {
        val decoded = HomeWidgets.decodeOrder("streak,score,streak,unknown")
        assertEquals(HomeWidgets.STREAK, decoded.first())
        assertEquals(HomeWidgets.SCORE, decoded[1])
        assertEquals(HomeWidgets.DEFAULT_ORDER.size, decoded.size)
        assertEquals(decoded, HomeWidgets.decodeOrder(HomeWidgets.encodeOrder(decoded)))
        assertEquals(
            setOf(HomeWidgets.HEATMAP, HomeWidgets.INSIGHTS),
            HomeWidgets.decodeHidden(HomeWidgets.encodeHidden(setOf(HomeWidgets.HEATMAP, HomeWidgets.INSIGHTS))),
        )
        assertEquals(emptyList<String>(), HomeWidgets.normalize(emptyList()).drop(HomeWidgets.DEFAULT_ORDER.size))
        assertTrue(HomeWidgets.label(HomeWidgets.GREETING).isNotBlank())
        assertFalse(HomeWidgets.decodeHidden("unknown").contains("unknown"))
    }

    @Test
    fun observationsStayLockedUntilFourteenRecordedDays() {
        val fewLogs = (0L..12L).map { HabitLogEntity(1, day + it, HabitStatus.DONE) }
        assertTrue(
            HomeMetrics.observations(
                habits = habits,
                logs = fewLogs,
                notes = emptyList(),
                today = monday.plusDays(12),
                waterGoal = 8,
            ).isEmpty(),
        )
        val enoughLogs = (0L..13L).map { HabitLogEntity(1, day + it, HabitStatus.DONE) }
        val observations = HomeMetrics.observations(
            habits = habits,
            logs = enoughLogs,
            notes = emptyList(),
            today = monday.plusDays(13),
            waterGoal = 8,
        )
        assertTrue(observations.isNotEmpty())
        assertTrue(observations.all { it.isNotBlank() })
    }

    @Test
    fun dailyIntentionAndHomeLayoutSurviveBackup() {
        val payload = BackupPayload(
            settings = SettingsSnapshot(
                dailyIntentionDay = day,
                dailyIntentionText = "Finish one meaningful thing",
                uiSettings = UiSettings(
                    homeWidgetOrder = HomeWidgets.encodeOrder(
                        listOf(HomeWidgets.SCORE, HomeWidgets.GREETING),
                    ),
                    homeHiddenWidgets = HomeWidgets.encodeHidden(setOf(HomeWidgets.HEATMAP)),
                ),
            ),
        )
        val restored = BackupCodec.decode(BackupCodec.encode(payload))
        assertEquals(day, restored.settings.dailyIntentionDay)
        assertEquals("Finish one meaningful thing", restored.settings.dailyIntentionText)
        assertEquals(HomeWidgets.SCORE, HomeWidgets.decodeOrder(restored.settings.uiSettings!!.homeWidgetOrder).first())
        assertTrue(HomeWidgets.HEATMAP in HomeWidgets.decodeHidden(restored.settings.uiSettings!!.homeHiddenWidgets))
    }

    @Test
    fun homeWidgetOrderMovesOneSlotAndClamps() {
        val order = HomeWidgets.DEFAULT_ORDER
        val moved = HomeWidgets.moved(order, 0, 2)
        // Removing the first item and inserting it at index 2 shifts the middle items left.
        assertEquals(order[0], moved[2])
        assertEquals(order[2], moved[1])
        assertEquals(order.size, moved.size)
        assertEquals(moved.toSet(), order.toSet())
        // Out-of-range targets clamp instead of throwing.
        assertEquals(order, HomeWidgets.moved(order, 0, 0))
        assertEquals(order.size, HomeWidgets.moved(order, 3, 99).size)
    }
}
