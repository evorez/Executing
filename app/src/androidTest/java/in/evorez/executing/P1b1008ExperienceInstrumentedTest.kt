package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.components.MilestoneFeedbackCard
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryId
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTourSheet
import `in`.evorez.executing.ui.components.permissions.VisualPermissionKind
import `in`.evorez.executing.ui.components.permissions.VisualPermissionPrimerSheet
import `in`.evorez.executing.ui.components.premium.PremiumUpgradeSheet
import `in`.evorez.executing.ui.screens.onboarding.OnboardingScreen
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1b1008ExperienceInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onboardingV2_sixScreens_supportInteractiveDemo_andZeroFakeRatings() {
        var completed = false

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                OnboardingScreen(
                    currentBase = BaseAppearance.AMOLED,
                    currentAccent = AccentPalette.CRIMSON,
                    onPreviewAppearance = { _, _ -> },
                    onComplete = { _, _, _, _, _ -> completed = true },
                    onSkip = {}
                )
            }
        }

        // Screen 1: Welcome
        composeRule.onNodeWithText("Less intention.\nMore execution.").assertIsDisplayed()
        composeRule.onNodeWithText("Get Started").assertIsDisplayed()
        composeRule.onNodeWithText("Restore Backup").assertIsDisplayed()
        composeRule.onNodeWithText("EVOREZ LABS", substring = true).assertIsDisplayed()
        assertThat(composeRule.onAllNodesWithText("4.9", substring = true).fetchSemanticsNodes()).isEmpty()
        assertThat(composeRule.onAllNodesWithText("100K+", substring = true).fetchSemanticsNodes()).isEmpty()

        // Screen 2: Interactive Demo
        composeRule.onNodeWithText("Get Started").performScrollTo().performClick()
        composeRule.onNodeWithText("Build momentum.").assertIsDisplayed()
        composeRule.onNodeWithText("Drink water").performScrollTo().performClick()
        composeRule.onNodeWithText("Continue").performScrollTo().performClick()

        // Screen 3: Personalization
        composeRule.onNodeWithText("What are you working towards?").assertIsDisplayed()
        composeRule.onNodeWithText("Fitness").performScrollTo().performClick()
        composeRule.onNodeWithText("Build My Starter Plan").performScrollTo().performClick()

        // Screen 4: Choose Your Style
        composeRule.onNodeWithText("Make it yours.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue", substring = true).performScrollTo().performClick()

        // Screen 5: First Plan -> Screen 6: Ready
        composeRule.onNodeWithText("Start small.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performScrollTo().performClick()

        composeRule.onNodeWithText("You're ready.").assertIsDisplayed()
        composeRule.onNodeWithText("Start Executing").performScrollTo().performClick()
        assertThat(completed).isTrue()
    }

    @Test
    fun featureDiscoveryTourSheet_rendersInteractiveSandboxes() {
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                FeatureDiscoveryTourSheet(
                    initialFeature = FeatureDiscoveryId.GUIDED_ROUTINES,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Interactive Feature Tour").assertIsDisplayed()
        composeRule.onNodeWithText("Water").assertIsDisplayed()
        composeRule.onNodeWithText("Stretch").performClick()
        composeRule.onNodeWithText("Streak Freeze").performScrollTo().performClick()
        composeRule.onNodeWithText("Streak Shield Ready").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun accessibilityPrimer_displaysProminentDisclosure_andRespectsDecline() {
        var declined = false
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                VisualPermissionPrimerSheet(
                    // Usage Access is the screen-reading guard the Shield can actually use;
                    // the old ACCESSIBILITY_GUARD kind no longer exists.
                    kind = VisualPermissionKind.USAGE_ACCESS,
                    onConfirmContinue = {},
                    onDecline = { declined = true }
                )
            }
        }

        composeRule.onNodeWithText("Accessibility Guard Disclosure").assertIsDisplayed()
        composeRule.onNodeWithText("NEVER reads messages, passwords, typed keystrokes", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Use Reminder Mode Instead").performScrollTo().performClick()
        assertThat(declined).isTrue()
    }

    @Test
    fun contextualUpgradeSheet_andMilestoneFeedbackCard_workOffline() {
        var dismissUpgrades = false
        var permanentlyDismissed = false
        var showUpgrade by mutableStateOf(true)

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                if (showUpgrade) {
                    PremiumUpgradeSheet(
                        title = "Executing Premium",
                        subtitle = "Preview editions cleanly.",
                        highlightedEdition = AppEdition.AURA,
                        contextBadge = "APPEARANCE PREVIEW",
                        onDismiss = {
                            dismissUpgrades = true
                            showUpgrade = false
                        },
                        onOpenPremiumPlans = {}
                    )
                } else {
                    MilestoneFeedbackCard(
                        milestoneBand = 14,
                        onRespondPositive = {},
                        onRespondNeedsPolish = {},
                        onSnooze = {},
                        onDismissPermanently = { permanentlyDismissed = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("APPEARANCE PREVIEW").assertIsDisplayed()
        composeRule.onNodeWithText("Not Now").performClick()
        assertThat(dismissUpgrades).isTrue()

        composeRule.waitForIdle()
        composeRule.onNodeWithText("How is Executing feeling at 14+ completions?").assertIsDisplayed()
        composeRule.onNodeWithText("Don't ask again").performClick()
        assertThat(permanentlyDismissed).isTrue()
    }
}
