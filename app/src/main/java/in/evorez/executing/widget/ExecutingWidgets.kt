package `in`.evorez.executing.widget

import android.appwidget.AppWidgetManager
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
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

private data class GlanceWidgetPalette(
    val bg: ColorProvider,
    val surface: ColorProvider,
    val chipBg: ColorProvider,
    val textPrimary: ColorProvider,
    val textMuted: ColorProvider,
    val accent: ColorProvider,
    val brandAccent: ColorProvider,
    val success: ColorProvider,
    val editionTag: String,
    val cornerRadiusDp: Int
)

private fun resolveGlanceEditionFromSetting(prefs: AppSettings): AppEdition =
    when (prefs.launcherWidgetTheme.uppercase()) {
        "CLASSIC" -> AppEdition.CLASSIC
        "VERTEX" -> AppEdition.VERTEX
        "NEON" -> AppEdition.NEON
        "LUMINA" -> AppEdition.LUMINA
        "MOCHI" -> AppEdition.MOCHI
        "AURA" -> AppEdition.AURA
        else -> prefs.appEdition
    }

private fun resolveGlancePalette(
    context: Context,
    prefs: AppSettings,
    editionOverride: AppEdition? = null
): GlanceWidgetPalette {
    val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val isDark = when (prefs.baseAppearance) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> systemDark
    }
    val edition = editionOverride ?: resolveGlanceEditionFromSetting(prefs)
    val basePalette = when (edition) {
        AppEdition.CLASSIC -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0E1014)),
                surface = ColorProvider(Color(0xFF171A21)),
                chipBg = ColorProvider(Color(0xFF212632)),
                textPrimary = ColorProvider(Color(0xFFF3F5F8)),
                textMuted = ColorProvider(Color(0xFF9EA5B3)),
                accent = ColorProvider(Color(0xFFF34C55)),
                brandAccent = ColorProvider(Color(0xFFEF232C)),
                success = ColorProvider(Color(0xFF42D6A0)),
                editionTag = "CLASSIC",
                cornerRadiusDp = 20
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFFFFFFF)),
                surface = ColorProvider(Color(0xFFF4F5F8)),
                chipBg = ColorProvider(Color(0xFFE7E9EF)),
                textPrimary = ColorProvider(Color(0xFF14161D)),
                textMuted = ColorProvider(Color(0xFF5F6676)),
                accent = ColorProvider(Color(0xFFE11D48)),
                brandAccent = ColorProvider(Color(0xFFEF232C)),
                success = ColorProvider(Color(0xFF059669)),
                editionTag = "CLASSIC",
                cornerRadiusDp = 20
            )
        }
        AppEdition.VERTEX -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0B120B)),
                surface = ColorProvider(Color(0xFF132013)),
                chipBg = ColorProvider(Color(0xFF1B2E1B)),
                textPrimary = ColorProvider(Color(0xFFF1F7F0)),
                textMuted = ColorProvider(Color(0xFF8FA88D)),
                accent = ColorProvider(Color(0xFF7CFF1B)),
                brandAccent = ColorProvider(Color(0xFF7CFF1B)),
                success = ColorProvider(Color(0xFF7CFF1B)),
                editionTag = "VERTEX",
                cornerRadiusDp = 14
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF7FBF6)),
                surface = ColorProvider(Color(0xFFEAF4E8)),
                chipBg = ColorProvider(Color(0xFFD9EBD6)),
                textPrimary = ColorProvider(Color(0xFF0E180D)),
                textMuted = ColorProvider(Color(0xFF475845)),
                accent = ColorProvider(Color(0xFF16A34A)),
                brandAccent = ColorProvider(Color(0xFF16A34A)),
                success = ColorProvider(Color(0xFF16A34A)),
                editionTag = "VERTEX",
                cornerRadiusDp = 14
            )
        }
        AppEdition.NEON -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF05060A)),
                surface = ColorProvider(Color(0xFF0D1224)),
                chipBg = ColorProvider(Color(0xFF161E3A)),
                textPrimary = ColorProvider(Color(0xFFF6F9FF)),
                textMuted = ColorProvider(Color(0xFFA2B4D8)),
                accent = ColorProvider(Color(0xFF00F5D4)),
                brandAccent = ColorProvider(Color(0xFFFF00B8)),
                success = ColorProvider(Color(0xFFB5FF00)),
                editionTag = "NEON",
                cornerRadiusDp = 14
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF1F5FF)),
                surface = ColorProvider(Color(0xFFE5ECFA)),
                chipBg = ColorProvider(Color(0xFFD5E0F5)),
                textPrimary = ColorProvider(Color(0xFF0A1228)),
                textMuted = ColorProvider(Color(0xFF435375)),
                accent = ColorProvider(Color(0xFF0099B8)),
                brandAccent = ColorProvider(Color(0xFFC8008F)),
                success = ColorProvider(Color(0xFF4D9E00)),
                editionTag = "NEON",
                cornerRadiusDp = 14
            )
        }
        AppEdition.LUMINA -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF171324)),
                surface = ColorProvider(Color(0xFF231D36)),
                chipBg = ColorProvider(Color(0xFF2F2747)),
                textPrimary = ColorProvider(Color(0xFFFBF7FF)),
                textMuted = ColorProvider(Color(0xFFB3A9CA)),
                accent = ColorProvider(Color(0xFF9D87FF)),
                brandAccent = ColorProvider(Color(0xFFFF8F70)),
                success = ColorProvider(Color(0xFF34D399)),
                editionTag = "LUMINA",
                cornerRadiusDp = 22
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFFFFAF7)),
                surface = ColorProvider(Color(0xFFF3ECF9)),
                chipBg = ColorProvider(Color(0xFFE8DCF5)),
                textPrimary = ColorProvider(Color(0xFF1B1630)),
                textMuted = ColorProvider(Color(0xFF635A7E)),
                accent = ColorProvider(Color(0xFF7B61FF)),
                brandAccent = ColorProvider(Color(0xFFFF7A59)),
                success = ColorProvider(Color(0xFF10B981)),
                editionTag = "LUMINA",
                cornerRadiusDp = 22
            )
        }
        AppEdition.MOCHI -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF18122B)),
                surface = ColorProvider(Color(0xFF261F42)),
                chipBg = ColorProvider(Color(0xFF332959)),
                textPrimary = ColorProvider(Color(0xFFF5F2FF)),
                textMuted = ColorProvider(Color(0xFFB1A5D1)),
                accent = ColorProvider(Color(0xFF9E7EFF)),
                brandAccent = ColorProvider(Color(0xFFB399FF)),
                success = ColorProvider(Color(0xFF34C77B)),
                editionTag = "MOCHI",
                cornerRadiusDp = 26
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF3EEFC)),
                surface = ColorProvider(Color(0xFFFAF8FF)),
                chipBg = ColorProvider(Color(0xFFEBE4FA)),
                textPrimary = ColorProvider(Color(0xFF231B38)),
                textMuted = ColorProvider(Color(0xFF756C91)),
                accent = ColorProvider(Color(0xFF7B5BF2)),
                brandAccent = ColorProvider(Color(0xFFA68BFF)),
                success = ColorProvider(Color(0xFF2EC47A)),
                editionTag = "MOCHI",
                cornerRadiusDp = 26
            )
        }
        AppEdition.AURA -> if (isDark) {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFF0B0A14)),
                surface = ColorProvider(Color(0xFF171528)),
                chipBg = ColorProvider(Color(0xFF221F3B)),
                textPrimary = ColorProvider(Color(0xFFF4F2FF)),
                textMuted = ColorProvider(Color(0xFFBBB5DA)),
                accent = ColorProvider(Color(0xFF8C7EF8)),
                brandAccent = ColorProvider(Color(0xFFA79CFA)),
                success = ColorProvider(Color(0xFF34D399)),
                editionTag = "AURA",
                cornerRadiusDp = 24
            )
        } else {
            GlanceWidgetPalette(
                bg = ColorProvider(Color(0xFFF9F8FD)),
                surface = ColorProvider(Color(0xFFFFFFFF)),
                chipBg = ColorProvider(Color(0xFFECE9FA)),
                textPrimary = ColorProvider(Color(0xFF171625)),
                textMuted = ColorProvider(Color(0xFF6A687E)),
                accent = ColorProvider(Color(0xFF7364F0)),
                brandAccent = ColorProvider(Color(0xFF9487F6)),
                success = ColorProvider(Color(0xFF0E8F63)),
                editionTag = "AURA",
                cornerRadiusDp = 24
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
            AuraGalleryWidget().updateAll(context)
            MochiGalleryWidget().updateAll(context)
            VertexGalleryWidget().updateAll(context)
            NeonGalleryWidget().updateAll(context)
            LuminaGalleryWidget().updateAll(context)
            ClassicGalleryWidget().updateAll(context)
        }
    }
}

private val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")
private val KEY_TRACKER_ID = ActionParameters.Key<Long>("tracker_id")

class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context)
        val snapshot = prefs.getSnapshot()
        val highest = snapshot.streakHighestObservedDateIso
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val habit = db.habitDao().getHabit(habitId) ?: return
        val repo = ExecutingRepository(db)
        val todayIso = LocalDate.now().toString()
        val outcome = repo.toggleHabitCompletionGuarded(
            habit = habit,
            dateIso = todayIso,
            highestObservedDate = highest,
            waterCupSizeMl = snapshot.waterCupSizeMl
        )
        if (outcome.applied) {
            prefs.recordObservedDateIfHigher(todayIso)
        }
        WidgetRefresher.refreshAll(context)
    }
}

class LogHydrationWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val trackerId = parameters[KEY_TRACKER_ID] ?: return
        val db = ExecutingDatabase.getInstance(context)
        val prefs = PreferencesRepository(context)
        val snapshot = prefs.getSnapshot()
        val highest = snapshot.streakHighestObservedDateIso
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val tracker = db.personalTrackerDao().getTracker(trackerId) ?: return
        val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(tracker, snapshot.waterCupSizeMl)
        val todayIso = LocalDate.now().toString()
        ExecutingRepository(db).incrementTrackerValueWithLinkedHabits(
            trackerId = trackerId,
            dateIso = todayIso,
            delta = delta,
            clampToScale = true,
            highestObservedDate = highest,
            waterCupSizeMl = snapshot.waterCupSizeMl
        )
        WidgetRefresher.refreshAll(context)
    }
}

private data class UniversalGlanceSnapshot(
    val prefs: AppSettings,
    val today: LocalDate,
    val todayIso: String,
    val scheduledToday: List<HabitEntity>,
    val activeHabits: List<HabitEntity>,
    val completedIds: Set<Long>,
    val logsByHabitToday: Map<Long, Double>,
    val allLogsByDate: Map<String, Map<Long, HabitLogEntity>>,
    val todayTasks: List<TaskEntity>,
    val todayBlocks: List<PlannerBlockEntity>,
    val todayJournals: List<JournalEntryEntity>,
    val todayMood: Int?,
    val hydrationCount: Int,
    val hydrationTarget: Int,
    val waterTrackerId: Long?,
    val executionScore: Int,
    val scoreDelta: Int,
    val completionPct: Int,
    val bestStreak: Int,
    val consistency30Pct: Int,
    val weekDayLabels: List<String>,
    val weekDayFractions: List<Float>,
    val weeklyRatePct: Int,
    val totalCompletedAllTime: Int,
    val bestTimeLabel: String
)

private suspend fun loadUniversalGlanceSnapshot(
    context: Context,
    prefs: AppSettings
): UniversalGlanceSnapshot {
    val db = ExecutingDatabase.getInstance(context)
    val today = LocalDate.now()
    val todayIso = today.toString()
    val allHabits = db.habitDao().getAllHabits()
    val activeHabits = allHabits.filter { !it.isArchived }
    val allLogs = db.habitLogDao().getAllLogs()
    val allTasksToday = db.taskDao().getTasksForDate(todayIso)
    val todayBlocks = db.plannerBlockDao().getBlocksForDate(todayIso)
    val allJournals = db.journalDao().getAllEntries()
    val trackers = db.personalTrackerDao().getAllTrackers()
    val trackerLogs = db.personalTrackerDao().getAllTrackerLogs()
    val focusSessions = db.focusSessionDao().getAllSessions()

    val logsByDate = allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    val todayLogsMap = logsByDate[todayIso].orEmpty()
    val scheduledToday = HabitScheduleEngine.habitsForDate(allHabits, todayLogsMap, today)
    val completedIds = scheduledToday.filter {
        HabitScheduleEngine.resolveDayState(it, today, todayLogsMap[it.id], today) == HabitDayState.COMPLETED
    }.map { it.id }.toSet()
    val completionPct = if (scheduledToday.isEmpty()) 0 else ((completedIds.size * 100f) / scheduledToday.size).roundToInt()

    val logsByHabit = allLogs.groupBy { it.habitId }
    val bestStreak = activeHabits.maxOfOrNull {
        StreakCalculator.calculate(it, logsByHabit[it.id].orEmpty(), today).currentStreak
    } ?: 0
    val consistency30Pct = ExecutionStatsCalculator.summarizeRange(
        allHabits, allLogs, today.minusDays(29), today, today
    ).ratePercent ?: 0

    val executionScore = ExecutionScoreCalculator.calculateForDate(
        date = today,
        habits = allHabits,
        logsForDate = todayLogsMap.values.toList(),
        tasksForDate = allTasksToday,
        journalEntriesForDate = allJournals.filter { it.dateIso == todayIso },
        trackerLogsForDate = trackerLogs.filter { it.dateIso == todayIso },
        weights = prefs.scoreWeights,
        today = today
    ).totalScore ?: completionPct

    val weekStart = today.with(TemporalAdjusters.previousOrSame(prefs.resolvedFirstDayOfWeek()))
    val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
    val weekDayLabels = weekDays.map { it.dayOfWeek.name.take(1) }
    val weekDayFractions = weekDays.map { d ->
        val dLogs = logsByDate[d.toString()].orEmpty()
        val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
        if (sched.isEmpty()) 0f
        else sched.count {
            HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
        }.toFloat() / sched.size.toFloat()
    }
    val thisWeekRate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(6), today, today).ratePercent ?: 0
    val prevWeekRate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(13), today.minusDays(7), today).ratePercent ?: 0

    val waterTracker = trackers.firstOrNull {
        it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
    } ?: trackers.firstOrNull { it.key == "water" }
    val hydrationRaw = waterTracker?.let { wt ->
        trackerLogs.firstOrNull { it.trackerId == wt.id && it.dateIso == todayIso }?.value
    } ?: 0.0
    val hydrationCount = if (waterTracker == null) 0 else {
        LinkedTrackerEngine.convertValue(hydrationRaw, waterTracker.unit, "cup", prefs.waterCupSizeMl).roundToInt()
    }
    val hydrationTarget = if (waterTracker == null) 8 else {
        val targetInUnit = waterTracker.dailyTarget ?: 2.5
        LinkedTrackerEngine.convertValue(targetInUnit, waterTracker.unit, "cup", prefs.waterCupSizeMl)
            .roundToInt()
            .coerceAtLeast(1)
    }
    val moodTracker = trackers.firstOrNull { it.key == "mood" }
    val todayMood = moodTracker?.let { m ->
        trackerLogs.firstOrNull { it.trackerId == m.id && it.dateIso == todayIso }?.value?.roundToInt()?.coerceIn(1, 5)
    }

    val bestTimeLabel = ExecutionStatsCalculator.computeBestTimeWindow(allHabits, allLogs, focusSessions) ?: "Building"

    return UniversalGlanceSnapshot(
        prefs = prefs,
        today = today,
        todayIso = todayIso,
        scheduledToday = scheduledToday,
        activeHabits = activeHabits,
        completedIds = completedIds,
        logsByHabitToday = todayLogsMap.mapValues { it.value.recordedValue ?: 0.0 },
        allLogsByDate = logsByDate,
        todayTasks = allTasksToday,
        todayBlocks = todayBlocks,
        todayJournals = allJournals.filter { it.dateIso == todayIso },
        todayMood = todayMood,
        hydrationCount = hydrationCount,
        hydrationTarget = hydrationTarget,
        waterTrackerId = waterTracker?.id,
        executionScore = executionScore,
        scoreDelta = thisWeekRate - prevWeekRate,
        completionPct = completionPct,
        bestStreak = bestStreak,
        consistency30Pct = consistency30Pct,
        weekDayLabels = weekDayLabels,
        weekDayFractions = weekDayFractions,
        weeklyRatePct = thisWeekRate,
        totalCompletedAllTime = allLogs.count { it.state == HabitDayState.COMPLETED },
        bestTimeLabel = bestTimeLabel
    )
}

private suspend fun resolveWidgetBindingForGlance(
    context: Context,
    glanceId: GlanceId
): LauncherWidgetBinding? {
    val appWidgetId = runCatching {
        GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
    }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
    return LauncherWidgetBindingStore.getBinding(context, appWidgetId)
        ?: LauncherWidgetBindingStore.consumePendingPinIfRecent(context, appWidgetId)
}

@Composable
private fun GlanceWidgetHeader(
    title: String,
    badge: String,
    palette: GlanceWidgetPalette,
    openIntent: Intent
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = TextStyle(color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Box(
            modifier = GlanceModifier
                .background(palette.chipBg)
                .cornerRadius(999.dp)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = badge,
                style = TextStyle(color = palette.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UniversalGlanceWidgetContent(
    kind: UniversalWidgetKind,
    palette: GlanceWidgetPalette,
    s: UniversalGlanceSnapshot,
    context: Context
) {
    val openIntent = Intent(context, MainActivity::class.java)
    val focusIntent = Intent(context, MainActivity::class.java).apply { putExtra("navigate_to", "focus") }
    val hideDetails = s.prefs.hideSensitiveWidgets

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.bg)
            .cornerRadius(palette.cornerRadiusDp.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(openIntent))
    ) {
        when (kind) {
            UniversalWidgetKind.AURA_EXECUTION_SCORE,
            UniversalWidgetKind.VERTEX_EXECUTION_SCORE -> {
                val deltaText = if (s.scoreDelta >= 0) "+${s.scoreDelta}% vs 7d" else "${s.scoreDelta}% vs 7d"
                GlanceWidgetHeader(kind.title, palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.executionScore}",
                        style = TextStyle(color = palette.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "/100",
                        style = TextStyle(color = palette.textMuted, fontSize = 13.sp)
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(palette.surface)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = deltaText,
                            style = TextStyle(color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    s.weekDayFractions.forEachIndexed { idx, frac ->
                        val active = frac >= 0.5f
                        Column(
                            modifier = GlanceModifier.defaultWeight().padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .background(if (active) palette.accent else palette.surface)
                                    .cornerRadius(4.dp)
                            ) {}
                            Spacer(modifier = GlanceModifier.height(3.dp))
                            Text(
                                text = s.weekDayLabels.getOrElse(idx) { "" },
                                style = TextStyle(color = palette.textMuted, fontSize = 9.sp)
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.AURA_STAT_TRIO,
            UniversalWidgetKind.NEON_TELEMETRY_STACK -> {
                GlanceWidgetHeader(kind.title, palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    GlanceMetricTile("${s.bestStreak}d", "STREAK", palette, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    GlanceMetricTile("${s.consistency30Pct}%", "30D", palette, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    GlanceMetricTile("${s.completedIds.size}/${s.scheduledToday.size}", "TODAY", palette, GlanceModifier.defaultWeight())
                }
            }

            UniversalWidgetKind.AURA_TOP_PRIORITIES,
            UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> {
                val top3 = s.scheduledToday.filter { it.isTopThree }.ifEmpty { s.scheduledToday }.take(3)
                GlanceWidgetHeader(kind.title, "${s.completedIds.size}/${s.scheduledToday.size}", palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (hideDetails) {
                    Text(
                        text = "${top3.count { it.id in s.completedIds }}/${top3.size} priorities completed",
                        style = TextStyle(color = palette.textPrimary, fontSize = 13.sp)
                    )
                } else if (top3.isEmpty()) {
                    Text(
                        text = "Star up to 3 priorities in Tasks.",
                        style = TextStyle(color = palette.textMuted, fontSize = 12.sp)
                    )
                } else {
                    top3.forEach { habit ->
                        val done = habit.id in s.completedIds
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(palette.surface)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .clickable(actionRunCallback<ToggleHabitWidgetAction>(actionParametersOf(KEY_HABIT_ID to habit.id))),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = habit.name,
                                style = TextStyle(
                                    color = if (done) palette.textMuted else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (done) FontWeight.Normal else FontWeight.Medium
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Text(
                                text = if (done) "●" else "○",
                                style = TextStyle(
                                    color = if (done) palette.success else palette.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
            UniversalWidgetKind.MOCHI_QUICK_FOCUS -> {
                GlanceWidgetHeader(kind.title, palette.editionTag, palette, focusIntent)
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clickable(actionStartActivity(focusIntent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "${s.prefs.defaultPomodoroWorkMin}:00 Focus Sprint",
                            style = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (s.prefs.disciplineModeEnabled) "Strict Discipline · On" else "Tap to start timer",
                            style = TextStyle(color = palette.textMuted, fontSize = 11.sp)
                        )
                    }
                    Box(
                        modifier = GlanceModifier
                            .background(palette.accent)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Start",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE -> {
                val dateFmt = DateTimeFormatter.ofPattern("MMM d · EEE", Locale.ENGLISH)
                GlanceWidgetHeader(s.today.format(dateFmt), "${s.completionPct}%", palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (hideDetails) {
                    Text(
                        text = "${s.completedIds.size}/${s.scheduledToday.size} done · ${s.completionPct}%",
                        style = TextStyle(color = palette.textPrimary, fontSize = 12.sp)
                    )
                } else {
                    s.scheduledToday.take(2).forEach { habit ->
                        val done = habit.id in s.completedIds
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(palette.surface)
                                .cornerRadius(10.dp)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .clickable(actionRunCallback<ToggleHabitWidgetAction>(actionParametersOf(KEY_HABIT_ID to habit.id))),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = habit.name,
                                style = TextStyle(
                                    color = if (done) palette.textMuted else palette.textPrimary,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Text(
                                text = if (done) "●" else "○",
                                style = TextStyle(color = if (done) palette.success else palette.textMuted, fontSize = 12.sp)
                            )
                        }
                    }
                    if (s.todayMood != null || s.todayJournals.isNotEmpty()) {
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        val moodPart = s.todayMood?.let { "Mood ${MoodEmojis.emojiFor(it)}" }.orEmpty()
                        val journalPart = when {
                            s.todayJournals.isEmpty() -> ""
                            !s.prefs.canShowJournalPreviews() || s.prefs.hideSensitiveWidgets -> "📝 ${s.todayJournals.size} ${if (s.todayJournals.size == 1) "entry" else "entries"}"
                            else -> "📝 ${s.todayJournals.first().content}"
                        }
                        val combined = listOf(moodPart, journalPart).filter { it.isNotBlank() }.joinToString(" · ")
                        Text(
                            text = combined,
                            style = TextStyle(color = palette.textMuted, fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }

            UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE -> {
                val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
                val timed = s.scheduledToday.mapNotNull { h ->
                    val start = h.startTimeMinutes ?: h.reminderTimeMinutes ?: return@mapNotNull null
                    Triple(h.name, start, h.id in s.completedIds)
                }.sortedBy { it.second }.take(3)
                GlanceWidgetHeader("Timeline", formatTime12Hour(nowMin), palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (hideDetails) {
                    Text(
                        text = "${timed.size} timed block(s) today",
                        style = TextStyle(color = palette.textPrimary, fontSize = 12.sp)
                    )
                } else if (timed.isEmpty()) {
                    Text(
                        text = "No timed habits or blocks today.",
                        style = TextStyle(color = palette.textMuted, fontSize = 12.sp)
                    )
                } else {
                    timed.forEach { (title, startMin, done) ->
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(palette.surface)
                                .cornerRadius(10.dp)
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatTime12Hour(startMin),
                                style = TextStyle(color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = GlanceModifier.width(8.dp))
                            Text(
                                text = title,
                                style = TextStyle(color = if (done) palette.textMuted else palette.textPrimary, fontSize = 12.sp),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
            UniversalWidgetKind.VERTEX_HERO_RING,
            UniversalWidgetKind.NEON_PROGRESS_BENTO,
            UniversalWidgetKind.LUMINA_SUNRISE_RING -> {
                GlanceWidgetHeader(kind.title, palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.completionPct}%",
                        style = TextStyle(color = palette.accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "${s.completedIds.size} of ${s.scheduledToday.size} completed",
                            style = TextStyle(color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = "${s.bestStreak}d streak · ${s.consistency30Pct}% 30d",
                            style = TextStyle(color = palette.textMuted, fontSize = 11.sp)
                        )
                    }
                }
            }

            UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
            UniversalWidgetKind.VERTEX_WEEK_STRIP,
            UniversalWidgetKind.NEON_WEEK_MATRIX,
            UniversalWidgetKind.LUMINA_ENERGY_CURVE -> {
                GlanceWidgetHeader(kind.title, "${s.weeklyRatePct}% wk", palette, openIntent)
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    s.weekDayFractions.forEachIndexed { idx, frac ->
                        val pct = (frac * 100).roundToInt()
                        Column(
                            modifier = GlanceModifier.defaultWeight().padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(20.dp)
                                    .background(if (pct >= 80) palette.success else if (pct > 0) palette.accent else palette.surface)
                                    .cornerRadius(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (pct > 0) "●" else "·",
                                    style = TextStyle(
                                        color = if (pct > 0) ColorProvider(Color.White) else palette.textMuted,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                            Spacer(modifier = GlanceModifier.height(3.dp))
                            Text(
                                text = s.weekDayLabels.getOrElse(idx) { "" },
                                style = TextStyle(color = palette.textMuted, fontSize = 9.sp)
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.MOCHI_STREAK_FLAME -> {
                GlanceWidgetHeader("Streak Flame", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "🔥 ${s.bestStreak} days",
                    style = TextStyle(color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "${s.consistency30Pct}% consistency over 30d",
                    style = TextStyle(color = palette.textMuted, fontSize = 11.sp)
                )
            }

            UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> {
                GlanceWidgetHeader("Daily Progress", "${s.completionPct}%", palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "${s.completedIds.size}/${s.scheduledToday.size} completed",
                    style = TextStyle(color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth().height(8.dp).background(palette.surface).cornerRadius(4.dp)) {
                    val filled = ((s.completionPct / 100f) * 10).roundToInt().coerceIn(0, 10)
                    for (i in 0 until 10) {
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .height(8.dp)
                                .background(if (i < filled) palette.accent else palette.surface)
                        ) {}
                    }
                }
            }

            UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> {
                GlanceWidgetHeader("Water", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "${s.hydrationCount} / ${s.hydrationTarget}",
                            style = TextStyle(color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "glasses today",
                            style = TextStyle(color = palette.textMuted, fontSize = 11.sp)
                        )
                    }
                    val waterId = s.waterTrackerId
                    if (waterId != null) {
                        Box(
                            modifier = GlanceModifier
                                .background(palette.accent)
                                .cornerRadius(999.dp)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .clickable(actionRunCallback<LogHydrationWidgetAction>(actionParametersOf(KEY_TRACKER_ID to waterId)))
                        ) {
                            Text(
                                text = "+1",
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> {
                val upcoming = s.scheduledToday.filter {
                    it.id !in s.completedIds && (it.reminderTimeMinutes != null || it.startTimeMinutes != null)
                }.sortedBy { it.reminderTimeMinutes ?: it.startTimeMinutes ?: Int.MAX_VALUE }.take(3)
                GlanceWidgetHeader("Upcoming", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (hideDetails) {
                    Text(
                        text = "${upcoming.size} upcoming reminder(s)",
                        style = TextStyle(color = palette.textPrimary, fontSize = 12.sp)
                    )
                } else if (upcoming.isEmpty()) {
                    Text(
                        text = "All scheduled reminders clear.",
                        style = TextStyle(color = palette.textMuted, fontSize = 12.sp)
                    )
                } else {
                    upcoming.forEach { h ->
                        val min = h.reminderTimeMinutes ?: h.startTimeMinutes ?: 0
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(palette.surface)
                                .cornerRadius(10.dp)
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = h.name,
                                style = TextStyle(color = palette.textPrimary, fontSize = 12.sp),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Text(
                                text = formatTime12Hour(min),
                                style = TextStyle(color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.LUMINA_BEST_TIME -> {
                GlanceWidgetHeader("Peak Window", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = s.bestTimeLabel,
                    style = TextStyle(color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "Optimal execution window · ${s.bestStreak}d streak",
                    style = TextStyle(color = palette.textMuted, fontSize = 11.sp)
                )
            }

            UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> {
                GlanceWidgetHeader("Quick Actions", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(palette.surface)
                            .cornerRadius(12.dp)
                            .padding(vertical = 8.dp)
                            .clickable(actionStartActivity(focusIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Focus",
                            style = TextStyle(color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(palette.surface)
                            .cornerRadius(12.dp)
                            .padding(vertical = 8.dp)
                            .clickable(actionStartActivity(openIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tasks",
                            style = TextStyle(color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    val waterId = s.waterTrackerId
                    if (waterId != null) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(palette.accent)
                                .cornerRadius(12.dp)
                                .padding(vertical = 8.dp)
                                .clickable(actionRunCallback<LogHydrationWidgetAction>(actionParametersOf(KEY_TRACKER_ID to waterId))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+Water",
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> {
                GlanceWidgetHeader("Monthly Consistency", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    GlanceMetricTile("${s.consistency30Pct}%", "30D RATE", palette, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    GlanceMetricTile("${s.bestStreak}d", "STREAK", palette, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    GlanceMetricTile("${s.totalCompletedAllTime}", "TOTAL", palette, GlanceModifier.defaultWeight())
                }
            }

            UniversalWidgetKind.CLASSIC_TODAY_INTENTION -> {
                val intention = s.prefs.todayIntention.takeIf {
                    it.isNotBlank() && s.prefs.todayIntentionDateIso == s.todayIso
                } ?: "Less intention. More execution."
                GlanceWidgetHeader("Today's Intention", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = if (hideDetails) "Daily intention set" else intention,
                    style = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    maxLines = 2
                )
            }

            UniversalWidgetKind.GOALS_PROGRESS -> {
                val doneTasks = s.todayTasks.count { it.isCompleted }
                GlanceWidgetHeader("Goals & Tasks", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    GlanceMetricTile("${s.completionPct}%", "HABITS", palette, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    GlanceMetricTile("$doneTasks/${s.todayTasks.size}", "TASKS", palette, GlanceModifier.defaultWeight())
                }
            }

            UniversalWidgetKind.JOURNAL_REFLECTION -> {
                val latestEntry = s.todayJournals.firstOrNull()
                GlanceWidgetHeader("Journal Reflection", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = when {
                        hideDetails -> "${s.todayJournals.size} reflection(s) logged today"
                        latestEntry != null && latestEntry.content.isNotBlank() -> latestEntry.content.trim()
                        else -> "Capture a quick reflection for today."
                    },
                    style = TextStyle(color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    maxLines = 2
                )
            }

            UniversalWidgetKind.STREAK_REWARDS_BADGE -> {
                GlanceWidgetHeader("Streaks & Rewards", palette.editionTag, palette, openIntent)
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    GlanceMetricTile("${s.bestStreak}d", "STREAK", palette, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    GlanceMetricTile("${s.totalCompletedAllTime}", "COMPLETED", palette, GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@Composable
private fun GlanceMetricTile(
    value: String,
    label: String,
    palette: GlanceWidgetPalette,
    modifier: GlanceModifier
) {
    Column(
        modifier = modifier
            .background(palette.surface)
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Text(
            text = label,
            style = TextStyle(color = palette.textMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

open class ThemedGalleryGlanceWidget(
    private val defaultKind: UniversalWidgetKind,
    private val defaultThemeKey: String = LauncherWidgetBindingStore.THEME_ORIGIN
) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val binding = resolveWidgetBindingForGlance(context, id)
        val kind = binding?.kind ?: defaultKind
        val themeKey = binding?.themeKey ?: defaultThemeKey
        val edition = LauncherWidgetBindingStore.resolveEditionForBinding(themeKey, kind, prefs)
        val palette = resolveGlancePalette(context, prefs, editionOverride = edition)
        val snapshot = loadUniversalGlanceSnapshot(context, prefs)
        provideContent {
            UniversalGlanceWidgetContent(
                kind = kind,
                palette = palette,
                s = snapshot,
                context = context
            )
        }
    }
}

abstract class BaseGalleryWidgetReceiver(
    private val widget: GlanceAppWidget
) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = widget

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        LauncherWidgetBindingStore.removeBindings(context, appWidgetIds)
    }
}

class AuraGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.AURA_EXECUTION_SCORE)
class AuraGalleryWidgetReceiver : BaseGalleryWidgetReceiver(AuraGalleryWidget())

class MochiGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.MOCHI_CONSISTENCY_RING)
class MochiGalleryWidgetReceiver : BaseGalleryWidgetReceiver(MochiGalleryWidget())

class VertexGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.VERTEX_EXECUTION_SCORE)
class VertexGalleryWidgetReceiver : BaseGalleryWidgetReceiver(VertexGalleryWidget())

class NeonGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.NEON_PROGRESS_BENTO)
class NeonGalleryWidgetReceiver : BaseGalleryWidgetReceiver(NeonGalleryWidget())

class LuminaGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.LUMINA_SUNRISE_RING)
class LuminaGalleryWidgetReceiver : BaseGalleryWidgetReceiver(LuminaGalleryWidget())

class ClassicGalleryWidget : ThemedGalleryGlanceWidget(UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY)
class ClassicGalleryWidgetReceiver : BaseGalleryWidgetReceiver(ClassicGalleryWidget())

class HabitChecklistWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val binding = resolveWidgetBindingForGlance(context, id)
        if (binding != null) {
            val edition = LauncherWidgetBindingStore.resolveEditionForBinding(binding.themeKey, binding.kind, prefs)
            val palette = resolveGlancePalette(context, prefs, editionOverride = edition)
            val snapshot = loadUniversalGlanceSnapshot(context, prefs)
            provideContent {
                UniversalGlanceWidgetContent(binding.kind, palette, snapshot, context)
            }
            return
        }
        val db = ExecutingDatabase.getInstance(context)
        val palette = resolveGlancePalette(context, prefs)
        val today = LocalDate.now()
        val todayIso = today.toString()
        val logsByHabit = db.habitLogDao().getLogsForDate(todayIso).associateBy { it.habitId }
        val habits = HabitScheduleEngine.habitsForDate(db.habitDao().getAllHabits(), logsByHabit, today)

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
            .cornerRadius(palette.cornerRadiusDp.dp)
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
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        LauncherWidgetBindingStore.removeBindings(context, appWidgetIds)
    }
}

class DailyProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val binding = resolveWidgetBindingForGlance(context, id)
        if (binding != null) {
            val edition = LauncherWidgetBindingStore.resolveEditionForBinding(binding.themeKey, binding.kind, prefs)
            val palette = resolveGlancePalette(context, prefs, editionOverride = edition)
            val snapshot = loadUniversalGlanceSnapshot(context, prefs)
            provideContent {
                UniversalGlanceWidgetContent(binding.kind, palette, snapshot, context)
            }
            return
        }
        val db = ExecutingDatabase.getInstance(context)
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
                    .cornerRadius(palette.cornerRadiusDp.dp)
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
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        LauncherWidgetBindingStore.removeBindings(context, appWidgetIds)
    }
}

class TopPrioritiesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val binding = resolveWidgetBindingForGlance(context, id)
        if (binding != null) {
            val edition = LauncherWidgetBindingStore.resolveEditionForBinding(binding.themeKey, binding.kind, prefs)
            val palette = resolveGlancePalette(context, prefs, editionOverride = edition)
            val snapshot = loadUniversalGlanceSnapshot(context, prefs)
            provideContent {
                UniversalGlanceWidgetContent(binding.kind, palette, snapshot, context)
            }
            return
        }
        val db = ExecutingDatabase.getInstance(context)
        val palette = resolveGlancePalette(context, prefs)
        val today = LocalDate.now()
        val todayIso = today.toString()
        val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
        val todayLogsMap = db.habitLogDao().getLogsForDate(todayIso).associateBy { it.habitId }
        val activeHabits = HabitScheduleEngine.habitsForDate(db.habitDao().getAllHabits(), todayLogsMap, today)
        val completedIds = todayLogsMap
            .filterValues { it.state == HabitDayState.COMPLETED }
            .keys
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
                    .cornerRadius(palette.cornerRadiusDp.dp)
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
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        LauncherWidgetBindingStore.removeBindings(context, appWidgetIds)
    }
}

class QuickFocusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val binding = resolveWidgetBindingForGlance(context, id)
        if (binding != null) {
            val edition = LauncherWidgetBindingStore.resolveEditionForBinding(binding.themeKey, binding.kind, prefs)
            val palette = resolveGlancePalette(context, prefs, editionOverride = edition)
            val snapshot = loadUniversalGlanceSnapshot(context, prefs)
            provideContent {
                UniversalGlanceWidgetContent(binding.kind, palette, snapshot, context)
            }
            return
        }
        val palette = resolveGlancePalette(context, prefs)
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("navigate_to", "focus")
        }
        provideContent {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .cornerRadius(palette.cornerRadiusDp.dp)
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
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        LauncherWidgetBindingStore.removeBindings(context, appWidgetIds)
    }
}
