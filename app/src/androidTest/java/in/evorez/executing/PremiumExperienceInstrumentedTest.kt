package `in`.evorez.executing

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.screens.rewards.PremiumPlansScreen
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PremiumExperienceInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun premiumPlansScreen_isConsumerReady_hidesDevTools_andSupportsPlanSelectionAndDismissal() {
        var backPressed = false

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                PremiumPlansScreen(
                    entitlementState = EntitlementState(),
                    onBack = { backPressed = true }
                )
            }
        }

        // Consumer hero copy is displayed cleanly
        composeRule.onNodeWithText("Choose your ", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("experience", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Habits, Diary and Library stay yours. Premium adds the shield.")
            .assertIsDisplayed()

        // Default Yearly plan selected in sticky CTA bar with honest coming-soon note
        composeRule.onNodeWithText("Continue · ₹799 Per year").assertIsDisplayed()
        composeRule.onNodeWithText("Play Billing pending").assertIsDisplayed()

        // Top-bar Free-user dismissal works via Continue Free and close arrow
        composeRule.onNodeWithText("Continue Free").performClick()
        assertThat(backPressed).isTrue()
        backPressed = false
        composeRule.onNodeWithContentDescription("Close Executing Premium").performClick()
        assertThat(backPressed).isTrue()
        backPressed = false

        // Developer-facing controls, state inspectors, internal prices & awkward copy MUST NOT exist
        val forbiddenStrings = listOf(
            "Regular",
            "₹199",
            "₹149",
            "₹299",
            "₹899",
            "₹1,599",
            "FOUNDERS",
            "Membership & Purchase State Previews",
            "Two Honest Tiers",
            "No fake countdowns",
            "Honest offline preview",
            "Mastery deserves an instrument.",
            "Choose a Membership Cadence"
        )
        forbiddenStrings.forEach { forbidden ->
            assertThat(composeRule.onAllNodesWithText(forbidden, substring = true).fetchSemanticsNodes())
                .isEmpty()
        }

        // Collapsible edition preview works cleanly without persisting changes
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Preview all 6 Editions"))
        composeRule.onNodeWithText("Preview all 6 Editions").performClick()
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Full Preview"))
        composeRule.onNodeWithText("Full Preview").performClick()
        composeRule.onNodeWithText("Lumina").performClick()
        composeRule.onNodeWithText("Lumina Edition").assertIsDisplayed()
        composeRule.onNodeWithText("Close Preview").performClick()

        // Active Launch catalog pricing selector & Lifetime selection update sticky CTA
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Lifetime"))
        composeRule.onNodeWithText("Monthly").assertIsDisplayed()
        composeRule.onNodeWithText("Quarterly").assertIsDisplayed()
        composeRule.onNodeWithText("Yearly").assertIsDisplayed()
        composeRule.onNodeWithText("₹83/mo · Save 16% vs monthly").assertIsDisplayed()
        composeRule.onNodeWithText("₹66.58/mo · Save 33% vs monthly").assertIsDisplayed()
        composeRule.onNodeWithText("Lifetime").performClick()
        composeRule.onNodeWithText("Unlock Lifetime · ₹1,499").assertIsDisplayed()
        composeRule.onNodeWithText("No renewals · Yours to keep.", substring = true).assertIsDisplayed()

        // Tapping sticky CTA shows honest "Purchases coming soon" dialog without granting entitlements
        composeRule.onNodeWithText("Unlock Lifetime · ₹1,499").performClick()
        composeRule.onNodeWithText("is not yet open for purchase in this release", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("OK").performClick()

        // Expandable comparison & genuine Free membership status
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Compare Free & Premium"))
        composeRule.onNodeWithText("Compare Free & Premium").performClick()
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("App Lock, encrypted backup & recovery"))
        composeRule.onNodeWithText("App Lock, encrypted backup & recovery").assertIsDisplayed()

        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Current plan: Free"))
        composeRule.onNodeWithText("Current plan: Free").assertIsDisplayed()
        composeRule.onNodeWithText("Premium: Coming soon").assertIsDisplayed()

        // Footer Continue Free action also triggers dismissal when scrolled into view
        composeRule.onNodeWithTag("premium_plans_list")
            .performScrollToNode(hasText("Earn Temporary Passes via Ranks"))
        composeRule.onAllNodesWithText("Continue Free").onLast().performClick()
        assertThat(backPressed).isTrue()
    }

    @Test
    fun quickLogSheet_usesSliderForFractionalAndContinuousTargets_andBinaryForIntegerUnitTarget() {
        val fractionalHabit = HabitEntity(
            id = 101L,
            name = "Micro Journal",
            type = HabitType.NUMERICAL,
            targetValue = 0.5,
            unit = "hr",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-11"
        )
        val integerUnitHabit = HabitEntity(
            id = 102L,
            name = "Daily Stretch",
            type = HabitType.NUMERICAL,
            targetValue = 1.0,
            unit = "session",
            scheduleType = ScheduleType.DAILY,
            startDateIso = "2026-12-11"
        )

        var activeHabit by mutableStateOf(fractionalHabit)

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                key(activeHabit.id) {
                    QuickLogBottomSheet(
                        target = QuickLogTarget.HabitTarget(
                            habit = activeHabit,
                            logs = emptyList()
                        ),
                        initialDateIso = "2026-12-11",
                        waterCupSizeMl = 250,
                        onDismiss = {},
                        onSaveHabitValue = { _, _, _, _ -> },
                        onSaveTrackerValue = { _, _, _, _ -> }
                    )
                }
            }
        }

        // 0.5 hr target MUST NOT show "1 · Target Met" and MUST expose slider progress semantics
        assertThat(composeRule.onAllNodesWithText("1 · Target Met").fetchSemanticsNodes()).isEmpty()
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).assertIsDisplayed()

        // Switch to 1.0 single-count session habit -> shows "0 · Not Done" / "1 · Target Met"
        composeRule.runOnUiThread { activeHabit = integerUnitHabit }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("0 · Not Done").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("0 · Not Done").assertIsDisplayed()
        composeRule.onNodeWithText("1 · Target Met").assertIsDisplayed()
    }

    @Test
    fun p1b1002_settings_displaysDedicatedExecutingPremiumEntry() {
        var openedPremium = false

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                `in`.evorez.executing.ui.screens.settings.SettingsScreen(
                    settings = AppSettings(appEdition = AppEdition.CLASSIC),
                    onBack = {},
                    onOpenAppearance = {},
                    onOpenFontStudio = {},
                    onOpenNotifications = {},
                    onOpenBackupRestore = {},
                    onOpenPrivacySecurity = {},
                    onOpenAbout = {},
                    onOpenTemplates = {},
                    onUpdateSettings = {},
                    onOpenPremiumPlans = { openedPremium = true }
                )
            }
        }

        // Dedicated Account & Membership destination with Executing Premium > Free
        composeRule.onNodeWithText("ACCOUNT & MEMBERSHIP").assertIsDisplayed()
        composeRule.onNodeWithText("Executing Premium").assertIsDisplayed()
        composeRule.onNodeWithText("Free").assertIsDisplayed()
        assertThat(composeRule.onAllNodesWithText("LAUNCH OFFER").fetchSemanticsNodes()).isEmpty()
        composeRule.onNodeWithText("Executing Premium").performClick()
        assertThat(openedPremium).isTrue()
    }

    @Test
    fun p1b1002_taskEditor_enforcesFastCaptureUi() {
        var savedTitle = ""

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                `in`.evorez.executing.ui.components.TaskEditorSheet(
                    initial = null,
                    goals = emptyList(),
                    onDismiss = {},
                    onSave = { savedTitle = it.name }
                )
            }
        }

        composeRule.onNodeWithText("New Task").assertIsDisplayed()
        composeRule.onNodeWithText("More Options").assertIsDisplayed()
        composeRule.onNodeWithText("What needs to get done?").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").assertIsDisplayed()
        assertThat(savedTitle).isEmpty()
    }
}
