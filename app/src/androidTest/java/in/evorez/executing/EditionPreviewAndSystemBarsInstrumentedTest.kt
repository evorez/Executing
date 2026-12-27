package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.screens.rewards.PremiumPlansScreen
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditionPreviewAndSystemBarsInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun editionPreviewCarousel_andFullScreenPreview_supportInteractiveSampleAndPreserveState() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                PremiumPlansScreen(
                    entitlementState = EntitlementState(),
                    onBack = {},
                    activeEdition = AppEdition.CLASSIC
                )
            }
        }

        // Expand collapsible edition previews, then verify Classic preview card
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Preview all 6 Editions"))
        composeRule.onNodeWithText("Preview all 6 Editions").performClick()
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Classic Edition"))
        composeRule.onNodeWithText("Classic Edition").assertIsDisplayed()

        // Launch full-screen interactive preview via accessible Full Preview button
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Full Preview"))
        composeRule.onNodeWithText("Full Preview").performClick()
        composeRule.onNodeWithText("Read-only sample preview").assertIsDisplayed()
        val dialogHydrationMatcher = hasText("Hydration") and hasAnyAncestor(isDialog())
        composeRule.onAllNodes(dialogHydrationMatcher).onFirst().assertIsDisplayed()

        // Temporary UI-only interaction updates sample state without persisting
        composeRule.onAllNodes(dialogHydrationMatcher).onFirst().performClick()
        composeRule.onAllNodes(hasText("5 of 6 Complete") and hasAnyAncestor(isDialog())).onFirst().assertIsDisplayed()

        // Horizontal edition switching inside FullScreenEditionPreview works cleanly
        composeRule.onNodeWithText("Mochi").performClick()
        composeRule.onNodeWithText("Mochi Edition").assertIsDisplayed()

        // Dismissing restores underlying Premium screen state cleanly
        composeRule.onNodeWithText("Close Preview").performClick()
        composeRule.onNodeWithText("Continue · ₹799 Per year").assertIsDisplayed()
    }

    @Test
    fun premiumPlansScreen_keepsTopActionsAndStickyCtaVisible() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.VERTEX)) {
                PremiumPlansScreen(
                    entitlementState = EntitlementState(),
                    onBack = {},
                    activeEdition = AppEdition.VERTEX
                )
            }
        }

        composeRule.onNodeWithContentDescription("Close Executing Premium").assertIsDisplayed()
        composeRule.onAllNodesWithText("Continue Free").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Continue · ₹799 Per year").assertIsDisplayed()
        composeRule.onNodeWithText("Play Billing pending").assertIsDisplayed()
    }
}
