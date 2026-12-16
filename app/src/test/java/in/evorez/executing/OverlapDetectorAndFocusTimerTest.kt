package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.domain.engine.ComebackEngine
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.OverlapDetector
import `in`.evorez.executing.domain.model.FocusModeType
import org.junit.Test
import java.time.LocalDate

class OverlapDetectorAndFocusTimerTest {

    @Test
    fun `overlap detector identifies real overlaps and ignores back-to-back blocks`() {
        val blocks = listOf(
            PlannerBlockEntity(id = 1, title = "Deep Work", dateIso = "2026-12-11", startMinutes = 540, endMinutes = 600),
            PlannerBlockEntity(id = 2, title = "Review", dateIso = "2026-12-11", startMinutes = 600, endMinutes = 630),
            PlannerBlockEntity(id = 3, title = "Call", dateIso = "2026-12-11", startMinutes = 570, endMinutes = 615)
        )
        val overlaps = OverlapDetector.detectOverlaps(blocks)
        assertThat(overlaps).hasSize(2)
        assertThat(overlaps.first().overlapMinutes).isEqualTo(30)
    }

    @Test
    fun `focus timer computes accurate elapsed time from timestamps across pauses`() {
        val elapsedWhileRunning = FocusTimerEngine.computeElapsedMillis(
            isRunning = true,
            startEpochMs = 1_000_000L,
            accumulatedMs = 60_000L,
            nowEpochMs = 1_030_000L
        )
        assertThat(elapsedWhileRunning).isEqualTo(90_000L)
        assertThat(FocusTimerEngine.computeRemainingSeconds(FocusModeType.POMODORO, 1500, elapsedWhileRunning))
            .isEqualTo(1410)
        assertThat(FocusTimerEngine.formatMmSs(1410)).isEqualTo("23:30")
    }

    @Test
    fun `comeback engine detects consecutive missed days without mutating history`() {
        val today = LocalDate.parse("2026-12-11")
        val habits = listOf(
            HabitEntity(id = 1, name = "Read", startDateIso = "2026-12-01"),
            HabitEntity(id = 2, name = "Run", startDateIso = "2026-12-01")
        )
        val suggestion = ComebackEngine.evaluate(habits, emptyList<HabitLogEntity>(), today)
        assertThat(suggestion).isNotNull()
        assertThat(suggestion!!.missedDaysCount).isAtLeast(2)
        assertThat(suggestion.suggestedFocusHabitNames).containsExactly("Read", "Run")
    }
}
