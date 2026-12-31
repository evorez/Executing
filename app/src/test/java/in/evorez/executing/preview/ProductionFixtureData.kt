package `in`.evorez.executing.preview

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics
import java.time.LocalDate

/**
 * Deterministic fixtures for the production home render.
 *
 * These are real Room entities and real production log rows, handed to the real production
 * composables. The four activity states are represented the way the app represents them —
 * `HabitLogEntity.state` resolved by [HabitScheduleEngine.resolveDayState] — so the render shows
 * exactly what a user sees, including the skipped and missed states that a boolean could not
 * express.
 *
 * Test-only: nothing here can reach a shipped APK or a production account.
 */
object ProductionFixtureData {

    /**
     * "Today" for the fixtures.
     *
     * The production home composables read the real clock through `rememberCurrentLocalDate()`, and
     * a log only counts as today's if its `dateIso` matches that date. Pinning a fake date here
     * would leave every log orphaned and render an empty day, so today is taken from the same
     * system source the app uses. Everything else in the fixture is deterministic — no habit names,
     * counts or states depend on the date.
     */
    val TODAY: LocalDate = LocalDate.now()

    /** What each fixture habit should look like on TODAY. */
    /**
     * The states production can actually show for one habit-day:
     * COMPLETED and PENDING (`HabitDayState`), SKIPPED (`INTENTIONALLY_SKIPPED`), and MISSED —
     * a scheduled day that was left unresolved, which is this app's overdue.
     */
    enum class ActivityState { COMPLETED, PENDING, SKIPPED, MISSED }

    private data class Seed(
        val id: Long,
        val name: String,
        val category: String,
        val iconKey: String,
        val detailUnit: String = "",
        val target: Double = 1.0,
        val type: HabitType = HabitType.BOOLEAN,
        val state: ActivityState,
        val startTimeMinutes: Int? = null,
        val durationMinutes: Int = 30,
        val isTopThree: Boolean = false,
        val sortOrder: Int
    )

    private val standardSeeds = listOf(
        Seed(1, "Morning Workout", "Fitness", "workout", "min", 30.0, HabitType.DURATION, ActivityState.COMPLETED, 390, 30, isTopThree = true, sortOrder = 0),
        Seed(2, "Active Recall Session", "Study", "code", "min", 25.0, HabitType.DURATION, ActivityState.COMPLETED, 540, 25, isTopThree = true, sortOrder = 1),
        Seed(3, "Review Lecture Notes", "Study", "book", "min", 20.0, HabitType.DURATION, ActivityState.PENDING, 660, 20, sortOrder = 2),
        Seed(4, "Read Textbooks", "Reading", "book", "pages", 24.0, HabitType.NUMERICAL, ActivityState.PENDING, 720, 40, sortOrder = 3),
        Seed(5, "Daily Hydration", "Health", "water", "L", 2.0, HabitType.NUMERICAL, ActivityState.PENDING, null, 0, sortOrder = 4),
        Seed(6, "Complete Project", "Work", "code", "min", 60.0, HabitType.DURATION, ActivityState.MISSED, 600, 60, sortOrder = 5),
        Seed(7, "Evening Reflection", "Planning", "journal", "min", 10.0, HabitType.DURATION, ActivityState.SKIPPED, 1260, 10, sortOrder = 6)
    )

    private val heavySeeds = standardSeeds + listOf(
        Seed(8, "Finishing the Algorithms Problem Set", "Study", "code", "min", 90.0, HabitType.DURATION, ActivityState.PENDING, 840, 90, sortOrder = 7),
        Seed(9, "Strength Session", "Fitness", "workout", "min", 45.0, HabitType.DURATION, ActivityState.COMPLETED, 1140, 45, sortOrder = 8),
        Seed(10, "Warm-up Mobility", "Fitness", "medit", "min", 10.0, HabitType.DURATION, ActivityState.COMPLETED, 360, 10, sortOrder = 9),
        Seed(11, "Track Water Intake", "Health", "water", "L", 2.0, HabitType.NUMERICAL, ActivityState.COMPLETED, null, 0, sortOrder = 10),
        Seed(12, "Prepare Tomorrow's Review", "Planning", "journal", "min", 15.0, HabitType.DURATION, ActivityState.PENDING, 1320, 15, sortOrder = 11)
    )

    enum class DataSet { STANDARD, EMPTY, HEAVY }

    private fun seedsFor(set: DataSet) = when (set) {
        DataSet.STANDARD -> standardSeeds
        DataSet.EMPTY -> emptyList()
        DataSet.HEAVY -> heavySeeds
    }

    fun habits(set: DataSet): List<HabitEntity> = seedsFor(set).map { seed ->
        HabitEntity(
            id = seed.id,
            name = seed.name,
            category = seed.category,
            iconKey = seed.iconKey,
            type = seed.type,
            targetValue = seed.target,
            unit = seed.detailUnit,
            startTimeMinutes = seed.startTimeMinutes,
            durationMinutes = seed.durationMinutes,
            isTopThree = seed.isTopThree,
            sortOrder = seed.sortOrder,
            startDateIso = TODAY.minusDays(60).toString()
        )
    }

    /**
     * Logs only for TODAY. `resolveDayState` turns PENDING-with-no-log into PENDING on today and
     * MISSED on a past day, so a missing log is left missing and the engine does the rest.
     */
    fun logs(set: DataSet): List<HabitLogEntity> {
        val todayIso = TODAY.toString()
        return seedsFor(set).mapNotNull { seed ->
            when (seed.state) {
                ActivityState.PENDING -> HabitLogEntity(
                    habitId = seed.id,
                    dateIso = todayIso,
                    state = HabitDayState.PENDING,
                    recordedValue = 0.0
                )
                ActivityState.COMPLETED -> HabitLogEntity(
                    habitId = seed.id,
                    dateIso = todayIso,
                    state = HabitDayState.COMPLETED,
                    recordedValue = seed.target
                )
                ActivityState.SKIPPED -> HabitLogEntity(
                    habitId = seed.id,
                    dateIso = todayIso,
                    state = HabitDayState.INTENTIONALLY_SKIPPED,
                    recordedValue = 0.0
                )
                // A missed day is written explicitly rather than left logless: on "today" a
                // missing log resolves to PENDING, so an unresolved-in-past day is the only way
                // the engine reports MISSED while the screen is showing today.
                ActivityState.MISSED -> HabitLogEntity(
                    habitId = seed.id,
                    dateIso = todayIso,
                    state = HabitDayState.MISSED,
                    recordedValue = 0.0
                )
            }
        }
    }

    fun settings(isDark: Boolean): AppSettings = AppSettings(
        appEdition = `in`.evorez.executing.domain.model.AppEdition.CLASSIC,
        baseAppearance = if (isDark) {
            `in`.evorez.executing.data.preferences.BaseAppearance.AMOLED
        } else {
            `in`.evorez.executing.data.preferences.BaseAppearance.WHITE
        },
        userName = "Preview"
    )

    /** Board data assembled the same way each edition root assembles it. */
    fun boardData(
        settings: AppSettings,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ): UniversalWidgetBoardData = UniversalWidgetBoardData(
        settings = settings,
        activeHabits = habits,
        allHabits = habits,
        allLogs = logs,
        today = TODAY
    )

    fun layoutFor(edition: `in`.evorez.executing.domain.model.AppEdition) =
        UniversalWidgetLayoutStore.defaultLayoutFor(edition)
}
