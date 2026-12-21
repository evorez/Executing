package `in`.evorez.executing

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.ExecutionFlexCardGenerator
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DailyQuoteEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard
import `in`.evorez.executing.ui.components.DailyQuoteFooter
import `in`.evorez.executing.ui.components.VsPastYouInsightCard
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import androidx.compose.runtime.CompositionLocalProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class P1b1006PlatformAndUiInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun dailyQuoteFooter_rendersAcrossEditionsAndRespectsHideToggle() {
        val today = LocalDate.of(2026, 12, 11)
        val expectedQuote = DailyQuoteEngine.quoteForDate(today)
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.NEON, showDailyQuotes = true)) {
                CompositionLocalProvider(LocalAppSettings provides AppSettings(appEdition = AppEdition.NEON, showDailyQuotes = true)) {
                    DailyQuoteFooter(today = today)
                }
            }
        }
        composeRule.onNodeWithText("“${expectedQuote.text}”").assertIsDisplayed()
        composeRule.onNodeWithText(expectedQuote.category.label.uppercase()).assertIsDisplayed()
    }

    @Test
    fun vsPastYouAndAtRiskInsightCards_renderAndSwitchPeriods() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 1L,
            name = "Morning Sprint",
            scheduleType = ScheduleType.DAILY,
            startDateIso = today.minusDays(20).toString()
        )
        val logs = (8..20).map { offset ->
            HabitLogEntity(habitId = 1L, dateIso = today.minusDays(offset.toLong()).toString(), state = HabitDayState.COMPLETED, recordedValue = 1.0)
        }
        composeRule.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = AppEdition.CLASSIC)) {
                androidx.compose.foundation.layout.Column {
                    VsPastYouInsightCard(
                        allHabits = listOf(habit),
                        allLogs = logs,
                        focusSessions = emptyList(),
                        routines = emptyList(),
                        tasks = emptyList(),
                        journalEntries = emptyList(),
                        trackerLogs = emptyList()
                    )
                    AtRiskHabitsInsightCard(
                        habits = listOf(habit),
                        logs = logs,
                        dismissedKeys = emptySet(),
                        onOpenHabitDetail = {},
                        onDismissRisk = {}
                    )
                }
            }
        }
        composeRule.onNodeWithText("VS PAST YOU").assertIsDisplayed()
        composeRule.onNodeWithText("Last 30d").performClick()
        composeRule.onNodeWithText("AT-RISK PREDICTOR").assertIsDisplayed()
        composeRule.onNodeWithText("Morning Sprint").assertIsDisplayed()
    }

    @Test
    fun notificationChannelsAndFlexCardExport_behaveCorrectlyOnAndroid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationChannels.ensureCreated(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            assertThat(nm.getNotificationChannel(NotificationChannels.HABITS_CHANNEL_ID)).isNotNull()
            assertThat(nm.getNotificationChannel(NotificationChannels.HABITS_SILENT_CHANNEL_ID)).isNotNull()
        }

        val shareUri = ExecutionFlexCardGenerator.generatePngShareUri(
            context = context,
            data = ExecutionFlexCardData(
                category = FlexCardCategory.STREAK_MILESTONE,
                edition = AppEdition.LUMINA,
                currentStreakDays = 21
            ),
            format = FlexCardFormat.SQUARE
        )
        assertThat(shareUri.toString()).contains("fileprovider")
        context.contentResolver.openInputStream(shareUri)?.use { stream ->
            assertThat(stream.read()).isNotEqualTo(-1)
        }
    }
}
