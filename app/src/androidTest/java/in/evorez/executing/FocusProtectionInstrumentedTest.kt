package `in`.evorez.executing

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusProfilesCatalog
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.FocusAppScreenTimeItem
import `in`.evorez.executing.domain.model.FocusCapabilitySnapshot
import `in`.evorez.executing.domain.model.FocusCapabilityStatus
import `in`.evorez.executing.domain.model.FocusDistractionCategory
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusScreenTimeInsights
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.ui.screens.focus.FocusProtectionReadinessBadge
import `in`.evorez.executing.ui.screens.focus.FocusProtectionSettingsSheet
import `in`.evorez.executing.ui.screens.focus.FocusScreenTimeSection
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FocusProtectionInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun protectionSettingsSheet_rendersMinimalistHierarchyAcrossAllSixEditions() {
        val profile = FocusProfilesCatalog.BUILT_IN_PROFILES.first()
        val sampleCaps = FocusCapabilitySnapshot(
            hasUsageStatsPermission = false,
            hasOverlayPermission = false,
            isAccessibilityServiceEnabled = false,
            hasNotificationPermission = true,
            supportsAccessibility = true,
            supportsUsageStats = true,
            supportsQuickSettingsTile = true,
            appBlockerStatus = FocusCapabilityStatus.REQUIRES_PERMISSION,
            intentionalOpeningStatus = FocusCapabilityStatus.REQUIRES_PERMISSION,
            shortFormFeedStatus = FocusCapabilityStatus.REQUIRES_PERMISSION,
            websiteProtectionStatus = FocusCapabilityStatus.POLICY_BOUNDED,
            protectionReadiness = FocusProtectionReadiness.PERMISSION_REQUIRED,
            protectionReadinessReason = "Grant optional Accessibility Guard or Usage Access.",
            canDisplayCompliantReminderNotification = true
        )

        var currentEdition by mutableStateOf(AppEdition.CLASSIC)
        var currentAppearance by mutableStateOf(BaseAppearance.WHITE)

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = currentEdition, baseAppearance = currentAppearance)) {
                FocusProtectionSettingsSheet(
                    settings = AppSettings(appEdition = currentEdition, baseAppearance = currentAppearance),
                    activeProfile = profile,
                    capabilities = sampleCaps,
                    onUpdateSettings = {},
                    onSaveProfile = {},
                    onOpenBlockedApps = {},
                    onOpenSchedules = {},
                    onOpenPermissions = {},
                    onTriggerEmergencyExit = {},
                    onDismiss = {}
                )
            }
        }

        AppEdition.entries.forEach { edition ->
            composeRule.runOnUiThread {
                currentEdition = edition
                currentAppearance = if (edition == AppEdition.NEON) BaseAppearance.AMOLED else BaseAppearance.WHITE
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Protection Settings").assertIsDisplayed()
            composeRule.onNodeWithText("Blocked Apps").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Daily Limits").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Intentional Opening").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Short-Form Protection").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Permission Status").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun screenTimeSection_showsPromptWithoutUsageAccess_andClearStatsWhenGranted() {
        var grantClicked = false
        var cleared = false
        var insightsState by mutableStateOf(FocusScreenTimeInsights(hasUsageAccess = false))

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(baseAppearance = BaseAppearance.AMOLED)) {
                FocusScreenTimeSection(
                    insights = insightsState,
                    onGrantUsageAccess = { grantClicked = true },
                    onClearLocalStats = { cleared = true }
                )
            }
        }

        composeRule.onNodeWithText("Grant Usage Access").performClick()
        assertTrue(grantClicked)

        composeRule.runOnUiThread {
            insightsState = FocusScreenTimeInsights(
                hasUsageAccess = true,
                todayScreenTimeMinutes = 42,
                todayFocusMinutes = 50,
                totalInterventionsToday = 2,
                totalInterventionsWeek = 5,
                mostUsedApps = listOf(
                    FocusAppScreenTimeItem(
                        packageName = "com.instagram.android",
                        appLabel = "Instagram",
                        usedMinutes = 22,
                        openCount = 6,
                        limitMinutes = 30,
                        maxDailyOpenings = 10,
                        remainingMinutes = 8,
                                progressFraction = 0.73f,
                                category = FocusDistractionCategory.SOCIAL,
                                isOverLimit = false
                            )
                )
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("42m").assertIsDisplayed()
        composeRule.onNodeWithText("Instagram").assertIsDisplayed()
        composeRule.onNodeWithText("Clear Stats").performClick()
        composeRule.onNodeWithText("Clear").performClick()
        assertTrue(cleared)
    }

    @Test
    fun readinessBadges_andRuntimePackageQuery_excludeEssentialSystemApps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val installed = FocusCapabilities.queryLaunchableApps(context)
        assertFalse(installed.any { FocusEssentialApps.isEssentialPackage(it.packageName) })

        composeRule.setContent {
            ExecutingTheme(settings = AppSettings()) {
                FocusProtectionReadinessBadge(readiness = FocusProtectionReadiness.REMINDER_ONLY)
            }
        }
        composeRule.onNodeWithText(FocusProtectionReadiness.REMINDER_ONLY.label).assertIsDisplayed()
    }
}
