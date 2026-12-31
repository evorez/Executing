package `in`.evorez.executing.preview

import java.time.LocalDate

/**
 * Deterministic visual-test data for the rendered preview pipeline.
 *
 * Phone-installable previews come from the real Compose screens; these fixtures are what those
 * screens get handed instead of a live database. They exist so the four editions can be compared
 * on identical underlying data — same habits, same times, same progress — which is the only way a
 * side-by-side means anything.
 *
 * Rules this file follows:
 *  - every value is a literal here; nothing reads a device clock, a database or a preference;
 *  - no real account, diary or journal content ever enters it;
 *  - it is only referenced from `src/test` (the JVM render harness), so it can never reach a
 *    shipped APK or a user's production data.
 */
object PreviewFixtures {

    /** A fixed calendar day so text like "Today" and weekday labels never drift between runs. */
    val FIXED_DATE: LocalDate = LocalDate.parse("2026-03-13")

    /**
     * The seven prompts the owner named, with a realistic spread of states: done, pending,
     * skipped, overdue and scheduled-later on the same screen.
     */
    data class FixtureItem(
        val name: String,
        val category: String,
        val detail: String,
        val iconKey: String,
        val state: State,
        val startMinutes: Int? = null,
        val durationMinutes: Int? = null
    ) {
        enum class State { DONE, PENDING, SKIPPED, OVERDUE }
    }

    /** Standard day: a normal, mostly-on-track account. */
    val standardDay: List<FixtureItem> = listOf(
        FixtureItem("Morning Workout", "Fitness", "30 min", "workout", FixtureItem.State.DONE, 390, 30),
        FixtureItem("Active Recall Session", "Study", "25 min", "code", FixtureItem.State.DONE, 540, 25),
        FixtureItem("Review Lecture Notes", "Study", "20 min", "book", FixtureItem.State.PENDING, 660, 20),
        FixtureItem("Read Textbooks", "Reading", "40 min · 18/24 pages", "book", FixtureItem.State.PENDING, 720, 40),
        FixtureItem("Daily Hydration", "Health", "1.5 / 2 L", "water", FixtureItem.State.PENDING, null, null),
        FixtureItem("Complete Project", "Work", "Block 2 of 3", "code", FixtureItem.State.OVERDUE, 600, 60),
        FixtureItem("Evening Reflection", "Planning", "10 min", "journal", FixtureItem.State.SKIPPED, 1260, 10)
    )

    /** An empty account: no habits yet, so the preview shows the real empty state. */
    val emptyDay: List<FixtureItem> = emptyList()

    /** A heavy account: many items, long names, to catch clipping and overflow. */
    val heavyDay: List<FixtureItem> = buildList {
        addAll(standardDay)
        addAll(
            listOf(
                FixtureItem("Finishing the Algorithms Problem Set", "Study", "90 min", "code", FixtureItem.State.PENDING, 840, 90),
                FixtureItem("Strength Session", "Fitness", "45 min", "workout", FixtureItem.State.DONE, 1140, 45),
                FixtureItem("Warm-up Mobility", "Fitness", "10 min", "medit", FixtureItem.State.DONE, 360, 10),
                FixtureItem("Track Water Intake", "Health", "2.0 / 2 L", "water", FixtureItem.State.DONE, null, null),
                FixtureItem("Prepare Tomorrow's Review", "Planning", "15 min", "journal", FixtureItem.State.PENDING, 1320, 15)
            )
        )
    }

    /** The fixture dataset an edition's preview screen is rendered against. */
    enum class DataSet { STANDARD, EMPTY, HEAVY }

    fun itemsFor(set: DataSet): List<FixtureItem> = when (set) {
        DataSet.STANDARD -> standardDay
        DataSet.EMPTY -> emptyDay
        DataSet.HEAVY -> heavyDay
    }

    /** Completion numerator/denominator for a dataset, so progress chrome has real data. */
    fun progressFor(set: DataSet): Pair<Int, Int> {
        val items = itemsFor(set)
        return items.count { it.state == FixtureItem.State.DONE } to items.size
    }

    /** Focus minutes already logged on the fixture day. */
    fun focusMinutesFor(set: DataSet): Int = when (set) {
        DataSet.STANDARD -> 75
        DataSet.EMPTY -> 0
        DataSet.HEAVY -> 135
    }
}
