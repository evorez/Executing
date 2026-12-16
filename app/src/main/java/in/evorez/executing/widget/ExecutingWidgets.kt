package `in`.evorez.executing.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import java.time.LocalDate

private data class GlanceWidgetPalette(
    val bg: ColorProvider,
    val surface: ColorProvider,
    val textPrimary: ColorProvider,
    val textMuted: ColorProvider,
    val accent: ColorProvider,
    val brandAccent: ColorProvider,
    val success: ColorProvider,
    val editionTag: String
)

private fun resolveGlancePalette(context: Context, prefs: AppSettings): GlanceWidgetPalette {
    val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val isDark = when (prefs.baseAppearance) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> systemDark
    }
    val edition = when (prefs.launcherWidgetTheme.uppercase()) {
        "CLASSIC" -> AppEdition.CLASSIC
        "VERTEX" -> AppEdition.VERTEX
        "NEON" -> AppEdition.NEON
        "LUMINA" -> AppEdition.LUMINA
        "MOCHI" -> AppEdition.MOCHI
        "AURA" -> AppEdition.AURA
        "VANGUARD" -> AppEdition.VANGUARD
        "IRON_REALM", "IRONREALM" -> AppEdition.IRON_REALM
        else -> prefs.appEdition
    }
    val basePalette = when (edition) {
        AppEdition.CLASSIC -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0E1014)),
                surface = ColorProvider(Color(0xFF171A21)),
                textPrimary = ColorProvider(Color(0xFFF3F5F8)),
                textMuted = ColorProvider(Color(0xFF9EA5B3)),
                accent = ColorProvider(Color(0xFFF34C55)),
                brandAccent = ColorProvider(Color(0xFFEF232C)),
                success = ColorProvider(Color(0xFF42D6A0)),
                editionTag = "CLASSIC"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFFFFFFF)),
                surface = ColorProvider(Color(0xFFF4F5F8)),
                textPrimary = ColorProvider(Color(0xFF14161D)),
                textMuted = ColorProvider(Color(0xFF5F6676)),
                accent = ColorProvider(Color(0xFFE11D48)),
                brandAccent = ColorProvider(Color(0xFFEF232C)),
                success = ColorProvider(Color(0xFF059669)),
                editionTag = "CLASSIC"
            )
        }
        AppEdition.VERTEX -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0B120B)),
                surface = ColorProvider(Color(0xFF132013)),
                textPrimary = ColorProvider(Color(0xFFF1F7F0)),
                textMuted = ColorProvider(Color(0xFF8FA88D)),
                accent = ColorProvider(Color(0xFF7CFF1B)),
                brandAccent = ColorProvider(Color(0xFF7CFF1B)),
                success = ColorProvider(Color(0xFF7CFF1B)),
                editionTag = "VERTEX"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF7FBF6)),
                surface = ColorProvider(Color(0xFFEAF4E8)),
                textPrimary = ColorProvider(Color(0xFF0E180D)),
                textMuted = ColorProvider(Color(0xFF475845)),
                accent = ColorProvider(Color(0xFF16A34A)),
                brandAccent = ColorProvider(Color(0xFF16A34A)),
                success = ColorProvider(Color(0xFF16A34A)),
                editionTag = "VERTEX"
            )
        }
        AppEdition.NEON -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF05060A)),
                surface = ColorProvider(Color(0xFF0D1224)),
                textPrimary = ColorProvider(Color(0xFFF6F9FF)),
                textMuted = ColorProvider(Color(0xFFA2B4D8)),
                accent = ColorProvider(Color(0xFF00F5D4)),
                brandAccent = ColorProvider(Color(0xFFFF00B8)),
                success = ColorProvider(Color(0xFFB5FF00)),
                editionTag = "NEON"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF1F5FF)),
                surface = ColorProvider(Color(0xFFE5ECFA)),
                textPrimary = ColorProvider(Color(0xFF0A1228)),
                textMuted = ColorProvider(Color(0xFF435375)),
                accent = ColorProvider(Color(0xFF0099B8)),
                brandAccent = ColorProvider(Color(0xFFC8008F)),
                success = ColorProvider(Color(0xFF4D9E00)),
                editionTag = "NEON"
            )
        }
        AppEdition.LUMINA -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF171324)),
                surface = ColorProvider(Color(0xFF231D36)),
                textPrimary = ColorProvider(Color(0xFFFBF7FF)),
                textMuted = ColorProvider(Color(0xFFB3A9CA)),
                accent = ColorProvider(Color(0xFF9D87FF)),
                brandAccent = ColorProvider(Color(0xFFFF8F70)),
                success = ColorProvider(Color(0xFF34D399)),
                editionTag = "LUMINA"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFFFFAF7)),
                surface = ColorProvider(Color(0xFFF3ECF9)),
                textPrimary = ColorProvider(Color(0xFF1B1630)),
                textMuted = ColorProvider(Color(0xFF635A7E)),
                accent = ColorProvider(Color(0xFF7B61FF)),
                brandAccent = ColorProvider(Color(0xFFFF7A59)),
                success = ColorProvider(Color(0xFF10B981)),
                editionTag = "LUMINA"
            )
        }
        AppEdition.MOCHI -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF18122B)),
                surface = ColorProvider(Color(0xFF261F42)),
                textPrimary = ColorProvider(Color(0xFFF5F2FF)),
                textMuted = ColorProvider(Color(0xFFB1A5D1)),
                accent = ColorProvider(Color(0xFF9E7EFF)),
                brandAccent = ColorProvider(Color(0xFFB399FF)),
                success = ColorProvider(Color(0xFF34C77B)),
                editionTag = "MOCHI"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF3EEFC)),
                surface = ColorProvider(Color(0xFFFAF8FF)),
                textPrimary = ColorProvider(Color(0xFF231B38)),
                textMuted = ColorProvider(Color(0xFF756C91)),
                accent = ColorProvider(Color(0xFF7B5BF2)),
                brandAccent = ColorProvider(Color(0xFFA68BFF)),
                success = ColorProvider(Color(0xFF2EC47A)),
                editionTag = "MOCHI"
            )
        }
        AppEdition.AURA -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0B0A14)),
                surface = ColorProvider(Color(0xFF171528)),
                textPrimary = ColorProvider(Color(0xFFF4F2FF)),
                textMuted = ColorProvider(Color(0xFFBBB5DA)),
                accent = ColorProvider(Color(0xFF8C7EF8)),
                brandAccent = ColorProvider(Color(0xFFA79CFA)),
                success = ColorProvider(Color(0xFF34D399)),
                editionTag = "AURA"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF9F8FD)),
                surface = ColorProvider(Color(0xFFFFFFFF)),
                textPrimary = ColorProvider(Color(0xFF171625)),
                textMuted = ColorProvider(Color(0xFF6A687E)),
                accent = ColorProvider(Color(0xFF7364F0)),
                brandAccent = ColorProvider(Color(0xFF9487F6)),
                success = ColorProvider(Color(0xFF0E8F63)),
                editionTag = "AURA"
            )
        }
        AppEdition.VANGUARD -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0E1629)),
                surface = ColorProvider(Color(0xFF16203B)),
                textPrimary = ColorProvider(Color(0xFFFCF7EE)),
                textMuted = ColorProvider(Color(0xFFBCC4D8)),
                accent = ColorProvider(Color(0xFFFF3B42)),
                brandAccent = ColorProvider(Color(0xFFF5B727)),
                success = ColorProvider(Color(0xFF2ED493)),
                editionTag = "VANGUARD"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFFCF7EE)),
                surface = ColorProvider(Color(0xFFFFFCF6)),
                textPrimary = ColorProvider(Color(0xFF10182E)),
                textMuted = ColorProvider(Color(0xFF475569)),
                accent = ColorProvider(Color(0xFFD9262E)),
                brandAccent = ColorProvider(Color(0xFF1A2952)),
                success = ColorProvider(Color(0xFF0E8F63)),
                editionTag = "VANGUARD"
            )
        }
        AppEdition.IRON_REALM -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0B0C10)),
                surface = ColorProvider(Color(0xFF151821)),
                textPrimary = ColorProvider(Color(0xFFEFE7D6)),
                textMuted = ColorProvider(Color(0xFFC7B99D)),
                accent = ColorProvider(Color(0xFFD4A74A)),
                brandAccent = ColorProvider(Color(0xFF8F1D24)),
                success = ColorProvider(Color(0xFF34D399)),
                editionTag = "IRON REALM"
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF3EBD6)),
                surface = ColorProvider(Color(0xFFFAF4E6)),
                textPrimary = ColorProvider(Color(0xFF1E1A15)),
                textMuted = ColorProvider(Color(0xFF4A3F30)),
                accent = ColorProvider(Color(0xFF9A6B16)),
                brandAccent = ColorProvider(Color(0xFF9E1C22)),
                success = ColorProvider(Color(0xFF15803D)),
                editionTag = "IRON REALM"
            )
        }
    }
    val customAccentId = prefs.selectedAccentIdFor(edition)
    val editionVibrancy = prefs.vibrancyFor(edition)
    val hasLegacyClassicOverride = edition == AppEdition.CLASSIC && prefs.accentPalette != AccentPalette.CRIMSON
    return if (customAccentId != null || kotlin.math.abs(editionVibrancy - 1.0f) >= 0.005f || hasLegacyClassicOverride) {
        val resolvedAccent = ThemeAccentCatalog.resolveColor(
            edition = edition,
            isDark = isDark,
            selectedId = customAccentId,
            accentIntensity = editionVibrancy,
            legacyClassicPalette = prefs.accentPalette
        )
        basePalette.copy(
            accent = ColorProvider(resolvedAccent),
            brandAccent = ColorProvider(resolvedAccent)
        )
    } else {
        basePalette
    }
}

object WidgetRefresher {
    suspend fun refreshAll(context: Context) {
        runCatching {
            HabitChecklistWidget().updateAll(context)
            DailyProgressWidget().updateAll(context)
            TopPrioritiesWidget().updateAll(context)
            QuickFocusWidget().updateAll(context)
        }
    }
}

private val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")

class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context)
        val highest = prefs.getSnapshot().streakHighestObservedDateIso
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val habit = db.habitDao().getHabit(habitId) ?: return
        val repo = ExecutingRepository(db)
        val todayIso = LocalDate.now().toString()
        val outcome = repo.toggleHabitCompletionGuarded(habit, todayIso, highest)
        if (outcome.applied) {
            prefs.recordObservedDateIfHigher(todayIso)
        }
        WidgetRefresher.refreshAll(context)
    }
}

class HabitChecklistWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context).getSnapshot()
        val palette = resolveGlancePalette(context, prefs)
        val today = LocalDate.now()
        val todayIso = today.toString()
        val habits = db.habitDao().getActiveHabits()
            .filter { HabitScheduleEngine.isScheduledOn(it, today) }
        val logsByHabit = db.habitLogDao().getLogsForDate(todayIso).associateBy { it.habitId }

        provideContent {
            HabitChecklistContent(
                habits = habits.take(5),
                logsByHabit = logsByHabit.mapValues { it.value.recordedValue ?: 0.0 },
                completedIds = logsByHabit.filterValues { it.state == HabitDayState.COMPLETED }.keys,
                hideDetails = prefs.hideSensitiveWidgets,
                palette = palette,
                context = context
            )
        }
    }
}

@Composable
private fun HabitChecklistContent(
    habits: List<HabitEntity>,
    logsByHabit: Map<Long, Double>,
    completedIds: Set<Long>,
    hideDetails: Boolean,
    palette: GlanceWidgetPalette,
    context: Context
) {
    val openIntent = Intent(context, MainActivity::class.java)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.bg)
            .cornerRadius(22.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "E",
                    style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "X",
                    style = TextStyle(color = palette.brandAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "ECUTING",
                    style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "${habits.count { it.id in completedIds }}/${habits.size}",
                style = TextStyle(color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (habits.isEmpty()) {
            Text(
                text = "No tasks scheduled today.",
                style = TextStyle(color = palette.textMuted, fontSize = 13.sp)
            )
        } else if (hideDetails) {
            Text(
                text = "${habits.count { it.id in completedIds }} of ${habits.size} tasks completed today.",
                style = TextStyle(color = palette.textPrimary, fontSize = 13.sp)
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = "Tap to open workspace",
                style = TextStyle(color = palette.textMuted, fontSize = 11.sp),
                modifier = GlanceModifier.clickable(actionStartActivity(openIntent))
            )
        } else {
            habits.forEach { habit ->
                val done = habit.id in completedIds
                val progressText = if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                    val v = (logsByHabit[habit.id] ?: 0.0).toInt()
                    " · $v/${habit.targetValue.toInt()}"
                } else ""
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .background(palette.surface)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .clickable(actionRunCallback<ToggleHabitWidgetAction>(actionParametersOf(KEY_HABIT_ID to habit.id))),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${habit.name}$progressText",
                        style = TextStyle(
                            color = if (done) palette.textMuted else palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (done) FontWeight.Normal else FontWeight.Medium
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = if (done) "●" else "○",
                        style = TextStyle(
                            color = if (done) palette.success else palette.textMuted,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

class HabitChecklistWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitChecklistWidget()
}

class DailyProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context).getSnapshot()
        val palette = resolveGlancePalette(context, prefs)
        val today = LocalDate.now()
        val habits = db.habitDao().getActiveHabits()
        val logsTodayList = db.habitLogDao().getLogsForDate(today.toString())
        val todaySummary = AnalyticsCalculator.completionSummaryForRange(habits, logsTodayList, today, today, today)
        val completed = todaySummary.completedCount
        val scheduledCount = todaySummary.scheduledCount
        val pct = todaySummary.ratePercent
        val allLogs = db.habitLogDao().getAllLogs().groupBy { it.habitId }
        val topStreak = habits.maxOfOrNull {
            StreakCalculator.calculate(it, allLogs[it.id].orEmpty(), today).currentStreak
        } ?: 0

        val openIntent = Intent(context, MainActivity::class.java)
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .cornerRadius(22.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY · ${palette.editionTag}",
                    style = TextStyle(color = palette.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = pct?.let { "$it%" } ?: "No Data",
                    style = TextStyle(color = palette.textPrimary, fontSize = if (pct != null) 30.sp else 20.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = if (scheduledCount == 0) "No tasks today · ${topStreak}d streak" else "$completed/$scheduledCount tasks · ${topStreak}d streak",
                    style = TextStyle(color = palette.textMuted, fontSize = 12.sp)
                )
            }
        }
    }
}

class DailyProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyProgressWidget()
}

class TopPrioritiesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context).getSnapshot()
        val palette = resolveGlancePalette(context, prefs)
        val today = LocalDate.now()
        val todayIso = today.toString()
        val nowMinutes = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        val activeHabits = db.habitDao().getActiveHabits()
            .filter { HabitScheduleEngine.isScheduledOn(it, today) }
        val completedIds = db.habitLogDao().getLogsForDate(todayIso)
            .filter { it.state == HabitDayState.COMPLETED }
            .map { it.habitId }
            .toSet()
        val top3 = activeHabits.filter { it.isTopThree }.take(3)
        val nextTimed = activeHabits
            .filter {
                val s = it.startTimeMinutes ?: return@filter false
                it.id !in completedIds && (s + it.durationMinutes) >= nowMinutes
            }
            .minByOrNull { it.startTimeMinutes!! }
        val openIntent = Intent(context, MainActivity::class.java)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .cornerRadius(22.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(openIntent))
            ) {
                Text(
                    text = "TOP 3 PRIORITIES",
                    style = TextStyle(color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (prefs.hideSensitiveWidgets) {
                    Text(
                        text = "${top3.count { it.id in completedIds }}/${top3.size} priorities complete",
                        style = TextStyle(color = palette.textPrimary, fontSize = 13.sp)
                    )
                } else if (top3.isEmpty()) {
                    Text(
                        text = "No priorities starred for today.",
                        style = TextStyle(color = palette.textMuted, fontSize = 12.sp)
                    )
                } else {
                    top3.forEach { t ->
                        val isDone = t.id in completedIds
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = t.name,
                                style = TextStyle(
                                    color = if (isDone) palette.textMuted else palette.textPrimary,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Text(
                                text = if (isDone) "●" else "○",
                                style = TextStyle(
                                    color = if (isDone) palette.success else palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                if (nextTimed != null && nextTimed.startTimeMinutes != null && !prefs.hideSensitiveWidgets) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = "Next: ${formatTime12Hour(nextTimed.startTimeMinutes)} ${nextTimed.name}",
                        style = TextStyle(color = palette.textMuted, fontSize = 11.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class TopPrioritiesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TopPrioritiesWidget()
}

class QuickFocusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val palette = resolveGlancePalette(context, prefs)
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("navigate_to", "focus")
        }
        provideContent {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .cornerRadius(22.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clickable(actionStartActivity(intent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "●",
                    style = TextStyle(color = palette.accent, fontSize = 16.sp)
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
                Column {
                    Text(
                        text = "Start Focus Mode",
                        style = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Less intention. More execution.",
                        style = TextStyle(color = palette.textMuted, fontSize = 11.sp)
                    )
                }
            }
        }
    }
}

class QuickFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickFocusWidget()
}
