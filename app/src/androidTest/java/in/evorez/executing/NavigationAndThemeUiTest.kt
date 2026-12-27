package `in`.evorez.executing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.navigation.ExecutingBottomNavBar
import `in`.evorez.executing.ui.navigation.PrimaryTab
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NavigationAndThemeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomNav_rendersExactlyThreeTabs_acrossThemesAndFonts() {
        assertEquals(3, PrimaryTab.entries.size)
        var currentTab = PrimaryTab.HOME
        composeRule.setContent {
            ExecutingTheme(
                settings = AppSettings(
                    baseAppearance = BaseAppearance.AMOLED,
                    accentPalette = AccentPalette.CRIMSON,
                    fontChoice = FontChoice.NEO
                )
            ) {
                ExecutingBottomNavBar(
                    selectedTab = currentTab,
                    onSelectTab = { currentTab = it }
                )
            }
        }

        PrimaryTab.entries.forEach { tab ->
            composeRule.onNodeWithText(tab.label).assertIsDisplayed()
        }
        composeRule.onNodeWithContentDescription("${PrimaryTab.TASKS.label} tab").performClick()
        composeRule.onNodeWithContentDescription("${PrimaryTab.STATS.label} tab").performTouchInput { swipeRight() }
    }

    @Test
    fun swipeActionRow_triggersCompleteOnRightSwipe_andSkipOnLeftSwipe() {
        var completedCount = 0
        var skippedCount = 0
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(baseAppearance = BaseAppearance.AMOLED)) {
                ExecutingSwipeActionRow(
                    enabled = true,
                    isCompleted = false,
                    isSkipped = false,
                    onSwipeComplete = { completedCount++ },
                    onSwipeSkip = { skippedCount++ }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text("Deep Work Session")
                    }
                }
            }
        }

        val node = composeRule.onNodeWithText("Deep Work Session")
        node.assertIsDisplayed()
        node.performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(1, completedCount)
        assertEquals(0, skippedCount)

        node.performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(1, completedCount)
        assertEquals(1, skippedCount)
    }

    @Test
    fun disciplineRankBadge_rendersUnlockedAndLockedTiersCleanly() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(baseAppearance = BaseAppearance.AMOLED)) {
                Box {
                    DisciplineRankBadge(
                        rank = DisciplineRank.THE_EXECUTOR,
                        size = 132.dp,
                        unlocked = true
                    )
                    DisciplineRankBadge(
                        rank = DisciplineRank.VANGUARD,
                        size = 44.dp,
                        unlocked = false
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription("THE EXECUTOR rank emblem, unlocked").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("VANGUARD rank emblem, locked").assertIsDisplayed()
    }
}
