package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.HabitDayState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

@Serializable
data class MissedQuietReminder(
    val key: String,
    val title: String,
    val dateIso: String,
    val timeLabel: String
)

data class MorningSummaryContent(
    val dateIso: String,
    val title: String,
    val body: String,
    val openHabitCount: Int,
    val openTaskCount: Int,
    val quietDigestCount: Int
)

/**
 * Pure deterministic Quiet Hours & Morning Summary engine.
 * - Handles same-day windows (e.g. 13:00–15:00) AND overnight windows (e.g. 22:30–07:00).
 * - Evaluates weekday masks accurately even past midnight on overnight windows.
 * - Consolidates suppressed reminders cleanly without bulk delayed sounds.
 * - Builds Morning Summary excluding completed/skipped/paused/archived items and duplicates.
 */
object QuietHoursAndSummaryEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun isInsideQuietHours(
        settings: AppSettings,
        now: LocalDateTime = LocalDateTime.now()
    ): Boolean {
        if (!settings.quietHoursEnabled) return false
        val start = settings.quietHoursStartMinutes.coerceIn(0, 1439)
        val end = settings.quietHoursEndMinutes.coerceIn(0, 1439)
        if (start == end) return false
        val mask = settings.quietHoursWeekdaysMask
        val nowMinutes = now.hour * 60 + now.minute

        return if (start < end) {
            isDayAllowed(now.dayOfWeek, mask) && nowMinutes in start until end
        } else {
            when {
                nowMinutes >= start -> isDayAllowed(now.dayOfWeek, mask)
                nowMinutes < end -> isDayAllowed(now.dayOfWeek.minus(1), mask)
                else -> false
            }
        }
    }

    private fun isDayAllowed(dow: DayOfWeek, mask: Int): Boolean {
        if (mask <= 0 || mask > 0b1111111) return true
        val bit = 1 shl (dow.value - 1) // DayOfWeek.MONDAY.value == 1 -> bit 0
        return (mask and bit) != 0
    }

    fun decodeMissedQuietReminders(raw: String): List<MissedQuietReminder> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<MissedQuietReminder>>(raw) }.getOrDefault(emptyList())
    }

    fun encodeMissedQuietReminders(items: List<MissedQuietReminder>): String {
        if (items.isEmpty()) return ""
        return json.encodeToString(items.distinctBy { it.key }.takeLast(30))
    }

    fun appendMissedQuietReminder(
        existingRaw: String,
        entry: MissedQuietReminder
    ): String {
        val list = decodeMissedQuietReminders(existingRaw)
        if (list.any { it.key == entry.key }) return existingRaw
        return encodeMissedQuietReminders(list + entry)
    }

    fun buildMorningSummary(
        today: LocalDate,
        activeHabits: List<HabitEntity>,
        logsToday: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        missedQuietRaw: String,
        hideSensitiveContent: Boolean = false
    ): MorningSummaryContent? {
        val todayIso = today.toString()
        val logsByHabit = logsToday.filter { it.dateIso == todayIso }.associateBy { it.habitId }

        val openHabits = activeHabits.filter { habit ->
            if (habit.isArchived) return@filter false
            val state = HabitScheduleEngine.resolveDayState(habit, today, logsByHabit[habit.id], today)
            state == HabitDayState.PENDING || state == HabitDayState.PARTIALLY_COMPLETED
        }.sortedWith(compareByDescending<HabitEntity> { it.isTopThree }.thenBy { it.sortOrder })

        val openTasks = tasks.filter { task ->
            !task.isCompleted && (task.dateIso == todayIso || task.deadlineIso == todayIso)
        }

        val quietItems = decodeMissedQuietReminders(missedQuietRaw)
            .filter { it.dateIso == todayIso || it.dateIso == today.minusDays(1).toString() }

        if (openHabits.isEmpty() && openTasks.isEmpty() && quietItems.isEmpty()) {
            return null
        }

        if (hideSensitiveContent) {
            val totalOpen = openHabits.size + openTasks.size
            val title = "Morning Summary"
            val body = buildString {
                append("$totalOpen open item${if (totalOpen == 1) "" else "s"} scheduled today")
                if (quietItems.isNotEmpty()) {
                    append(" · ${quietItems.size} quiet reminder${if (quietItems.size == 1) "" else "s"}")
                }
            }
            return MorningSummaryContent(
                dateIso = todayIso,
                title = title,
                body = body,
                openHabitCount = openHabits.size,
                openTaskCount = openTasks.size,
                quietDigestCount = quietItems.size
            )
        }

        val title = "Morning Summary · ${openHabits.size + openTasks.size} open today"
        val previewNames = (openHabits.map { it.name } + openTasks.map { it.title })
            .distinct()
            .take(3)
        val body = buildString {
            if (previewNames.isNotEmpty()) {
                append(previewNames.joinToString(" · "))
                val remaining = (openHabits.size + openTasks.size) - previewNames.size
                if (remaining > 0) append(" +$remaining more")
            }
            if (quietItems.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append("${quietItems.size} consolidated during Quiet Hours")
            }
        }
        return MorningSummaryContent(
            dateIso = todayIso,
            title = title,
            body = body.ifBlank { "Ready for today's execution." },
            openHabitCount = openHabits.size,
            openTaskCount = openTasks.size,
            quietDigestCount = quietItems.size
        )
    }
}
