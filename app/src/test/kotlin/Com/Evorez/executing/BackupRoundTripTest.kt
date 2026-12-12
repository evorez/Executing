package Com.Evorez.executing

import Com.Evorez.executing.core.AccentPresets
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.BackupCodec
import Com.Evorez.executing.core.BackupPayload
import Com.Evorez.executing.core.BlockColorTag
import Com.Evorez.executing.core.GoalScope
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.core.SettingsSnapshot
import Com.Evorez.executing.core.TaskSlot
import Com.Evorez.executing.core.ThemeMode
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import Com.Evorez.executing.core.WeeklyCounter
import Com.Evorez.executing.core.WeeklyMetrics
import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.GoalEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.data.TimeBlockTemplateEntity
import Com.Evorez.executing.data.WeeklyReviewEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRoundTripTest {
    @Test
    fun everyEntityAndPreferenceSurvivesJsonEncodeDecode() {
        val day = 20600L
        val payload = BackupPayload(
            exportedAtEpochMilli = 1_750_000_000_000L,
            settings = SettingsSnapshot(
                themeMode = ThemeMode.MIDNIGHT,
                fontStyle = AppFontStyle.SERIF,
                textSize = AppTextSize.LARGE,
                habitViewMode = "CONTINUOUS",
                moodScale = MoodScale.RAW_6,
                waterGoal = 10,
                sleepTarget = 7.5,
                autoMarkWaterHabit = false,
                onboardingDone = true,
                quoteText = "Your future you is watching you.",
                appLockEnabled = true,
                pinHash = "hash",
                pinSalt = "salt",
                secureFlag = true,
                morningReminderEnabled = true,
                morningHour = 5,
                morningMinute = 30,
                nightHour = 22,
                nightMinute = 15,
                defaultWeeklyCountersJson = WeeklyMetrics.encode(listOf(WeeklyCounter("videos", "Videos", "4"))),
                uiSettings = UiSettings(
                    theme = UiTheme.AMOLED,
                    accentArgb = AccentPresets.featured[3].second,
                    fontFamily = AppFontStyle.EDITORIAL,
                    fontScale = 1.1f,
                ),
            ),
            habits = listOf(
                HabitEntity(
                    id = 1,
                    title = "Wake up (5:00 AM)",
                    icon = "⏰",
                    cellMode = HabitCellMode.TIME_OR_VALUE,
                    targetHint = "5:00 AM",
                    createdAtEpochDay = day,
                    valueFirst = true,
                ),
            ),
            habitLogs = listOf(HabitLogEntity(1, day, HabitStatus.DONE, "6:30")),
            timeBlockTemplates = listOf(
                TimeBlockTemplateEntity(1, false, "23:15", "05:00", "Sleep (8 hrs)", BlockColorTag.NIGHT.name, 0),
            ),
            dailyTimeBlocks = listOf(
                DailyTimeBlockEntity(1, day, "08:00", "10:00", "Deep Work", BlockColorTag.DEEP_WORK.name, true, 0),
            ),
            dailyTasks = listOf(
                DailyTaskEntity(1, day, TaskSlot.TOP3_1, "Ship the build", true, 0),
                DailyTaskEntity(2, day, TaskSlot.OTHER, "₹ invoice", false, 1),
            ),
            dailyNotes = listOf(DailyNoteEntity(day, "Honest notes ✍️", 6, 7.5, 10)),
            weeklyReviews = listOf(
                WeeklyReviewEntity(
                    isoYear = 2026,
                    isoWeek = 16,
                    workedWell = "Early starts",
                    challenges = "Distractions",
                    nextWeekFocus = "Deep work",
                    customMetricsJson = WeeklyMetrics.encode(listOf(WeeklyCounter("orders", "Orders", "12"))),
                ),
            ),
            goals = listOf(
                GoalEntity(1, GoalScope.MONTHLY, "2026-04", "Monthly Income", 100000.0, 45000.0, "₹", false, 0),
            ),
        )
        val json = BackupCodec.encode(payload)
        val restored = BackupCodec.decode(json)

        assertEquals(BackupCodec.withoutExportTime(payload), BackupCodec.withoutExportTime(restored))
        assertEquals(1, restored.schemaVersion)
        assertEquals(AppFontStyle.SERIF, restored.settings.fontStyle)
        assertEquals(AppTextSize.LARGE, restored.settings.textSize)
        assertEquals("6:30", restored.habitLogs.single().shortValue)
        assertEquals("₹", restored.goals.single().unit)
        assertEquals(10, restored.dailyNotes.single().waterGlasses)
        assertTrue(json.contains("Honest notes"))
    }

    @Test
    fun unknownFutureFieldsAreIgnored() {
        val base = BackupCodec.encode(BackupPayload(settings = SettingsSnapshot(quoteText = "Keep going")))
        val withUnknown = base.replaceFirst("{", "{\n    \"unknownFutureField\": 42,")
        val restored = BackupCodec.decode(withUnknown)
        assertEquals("Keep going", restored.settings.quoteText)
    }
}
