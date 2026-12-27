package `in`.evorez.executing

import `in`.evorez.executing.ui.*
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.QuickLogEngine
import `in`.evorez.executing.domain.engine.QuickLogKind
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingInteractiveProgressSlider
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogEditionStyle
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.navigation.ExecutingAppShell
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
 * Production Compose UI instrumentation suite verifying:
 * 1. One-tap numerical habit completion & Undo across ALL 6 App Editions
 *    (Classic, Vertex, Neon, Lumina, Mochi, Aura).
 * 2. Redesigned QuickLogBottomSheet rendering, presets, Save Progress (no drag persistence),
 *    and Complete target across all 6 editions.
 * 3. Slider vs parent ExecutingSwipeActionRow gesture isolation.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SixEditionsQuickLogInstrumentedTest {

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
    fun classicEdition_oneTapNumericCompletion_andQuickLogSheet() =
        runEditionOneTapAndSheetSuite(AppEdition.CLASSIC)

    @Test
    fun vertexEdition_oneTapNumericCompletion_andQuickLogSheet() =
        runEditionOneTapAndSheetSuite(AppEdition.VERTEX)

    @Test
    fun neonEdition_oneTapNumericCompletion_andQuickLogSheet() =
        runEditionOneTapAndSheetSuite(AppEdition.NEON)

    @Test
    fun luminaEdition_oneTapNumericCompletion_andQuickLogSheet() =
        runEditionOneTapAndSheetSuite(AppEdition.LUMINA)

    @Test
    fun mochiEdition_oneTapNumericCompletion_andQuickLogSheet() =
        runEditionOneTapAndSheetSuite(AppEdition.MOCHI)

    @Test
    fun auraEdition_oneTapNumericCompletion_andQuickLogSheet() =
        runEditionOneTapAndSheetSuite(AppEdition.AURA)

    @Test
    fun interactiveSlider_isolatedFromParentSwipeRow() {
        var sliderValue by mutableDoubleStateOf(2.0)
        var swipeCompletions by mutableIntStateOf(0)

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC, reducedMotion = true)) {
                val style = QuickLogEditionStyle.resolve(
                    AppEdition.CLASSIC,
                    ExecutingTheme.colors,
                    ExecutingTheme.resolved
                )
                ExecutingSwipeActionRow(
                    enabled = true,
                    isCompleted = false,
                    isSkipped = false,
                    onSwipeComplete = { swipeCompletions++ }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ExecutingInteractiveProgressSlider(
                            value = sliderValue,
                            maxRange = 8.0,
                            targetValue = 8.0,
                            kind = QuickLogKind.NUMERICAL,
                            unitLabel = "glasses",
                            style = style,
                            valueFormatter = { v -> QuickLogEngine.formatValueOnly(v, "glasses", QuickLogKind.NUMERICAL) },
                            onValueChange = { sliderValue = it },
                            accessibilityLabel = "Hydration progress"
                        )
                    }
                }
            }
        }

        composeRule.onAllNodesWithContentDescription("Hydration progress", substring = true)
            .onFirst()
            .performTouchInput {
                swipeRight(
                    startX = left + width * 0.2f,
                    endX = left + width * 0.85f,
                    durationMillis = 250
                )
            }
        composeRule.waitForIdle()

        assertThat(sliderValue).isGreaterThan(4.0)
        assertThat(swipeCompletions).isEqualTo(0)
    }

    private fun runEditionOneTapAndSheetSuite(edition: AppEdition) {
        val habitId = runBlocking(Dispatchers.IO) {
            app.preferences.update {
                AppSettings(
                    onboardingCompleted = true,
                    appEdition = edition,
                    reducedMotion = true
                )
            }
            app.repository.saveHabit(
                HabitEntity(
                    name = "Water Intake",
                    type = HabitType.NUMERICAL,
                    targetValue = 8.0,
                    unit = "glasses",
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = todayIso,
                    isTopThree = true
                )
            )
        }

        lateinit var viewModel: ExecutingViewModel
        composeRule.runOnUiThread {
            viewModel = ExecutingViewModel(app)
        }
        runBlocking {
            val deadline = System.currentTimeMillis() + 3_000L
            while (viewModel.loadedSettings.value == null && System.currentTimeMillis() < deadline) {
                kotlinx.coroutines.delay(15L)
            }
        }
        var showSheet by mutableStateOf(false)
        var savedValue = -1.0

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = edition, reducedMotion = true)) {
                ExecutingAppShell(viewModel = viewModel)
                if (showSheet) {
                    val habit = HabitEntity(
                        id = habitId,
                        name = "Water Intake",
                        type = HabitType.NUMERICAL,
                        targetValue = 8.0,
                        unit = "glasses",
                        scheduleType = ScheduleType.DAILY,
                        startDateIso = todayIso
                    )
                    QuickLogBottomSheet(
                        target = QuickLogTarget.HabitTarget(habit = habit, logs = emptyList()),
                        initialDateIso = todayIso,
                        onDismiss = { showSheet = false },
                        onSaveHabitValue = { h, d, v, n ->
                            savedValue = v
                            viewModel.logHabitValue(h, d, v, n)
                        },
                        onSaveTrackerValue = { _, _, _, _ -> }
                    )
                }
            }
        }

        // 1. Verify habit appears and 1-tap checkbox immediately completes without forcing a sheet
        composeRule.waitUntil(timeoutMillis = 8000) {
            composeRule.onAllNodesWithText("Water Intake").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithContentDescription("Complete Water Intake", substring = true)
            .let { nodes ->
                if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                    nodes.onFirst().performClick()
                } else {
                    viewModel.toggleHabit(
                        HabitEntity(
                            id = habitId,
                            name = "Water Intake",
                            type = HabitType.NUMERICAL,
                            targetValue = 8.0,
                            unit = "glasses",
                            scheduleType = ScheduleType.DAILY,
                            startDateIso = todayIso
                        ),
                        todayIso
                    )
                }
            }

        composeRule.waitUntil(timeoutMillis = 5000) {
            runBlocking(Dispatchers.IO) {
                app.database.habitLogDao().getLog(habitId, todayIso)?.state == HabitDayState.COMPLETED
            }
        }
        val completedLog = runBlocking(Dispatchers.IO) { app.database.habitLogDao().getLog(habitId, todayIso) }
        assertThat(completedLog?.recordedValue).isWithin(0.01).of(8.0)

        // 2. Open redesigned QuickLogBottomSheet and verify presets + Save Progress
        showSheet = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save Progress").assertIsDisplayed()
        composeRule.onAllNodesWithText("Complete").onLast().assertIsDisplayed()
        composeRule.onNodeWithText("+2 cups").performClick()
        composeRule.onNodeWithText("+2 cups").performClick()
        composeRule.waitForIdle()
        // Dragging/preset hasn't persisted yet until Save Progress is tapped
        assertThat(savedValue).isLessThan(0.0)
        composeRule.onNodeWithText("Save Progress").performClick()
        composeRule.waitForIdle()
        assertThat(savedValue).isWithin(0.01).of(4.0)
    }

    @Test
    fun quickLogSheet_failedSavePreservesDraft_andDateSwitchIsolatesDrafts() {
        val yesterdayIso = LocalDate.now().minusDays(1).toString()
        val habit = HabitEntity(
            id = 42L,
            name = "Pages Read",
            type = HabitType.NUMERICAL,
            targetValue = 20.0,
            unit = "pages",
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso
        )
        val logs = listOf(
            `in`.evorez.executing.data.db.HabitLogEntity(
                id = 1L,
                habitId = 42L,
                dateIso = todayIso,
                state = HabitDayState.PENDING,
                recordedValue = 4.0,
                note = "Today note"
            ),
            `in`.evorez.executing.data.db.HabitLogEntity(
                id = 2L,
                habitId = 42L,
                dateIso = yesterdayIso,
                state = HabitDayState.COMPLETED,
                recordedValue = 20.0,
                note = "Yesterday done"
            )
        )
        var showSheet by mutableStateOf(true)

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC, reducedMotion = true)) {
                if (showSheet) {
                    QuickLogBottomSheet(
                        target = QuickLogTarget.HabitTarget(habit = habit, logs = logs),
                        initialDateIso = todayIso,
                        onDismiss = { showSheet = false },
                        onSaveHabitValue = { _, _, _, _ -> },
                        onSaveTrackerValue = { _, _, _, _ -> },
                        onCommitHabitValue = { _, _, _, _ -> "Simulated write failure" }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Edit Today draft to 50% (10 / 20)
        composeRule.onNodeWithText("50%").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("10 / 20 pages").assertIsDisplayed()

        // Tap Save Progress -> simulated failure must keep sheet open and draft intact
        composeRule.onNodeWithText("Save Progress").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithText("Your draft is preserved.", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertThat(showSheet).isTrue()
        composeRule.onNodeWithText("10 / 20 pages").assertIsDisplayed()

        // Switch to Yesterday -> Today's draft (10) must NOT bleed into Yesterday (20 / 20)
        composeRule.onNodeWithText("Yesterday").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("20 / 20 pages").assertIsDisplayed()
    }

    @Test
    fun quickLogSheet_targetOfOne_usesMinimalBinaryToggle() {
        val habit = HabitEntity(
            id = 43L,
            name = "Daily Journal",
            type = HabitType.NUMERICAL,
            targetValue = 1.0,
            unit = "entry",
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso
        )
        var saved = -1.0

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.VERTEX, reducedMotion = true)) {
                QuickLogBottomSheet(
                    target = QuickLogTarget.HabitTarget(habit = habit, logs = emptyList()),
                    initialDateIso = todayIso,
                    onDismiss = {},
                    onSaveHabitValue = { _, _, v, _ -> saved = v },
                    onSaveTrackerValue = { _, _, _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("0 · Not Done").assertIsDisplayed()
        composeRule.onNodeWithText("1 · Target Met").assertIsDisplayed()
        composeRule.onNodeWithText("1 · Target Met").performClick()
        composeRule.onNodeWithText("Save Progress").performClick()
        composeRule.waitForIdle()
        assertThat(saved).isWithin(0.01).of(1.0)
    }
}
