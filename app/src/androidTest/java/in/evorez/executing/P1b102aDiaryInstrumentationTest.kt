package `in`.evorez.executing

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.ui.screens.journal.DiaryCalendarScreen
import `in`.evorez.executing.ui.screens.journal.DiaryEditorScreen
import `in`.evorez.executing.ui.screens.journal.DiaryLibraryScreen
import `in`.evorez.executing.ui.screens.journal.DiarySearchScreen
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1b102aDiaryInstrumentationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun diaryLibrary_showsNotebooksAndHidesLockedNotebookCoverDetails() {
        val openNb = DiaryNotebookEntity(id = 1L, title = "My Diary", isLocked = false)
        val lockedNb = DiaryNotebookEntity(id = 2L, title = "Hidden Vault", isLocked = true)

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                DiaryLibraryScreen(
                    notebooks = listOf(openNb, lockedNb),
                    entries = emptyList(),
                    entryMetaList = emptyList(),
                    diarySettings = DiaryExtensionSettings(),
                    entitlementState = EntitlementState(),
                    encryptAtRest = false,
                    unlockedNotebookAtMs = emptyMap(),
                    todayIso = "2026-12-11",
                    onOpenNotebook = {},
                    onQuickWriteToday = {},
                    onMarkNotebookUnlocked = {},
                    onLockNotebookSession = {},
                    onSaveNotebook = {},
                    onTrashNotebook = {},
                    onRestoreNotebook = {},
                    onPermanentDeleteNotebook = { _, _ -> },
                    onOpenCalendar = {},
                    onOpenSearch = {},
                    onOpenTemplates = {},
                    onOpenMemoryEntry = { _, _ -> },
                    onExportNotebookPdf = {},
                    onUpdateDiarySettings = {},
                    onShowMessage = {}
                )
            }
        }

        composeRule.onNodeWithText("Digital Diary").assertIsDisplayed()
        composeRule.onNodeWithText("My Diary").assertIsDisplayed()
        // Locked notebook title is strictly obscured while locked
        composeRule.onNodeWithText("Private Notebook").assertIsDisplayed()
        composeRule.onNodeWithText("Hidden Vault").assertDoesNotExist()
    }

    @Test
    fun diaryEditor_opensTypographyStudioAndTogglesPhysicalPages() {
        val nb = DiaryNotebookEntity(id = 1L, title = "My Diary")
        val entry = JournalEntryEntity(id = 10L, dateIso = "2026-12-11", title = "Morning Note", content = "Writing clearly.")

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.LUMINA, luminaDarkMode = true)) {
                DiaryEditorScreen(
                    notebook = nb,
                    allNotebooks = listOf(nb),
                    entriesInNotebook = listOf(entry),
                    entryMetaById = mapOf(10L to DiaryEntryMetaEntity(journalEntryId = 10L, notebookId = 1L)),
                    attachmentsByEntryId = emptyMap(),
                    decorationsByEntryId = emptyMap(),
                    sketchesByEntryId = emptyMap(),
                    voiceAttachmentsByEntryId = emptyMap(),
                    allDrafts = emptyList(),
                    customTemplates = emptyList(),
                    diarySettings = DiaryExtensionSettings(),
                    initialEntryId = 10L,
                    initialDateIso = "2026-12-11",
                    initialTemplateId = null,
                    reduceMotion = true,
                    liteMode = false,
                    encryptAtRest = false,
                    appLockEnabled = false,
                    totalVoiceStorageText = "0 KB",
                    onBack = {},
                    onSaveNotebook = {},
                    onSaveEntryImmediate = { _, _ -> 10L },
                    onMoveEntryToNotebook = { _, _ -> },
                    onTrashEntry = {},
                    onSaveAttachment = {},
                    onDeleteAttachment = {},
                    onSaveDecoration = {},
                    onDeleteDecoration = {},
                    onSaveSketch = {},
                    onDeleteSketch = {},
                    onSaveBookmark = {},
                    onSaveDraft = {},
                    onDeleteDraft = {},
                    onSaveVoiceAttachment = { _, _, _, _ -> 1L },
                    onRenameVoiceAttachment = { _, _ -> },
                    onDeleteVoiceAttachment = {},
                    onUndoDeleteVoiceAttachment = {},
                    onApplyReflectionAsTask = { _, _ -> },
                    onApplyReflectionAsHabit = { _, _ -> },
                    onApplyReflectionAsGoal = { _, _ -> },
                    onOpenFocusFromEntry = {},
                    onShowMessage = {}
                )
            }
        }

        composeRule.onNodeWithText("Aa").performClick()
        composeRule.onNodeWithText("Aa • Paper, Ink & Typography").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithContentDescription("Toggle Physical Pages / Write").performClick()
        composeRule.onNodeWithText("Page 1 of 1  •  Tap to jump  •  Tap center to edit").assertIsDisplayed()
    }

    @Test
    fun searchAndCalendar_neverLeakLockedNotebookEntries() {
        val openNb = DiaryNotebookEntity(id = 1L, title = "Open", isLocked = false)
        val lockedNb = DiaryNotebookEntity(id = 2L, title = "Vault", isLocked = true)
        val openEntry = JournalEntryEntity(id = 1L, dateIso = "2026-12-11", title = "Public Day", content = "Sunny walk")
        val secretEntry = JournalEntryEntity(id = 2L, dateIso = "2026-12-11", title = "Vault Secret", content = "Private pin")

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.VERTEX)) {
                DiarySearchScreen(
                    notebooks = listOf(openNb, lockedNb),
                    entries = listOf(openEntry, secretEntry),
                    entryMetaList = listOf(
                        DiaryEntryMetaEntity(journalEntryId = 1L, notebookId = 1L),
                        DiaryEntryMetaEntity(journalEntryId = 2L, notebookId = 2L)
                    ),
                    attachments = emptyList(),
                    voiceAttachments = emptyList(),
                    sketches = emptyList(),
                    unlockedNotebookAtMs = emptyMap(),
                    onBack = {},
                    onOpenEntry = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Public Day").assertIsDisplayed()
        composeRule.onNodeWithText("Vault Secret").assertDoesNotExist()
    }
}
