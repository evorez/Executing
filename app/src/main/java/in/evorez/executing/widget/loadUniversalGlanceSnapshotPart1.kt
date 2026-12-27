package `in`.evorez.executing.widget

import `in`.evorez.executing.domain.time.DateLabels
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.size
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object WidgetRefresher {
    private val receiverClasses: List<Class<out GlanceAppWidgetReceiver>> = listOf(
        HabitChecklistWidgetReceiver::class.java,
        DailyProgressWidgetReceiver::class.java,
        TopPrioritiesWidgetReceiver::class.java,
        QuickFocusWidgetReceiver::class.java,
        QuickInboxWidgetReceiver::class.java,
        AuraGalleryWidgetReceiver::class.java,
        MochiGalleryWidgetReceiver::class.java,
        VertexGalleryWidgetReceiver::class.java,
        NeonGalleryWidgetReceiver::class.java,
        LuminaGalleryWidgetReceiver::class.java,
        ClassicGalleryWidgetReceiver::class.java
    )

    private fun widgetForProviderClassName(className: String?): GlanceAppWidget? = when (className) {
        HabitChecklistWidgetReceiver::class.java.name -> HabitChecklistWidget()
        DailyProgressWidgetReceiver::class.java.name -> DailyProgressWidget()
        TopPrioritiesWidgetReceiver::class.java.name -> TopPrioritiesWidget()
        QuickFocusWidgetReceiver::class.java.name -> QuickFocusWidget()
        QuickInboxWidgetReceiver::class.java.name -> QuickInboxWidget()
        AuraGalleryWidgetReceiver::class.java.name -> AuraGalleryWidget()
        MochiGalleryWidgetReceiver::class.java.name -> MochiGalleryWidget()
        VertexGalleryWidgetReceiver::class.java.name -> VertexGalleryWidget()
        NeonGalleryWidgetReceiver::class.java.name -> NeonGalleryWidget()
        LuminaGalleryWidgetReceiver::class.java.name -> LuminaGalleryWidget()
        ClassicGalleryWidgetReceiver::class.java.name -> ClassicGalleryWidget()
        else -> null
    }

    private fun defaultKindForProviderClassName(className: String?): UniversalWidgetKind = when (className) {
        HabitChecklistWidgetReceiver::class.java.name -> UniversalWidgetKind.MOCHI_TOP_PRIORITIES
        DailyProgressWidgetReceiver::class.java.name -> UniversalWidgetKind.MOCHI_CONSISTENCY_RING
        TopPrioritiesWidgetReceiver::class.java.name -> UniversalWidgetKind.AURA_TOP_PRIORITIES
        QuickFocusWidgetReceiver::class.java.name -> UniversalWidgetKind.AURA_FOCUS_DISCIPLINE
        AuraGalleryWidgetReceiver::class.java.name -> UniversalWidgetKind.AURA_EXECUTION_SCORE
        MochiGalleryWidgetReceiver::class.java.name -> UniversalWidgetKind.MOCHI_CONSISTENCY_RING
        VertexGalleryWidgetReceiver::class.java.name -> UniversalWidgetKind.VERTEX_EXECUTION_SCORE
        NeonGalleryWidgetReceiver::class.java.name -> UniversalWidgetKind.NEON_PROGRESS_BENTO
        LuminaGalleryWidgetReceiver::class.java.name -> UniversalWidgetKind.LUMINA_SUNRISE_RING
        ClassicGalleryWidgetReceiver::class.java.name -> UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY
        else -> UniversalWidgetKind.MOCHI_CONSISTENCY_RING
    }

    private fun collectInstalledKindsByProvider(context: Context): Map<String, Set<UniversalWidgetKind>> {
        val manager = AppWidgetManager.getInstance(context)
        val result = LinkedHashMap<String, Set<UniversalWidgetKind>>()
        for (receiverClass in receiverClasses) {
            val ids = runCatching {
                manager.getAppWidgetIds(ComponentName(context, receiverClass))
            }.getOrNull() ?: continue
            if (ids.isEmpty()) continue
            val providerName = receiverClass.name
            val fallbackKind = defaultKindForProviderClassName(providerName)
            val kinds = ids.map { id ->
                LauncherWidgetBindingStore.getConfig(context, id)?.kind ?: fallbackKind
            }.toSet()
            result[providerName] = kinds
        }
        return result
    }

    suspend fun refreshAppWidget(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        runCatching {
            val providerClass = AppWidgetManager.getInstance(appContext)
                .getAppWidgetInfo(appWidgetId)
                ?.provider
                ?.className
            val widget = widgetForProviderClassName(providerClass)
            val glanceId = runCatching {
                GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
            }.getOrNull()
            when {
                widget != null && glanceId != null -> widget.update(appContext, glanceId)
                widget != null -> widget.updateAll(appContext)
                else -> refreshAll(appContext)
            }
        }
    }

    suspend fun refreshForDomains(context: Context, domains: Set<WidgetRefreshDomain>) {
        if (domains.isEmpty()) return
        val appContext = context.applicationContext
        runCatching {
            LauncherWidgetBindingStore.pruneDeletedConfigs(appContext)
            val installedByProvider = collectInstalledKindsByProvider(appContext)
            if (installedByProvider.isEmpty()) return@runCatching

            val targetProviders = PlatformRefreshPolicy.targetProvidersForDomains(
                domains = domains,
                installedWidgetKindsByProvider = installedByProvider
            )
            if (targetProviders.isEmpty()) return@runCatching

            val manager = AppWidgetManager.getInstance(appContext)
            val glanceManager = GlanceAppWidgetManager(appContext)
            for (providerName in targetProviders) {
                val widget = widgetForProviderClassName(providerName) ?: continue
                if (providerName in PlatformRefreshPolicy.ALL_GALLERY_PROVIDERS &&
                    WidgetRefreshDomain.FULL !in domains &&
                    WidgetRefreshDomain.APPEARANCE !in domains
                ) {
                    val receiverClass = receiverClasses.firstOrNull { it.name == providerName }
                    val ids = receiverClass?.let {
                        runCatching { manager.getAppWidgetIds(ComponentName(appContext, it)) }.getOrNull()
                    }
                    if (ids != null) {
                        val fallbackKind = defaultKindForProviderClassName(providerName)
                        var updatedAnyIndividually = false
                        for (appWidgetId in ids) {
                            val kind = LauncherWidgetBindingStore.getConfig(appContext, appWidgetId)?.kind ?: fallbackKind
                            if (domains.any { PlatformRefreshPolicy.kindDependsOnDomain(kind, it) }) {
                                val gId = runCatching { glanceManager.getGlanceIdBy(appWidgetId) }.getOrNull()
                                if (gId != null) {
                                    widget.update(appContext, gId)
                                    updatedAnyIndividually = true
                                }
                            }
                        }
                        if (updatedAnyIndividually) continue
                    }
                }
                widget.updateAll(appContext)
            }
        }
    }

    suspend fun refreshAll(context: Context) {
        refreshForDomains(context, setOf(WidgetRefreshDomain.FULL))
    }
}

object WidgetRefreshScheduler {
    private const val MIDNIGHT_WORK_NAME = "executing_widget_midnight_refresh"
    private const val IMMEDIATE_WORK_NAME = "executing_widget_immediate_refresh"

    /**
     * Sprint 1 (Option B): repaint every widget in the current (possibly locked) workspace state.
     * Handed to WorkManager because the workspace transition itself restarts the process.
     */
    fun requestImmediateRefresh(context: Context) {
        val request = OneTimeWorkRequestBuilder<MidnightWidgetRefreshWorker>().build()
        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun scheduleNextMidnightRefresh(context: Context, forceReplace: Boolean = false) {
        val now = LocalDateTime.now()
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay().plusSeconds(15)
        val delayMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(60_000L)
        val request = OneTimeWorkRequestBuilder<MidnightWidgetRefreshWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                MIDNIGHT_WORK_NAME,
                if (forceReplace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}

class MidnightWidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        WidgetRefresher.refreshAll(applicationContext)
        WidgetRefreshScheduler.scheduleNextMidnightRefresh(applicationContext, forceReplace = true)
        return Result.success()
    }
}

internal object WidgetMutationGuard {
    val mutex = Mutex()
    private val lastTapMs = ConcurrentHashMap<String, Long>()

    fun allowTap(key: String, windowMs: Long = 450L): Boolean {
        val now = System.currentTimeMillis()
        val prev = lastTapMs[key]
        if (prev != null && now - prev < windowMs) return false
        lastTapMs[key] = now
        return true
    }
}

internal val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")
internal val KEY_TASK_ID = ActionParameters.Key<Long>("task_id")
internal val KEY_TRACKER_ID = ActionParameters.Key<Long>("tracker_id")
internal val KEY_TRACKER_DELTA = ActionParameters.Key<Double>("tracker_delta")
internal val KEY_FOCUS_OP = ActionParameters.Key<String>("focus_op")

internal suspend fun requireUnlockedForWidgetMutation(
    context: Context,
    prefs: PreferencesRepository,
    fallbackRoute: String
): Boolean {
    val snapshot = prefs.getSnapshot()
    if (!snapshot.appLockEnabled || AppLockManager.isUnlocked.value) {
        return true
    }
    runCatching {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", fallbackRoute)
        }
        context.startActivity(intent)
    }
    return false
}

internal fun blockReasonFeedback(reason: HabitScheduleEngine.CompletionDateBlockReason): String = when (reason) {
    HabitScheduleEngine.CompletionDateBlockReason.ALLOWED -> ""
    HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE -> "Future dates cannot be logged yet."
    HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY -> "Only today and yesterday can be updated from widgets."
    HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED -> "Clock change detected; open app to verify date."
    HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT -> "Invalid task date."
}

internal fun showWidgetFeedbackToast(context: Context, message: String) {
    if (message.isBlank()) return
    runCatching {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }
}

class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        if (!WidgetMutationGuard.allowTap("habit_$habitId")) return
        WidgetMutationGuard.mutex.withLock {
            val db = ExecutingDatabase.getInstance(context)
            val prefs = PreferencesRepository(context)
            if (!requireUnlockedForWidgetMutation(context, prefs, "tasks")) return@withLock
            val snapshot = prefs.getSnapshot()
            val highest = snapshot.streakHighestObservedDateIso
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val habit = db.habitDao().getHabit(habitId) ?: return@withLock
            if (habit.isArchived) return@withLock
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
                val latestLog = db.habitLogDao().getLog(habitId, todayIso)
                val completedNow = latestLog?.state == HabitDayState.COMPLETED
                `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.onHabitChangedExternally(
                    context = context,
                    db = db,
                    prefs = prefs,
                    habitId = habitId,
                    dateIso = todayIso,
                    completedNow = completedNow
                )
                if (habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE) {
                    ReminderScheduler.rescheduleHabitReminder(context, habitId)
                }
            } else {
                showWidgetFeedbackToast(context, blockReasonFeedback(outcome.blockReason))
            }
            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.HABITS))
        }
    }
}

class IncrementHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        // Micro-guard (50ms) suppresses duplicate system delivery without dropping intentional rapid user taps
        if (!WidgetMutationGuard.allowTap("habit_inc_$habitId", 50L)) return
        WidgetMutationGuard.mutex.withLock {
            val db = ExecutingDatabase.getInstance(context)
            val prefs = PreferencesRepository(context)
            if (!requireUnlockedForWidgetMutation(context, prefs, "tasks")) return@withLock
            val snapshot = prefs.getSnapshot()
            val highest = snapshot.streakHighestObservedDateIso
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val habit = db.habitDao().getHabit(habitId) ?: return@withLock
            if (habit.isArchived) return@withLock
            val repo = ExecutingRepository(db)
            val todayIso = LocalDate.now().toString()
            val outcome = repo.incrementHabitValueGuarded(
                habitId = habitId,
                dateIso = todayIso,
                delta = 1.0,
                highestObservedDate = highest,
                waterCupSizeMl = snapshot.waterCupSizeMl
            )
            if (outcome.applied) {
                prefs.recordObservedDateIfHigher(todayIso)
                val latestLog = db.habitLogDao().getLog(habitId, todayIso)
                val completedNow = latestLog?.state == HabitDayState.COMPLETED
                `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.onHabitChangedExternally(
                    context = context,
                    db = db,
                    prefs = prefs,
                    habitId = habitId,
                    dateIso = todayIso,
                    completedNow = completedNow
                )
                if (habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE) {
                    ReminderScheduler.rescheduleHabitReminder(context, habitId)
                }
            } else {
                showWidgetFeedbackToast(context, blockReasonFeedback(outcome.blockReason))
            }
            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.HABITS))
        }
    }
}

class ToggleTaskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[KEY_TASK_ID] ?: return
        if (!WidgetMutationGuard.allowTap("task_$taskId")) return
        WidgetMutationGuard.mutex.withLock {
            val db = ExecutingDatabase.getInstance(context)
            val prefs = PreferencesRepository(context)
            if (!requireUnlockedForWidgetMutation(context, prefs, "tasks")) return@withLock
            val snapshot = prefs.getSnapshot()
            val highest = snapshot.streakHighestObservedDateIso
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val task = db.taskDao().getTask(taskId) ?: return@withLock
            val outcome = ExecutingRepository(db).toggleTaskGuarded(task, highest)
            if (outcome.allowed) {
                if (!task.isCompleted) {
                    val skipKey = "${task.id}|${task.dateIso}"
                    if (skipKey in snapshot.skippedTaskKeys) {
                        prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                    }
                }
                prefs.recordObservedDateIfHigher(task.dateIso)
            } else {
                showWidgetFeedbackToast(context, blockReasonFeedback(outcome.reason))
            }
            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.TASKS))
        }
    }
}

class LogHydrationWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val trackerId = parameters[KEY_TRACKER_ID] ?: return
        // Preserve rapid intentional +Cup taps; only filter <50ms duplicate callback delivery
        if (!WidgetMutationGuard.allowTap("water_$trackerId", 50L)) return
        WidgetMutationGuard.mutex.withLock {
            val db = ExecutingDatabase.getInstance(context)
            val prefs = PreferencesRepository(context)
            if (!requireUnlockedForWidgetMutation(context, prefs, "trackers/water")) return@withLock
            val snapshot = prefs.getSnapshot()
            val highest = snapshot.streakHighestObservedDateIso
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val tracker = db.personalTrackerDao().getTracker(trackerId) ?: return@withLock
            val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(tracker, snapshot.waterCupSizeMl)
            val todayIso = LocalDate.now().toString()
            val outcome = ExecutingRepository(db).incrementTrackerValueWithLinkedHabits(
                trackerId = trackerId,
                dateIso = todayIso,
                delta = delta,
                clampToScale = true,
                highestObservedDate = highest,
                waterCupSizeMl = snapshot.waterCupSizeMl
            )
            if (outcome.applied) {
                prefs.recordObservedDateIfHigher(todayIso)
            } else {
                showWidgetFeedbackToast(context, blockReasonFeedback(outcome.blockReason))
            }
            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.TRACKERS))
        }
    }
}

class LogTrackerStepWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val trackerId = parameters[KEY_TRACKER_ID] ?: return
        val delta = parameters[KEY_TRACKER_DELTA] ?: 1.0
        if (!WidgetMutationGuard.allowTap("tracker_step_$trackerId", 50L)) return
        WidgetMutationGuard.mutex.withLock {
            val db = ExecutingDatabase.getInstance(context)
            val prefs = PreferencesRepository(context)
            if (!requireUnlockedForWidgetMutation(context, prefs, "trackers")) return@withLock
            val snapshot = prefs.getSnapshot()
            val highest = snapshot.streakHighestObservedDateIso
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val tracker = db.personalTrackerDao().getTracker(trackerId) ?: return@withLock
            if (!tracker.isEnabled) return@withLock
            val todayIso = LocalDate.now().toString()
            val outcome = ExecutingRepository(db).incrementTrackerValueWithLinkedHabits(
                trackerId = trackerId,
                dateIso = todayIso,
                delta = delta,
                clampToScale = true,
                highestObservedDate = highest,
                waterCupSizeMl = snapshot.waterCupSizeMl
            )
            if (outcome.applied) {
                prefs.recordObservedDateIfHigher(todayIso)
            } else {
                showWidgetFeedbackToast(context, blockReasonFeedback(outcome.blockReason))
            }
            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.TRACKERS))
        }
    }
}

class FocusControlWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val op = parameters[KEY_FOCUS_OP] ?: "TOGGLE"
        if (!WidgetMutationGuard.allowTap("focus_$op", 450L)) return
        WidgetMutationGuard.mutex.withLock {
            val prefs = PreferencesRepository(context)
            if (!requireUnlockedForWidgetMutation(context, prefs, "focus")) return@withLock
            val cur = prefs.getSnapshot()
            val isTogglePause = op == "PAUSE" || (op == "TOGGLE" && cur.activeFocusRunning)
            if (isTogglePause) {
                `in`.evorez.executing.platform.focus.FocusSessionCoordinator.pause(context)
            } else if (op == "RESET") {
                `in`.evorez.executing.platform.focus.FocusSessionCoordinator.finalizeSession(
                    context = context,
                    completed = false,
                    updateLinkedHabit = true,
                    completeLinkedTask = false,
                    emitCompletionAlert = false,
                    cancelScheduledAutoContinue = true
                )
            } else {
                val planned = cur.activeFocusPlannedSeconds.takeIf { it > 0 } ?: (25 * 60)
                val mode = runCatching { FocusModeType.valueOf(cur.activeFocusMode) }
                    .getOrDefault(FocusModeType.POMODORO)
                val phase = runCatching { FocusSessionPhase.valueOf(cur.activeFocusPhase) }
                    .getOrDefault(FocusSessionPhase.WORK)
                `in`.evorez.executing.platform.focus.FocusSessionCoordinator.startOrResume(
                    context = context,
                    mode = mode,
                    phase = phase,
                    plannedSeconds = planned,
                    linkedHabitId = cur.activeFocusLinkedHabitId.takeIf { it > 0L },
                    linkedTaskId = cur.activeFocusLinkedTaskId.takeIf { it > 0L },
                    linkedGoalId = cur.activeFocusLinkedGoalId.takeIf { it > 0L },
                    linkedBlockId = cur.activeFocusLinkedBlockId.takeIf { it > 0L },
                    label = cur.activeFocusLabel.ifBlank { "Deep Focus" }
                )
            }
            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.FOCUS))
        }
    }
}

internal data class UniversalGlanceSnapshot(
    val prefs: AppSettings,
    val today: LocalDate,
    val todayIso: String,
    val scheduledToday: List<HabitEntity>,
    val activeHabits: List<HabitEntity>,
    val completedIds: Set<Long>,
    val skippedHabitIds: Set<Long> = emptySet(),
    val skippedTaskKeys: Set<String> = emptySet(),
    val logsByHabitToday: Map<Long, Double>,
    val allLogsByDate: Map<String, Map<Long, HabitLogEntity>>,
    val todayTasks: List<TaskEntity>,
    val todayBlocks: List<PlannerBlockEntity>,
    val allGoals: List<GoalEntity>,
    val milestonesByGoal: Map<Long, List<MilestoneEntity>>,
    val todayJournals: List<JournalEntryEntity>,
    val trackersByKey: Map<String, PersonalTrackerEntity>,
    val trackerValuesToday: Map<Long, Double>,
    val todayMood: Int?,
    val hydrationCount: Int,
    val hydrationTarget: Int,
    val waterTrackerId: Long?,
    val executionScore: Int,
    val scoreDelta: Int,
    val completionPct: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val consistency30Pct: Int,
    val weekDayLabels: List<String>,
    val weekDayFractions: List<Float>,
    val weekTodayIndex: Int,
    val weeklyRatePct: Int,
    val totalCompletedAllTime: Int,
    val bestTimeLabel: String,
    val rankingState: DisciplineRankingState
)

internal suspend fun loadUniversalGlanceSnapshot(
    context: Context,
    prefs: AppSettings,
    kind: UniversalWidgetKind = UniversalWidgetKind.AURA_EXECUTION_SCORE
): UniversalGlanceSnapshot = coroutineScope {
    val today = LocalDate.now()
    val todayIso = today.toString()

    // Pure focus widget needs zero Room queries or AES decryption
    // Pure focus widget needs zero Room queries or AES decryption.
    // Sprint 1 (Option B): while signed out no workspace is bound, so every widget takes this same
    // empty/locked snapshot path and never opens an account database.
    if (kind == UniversalWidgetKind.MOCHI_QUICK_FOCUS || !SessionWorkspaceBinder.isBound(context)) {
        return@coroutineScope UniversalGlanceSnapshot(
            prefs = prefs,
            today = today,
            todayIso = todayIso,
            scheduledToday = emptyList(),
            activeHabits = emptyList(),
            completedIds = emptySet(),
            logsByHabitToday = emptyMap(),
            allLogsByDate = emptyMap(),
            todayTasks = emptyList(),
            todayBlocks = emptyList(),
            allGoals = emptyList(),
            milestonesByGoal = emptyMap(),
            todayJournals = emptyList(),
            trackersByKey = emptyMap(),
            trackerValuesToday = emptyMap(),
            todayMood = null,
            hydrationCount = 0,
            hydrationTarget = 8,
            waterTrackerId = null,
            executionScore = 0,
            scoreDelta = 0,
            completionPct = 0,
            currentStreak = 0,
            bestStreak = 0,
            consistency30Pct = 0,
            weekDayLabels = emptyList(),
            weekDayFractions = emptyList(),
            weekTodayIndex = 0,
            weeklyRatePct = 0,
            totalCompletedAllTime = 0,
            bestTimeLabel = "Building",
            rankingState = DisciplineRankingState()
        )
    }

    val db = ExecutingDatabase.getInstance(context)
    val fieldProtector = SelectiveFieldProtector()
    val needsRanking = kind == UniversalWidgetKind.STREAK_REWARDS_BADGE

    val habitsDeferred = async { db.habitDao().getAllHabits().map(fieldProtector::unprotectHabit) }
    val logsDeferred = async { db.habitLogDao().getAllLogs().map(fieldProtector::unprotectHabitLog) }
    val tasksDeferred = async {
        if (needsRanking) {
            db.taskDao().getAllTasks().map(fieldProtector::unprotectTask)
        } else {
            db.taskDao().getTasksForDate(todayIso).map(fieldProtector::unprotectTask)
        }
    }
    val blocksDeferred = async { db.plannerBlockDao().getBlocksForDate(todayIso).map(fieldProtector::unprotectPlannerBlock) }
    val goalsDeferred = async { db.goalDao().getAllGoals().filter { !it.isArchived }.map(fieldProtector::unprotectGoal) }
    val milestonesDeferred = async { db.goalDao().getAllMilestones().groupBy { it.goalId } }
    val journalsTodayDeferred = async { db.journalDao().getEntriesForDate(todayIso).map(fieldProtector::unprotectJournalEntry) }
    val trackersDeferred = async { db.personalTrackerDao().getAllTrackers() }
    val trackerLogsTodayDeferred = async { db.personalTrackerDao().getLogsForDate(todayIso).map(fieldProtector::unprotectTrackerLog) }
    val focusDeferred = async { db.focusSessionDao().getAllSessions() }

    val allHabits = habitsDeferred.await()
    val activeHabits = allHabits.filter { !it.isArchived }
    val allLogs = logsDeferred.await()
    val queriedTasks = tasksDeferred.await()
    val allTasksToday = if (needsRanking) queriedTasks.filter { it.dateIso == todayIso } else queriedTasks
    val todayBlocks = blocksDeferred.await()
    val allGoals = goalsDeferred.await()
    val allMilestones = milestonesDeferred.await()
    val todayJournals = journalsTodayDeferred.await()
    val trackers = trackersDeferred.await()
    val todayTrackerLogEntities = trackerLogsTodayDeferred.await()
    val focusSessions = focusDeferred.await()

    val logsByDate = allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    val todayLogsMap = logsByDate[todayIso].orEmpty()
    val scheduledToday = HabitScheduleEngine.habitsForDate(allHabits, todayLogsMap, today)
    val completedIds = scheduledToday.filter {
        HabitScheduleEngine.resolveDayState(it, today, todayLogsMap[it.id], today) == HabitDayState.COMPLETED
    }.map { it.id }.toSet()
    val skippedHabitIds = scheduledToday.filter {
        HabitScheduleEngine.resolveDayState(it, today, todayLogsMap[it.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
    }.map { it.id }.toSet()
    val completionPct = if (scheduledToday.isEmpty()) 0 else ((completedIds.size * 100f) / scheduledToday.size).roundToInt()

    val logsByHabit = allLogs.groupBy { it.habitId }
    val currentStreak = activeHabits.maxOfOrNull {
        StreakCalculator.calculate(it, logsByHabit[it.id].orEmpty(), today, prefs).currentStreak
    } ?: 0
    val bestStreak = activeHabits.maxOfOrNull {
        StreakCalculator.calculate(it, logsByHabit[it.id].orEmpty(), today, prefs).longestStreak
    } ?: currentStreak
    val consistency30Pct = ExecutionStatsCalculator.summarizeRange(
        allHabits, allLogs, today.minusDays(29), today, today
    ).ratePercent ?: 0

    val executionScore = ExecutionScoreCalculator.calculateForDate(
        date = today,
        habits = allHabits,
        logsForDate = todayLogsMap.values.toList(),
        tasksForDate = allTasksToday,
        journalEntriesForDate = todayJournals,
        trackerLogsForDate = todayTrackerLogEntities,
        weights = prefs.scoreWeights,
        today = today
    ).totalScore ?: completionPct

    val weekStart = today.with(TemporalAdjusters.previousOrSame(prefs.resolvedFirstDayOfWeek()))
    val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
    val weekDayLabels = weekDays.map { DateLabels.weekdayNarrow(it.dayOfWeek) }
    val weekTodayIndex = weekDays.indexOf(today).coerceIn(0, 6)
    val weekDayFractions = weekDays.map { d ->
        if (d.isAfter(today)) {
            0f
        } else {
            val dLogs = logsByDate[d.toString()].orEmpty()
            val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (sched.isEmpty()) 0f
            else sched.count {
                HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
            }.toFloat() / sched.size.toFloat()
        }
    }
    val thisWeekRate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(6), today, today).ratePercent ?: 0
    val prevWeekRate = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, today.minusDays(13), today.minusDays(7), today).ratePercent ?: 0

    val trackersByKey = trackers.associateBy { it.key.lowercase() }
    val todayTrackerLogs = todayTrackerLogEntities.associate { it.trackerId to it.value }

    val waterTracker = trackers.firstOrNull {
        it.key == "water" || it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
    }
    val hydrationRaw = waterTracker?.let { todayTrackerLogs[it.id] } ?: 0.0
    val hydrationCount = if (waterTracker == null) 0 else {
        LinkedTrackerEngine.convertValue(hydrationRaw, waterTracker.unit, "cup", prefs.waterCupSizeMl).roundToInt()
    }
    val hydrationTarget = if (waterTracker == null) 8 else {
        val targetInUnit = waterTracker.dailyTarget ?: 2.5
        LinkedTrackerEngine.convertValue(targetInUnit, waterTracker.unit, "cup", prefs.waterCupSizeMl)
            .roundToInt()
            .coerceAtLeast(1)
    }
    val moodTracker = trackersByKey["mood"]
    val todayMood = moodTracker?.let { m ->
        todayTrackerLogs[m.id]?.roundToInt()?.coerceIn(1, 5)
    }

    val bestTimeLabel = ExecutionStatsCalculator.computeBestTimeWindow(allHabits, allLogs, focusSessions) ?: "Building"
    val rankingState = if (needsRanking) {
        DisciplineRankingEngine.evaluate(
            habits = allHabits,
            logs = allLogs,
            tasks = queriedTasks,
            persistedRawRecords = prefs.rankUnlockRecords,
            today = today,
            nowMillis = System.currentTimeMillis()
        ).state
    } else {
        DisciplineRankingState()
    }

    UniversalGlanceSnapshot(
        prefs = prefs,
        today = today,
        todayIso = todayIso,
        scheduledToday = scheduledToday,
        activeHabits = activeHabits,
        completedIds = completedIds,
        skippedHabitIds = skippedHabitIds,
        skippedTaskKeys = prefs.skippedTaskKeys,
        logsByHabitToday = todayLogsMap.mapValues { it.value.recordedValue ?: 0.0 },
        allLogsByDate = logsByDate,
        todayTasks = allTasksToday,
        todayBlocks = todayBlocks,
        allGoals = allGoals,
        milestonesByGoal = allMilestones,
        todayJournals = todayJournals,
        trackersByKey = trackersByKey,
        trackerValuesToday = todayTrackerLogs,
        todayMood = todayMood,
        hydrationCount = hydrationCount,
        hydrationTarget = hydrationTarget,
        waterTrackerId = waterTracker?.id,
        executionScore = executionScore,
        scoreDelta = thisWeekRate - prevWeekRate,
        completionPct = completionPct,
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        consistency30Pct = consistency30Pct,
        weekDayLabels = weekDayLabels,
        weekDayFractions = weekDayFractions,
        weekTodayIndex = weekTodayIndex,
        weeklyRatePct = thisWeekRate,
        totalCompletedAllTime = allLogs.count { it.state == HabitDayState.COMPLETED },
        bestTimeLabel = bestTimeLabel,
        rankingState = rankingState
    )
}

internal suspend fun resolveWidgetConfigForGlance(
    context: Context,
    glanceId: GlanceId,
    defaultConfig: LauncherWidgetConfig
): LauncherWidgetConfig {
    val appWidgetId = runCatching {
        GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
    }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return defaultConfig
    return LauncherWidgetBindingStore.getConfig(context, appWidgetId)
        ?: LauncherWidgetBindingStore.consumePendingConfigPinIfRecent(context, appWidgetId)
        ?: defaultConfig
}

internal fun deepLinkIntent(context: Context, route: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("navigate_to", route)
    }

@Composable
