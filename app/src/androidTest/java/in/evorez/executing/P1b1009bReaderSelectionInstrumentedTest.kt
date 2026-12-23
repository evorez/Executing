package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.GuidedProgramCatalog
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HighlightColorOption
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderThemeId
import `in`.evorez.executing.ui.screens.library.ActivePageSelectionState
import `in`.evorez.executing.ui.screens.library.BookReaderThemeResolver
import `in`.evorez.executing.ui.screens.library.FloatingSelectionActionBar
import `in`.evorez.executing.ui.screens.library.SelectableReaderText
import `in`.evorez.executing.ui.screens.rewards.RanksAndRewardsScreen
import `in`.evorez.executing.ui.screens.templates.GuidedProgramsSection
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1b1009bReaderSelectionInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun selectableReaderText_longPressTriggersWordSelectionAndFloatingActionBar() {
        val sample = "Systems compound quietly when small habits repeat every single day."
        var activeSelection by mutableStateOf<ActivePageSelectionState?>(null)
        var savedColor: HighlightColorOption? = null

        val glowTheme = BookReaderThemeResolver.resolve(ReaderPreferencesState(themeId = ReaderThemeId.GLOW))

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                Column {
                    SelectableReaderText(
                        text = sample,
                        fullParagraphText = sample,
                        charStartInParagraph = 0,
                        sectionId = "s01",
                        paragraphIndex = 0,
                        highlights = emptyList(),
                        activeSelection = activeSelection,
                        style = TextStyle(color = glowTheme.textPrimary, fontSize = 18.sp),
                        theme = glowTheme,
                        onLongPressWord = { start, end ->
                            activeSelection = ActivePageSelectionState(
                                sectionId = "s01",
                                paragraphIndex = 0,
                                fullParagraphText = sample,
                                startOffset = start,
                                endOffset = end,
                                existingHighlight = null
                            )
                        },
                        onTapExistingHighlight = {},
                        onDragStartHandle = { newStart ->
                            activeSelection = activeSelection?.copy(startOffset = newStart)
                        },
                        onDragEndHandle = { newEnd ->
                            activeSelection = activeSelection?.copy(endOffset = newEnd)
                        },
                        onUserInteraction = {}
                    )
                    activeSelection?.let { sel ->
                        FloatingSelectionActionBar(
                            selection = sel,
                            theme = glowTheme,
                            onQuickHighlight = { savedColor = it },
                            onOpenFullSheet = {},
                            onCopy = {},
                            onLookup = {},
                            onApplyLesson = {},
                            onShare = {},
                            onDeleteExisting = null,
                            onDismiss = { activeSelection = null }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText(sample).performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertThat(activeSelection).isNotNull()
        assertThat(activeSelection!!.selectedExcerpt).isNotEmpty()
        composeRule.onNodeWithText("Adjust / Note").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear selection").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lookup").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Apply Lesson").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Share").performScrollTo().assertIsDisplayed()
        assertThat(savedColor).isNull()
    }

    @Test
    fun guidedProgramsSection_displaysDigitalDetoxAndExecutor90AndOpensInspectionSheet() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    GuidedProgramsSection(
                        activeHabits = emptyList(),
                        enrollments = emptyList(),
                        onStartProgram = { _, _, _, _, _ -> },
                        onUpdateEnrollment = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("21-Day Digital Detox").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("90-Day Executor Challenge").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("90-Day Executor Challenge").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Start 90-Day Program").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ranksAndRewardsScreen_badgesTabShowsProgramAndChallengeBadgesFromLedger() {
        val detoxLedger = VariableRewardEngine.createProgramCompletionEntry(
            programId = GuidedProgramCatalog.byId("digital_detox")!!.id,
            enrollmentId = 5L,
            dateIso = "2026-12-11",
            nowMillis = 1234L
        )
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                RanksAndRewardsScreen(
                    executionStreak = ExecutionStreakSummary(),
                    rankingState = DisciplineRankingState(),
                    rewardsSnapshot = RewardsEngineSnapshot(),
                    entitlementState = EntitlementState(),
                    onBack = {},
                    onClaimReward = {},
                    rewardLedgerEntries = listOf(detoxLedger)
                )
            }
        }

        composeRule.onNodeWithText("Badges").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("PROGRAM & CHALLENGE BADGES"))
        composeRule.onNodeWithText("PROGRAM & CHALLENGE BADGES").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Digital Autonomy"))
        composeRule.onNodeWithText("Digital Autonomy").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("90-Day Executor"))
        composeRule.onNodeWithText("90-Day Executor").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Unlocked · 2026-12-11"))
        composeRule.onNodeWithText("Unlocked · 2026-12-11").assertIsDisplayed()
    }
}
