package Com.Evorez.executing.data

import Com.Evorez.executing.core.BlockColorTag
import Com.Evorez.executing.core.GoalScope
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.WeeklyMetrics
import java.time.LocalDate
import java.time.YearMonth

/** Exact starter structure from the two-page paper planner; every row is editable/deletable. */
object SeedTemplate {
    fun habits(today: LocalDate): List<HabitEntity> {
        val created = today.toEpochDay()
        val rows = listOf(
            HabitSpec("Wake up (5:00 AM)", "⏰", HabitCellMode.TIME_OR_VALUE, "5:00 AM", true),
            HabitSpec("Sleep (8 hrs)", "😴", HabitCellMode.TIME_OR_VALUE, "8 hrs", false),
            HabitSpec("Meditation (5–10 min)", "🧘", HabitCellMode.CHECK_CROSS, "5–10 min", false),
            HabitSpec("Exercise (20–30 min)", "🏃", HabitCellMode.CHECK_CROSS, "20–30 min", false),
            HabitSpec("Sunlight (15 min)", "☀️", HabitCellMode.CHECK_CROSS, "15 min", false),
            HabitSpec("Healthy Diet (No Junk)", "🥗", HabitCellMode.CHECK_CROSS, "No Junk", false),
            HabitSpec("Drink Water (2–3L)", "💧", HabitCellMode.CHECK_CROSS, "2–3L", false),
            HabitSpec("No Porn / No Lust", "🚫", HabitCellMode.CHECK_CROSS, "", false),
            HabitSpec("No Smoking / Limit", "🚭", HabitCellMode.CHECK_CROSS, "Limit", false),
            HabitSpec("No Doomscrolling (≤30m)", "📵", HabitCellMode.CHECK_CROSS, "≤30m", false),
            HabitSpec("Study / Learn (1 hr)", "📚", HabitCellMode.TIME_OR_VALUE, "1 hr", false),
            HabitSpec("Content Creation (Work)", "🎬", HabitCellMode.TIME_OR_VALUE, "Session", false),
            HabitSpec("Dropshipping (Work)", "📦", HabitCellMode.CHECK_CROSS, "", false),
            HabitSpec("Deep Work (3+ hrs)", "🧠", HabitCellMode.TIME_OR_VALUE, "3+ hrs", false),
            HabitSpec("Read (30 min)", "📖", HabitCellMode.CHECK_CROSS, "30 min", false),
            HabitSpec("Journal (10 min)", "✍️", HabitCellMode.CHECK_CROSS, "10 min", false),
            HabitSpec("Plan Next Day (5 min)", "🗓️", HabitCellMode.CHECK_CROSS, "5 min", false),
            HabitSpec("Sleep Before 11:00 PM", "🌙", HabitCellMode.TIME_OR_VALUE, "11:00 PM", false),
        )
        return rows.mapIndexed { index, spec ->
            HabitEntity(
                id = 0,
                title = spec.title,
                icon = spec.icon,
                sortOrder = index,
                cellMode = spec.mode,
                targetHint = spec.hint,
                isArchived = false,
                createdAtEpochDay = created,
                archivedAtEpochDay = null,
                valueFirst = spec.valueFirst,
            )
        }
    }

    fun weekdayBlocks(): List<TimeBlockTemplateEntity> {
        val rows = listOf(
            BlockSpec("05:00", "05:30", "Wake up + Freshen up", BlockColorTag.ROUTINE),
            BlockSpec("05:30", "06:00", "Meditation + Light Exercise", BlockColorTag.CREATIVE),
            BlockSpec("06:00", "07:00", "Bath + Bed Arrange + Personal Care", BlockColorTag.PERSONAL),
            BlockSpec("07:00", "08:00", "Breakfast + Plan Day", BlockColorTag.ROUTINE),
            BlockSpec("08:00", "10:00", "Dropshipping (Product / Supplier Research)", BlockColorTag.DEEP_WORK),
            BlockSpec("10:00", "10:30", "Break (Tea + Chill + Lit Mood)", BlockColorTag.BREAK),
            BlockSpec("10:30", "13:00", "Content Creation (Scripting / Shooting / Editing)", BlockColorTag.CREATIVE),
            BlockSpec("13:00", "14:00", "Lunch Break + Rest", BlockColorTag.BREAK),
            BlockSpec("14:00", "16:00", "Dropshipping (Store / Pricing / Fulfilment / Research)", BlockColorTag.DEEP_WORK),
            BlockSpec("16:00", "17:00", "Break (Tea + 1 Cig + Relax)", BlockColorTag.BREAK),
            BlockSpec("17:00", "18:00", "Content Editing / Posting / Thumbnails / Captions", BlockColorTag.CREATIVE),
            BlockSpec("18:00", "19:00", "Dinner Break", BlockColorTag.BREAK),
            BlockSpec("19:00", "20:00", "Analytics / Community / Learn / Read", BlockColorTag.PERSONAL),
            BlockSpec("20:00", "23:00", "Flexible (Pending Work / Learning / Personal Time)", BlockColorTag.PERSONAL),
            BlockSpec("23:00", "23:15", "Journal + Plan Next Day", BlockColorTag.NIGHT),
            BlockSpec("23:15", "05:00", "Sleep (8 hrs)", BlockColorTag.NIGHT),
        )
        return rows.mapIndexed { index, row ->
            TimeBlockTemplateEntity(
                id = 0,
                isWeekend = false,
                startTime = row.start,
                endTime = row.end,
                title = row.title,
                colorTag = row.tag.name,
                sortOrder = index,
            )
        }
    }

    fun weekendBlocks(): List<TimeBlockTemplateEntity> {
        val rows = listOf(
            BlockSpec("07:00", "08:00", "Wake up + Freshen up", BlockColorTag.ROUTINE),
            BlockSpec("08:00", "09:00", "Slow breakfast + reset", BlockColorTag.PERSONAL),
            BlockSpec("09:00", "11:00", "Weekly planning + deep work", BlockColorTag.DEEP_WORK),
            BlockSpec("11:00", "12:30", "Content / learning", BlockColorTag.CREATIVE),
            BlockSpec("12:30", "14:00", "Lunch + rest", BlockColorTag.BREAK),
            BlockSpec("14:00", "17:00", "Family / errands / flexible", BlockColorTag.PERSONAL),
            BlockSpec("17:00", "20:00", "Creative project / review", BlockColorTag.CREATIVE),
            BlockSpec("20:00", "22:00", "Dinner + unwind", BlockColorTag.BREAK),
            BlockSpec("22:00", "23:00", "Journal + plan Monday", BlockColorTag.NIGHT),
            BlockSpec("23:00", "07:00", "Sleep", BlockColorTag.NIGHT),
        )
        return rows.mapIndexed { index, row ->
            TimeBlockTemplateEntity(
                id = 0,
                isWeekend = true,
                startTime = row.start,
                endTime = row.end,
                title = row.title,
                colorTag = row.tag.name,
                sortOrder = index,
            )
        }
    }

    fun goals(month: YearMonth): List<GoalEntity> = listOf(
        GoalEntity(scope = GoalScope.MONTHLY, yearMonth = month.toString(), title = "Monthly Income", unit = "₹", sortOrder = 0),
        GoalEntity(scope = GoalScope.YEARLY, yearMonth = month.year.toString(), title = "Subscribers", sortOrder = 1),
        GoalEntity(scope = GoalScope.LIFE, title = "Buy Laptop", sortOrder = 2),
        GoalEntity(scope = GoalScope.LIFE, title = "Travel to", sortOrder = 3),
        GoalEntity(scope = GoalScope.YEARLY, yearMonth = month.year.toString(), title = "Family Goal", sortOrder = 4),
        GoalEntity(scope = GoalScope.LIFE, title = "Other", sortOrder = 5),
    )

    fun currentWeekReview(today: LocalDate): WeeklyReviewEntity {
        val (year, week) = Com.Evorez.executing.core.DateLedger.isoWeek(today)
        return WeeklyReviewEntity(
            isoYear = year,
            isoWeek = week,
            customMetricsJson = WeeklyMetrics.DEFAULT_JSON,
        )
    }

    private data class HabitSpec(
        val title: String,
        val icon: String,
        val mode: String,
        val hint: String,
        val valueFirst: Boolean,
    )

    private data class BlockSpec(
        val start: String,
        val end: String,
        val title: String,
        val tag: BlockColorTag,
    )
}
