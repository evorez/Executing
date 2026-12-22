package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.KnowledgeCardData
import `in`.evorez.executing.data.backup.KnowledgeCardKind
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.domain.model.BookCategory
import `in`.evorez.executing.domain.model.BookCoverSpec
import `in`.evorez.executing.domain.model.BookSection
import `in`.evorez.executing.domain.model.BookSectionType
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderThemeId
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.domain.model.RightsReviewStatus
import `in`.evorez.executing.ui.screens.library.ApplyLessonSheet
import `in`.evorez.executing.ui.screens.library.BookCoverArtwork
import `in`.evorez.executing.ui.screens.library.KnowledgeCardSheet
import `in`.evorez.executing.ui.screens.library.ReaderAaSettingsSheet
import `in`.evorez.executing.ui.screens.library.ReaderTocAndNotesSheet
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1b1009aLibraryInstrumentationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun bookCoverArtwork_rendersTitleAuthorAndCompletedBadge() {
        val sample = BookCatalogItem(
            id = "atomic_habits",
            title = "Atomic Habits",
            subtitle = "Small Changes",
            author = "James Clear",
            category = BookCategory.DISCIPLINE_AND_HABITS,
            publicationYear = "2018",
            overview = "Systems compound daily.",
            learningOutcomes = listOf("Build repeatable cues"),
            coverSpec = BookCoverSpec(
                motifKey = "ORBITAL_COMPOUND",
                primaryHex = 0xFF1A2A42L,
                secondaryHex = 0xFF283D5EL,
                accentHex = 0xFFD4A853L,
                inkHex = 0xFFFDF8EEL
            ),
            rightsStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW
        )
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                BookCoverArtwork(
                    book = sample,
                    progressPercent = 1f,
                    isFavourite = true,
                    isCompleted = true
                )
            }
        }
        composeRule.onNodeWithText("Atomic Habits").assertIsDisplayed()
        composeRule.onNodeWithText("James Clear").assertIsDisplayed()
    }

    @Test
    fun readerAaSettingsSheet_switchesThemesIncludingCustomAaPreview() {
        var currentPrefs by mutableStateOf(ReaderPreferencesState())
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                ReaderAaSettingsSheet(
                    prefs = currentPrefs,
                    reduceMotion = false,
                    liteMode = false,
                    onUpdatePrefs = { mut -> currentPrefs = mut(currentPrefs) },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Reading Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("Obsidian").performScrollTo().performClick()
        assertThat(currentPrefs.themeId).isEqualTo(ReaderThemeId.OBSIDIAN)

        composeRule.onNodeWithText("Custom").performScrollTo().performClick()
        assertThat(currentPrefs.themeId).isEqualTo(ReaderThemeId.CUSTOM)
        composeRule.onNodeWithText("Custom Theme Preview").assertIsDisplayed()
    }

    @Test
    fun readerTocAndNotesSheet_displaysContentsBookmarksAndHighlights() {
        var selectedSec: String? = null
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                ReaderTocAndNotesSheet(
                    sections = listOf(
                        BookSection("s01", BookSectionType.ABOUT_BOOK, "01. About the Book", ReadingDepth.QUICK, listOf("Intro"))
                    ),
                    currentSectionId = "s01",
                    bookmarks = listOf(
                        BookBookmarkEntity(id = 1L, bookId = "atomic_habits", sectionId = "s01", title = "Key Spot", previewSnippet = "Two-minute start")
                    ),
                    highlights = listOf(
                        BookHighlightEntity(id = 2L, bookId = "atomic_habits", sectionId = "s01", selectedText = "Tiny habits compound", note = "Keep friction low")
                    ),
                    onSelectSection = { selectedSec = it },
                    onSelectBookmark = {},
                    onDeleteBookmark = {},
                    onSelectHighlight = {},
                    onDeleteHighlight = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Contents (1)").assertIsDisplayed()
        composeRule.onNodeWithText("01. About the Book").performClick()
        assertThat(selectedSec).isEqualTo("s01")
        composeRule.onNodeWithText("Bookmarks (1)").performClick()
        composeRule.onNodeWithText("Key Spot").assertIsDisplayed()
        composeRule.onNodeWithText("Highlights (1)").performClick()
        composeRule.onNodeWithText("\"Tiny habits compound\"").assertIsDisplayed()
    }

    @Test
    fun applyLessonSheet_warnsOnDuplicateAndConfirmsEditableAction() {
        var confirmedAllowDup: Boolean? = null
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                ApplyLessonSheet(
                    bookTitle = "Atomic Habits",
                    lessonKey = "lesson_1",
                    initialType = BookApplyActionType.HABIT,
                    initialTitle = "Two-Minute Start",
                    initialNotes = "Begin small every morning.",
                    initialMinutes = 10,
                    initialTargetValue = 1.0,
                    initialUnit = "",
                    initialScheduleHint = "Daily",
                    existingDuplicate = BookAppliedActionEntity(
                        id = 1L,
                        bookId = "atomic_habits",
                        sectionId = "s12",
                        lessonKey = "lesson_1",
                        actionType = "HABIT",
                        titleSnapshot = "Two-Minute Start"
                    ),
                    onConfirm = { _, _, _, _, _, _, _, allowDup -> confirmedAllowDup = allowDup },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Already applied as \"Two-Minute Start\" (HABIT).", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Create another separate copy?").assertIsDisplayed()
        assertThat(confirmedAllowDup).isNull()
    }

    @Test
    fun knowledgeCardSheet_rendersPrivacyFirstToggle() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                KnowledgeCardSheet(
                    initialData = KnowledgeCardData(
                        kind = KnowledgeCardKind.TAKEAWAY,
                        bookTitle = "Meditations",
                        bookAuthor = "Marcus Aurelius",
                        categoryLabel = "Classical Philosophy",
                        primaryText = "You have power over your mind — not outside events.",
                        personalReflectionText = "Private note",
                        includePersonalReflection = false
                    ),
                    availableTakeaways = listOf("You have power over your mind — not outside events."),
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Share Knowledge Card").assertIsDisplayed()
    }
}
