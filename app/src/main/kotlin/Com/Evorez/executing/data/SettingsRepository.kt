package Com.Evorez.executing.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import Com.Evorez.executing.core.AppFontStyle
import Com.Evorez.executing.core.AppTextSize
import Com.Evorez.executing.core.HabitViewMode
import Com.Evorez.executing.core.MoodLabels
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.core.PresetQuotes
import Com.Evorez.executing.core.SettingsSnapshot
import Com.Evorez.executing.core.ThemeMode
import Com.Evorez.executing.core.WeeklyMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.executingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "executing_settings",
)

data class Settings(
    val themeMode: String = ThemeMode.PAPER,
    val fontStyle: String = AppFontStyle.MODERN,
    val textSize: String = AppTextSize.DEFAULT,
    val habitViewMode: String = HabitViewMode.SPLIT,
    val moodScale: String = MoodScale.CLEAN_5,
    val moodLabelsJson: String = MoodLabels.DEFAULT_JSON,
    val waterGoal: Int = 8,
    val sleepTarget: Double = 8.0,
    val autoMarkWaterHabit: Boolean = true,
    val spreadMode: Boolean = true,
    val onboardingDone: Boolean = false,
    val quoteText: String = PresetQuotes.WAKE_UP,
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val secureFlag: Boolean = false,
    val morningReminderEnabled: Boolean = false,
    val morningHour: Int = 7,
    val morningMinute: Int = 0,
    val nightReminderEnabled: Boolean = false,
    val nightHour: Int = 21,
    val nightMinute: Int = 30,
    val defaultWeeklyCountersJson: String = WeeklyMetrics.DEFAULT_JSON,
    val dailyIntentionDay: Long = 0L,
    val dailyIntentionText: String = "",
    /** FOCUS-01: today's focus minutes and completed sessions, reset by day. */
    val focusDay: Long = 0L,
    val focusMinutes: Int = 0,
    val focusSessions: Int = 0,
)

fun Settings.toSnapshot(): SettingsSnapshot = SettingsSnapshot(
    themeMode = themeMode,
    fontStyle = fontStyle,
    textSize = textSize,
    habitViewMode = habitViewMode,
    moodScale = moodScale,
    moodLabelsJson = moodLabelsJson,
    waterGoal = waterGoal,
    sleepTarget = sleepTarget,
    autoMarkWaterHabit = autoMarkWaterHabit,
    spreadMode = spreadMode,
    onboardingDone = onboardingDone,
    quoteText = quoteText,
    appLockEnabled = appLockEnabled,
    pinHash = pinHash,
    pinSalt = pinSalt,
    secureFlag = secureFlag,
    morningReminderEnabled = morningReminderEnabled,
    morningHour = morningHour,
    morningMinute = morningMinute,
    nightReminderEnabled = nightReminderEnabled,
    nightHour = nightHour,
    nightMinute = nightMinute,
    defaultWeeklyCountersJson = defaultWeeklyCountersJson,
    dailyIntentionDay = dailyIntentionDay,
    dailyIntentionText = dailyIntentionText,
    focusDay = focusDay,
    focusMinutes = focusMinutes,
    focusSessions = focusSessions,
)

class SettingsRepository(
    private val context: Context,
    dataStoreOverride: DataStore<Preferences>? = null,
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val HABIT_VIEW = stringPreferencesKey("habit_view")
        val MOOD_SCALE = stringPreferencesKey("mood_scale")
        val MOOD_LABELS = stringPreferencesKey("mood_labels")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val SLEEP_TARGET = doublePreferencesKey("sleep_target")
        val AUTO_MARK_WATER = booleanPreferencesKey("auto_mark_water")
        val SPREAD_MODE = booleanPreferencesKey("spread_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val QUOTE = stringPreferencesKey("quote")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val SECURE_FLAG = booleanPreferencesKey("secure_flag")
        val MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val NIGHT_ENABLED = booleanPreferencesKey("night_enabled")
        val NIGHT_HOUR = intPreferencesKey("night_hour")
        val NIGHT_MINUTE = intPreferencesKey("night_minute")
        val DEFAULT_COUNTERS = stringPreferencesKey("default_weekly_counters")
        val DAILY_INTENTION_DAY = longPreferencesKey("daily_intention_day")
        val DAILY_INTENTION_TEXT = stringPreferencesKey("daily_intention_text")
        val FOCUS_DAY = longPreferencesKey("focus_day")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val FOCUS_SESSIONS = intPreferencesKey("focus_sessions")
    }

    private val dataStore: DataStore<Preferences> = dataStoreOverride ?: context.executingDataStore

    val settings: Flow<Settings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            Settings(
                themeMode = prefs[Keys.THEME] ?: ThemeMode.PAPER,
                fontStyle = prefs[Keys.FONT_STYLE] ?: AppFontStyle.MODERN,
                textSize = prefs[Keys.TEXT_SIZE] ?: AppTextSize.DEFAULT,
                habitViewMode = prefs[Keys.HABIT_VIEW] ?: HabitViewMode.SPLIT,
                moodScale = prefs[Keys.MOOD_SCALE] ?: MoodScale.CLEAN_5,
                moodLabelsJson = prefs[Keys.MOOD_LABELS] ?: MoodLabels.DEFAULT_JSON,
                waterGoal = prefs[Keys.WATER_GOAL] ?: 8,
                sleepTarget = prefs[Keys.SLEEP_TARGET] ?: 8.0,
                autoMarkWaterHabit = prefs[Keys.AUTO_MARK_WATER] ?: true,
                spreadMode = prefs[Keys.SPREAD_MODE] ?: true,
                onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
                quoteText = prefs[Keys.QUOTE] ?: PresetQuotes.WAKE_UP,
                appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
                pinHash = prefs[Keys.PIN_HASH] ?: "",
                pinSalt = prefs[Keys.PIN_SALT] ?: "",
                secureFlag = prefs[Keys.SECURE_FLAG] ?: false,
                morningReminderEnabled = prefs[Keys.MORNING_ENABLED] ?: false,
                morningHour = prefs[Keys.MORNING_HOUR] ?: 7,
                morningMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
                nightReminderEnabled = prefs[Keys.NIGHT_ENABLED] ?: false,
                nightHour = prefs[Keys.NIGHT_HOUR] ?: 21,
                nightMinute = prefs[Keys.NIGHT_MINUTE] ?: 30,
                defaultWeeklyCountersJson = prefs[Keys.DEFAULT_COUNTERS] ?: WeeklyMetrics.DEFAULT_JSON,
                dailyIntentionDay = prefs[Keys.DAILY_INTENTION_DAY] ?: 0L,
                dailyIntentionText = prefs[Keys.DAILY_INTENTION_TEXT] ?: "",
                focusDay = prefs[Keys.FOCUS_DAY] ?: 0L,
                focusMinutes = prefs[Keys.FOCUS_MINUTES] ?: 0,
                focusSessions = prefs[Keys.FOCUS_SESSIONS] ?: 0,
            )
        }

    suspend fun current(): Settings = settings.first()

    /** False on a fresh install before the first preference has been written. */
    suspend fun hasStoredSettings(): Boolean =
        dataStore.data.map { it.asMap().isNotEmpty() }.first()

    suspend fun setThemeMode(value: String) = edit { it[Keys.THEME] = value }
    suspend fun setFontStyle(value: String) = edit { it[Keys.FONT_STYLE] = value }
    suspend fun setTextSize(value: String) = edit { it[Keys.TEXT_SIZE] = value }
    suspend fun setHabitViewMode(value: String) = edit { it[Keys.HABIT_VIEW] = value }
    suspend fun setMoodScale(value: String) = edit { it[Keys.MOOD_SCALE] = value }
    suspend fun setMoodLabelsJson(value: String) = edit { it[Keys.MOOD_LABELS] = value }
    suspend fun setWaterGoal(value: Int) = edit { it[Keys.WATER_GOAL] = value.coerceIn(1, 30) }
    suspend fun setSleepTarget(value: Double) = edit { it[Keys.SLEEP_TARGET] = value.coerceIn(0.0, 14.0) }
    suspend fun setAutoMarkWaterHabit(value: Boolean) = edit { it[Keys.AUTO_MARK_WATER] = value }
    suspend fun setSpreadMode(value: Boolean) = edit { it[Keys.SPREAD_MODE] = value }
    suspend fun setOnboardingDone(value: Boolean) = edit { it[Keys.ONBOARDING_DONE] = value }
    suspend fun setQuoteText(value: String) = edit { it[Keys.QUOTE] = value }
    suspend fun setAppLockEnabled(value: Boolean) = edit { it[Keys.APP_LOCK] = value }
    suspend fun setPinCredentials(salt: String, hash: String) = edit {
        it[Keys.PIN_SALT] = salt
        it[Keys.PIN_HASH] = hash
    }
    suspend fun clearPinCredentials() = edit {
        it.remove(Keys.PIN_SALT)
        it.remove(Keys.PIN_HASH)
    }
    suspend fun setSecureFlag(value: Boolean) = edit { it[Keys.SECURE_FLAG] = value }
    suspend fun setMorningReminder(enabled: Boolean, hour: Int, minute: Int) = edit {
        it[Keys.MORNING_ENABLED] = enabled
        it[Keys.MORNING_HOUR] = hour.coerceIn(0, 23)
        it[Keys.MORNING_MINUTE] = minute.coerceIn(0, 59)
    }
    suspend fun setNightReminder(enabled: Boolean, hour: Int, minute: Int) = edit {
        it[Keys.NIGHT_ENABLED] = enabled
        it[Keys.NIGHT_HOUR] = hour.coerceIn(0, 23)
        it[Keys.NIGHT_MINUTE] = minute.coerceIn(0, 59)
    }
    suspend fun setDefaultWeeklyCountersJson(value: String) = edit { it[Keys.DEFAULT_COUNTERS] = value }

    /** FOCUS-01: minutes are added to today's total, starting a new day's counter when needed. */
    suspend fun addFocusMinutes(epochDay: Long, minutes: Int, session: Boolean) = edit { prefs ->
        val sameDay = (prefs[Keys.FOCUS_DAY] ?: 0L) == epochDay
        val baseMinutes = if (sameDay) prefs[Keys.FOCUS_MINUTES] ?: 0 else 0
        val baseSessions = if (sameDay) prefs[Keys.FOCUS_SESSIONS] ?: 0 else 0
        prefs[Keys.FOCUS_DAY] = epochDay
        prefs[Keys.FOCUS_MINUTES] = baseMinutes + minutes
        prefs[Keys.FOCUS_SESSIONS] = baseSessions + if (session) 1 else 0
    }

    suspend fun setDailyIntention(epochDay: Long, text: String) = edit {
        it[Keys.DAILY_INTENTION_DAY] = epochDay
        it[Keys.DAILY_INTENTION_TEXT] = text.trim()
    }

    suspend fun restore(snapshot: SettingsSnapshot) = dataStore.edit { prefs ->
        prefs.clear()
        prefs[Keys.THEME] = snapshot.themeMode
        prefs[Keys.FONT_STYLE] = snapshot.fontStyle
        prefs[Keys.TEXT_SIZE] = snapshot.textSize
        prefs[Keys.HABIT_VIEW] = snapshot.habitViewMode
        prefs[Keys.MOOD_SCALE] = snapshot.moodScale
        prefs[Keys.MOOD_LABELS] = snapshot.moodLabelsJson
        prefs[Keys.WATER_GOAL] = snapshot.waterGoal
        prefs[Keys.SLEEP_TARGET] = snapshot.sleepTarget
        prefs[Keys.AUTO_MARK_WATER] = snapshot.autoMarkWaterHabit
        prefs[Keys.SPREAD_MODE] = snapshot.spreadMode
        prefs[Keys.ONBOARDING_DONE] = snapshot.onboardingDone
        prefs[Keys.QUOTE] = snapshot.quoteText
        prefs[Keys.APP_LOCK] = snapshot.appLockEnabled
        prefs[Keys.PIN_HASH] = snapshot.pinHash
        prefs[Keys.PIN_SALT] = snapshot.pinSalt
        prefs[Keys.SECURE_FLAG] = snapshot.secureFlag
        prefs[Keys.MORNING_ENABLED] = snapshot.morningReminderEnabled
        prefs[Keys.MORNING_HOUR] = snapshot.morningHour
        prefs[Keys.MORNING_MINUTE] = snapshot.morningMinute
        prefs[Keys.NIGHT_ENABLED] = snapshot.nightReminderEnabled
        prefs[Keys.NIGHT_HOUR] = snapshot.nightHour
        prefs[Keys.NIGHT_MINUTE] = snapshot.nightMinute
        prefs[Keys.DEFAULT_COUNTERS] = snapshot.defaultWeeklyCountersJson
        prefs[Keys.DAILY_INTENTION_DAY] = snapshot.dailyIntentionDay
        prefs[Keys.DAILY_INTENTION_TEXT] = snapshot.dailyIntentionText
        prefs[Keys.FOCUS_DAY] = snapshot.focusDay
        prefs[Keys.FOCUS_MINUTES] = snapshot.focusMinutes
        prefs[Keys.FOCUS_SESSIONS] = snapshot.focusSessions
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit { prefs -> block(prefs) }
    }
}
