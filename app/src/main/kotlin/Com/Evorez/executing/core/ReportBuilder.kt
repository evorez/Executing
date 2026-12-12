package Com.Evorez.executing.core

import java.time.LocalDate
import java.util.Locale

/**
 * REPORT-01: a plain-text report built only from local records. No image rendering, no
 * network, no account: the user sees exactly what will be shared before the share sheet opens.
 */
object ReportBuilder {
    fun weekReport(
        weekStart: LocalDate,
        score: Int,
        breakdown: WeekBreakdown,
        habitDone: Int,
        habitActive: Int,
        topThreeDone: Int,
        topThreePossible: Int,
        avgSleep: Double,
        avgMood: Double,
        currentStreak: Int,
        bestStreak: Int,
        disciplineDays: Int,
    ): String = buildString {
        appendLine("EXECUTING · Week of ${DateLedger.formatDate(weekStart)}")
        appendLine()
        appendLine("Execution Score: $score (${HomeMetrics.gradeFor(score)})")
        appendLine("  Habits (50%): ${breakdown.habitPercent}% → ${breakdown.habitContribution} pts")
        appendLine("  Top 3 (30%): ${breakdown.topThreePercent}% → ${breakdown.topThreeContribution} pts")
        appendLine("  Logs (20%): ${breakdown.logsPercent}% → ${breakdown.logsContribution} pts")
        appendLine()
        appendLine("Habits: $habitDone of $habitActive active done")
        appendLine("Top 3 tasks: $topThreeDone of $topThreePossible")
        appendLine(
            "Sleep avg: " + if (avgSleep == 0.0) "not logged" else String.format(Locale.US, "%.1fh", avgSleep),
        )
        appendLine(
            "Mood avg: " + if (avgMood == 0.0) "not logged" else String.format(Locale.US, "%.1f", avgMood),
        )
        appendLine("Streak: $currentStreak days (best $bestStreak) · Discipline days: $disciplineDays")
        appendLine()
        appendLine("Local ledger · no account · no analytics")
    }
}
