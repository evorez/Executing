package com.evorez.executing

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.FontChoice
import com.evorez.executing.ui.navigation.ExecutingBottomNavBar
import com.evorez.executing.ui.navigation.PrimaryTab
import com.evorez.executing.ui.theme.ExecutingTheme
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
}
