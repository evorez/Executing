package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.navigation.ExecutingAppShell
import `in`.evorez.executing.ui.taskSkipKey
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Real Compose UI instrumentation suite covering ALL 6 App Editions
 * (Classic, Vertex, Neon, Lumina, Mochi, Aura) using real production screens,
 * real edition-specific rows, real ExecutingViewModel + Room + DataStore persistence,
 * and real physical pointer gestures via performTouchInput.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SixEditionsSwipeGestureInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: ExecutingApplication
    private lateinit var todayIso: String

    @Before
    fun resetAppState() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        todayIso = LocalDate.now().toString()
        withContext(Dispatchers.IO) {
            app.pendingRestoreRecovery.await()
            app.database.clearAllTables()
        }
        app.preferences.update {
            AppSettings(
                onboardingCompleted = true,
                appEdition = AppEdition.CLASSIC,
                reducedMotion = true
            )
        }
    }

    @Test
    fun classicEdition_realSwipeCompleteUndoSkipRestore_andInteractions() =
        runEditionSwipeSuite(
            edition = AppEdition.CLASSIC,
            taskTabLabel = "Tasks",
            habitTabLabel = "Tasks"
        )

    @Test
    fun vertexEdition_realSwipeCompleteUndoSkipRestore_andInteractions() =
        runEditionSwipeSuite(
            edition = AppEdition.VERTEX,
            taskTabLabel = "Tasks",
            habitTabLabel = "Tasks"
        )

    @Test
    fun neonEdition_realSwipeCompleteUndoSkipRestore_andInteractions() =
        runEditionSwipeSuite(
            edition = AppEdition.NEON,
            taskTabLabel = "Plan",
            habitTabLabel = "Habits"
        )

    @Test
    fun luminaEdition_realSwipeCompleteUndoSkipRestore_andInteractions() =
        runEditionSwipeSuite(
            edition = AppEdition.LUMINA,
            taskTabLabel = "Tasks",
            habitTabLabel = "Tasks"
        )

    @Test
    fun mochiEdition_realSwipeCompleteUndoSkipRestore_andInteractions() =
        runEditionSwipeSuite(
            edition = AppEdition.MOCHI,
            taskTabLabel = "Plan",
            habitTabLabel = "Habits"
        )

    @Test
    fun auraEdition_realSwipeCompleteUndoSkipRestore_andInteractions() =
        runEditionSwipeSuite(
            edition = AppEdition.AURA,
            taskTabLabel = "Planner",
            habitTabLabel = "Habits"
        )

    private fun runEditionSwipeSuite(
        edition: AppEdition,
        taskTabLabel: String,
        habitTabLabel: String
    ) {
        val db = app.database
        val prefs = app.preferences
        val taskTitle = "${edition.name} Standalone Task"
        val habitName = "${edition.name} Daily Habit"

        val seededIds = runBlocking {
            prefs.update {
                AppSettings(
                    onboardingCompleted = true,
                    appEdition = edition,
                    reducedMotion = true,
                    skippedTaskKeys = emptySet()
                )
            }
            val now = System.currentTimeMillis()
            val taskId = db.taskDao().insert(
                TaskEntity(
                    title = taskTitle,
                    dateIso = todayIso,
                    isCompleted = false,
                    createdAtMillis = now
                )
            )
            val habitId = db.habitDao().insert(
                HabitEntity(
                    name = habitName,
                    type = HabitType.BOOLEAN,
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = todayIso,
                    createdAtMillis = now
                )
            )
            // Seed additional habits so LazyColumn vertical scroll is exercised genuinely
            for (idx in 1..6) {
                db.habitDao().insert(
                    HabitEntity(
                        name = "${edition.name} Filler Routine $idx",
                        type = HabitType.BOOLEAN,
                        scheduleType = ScheduleType.DAILY,
                        startDateIso = todayIso,
                        createdAtMillis = now + idx
                    )
                )
            }
            taskId to habitId
        }
        val taskId = seededIds.first
        val habitId = seededIds.second

        lateinit var viewModel: ExecutingViewModel
        composeRule.runOnUiThread {
            viewModel = ExecutingViewModel(app)
        }
        composeRule.setContent {
            ExecutingTheme(
                settings = AppSettings(
                    appEdition = edition,
                    onboardingCompleted = true,
                    reducedMotion = true
                )
            ) {
                ExecutingAppShell(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // 1. Navigate to the edition's Tasks / Planner tab containing standalone TaskEntity rows
        navigateEditionTab(edition, taskTabLabel)
        scrollToTextIfPossible(taskTitle)

        // Ensure standalone task row is visible
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(taskTitle).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(taskTitle).onFirst().assertIsDisplayed()

        // Short / cancelled swipe MUST NOT complete or skip
        composeRule.onAllNodesWithText(taskTitle).onFirst().performTouchInput {
            down(center)
            moveBy(Offset(24f, 0f))
            up()
        }
        composeRule.waitForIdle()
        assertThat(runBlocking { db.taskDao().getTask(taskId)?.isCompleted }).isFalse()

        // 2. Physical Swipe RIGHT -> Complete standalone TaskEntity & persist
        scrollToTextIfPossible(taskTitle)
        composeRule.onAllNodesWithText(taskTitle).onFirst().performTouchInput {
            swipeRight(startX = left + width * 0.1f, endX = left + width * 0.92f)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.taskDao().getTask(taskId)?.isCompleted == true }
        }

        // 3. Perform Undo -> Task returns to pending state cleanly
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Undo").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.taskDao().getTask(taskId)?.isCompleted == false }
        }

        // 4. Second swipe after recomposition -> Complete again, then Undo back to pending
        scrollToTextIfPossible(taskTitle)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(taskTitle).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(taskTitle).onFirst().performTouchInput {
            swipeRight(startX = left + width * 0.1f, endX = left + width * 0.92f)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.taskDao().getTask(taskId)?.isCompleted == true }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Undo").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.taskDao().getTask(taskId)?.isCompleted == false }
        }

        // 5. Physical Swipe LEFT -> Skip standalone TaskEntity & persist
        scrollToTextIfPossible(taskTitle)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(taskTitle).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(taskTitle).onFirst().performTouchInput {
            swipeLeft(startX = left + width * 0.9f, endX = left + width * 0.08f)
        }
        val skipKey = taskSkipKey(taskId, todayIso)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { skipKey in prefs.getSnapshot().skippedTaskKeys }
        }

        // 6. Perform Restore -> Task returns to pending state cleanly
        scrollToTextIfPossible("Restore", substring = true)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Restore", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Restore", substring = true).onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking {
                skipKey !in prefs.getSnapshot().skippedTaskKeys &&
                    db.taskDao().getTask(taskId)?.isCompleted == false
            }
        }

        // 7. Navigate to Habits/Tasks tab if distinct, then repeat full cycle on a HabitEntity
        if (habitTabLabel != taskTabLabel) {
            navigateEditionTab(edition, habitTabLabel)
        }
        scrollToTextIfPossible(habitName)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(habitName).fetchSemanticsNodes().isNotEmpty()
        }

        // Vertical scroll test: dragging vertically must scroll without completing/skipping the habit
        composeRule.onAllNodesWithText(habitName).onFirst().performTouchInput {
            swipeUp()
            swipeDown()
        }
        composeRule.waitForIdle()
        assertThat(runBlocking { db.habitLogDao().getLog(habitId, todayIso)?.state })
            .isNotEqualTo(HabitDayState.COMPLETED)

        // Physical Swipe RIGHT on HabitEntity -> persisted COMPLETED
        scrollToTextIfPossible(habitName)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(habitName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(habitName).onFirst().performTouchInput {
            swipeRight(startX = left + width * 0.1f, endX = left + width * 0.92f)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.habitLogDao().getLog(habitId, todayIso)?.state == HabitDayState.COMPLETED }
        }

        // Undo -> Habit returns to pending state
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Undo").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.habitLogDao().getLog(habitId, todayIso)?.state != HabitDayState.COMPLETED }
        }

        // Physical Swipe LEFT on HabitEntity -> persisted INTENTIONALLY_SKIPPED
        scrollToTextIfPossible(habitName)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(habitName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(habitName).onFirst().performTouchInput {
            swipeLeft(startX = left + width * 0.9f, endX = left + width * 0.08f)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.habitLogDao().getLog(habitId, todayIso)?.state == HabitDayState.INTENTIONALLY_SKIPPED }
        }

        // Expand Skipped section if collapsed, then Restore
        scrollToTextIfPossible("Skipped (1)")
        val skippedHeaders = composeRule.onAllNodesWithText("Skipped (1)").fetchSemanticsNodes()
        if (skippedHeaders.isNotEmpty()) {
            composeRule.onAllNodesWithText("Skipped (1)").onFirst().performClick()
            composeRule.waitForIdle()
        }
        scrollToTextIfPossible("Restore", substring = true)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Restore", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Restore", substring = true).onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.habitLogDao().getLog(habitId, todayIso)?.state != HabitDayState.INTENTIONALLY_SKIPPED }
        }

        // Child / card tap still opens Habit Detail cleanly without triggering swipe
        scrollToTextIfPossible(habitName)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(habitName).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(habitName).onFirst().performClick()
        composeRule.waitForIdle()
        assertThat(runBlocking { db.habitLogDao().getLog(habitId, todayIso)?.state })
            .isNotEqualTo(HabitDayState.COMPLETED)
    }

    private fun scrollToTextIfPossible(text: String, substring: Boolean = false) {
        runCatching {
            val scrollables = composeRule.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes()
            for (idx in scrollables.indices) {
                val scrolled = runCatching {
                    composeRule.onAllNodes(hasScrollToNodeAction())[idx]
                        .performScrollToNode(hasText(text, substring = substring))
                }.isSuccess
                if (scrolled) {
                    composeRule.waitForIdle()
                    break
                }
            }
        }
    }

    private fun navigateEditionTab(edition: AppEdition, tabLabel: String) {
        if (edition == AppEdition.CLASSIC) {
            val byDesc = composeRule.onAllNodesWithContentDescription("$tabLabel tab").fetchSemanticsNodes()
            if (byDesc.isNotEmpty()) {
                composeRule.onNodeWithContentDescription("$tabLabel tab").performClick()
            } else {
                composeRule.onAllNodesWithText(tabLabel).onFirst().performClick()
            }
        } else {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(tabLabel).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithText(tabLabel).onFirst().performClick()
        }
        composeRule.waitForIdle()
    }
}
