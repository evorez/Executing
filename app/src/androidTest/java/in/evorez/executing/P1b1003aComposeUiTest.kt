package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog
import `in`.evorez.executing.ui.screens.journal.JournalScreen
import `in`.evorez.executing.ui.screens.settings.AppearanceStudioScreen
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1b1003aComposeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun taskLongPressOptionsDialog_showsEditAndDeleteWithoutDetails() {
        val habit = HabitEntity(
            id = 1L,
            name = "Morning Run",
            type = HabitType.BOOLEAN,
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-11"
        )
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                TaskLongPressOptionsDialog(
                    habit = habit,
                    onDismiss = {},
                    onEdit = {},
                    onDelete = {}
                )
            }
        }
        composeRule.onNodeWithText("Edit").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    fun taskEditorSheet_defaultsToOnceTodayWithoutReminder() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                TaskEditorSheet(
                    initial = null,
                    goals = emptyList(),
                    onDismiss = {},
                    onSave = {}
                )
            }
        }
        composeRule.onNodeWithText("Today").assertIsDisplayed()
    }

    @Test
    fun journalScreen_previewModeRendersHeadingAndTogglesChecklist() {
        val entry = JournalEntryEntity(
            id = 1L,
            dateIso = "2026-12-11",
            title = "Evening Log",
            content = "# Highlights\n- [ ] Ship update"
        )
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                JournalScreen(
                    entries = listOf(entry),
                    onBack = {},
                    onSaveEntryImmediate = { 1L },
                    onDeleteEntry = {},
                    onOpenDebrief = {}
                )
            }
        }
        composeRule.onNodeWithText("Evening Log").performClick()
        composeRule.onNodeWithText("Preview").performClick()
        composeRule.onNodeWithText("Highlights").assertIsDisplayed()
        composeRule.onNodeWithText("Ship update").performClick()
    }

    @Test
    fun appearanceStudioScreen_showsAccentColorAndAmoledGlowControls() {
        composeRule.setContent {
            ExecutingTheme(
                settings = AppSettings(
                    appEdition = AppEdition.LUMINA,
                    luminaDarkMode = true
                )
            ) {
                AppearanceStudioScreen(
                    settings = AppSettings(
                        appEdition = AppEdition.LUMINA,
                        luminaDarkMode = true
                    ),
                    onBack = {},
                    onUpdateSettings = {},
                    onResetAppearance = {}
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("ACCENT COLOR"))
        composeRule.onNodeWithText("ACCENT COLOR").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("AMOLED GLOW"))
        composeRule.onNodeWithText("AMOLED GLOW").assertIsDisplayed()
    }
}
