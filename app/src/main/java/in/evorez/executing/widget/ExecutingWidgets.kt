package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.time.DateLabels
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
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
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.focus.FocusForegroundService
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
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

private object WidgetMutationGuard {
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

private val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")
private val KEY_TASK_ID = ActionParameters.Key<Long>("task_id")
private val KEY_TRACKER_ID = ActionParameters.Key<Long>("tracker_id")
private val KEY_TRACKER_DELTA = ActionParameters.Key<Double>("tracker_delta")
private val KEY_FOCUS_OP = ActionParameters.Key<String>("focus_op")

private suspend fun requireUnlockedForWidgetMutation(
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

private fun blockReasonFeedback(reason: HabitScheduleEngine.CompletionDateBlockReason): String = when (reason) {
    HabitScheduleEngine.CompletionDateBlockReason.ALLOWED -> ""
    HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE -> "Future dates cannot be logged yet."
    HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY -> "Only today and yesterday can be updated from widgets."
    HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED -> "Clock change detected; open app to verify date."
    HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT -> "Invalid task date."
}

private fun showWidgetFeedbackToast(context: Context, message: String) {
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

private data class UniversalGlanceSnapshot(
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

private suspend fun loadUniversalGlanceSnapshot(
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

private suspend fun resolveWidgetConfigForGlance(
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

private fun deepLinkIntent(context: Context, route: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("navigate_to", route)
    }

@Composable
private fun GlanceWidgetShell(
    palette: LauncherWidgetPalette,
    config: LauncherWidgetConfig,
    sizeTier: LauncherWidgetSizeTier,
    openRoute: String,
    context: Context,
    headerActionText: String? = null,
    headerActionIntent: Intent? = null,
    content: @Composable () -> Unit
) {
    val spec = LauncherWidgetMetadata.specFor(config.kind)
    val openIntent = deepLinkIntent(context, openRoute)
    val centered = spec.supportsAlignment &&
        LauncherWidgetContentAlignment.fromKey(config.contentAlignment) == LauncherWidgetContentAlignment.CENTER
    val contentPad = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 9.dp else 12.dp
    val showTitleRow = config.showTitle && !config.minimalMode && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1

    @Composable
    fun PaddedContent(modifier: GlanceModifier) {
        Column(modifier = modifier.padding(contentPad)) {
            if (showTitleRow) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (palette.edition == AppEdition.VERTEX || palette.edition == AppEdition.NEON) {
                        Box(
                            modifier = GlanceModifier
                                .size(6.dp)
                                .background(ColorProvider(palette.accent))
                                .cornerRadius(3.dp)
                        ) {}
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    Text(
                        text = spec.displayTitle,
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondary),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = if (centered && headerActionText == null) GlanceModifier else GlanceModifier.defaultWeight()
                    )
                    if (headerActionText != null) {
                        Text(
                            text = headerActionText,
                            style = TextStyle(
                                color = ColorProvider(palette.accent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = if (headerActionIntent != null) {
                                GlanceModifier.clickable(actionStartActivity(headerActionIntent))
                            } else {
                                GlanceModifier
                            }
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(5.dp))
            }
            Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                content()
            }
        }
    }

    when {
        // 0% Fully Transparent: no container surface, fill, or border
        palette.isFullyTransparent -> {
            PaddedContent(GlanceModifier.fillMaxSize())
        }
        // Solid (>= 96%) with border: crisp 1dp native Glance border box
        palette.showBorder && palette.backgroundOpacity >= 0.96f -> {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.borderColor))
                    .cornerRadius(palette.cornerRadiusDp.dp)
                    .padding(1.dp)
            ) {
                PaddedContent(
                    GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.bgColor))
                        .cornerRadius((palette.cornerRadiusDp - 1).coerceAtLeast(6).dp)
                )
            }
        }
        // Translucent (1%..95%) with border: aspect-matched bitmap surface+hairline border avoids bleed-through
        palette.showBorder -> {
            val surfaceBmp = LauncherWidgetVisualRenderer.renderTranslucentSurfaceBitmap(palette, sizeTier)
            Box(modifier = GlanceModifier.fillMaxSize()) {
                Image(
                    provider = ImageProvider(surfaceBmp),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                PaddedContent(GlanceModifier.fillMaxSize())
            }
        }
        // Borderless (Solid or Translucent)
        else -> {
            PaddedContent(
                GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.bgColor))
                    .cornerRadius(palette.cornerRadiusDp.dp)
            )
        }
    }
}

/**
 * Clean 10-segment weighted progress bar for Glance (since Glance Row weights work cleanly per-child).
 */
@Composable
private fun GlanceLinearProgress(
    fraction: Float,
    palette: LauncherWidgetPalette,
    heightDp: Int = 6
) {
    val pct = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
    val segCount = 10
    val filledSegs = ((pct + 4) / 10).coerceIn(0, segCount)
    val radius = if (palette.edition == AppEdition.VERTEX) 2.dp else 99.dp
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(ColorProvider(palette.trackBg))
            .cornerRadius(radius),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until segCount) {
            val active = i < filledSegs
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .background(ColorProvider(if (active) palette.accent else palette.trackBg))
            ) {}
        }
    }
}

@Composable
private fun UniversalGlanceWidgetContent(
    config: LauncherWidgetConfig,
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    context: Context
) {
    val spec = LauncherWidgetMetadata.specFor(config.kind)
    val sizeTier = LauncherWidgetSizeTier.resolveFromDpSize(LocalSize.current, spec.supportedSizes)
    val density = LauncherWidgetContentDensity.fromKey(config.contentDensity)
    val isCompact = density == LauncherWidgetContentDensity.COMPACT ||
        (density == LauncherWidgetContentDensity.AUTO && sizeTier == LauncherWidgetSizeTier.COMPACT_2X1)
    val isDetailed = density == LauncherWidgetContentDensity.DETAILED ||
        sizeTier == LauncherWidgetSizeTier.TALL_2X4 ||
        sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4
    val hideDetails = LauncherWidgetPrivacyPolicy.resolveHideDetails(config, s.prefs)
    val showSecondary = config.showSecondaryInfo && !config.minimalMode
    val centered = spec.supportsAlignment &&
        LauncherWidgetContentAlignment.fromKey(config.contentAlignment) == LauncherWidgetContentAlignment.CENTER
    val trackerOpt = LauncherTrackerOption.fromKey(config.selectedTrackerKey)
    val selectedGoalForRoute = s.allGoals.firstOrNull { it.id == config.selectedGoalId } ?: s.allGoals.firstOrNull()

    val defaultRoute = when (config.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_STAT_TRIO,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.LUMINA_BEST_TIME -> "insights/score"

        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
        UniversalWidgetKind.VERTEX_WEEK_STRIP,
        UniversalWidgetKind.NEON_WEEK_MATRIX,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE -> "insights/week"

        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU -> "insights/month"

        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
        UniversalWidgetKind.MOCHI_QUICK_FOCUS -> "focus"

        UniversalWidgetKind.GOALS_PROGRESS ->
            if (selectedGoalForRoute != null) "goal_detail/${selectedGoalForRoute.id}" else "goals"

        UniversalWidgetKind.JOURNAL_REFLECTION -> "journal"
        UniversalWidgetKind.CLASSIC_TODAY_INTENTION -> "daily_debrief"

        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> "calendar/${s.todayIso}"

        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> "trackers/${trackerOpt.key}"
        UniversalWidgetKind.STREAK_REWARDS_BADGE -> "ranks_rewards"
        UniversalWidgetKind.MOCHI_STREAK_FLAME -> "streak_details"

        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
        UniversalWidgetKind.VERTEX_HERO_RING,
        UniversalWidgetKind.NEON_PROGRESS_BENTO,
        UniversalWidgetKind.LUMINA_SUNRISE_RING,
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> "tasks"
    }

    GlanceWidgetShell(
        palette = palette,
        config = config,
        sizeTier = sizeTier,
        openRoute = defaultRoute,
        context = context
    ) {
        when (config.kind) {
            UniversalWidgetKind.AURA_EXECUTION_SCORE,
            UniversalWidgetKind.VERTEX_EXECUTION_SCORE -> GlanceExecutionScoreContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isCompact = isCompact,
                isDetailed = isDetailed && !config.minimalMode,
                showSecondary = showSecondary,
                centered = centered,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.AURA_STAT_TRIO,
            UniversalWidgetKind.NEON_TELEMETRY_STACK -> GlanceStatTrioContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.AURA_TOP_PRIORITIES,
            UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> GlanceChecklistContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                dataSource = LauncherWidgetDataSource.fromKey(config.dataSource),
                hideDetails = hideDetails,
                isDetailed = isDetailed && !config.minimalMode,
                showSecondary = showSecondary,
                context = context
            )

            UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
            UniversalWidgetKind.MOCHI_QUICK_FOCUS -> GlanceFocusContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isCompact = isCompact,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
            UniversalWidgetKind.VERTEX_HERO_RING,
            UniversalWidgetKind.NEON_PROGRESS_BENTO,
            UniversalWidgetKind.LUMINA_SUNRISE_RING,
            UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> GlanceDailyProgressContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isCompact = isCompact,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> GlanceTrackerContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                trackerOption = trackerOpt,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
            UniversalWidgetKind.VERTEX_WEEK_STRIP,
            UniversalWidgetKind.NEON_WEEK_MATRIX,
            UniversalWidgetKind.LUMINA_ENERGY_CURVE -> GlanceWeeklyContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isDetailed = isDetailed && !config.minimalMode,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.MOCHI_STREAK_FLAME -> GlanceStreakContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.STREAK_REWARDS_BADGE -> GlanceRankRewardsContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                context = context
            )

            UniversalWidgetKind.GOALS_PROGRESS -> GlanceGoalsContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                selectedGoalId = config.selectedGoalId,
                hideDetails = hideDetails,
                showSecondary = showSecondary,
                context = context
            )

            UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
            UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
            UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> GlanceScheduleAgendaContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                isMultiDay = config.kind == UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
                remindersOnly = config.kind == UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS,
                hideDetails = hideDetails,
                context = context
            )

            UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> GlanceQuickActionsContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                actionIds = config.selectedQuickActions,
                context = context
            )

            UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> GlanceMonthlyConsistencyContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                centered = centered,
                openRoute = defaultRoute,
                context = context
            )

            UniversalWidgetKind.DISCIPLINE_HEATMAP,
            UniversalWidgetKind.VS_PAST_YOU -> GlanceDisciplineHeatmapContent(
                palette = palette,
                s = s,
                showSecondary = showSecondary,
                openRoute = defaultRoute,
                context = context,
                weeks = LauncherHeatmapRange.resolveWeeks(
                    configuredWeeks = config.heatmapRangeWeeks,
                    availableWidthDp = sizeTier.previewDpSize.width.value.roundToInt()
                ),
                paletteKey = config.heatmapPaletteKey,
                habitId = config.heatmapHabitId
            )

            UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
            UniversalWidgetKind.JOURNAL_REFLECTION -> GlanceJournalIntentionContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                hideDetails = LauncherWidgetPrivacyPolicy.resolveJournalHideDetails(config, s.prefs),
                isIntention = config.kind == UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
                showSecondary = showSecondary,
                centered = centered,
                context = context
            )

            UniversalWidgetKind.LUMINA_BEST_TIME -> GlancePeakWindowContent(
                palette = palette,
                s = s,
                sizeTier = sizeTier,
                showSecondary = showSecondary,
                centered = centered,
                openRoute = defaultRoute,
                context = context
            )
        }
    }
}

@Composable
private fun GlanceExecutionScoreContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isCompact: Boolean,
    isDetailed: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    openRoute: String,
    context: Context
) {
    val deltaText = if (s.scoreDelta >= 0) "+${s.scoreDelta}" else "${s.scoreDelta}"
    val deltaColor = if (s.scoreDelta >= 0) palette.success else palette.warning
    val openIntent = deepLinkIntent(context, openRoute)
    val ringBmp = LauncherWidgetVisualRenderer.renderProgressRingBitmap(
        fraction = s.executionScore / 100f,
        palette = palette,
        sizePx = 144,
        centerText = "${s.executionScore}"
    )

    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = "${s.executionScore}",
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 24.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = "$deltaText vs last wk",
                            style = TextStyle(color = ColorProvider(deltaColor), fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_execution_score),
                    modifier = GlanceModifier.size(44.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        LauncherWidgetSizeTier.WIDE_4X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.executionScore}",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    if (showSecondary) {
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            Text(
                                text = "${s.completedIds.size}/${s.scheduledToday.size} today",
                                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 1
                            )
                            Text(
                                text = "$deltaText pts",
                                style = TextStyle(color = ColorProvider(deltaColor), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(5.dp))
                    }
                    GlanceLinearProgress(s.executionScore / 100f, palette)
                }
            }
        }

        else -> {
            Column(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${s.executionScore}",
                                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 30.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                            if (showSecondary) {
                                Text(
                                    text = " /100",
                                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                                    maxLines = 1
                                )
                            }
                        }
                        if (!isCompact && showSecondary) {
                            Text(
                                text = "$deltaText vs last wk • ${s.currentStreak}d streak",
                                style = TextStyle(color = ColorProvider(deltaColor), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1
                            )
                        }
                    }
                    if (sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                        Image(
                            provider = ImageProvider(ringBmp),
                            contentDescription = stringResource(R.string.a11y_execution_score_ring),
                            modifier = GlanceModifier.size(56.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                if ((isDetailed || sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) && showSecondary) {
                    val barsBmp = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
                        fractions = s.weekDayFractions,
                        todayIndex = s.weekTodayIndex,
                        palette = palette,
                        widthPx = 280,
                        heightPx = if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 116 else 72
                    )
                    Image(
                        provider = ImageProvider(barsBmp),
                        contentDescription = stringResource(R.string.a11y_7_day_cadence),
                        modifier = GlanceModifier.fillMaxWidth().height(if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 84.dp else 48.dp),
                        contentScale = ContentScale.FillBounds
                    )
                } else {
                    GlanceLinearProgress(s.executionScore / 100f, palette)
                }
            }
        }
    }
}

@Composable
private fun GlanceStatTrioContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    val stats = listOf(
        Triple("Score", "${s.executionScore}", palette.accent),
        Triple("Streak", "${s.currentStreak}d", palette.warning),
        Triple("Today", "${s.completedIds.size}/${s.scheduledToday.size}", palette.success)
    )
    if (sizeTier == LauncherWidgetSizeTier.SQUARE_2X2) {
        Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
            stats.forEachIndexed { idx, (label, value, col) ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(palette.surfaceColor))
                        .cornerRadius(palette.innerRadiusDp.dp)
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
                    Text(value, style = TextStyle(color = ColorProvider(col), fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
                if (idx < stats.lastIndex) Spacer(modifier = GlanceModifier.height(5.dp))
            }
        }
    } else {
        Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                stats.forEachIndexed { idx, (label, value, col) ->
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(value, style = TextStyle(color = ColorProvider(col), fontSize = 17.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                        if (showSecondary) {
                            Text(label, style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp), maxLines = 1)
                        }
                    }
                    if (idx < stats.lastIndex) Spacer(modifier = GlanceModifier.width(6.dp))
                }
            }
            if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4 && showSecondary) {
                Spacer(modifier = GlanceModifier.height(10.dp))
                val barsBmp = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
                    fractions = s.weekDayFractions,
                    todayIndex = s.weekTodayIndex,
                    palette = palette,
                    widthPx = 280,
                    heightPx = 110
                )
                Image(
                    provider = ImageProvider(barsBmp),
                    contentDescription = stringResource(R.string.a11y_weekly_chart),
                    modifier = GlanceModifier.fillMaxWidth().height(86.dp),
                    contentScale = ContentScale.FillBounds
                )
            }
        }
    }
}

@Composable
private fun GlanceChecklistContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    dataSource: LauncherWidgetDataSource,
    hideDetails: Boolean,
    isDetailed: Boolean,
    showSecondary: Boolean,
    context: Context
) {
    val openTasksIntent = deepLinkIntent(context, "tasks")
    val addTaskIntent = deepLinkIntent(context, "add_task")
    val activeWidgetHabits = s.scheduledToday.filter { it.id !in s.skippedHabitIds }
    val activeWidgetTasks = s.todayTasks.filter { "${it.id}|${it.dateIso}" !in s.skippedTaskKeys }
    val topResolution = if (dataSource == LauncherWidgetDataSource.TOP_THREE) {
        TopPriorityEngine.resolveForDate(
            targetDate = s.today,
            allHabits = s.activeHabits,
            logsForTargetDate = s.allLogsByDate[s.todayIso].orEmpty(),
            allTasks = s.todayTasks,
            skippedTaskKeys = s.skippedTaskKeys,
            today = s.today,
            maxSlots = TopPriorityEngine.DEFAULT_MAX_SLOTS
        )
    } else null
    val orderedHabits = when (dataSource) {
        LauncherWidgetDataSource.TOP_THREE -> topResolution?.topPriorityHabits ?: emptyList()
        LauncherWidgetDataSource.TIMED ->
            activeWidgetHabits.filter { it.startTimeMinutes != null }.sortedBy { it.startTimeMinutes }
        LauncherWidgetDataSource.PENDING_FIRST ->
            activeWidgetHabits.sortedWith(compareBy<HabitEntity> { it.id in s.completedIds }.thenByDescending { it.isTopThree })
        LauncherWidgetDataSource.ALL ->
            activeWidgetHabits.sortedWith(compareBy<HabitEntity> { it.id in s.completedIds }.thenByDescending { it.isTopThree }.thenBy { it.sortOrder })
    }
    val orderedTasks = if (dataSource == LauncherWidgetDataSource.TOP_THREE) {
        topResolution?.topPriorityTasks ?: emptyList()
    } else {
        activeWidgetTasks.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenByDescending { it.isTopThree })
    }

    if (hideDetails) {
        val pendingCount = (activeWidgetHabits.size - s.completedIds.size).coerceAtLeast(0) +
            activeWidgetTasks.count { !it.isCompleted }
        val statusSuffix = if (s.prefs.appLockEnabled) " • Tap to unlock" else ""
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(openTasksIntent)),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = "$pendingCount pending today",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "${s.completedIds.size}/${s.scheduledToday.size} habits done$statusSuffix",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
        return
    }

    if (orderedHabits.isEmpty() && orderedTasks.isEmpty()) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(addTaskIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ui_nothing_scheduled_yet),
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(stringResource(R.string.ui_tap_to_add_a_habit_or_task),
                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
        return
    }

    val maxPreviewCount = when (sizeTier) {
        LauncherWidgetSizeTier.WIDE_4X1 -> 1
        LauncherWidgetSizeTier.SQUARE_2X2 -> 3
        else -> 14
    }

    Column(modifier = GlanceModifier.fillMaxSize()) {
        LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            items(orderedHabits.take(maxPreviewCount)) { habit ->
                val done = habit.id in s.completedIds
                val recorded = s.logsByHabitToday[habit.id] ?: 0.0
                val isNumeric = habit.type != HabitType.BOOLEAN
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .clickable(
                                actionRunCallback<ToggleHabitWidgetAction>(
                                    actionParametersOf(KEY_HABIT_ID to habit.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(17.dp)
                                .background(ColorProvider(if (done) palette.accent else palette.trackBg))
                                .cornerRadius(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Text(
                                    text = "✓",
                                    style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = habit.name,
                            style = TextStyle(
                                color = ColorProvider(if (done) palette.textSecondary else palette.textPrimary),
                                fontSize = 12.sp,
                                fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        if (isNumeric && sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Text(
                                text = "${recorded.roundToInt()}/${habit.targetValue.roundToInt()}",
                                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                                maxLines = 1
                            )
                        }
                    }
                    if (isNumeric && sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(palette.accentSoft))
                                .cornerRadius(palette.innerRadiusDp.dp)
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                                .clickable(
                                    actionRunCallback<IncrementHabitWidgetAction>(
                                        actionParametersOf(KEY_HABIT_ID to habit.id)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+1",
                                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
            val remainingTaskSlots = (maxPreviewCount - orderedHabits.take(maxPreviewCount).size).coerceAtLeast(0)
            val taskLimit = if (dataSource == LauncherWidgetDataSource.TOP_THREE) remainingTaskSlots else 6
            if ((dataSource == LauncherWidgetDataSource.TOP_THREE && remainingTaskSlots > 0) ||
                (sizeTier != LauncherWidgetSizeTier.WIDE_4X1 && sizeTier != LauncherWidgetSizeTier.SQUARE_2X2)
            ) {
                items(orderedTasks.take(taskLimit)) { task ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .clickable(
                                actionRunCallback<ToggleTaskWidgetAction>(
                                    actionParametersOf(KEY_TASK_ID to task.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(17.dp)
                                .background(ColorProvider(if (task.isCompleted) palette.success else palette.trackBg))
                                .cornerRadius(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.isCompleted) {
                                Text("✓", style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = task.title,
                            style = TextStyle(
                                color = ColorProvider(if (task.isCompleted) palette.textSecondary else palette.textPrimary),
                                fontSize = 12.sp,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                }
            }
        }
        val overflowCount = (orderedHabits.size - maxPreviewCount).coerceAtLeast(0)
        if (isDetailed && showSecondary && sizeTier != LauncherWidgetSizeTier.WIDE_4X1) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openTasksIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (overflowCount > 0) "+$overflowCount more • ${s.completedIds.size}/${s.scheduledToday.size} done"
                    else "${s.completedIds.size}/${s.scheduledToday.size} habits done",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(stringResource(R.string.ui_task_2),
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.clickable(actionStartActivity(addTaskIntent))
                )
            }
        }
    }
}

@Composable
private fun GlanceFocusContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isCompact: Boolean,
    hideDetails: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openFocusIntent = deepLinkIntent(context, "focus")
    val p = s.prefs
    val mode = runCatching { FocusModeType.valueOf(p.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
    val planned = p.activeFocusPlannedSeconds.takeIf { it > 0 } ?: (25 * 60)
    val elapsedMs = FocusTimerEngine.computeResilientElapsedMillis(
        isRunning = p.activeFocusRunning,
        startEpochMs = p.activeFocusStartEpochMs,
        startElapsedRealtimeMs = p.activeFocusElapsedRealtimeMs,
        accumulatedMs = p.activeFocusAccumulatedMs,
        nowEpochMs = System.currentTimeMillis(),
        nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
    )
    val displaySec = FocusTimerEngine.computeRemainingSeconds(mode, planned, elapsedMs)
    val formatted = FocusTimerEngine.formatMmSs(displaySec)
    val genericLabel = if (p.activeFocusRunning) "Focus Active" else if (p.activeFocusAccumulatedMs > 0L) "Paused" else "25m Focus Sprint"
    val label = if (hideDetails) genericLabel else p.activeFocusLabel.ifBlank { genericLabel }
    val statusText = when {
        p.activeFocusRunning -> "Running"
        p.activeFocusAccumulatedMs > 0L -> "Paused"
        else -> "Ready"
    }
    val actionText = when {
        p.activeFocusRunning -> "Pause"
        p.activeFocusAccumulatedMs > 0L -> "Resume"
        else -> "Start"
    }

    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openFocusIntent)),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = formatted,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = statusText,
                            style = TextStyle(color = ColorProvider(if (p.activeFocusRunning) palette.success else palette.textSecondary), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(palette.accent))
                        .cornerRadius(99.dp)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .clickable(
                            actionRunCallback<FocusControlWidgetAction>(
                                actionParametersOf(KEY_FOCUS_OP to "TOGGLE")
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionText,
                        style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openFocusIntent)),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (showSecondary) {
                        Text(
                            text = statusText,
                            style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatted,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 25.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = label,
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(palette.accent))
                        .cornerRadius(palette.innerRadiusDp.dp)
                        .padding(vertical = 8.dp)
                        .clickable(
                            actionRunCallback<FocusControlWidgetAction>(
                                actionParametersOf(KEY_FOCUS_OP to "TOGGLE")
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionText,
                        style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openFocusIntent)),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (showSecondary) {
                        Text(
                            text = statusText,
                            style = TextStyle(
                                color = ColorProvider(if (p.activeFocusRunning) palette.success else palette.accent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatted,
                        style = TextStyle(
                            color = ColorProvider(palette.textPrimary),
                            fontSize = if (isCompact) 22.sp else 28.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = label,
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.width(10.dp))
                // Active/paused Focus session is protected against accidental one-tap resets on the home screen;
                // tapping the timer opens Focus Studio for Finish/Discard controls.
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(palette.accent))
                        .cornerRadius(99.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .clickable(
                            actionRunCallback<FocusControlWidgetAction>(
                                actionParametersOf(KEY_FOCUS_OP to "TOGGLE")
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionText,
                        style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlanceDailyProgressContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isCompact: Boolean,
    hideDetails: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openIntent = deepLinkIntent(context, "tasks")
    val done = s.completedIds.size
    val total = s.scheduledToday.size
    val remaining = (total - done).coerceAtLeast(0)
    val frac = s.completionPct / 100f
    val ringBmp = LauncherWidgetVisualRenderer.renderProgressRingBitmap(
        fraction = frac,
        palette = palette,
        sizePx = 152,
        centerText = "${s.completionPct}%"
    )
    val nextAction = s.scheduledToday.firstOrNull { it.id !in s.completedIds && it.id !in s.skippedHabitIds }?.name
        ?: s.todayTasks.firstOrNull { !it.isCompleted && "${it.id}|${it.dateIso}" !in s.skippedTaskKeys }?.title
        ?: "All scheduled items complete"

    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = "$done/$total",
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = "$remaining left",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                }
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_today_s_progress),
                    modifier = GlanceModifier.size(44.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_today_s_progress),
                    modifier = GlanceModifier.size(64.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "$done/$total done",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (showSecondary) {
                    Text(
                        text = "$remaining remaining",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(ringBmp),
                    contentDescription = stringResource(R.string.a11y_today_s_progress),
                    modifier = GlanceModifier.size(if (isCompact) 50.dp else 66.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Text(
                        text = "$done of $total completed",
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(frac, palette)
                    if (showSecondary) {
                        Spacer(modifier = GlanceModifier.height(5.dp))
                        Text(
                            text = if (hideDetails) "$remaining items remaining" else "Next: $nextAction",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlanceTrackerContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    trackerOption: LauncherTrackerOption,
    hideDetails: Boolean,
    showSecondary: Boolean,
    openRoute: String,
    context: Context
) {
    val openTrackersIntent = deepLinkIntent(context, openRoute)
    val tracker = s.trackersByKey[trackerOption.key]
    val rawValue = tracker?.let { s.trackerValuesToday[it.id] } ?: 0.0

    if (trackerOption == LauncherTrackerOption.WATER) {
        val frac = (s.hydrationCount.toFloat() / s.hydrationTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
        val vesselBmp = LauncherWidgetVisualRenderer.renderHydrationVesselBitmap(
            fraction = frac,
            palette = palette
        )
        val cupMl = s.prefs.waterCupSizeMl
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                Image(
                    provider = ImageProvider(vesselBmp),
                    contentDescription = stringResource(R.string.a11y_hydration_progress),
                    modifier = GlanceModifier.size(width = 36.dp, height = 50.dp).clickable(actionStartActivity(openTrackersIntent)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openTrackersIntent))) {
                Text(
                    text = "${s.hydrationCount * cupMl} ml",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 17.sp else 20.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (showSecondary) {
                    Text(
                        text = "${s.hydrationCount}/${s.hydrationTarget} cups (${cupMl}ml)",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                        maxLines = 1
                    )
                }
                if (sizeTier == LauncherWidgetSizeTier.STANDARD_4X2) {
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(frac, palette)
                }
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            val tid = s.waterTrackerId
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(palette.accent))
                    .cornerRadius(99.dp)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .then(
                        if (tid != null) {
                            GlanceModifier.clickable(
                                actionRunCallback<LogHydrationWidgetAction>(
                                    actionParametersOf(KEY_TRACKER_ID to tid)
                                )
                            )
                        } else {
                            GlanceModifier.clickable(actionStartActivity(openTrackersIntent))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.ui_cup), style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold))
            }
        }
    } else {
        if (hideDetails) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.surfaceColor))
                    .cornerRadius(palette.innerRadiusDp.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity(openTrackersIntent)),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text(
                        text = trackerOption.label,
                        style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        Text(stringResource(R.string.ui_details_masked_tap_to_view),
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }
            return
        }
        val target = tracker?.dailyTarget ?: when (trackerOption) {
            LauncherTrackerOption.SLEEP -> 8.0
            else -> 5.0
        }
        val stepDelta = when (trackerOption) {
            LauncherTrackerOption.SLEEP -> 0.5
            else -> 1.0
        }
        val formattedVal = when (trackerOption) {
            LauncherTrackerOption.SLEEP -> String.format(Locale.US, "%.1f hrs", rawValue)
            LauncherTrackerOption.MOOD -> if (rawValue > 0) "${MoodEmojis.emojiFor(rawValue.roundToInt())} ${MoodEmojis.labelFor(rawValue.roundToInt())}" else "Not logged"
            else -> "${rawValue.roundToInt()}/${target.roundToInt()}"
        }
        val frac = (rawValue / target.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openTrackersIntent))) {
                if (showSecondary) {
                    Text(
                        text = trackerOption.label,
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                Text(
                    text = formattedVal,
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(frac, palette)
                }
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(palette.accent))
                    .cornerRadius(99.dp)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .then(
                        if (tracker != null) {
                            GlanceModifier.clickable(
                                actionRunCallback<LogTrackerStepWidgetAction>(
                                    actionParametersOf(
                                        KEY_TRACKER_ID to tracker.id,
                                        KEY_TRACKER_DELTA to stepDelta
                                    )
                                )
                            )
                        } else {
                            GlanceModifier.clickable(actionStartActivity(openTrackersIntent))
                        }
                    )
            ) {
                Text(
                    text = if (trackerOption == LauncherTrackerOption.SLEEP) "+0.5h" else "+1",
                    style = TextStyle(color = ColorProvider(palette.onAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun GlanceWeeklyContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isDetailed: Boolean,
    showSecondary: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    val barsBmp = LauncherWidgetVisualRenderer.renderWeeklyBarsBitmap(
        fractions = s.weekDayFractions,
        todayIndex = s.weekTodayIndex,
        palette = palette,
        widthPx = 300,
        heightPx = if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 128 else 80
    )
    Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${s.weeklyRatePct}% weekly momentum",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            if (showSecondary) {
                Text(stringResource(R.string.a11y_today),
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Image(
            provider = ImageProvider(barsBmp),
            contentDescription = stringResource(R.string.a11y_weekly_chart),
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentScale = ContentScale.FillBounds
        )
        if ((isDetailed || sizeTier != LauncherWidgetSizeTier.WIDE_4X1) && showSecondary) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                s.weekDayLabels.forEachIndexed { idx, lbl ->
                    Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                        Text(
                            text = lbl,
                            style = TextStyle(
                                color = ColorProvider(if (idx == s.weekTodayIndex) palette.accent else palette.textSecondary),
                                fontSize = 10.sp,
                                fontWeight = if (idx == s.weekTodayIndex) FontWeight.Bold else FontWeight.Normal
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlanceStreakContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openIntent = deepLinkIntent(context, "streak_details")
    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = "${s.currentStreak} days",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 20.sp else 25.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            if (showSecondary) {
                Text(
                    text = "Best ${s.bestStreak}d • ${s.consistency30Pct}% 30d",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(palette.accentSoft))
                    .cornerRadius(99.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${s.consistency30Pct}%",
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun GlanceRankRewardsContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    context: Context
) {
    val openIntent = deepLinkIntent(context, "ranks_rewards")
    val rState = s.rankingState
    val rank = rState.highestEarnedRank
    val nextRank = rState.nextRank
    val emblemBmp = LauncherWidgetVisualRenderer.renderRankEmblemBitmap(
        rank = rank,
        showMaxAura = s.prefs.maxAuraEnabled && !palette.liteMode,
        sizePx = 128,
        context = context
    )

    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(emblemBmp),
            contentDescription = rank.title,
            modifier = GlanceModifier.size(if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 42.dp else 56.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = rank.title,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 14.sp else 16.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            if (showSecondary) {
                if (nextRank != null && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                    Text(
                        text = "${rState.daysRemainingToNextRank}d to ${nextRank.title}",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    GlanceLinearProgress(rState.progressToNextRank, palette)
                } else {
                    Text(
                        text = "${rState.totalGenuineQualifyingDays} qualifying days",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GlanceDisciplineHeatmapContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    showSecondary: Boolean,
    openRoute: String,
    context: Context,
    weeks: Int = 12,
    paletteKey: String = "accent",
    habitId: Long? = null
) {
    val openIntent = deepLinkIntent(context, openRoute)
    // Same calendar grid the Insights heatmap uses: ISO weeks (Mon → Sun), last column = this week.
    val dates = DisciplineHeatmapGrid.datesFor(s.today, weeks)
    val habit = habitId?.let { id -> s.activeHabits.firstOrNull { it.id == id } }
    val fractions = dates.map { d ->
        if (d.isAfter(s.today)) {
            0f
        } else {
            val dLogs = s.allLogsByDate[d.toString()].orEmpty()
            if (habit != null) {
                if (!HabitScheduleEngine.isScheduledOn(habit, d)) 0f
                else if (HabitScheduleEngine.resolveDayState(habit, d, dLogs[habit.id], s.today) == HabitDayState.COMPLETED) 1f
                else 0f
            } else {
                val scheduled = s.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                if (scheduled.isEmpty()) 0f
                else {
                    val done = scheduled.count { h ->
                        HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], s.today) == HabitDayState.COMPLETED
                    }
                    done.toFloat() / scheduled.size.toFloat()
                }
            }
        }
    }
    val futureRowsInLastColumn = dates.count { it.isAfter(s.today) }
    val heatmapBmp = LauncherWidgetVisualRenderer.renderHeatmapBitmap(
        fractions = fractions,
        palette = palette,
        weeks = weeks,
        paletteKey = paletteKey,
        todayColumnFutureRows = futureRowsInLastColumn
    )
    Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent))) {
        if (showSecondary) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (habit != null) habit.name else "Discipline Heatmap",
                    style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Text(
                    text = "${weeks}W",
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
        }
        Image(
            provider = ImageProvider(heatmapBmp),
            contentDescription = "Discipline heatmap, $weeks weeks",
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentScale = ContentScale.FillBounds
        )
    }
}

@Composable
private fun GlanceGoalsContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    selectedGoalId: Long?,
    hideDetails: Boolean,
    showSecondary: Boolean,
    context: Context
) {
    val goals = s.allGoals
    val selectedGoal = goals.firstOrNull { it.id == selectedGoalId } ?: goals.firstOrNull()
    val openGoalsIntent = if (selectedGoal != null) {
        deepLinkIntent(context, "goal_detail/${selectedGoal.id}")
    } else {
        deepLinkIntent(context, "goals")
    }

    if (selectedGoal == null) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(deepLinkIntent(context, "goals"))),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ui_no_active_goals), style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold))
            Text(stringResource(R.string.ui_tap_to_create_a_goal), style = TextStyle(color = ColorProvider(palette.accent), fontSize = 11.sp))
        }
        return
    }

    val milestones = s.milestonesByGoal[selectedGoal.id].orEmpty()
    val progressFrac = when {
        milestones.isNotEmpty() -> milestones.count { it.isCompleted }.toFloat() / milestones.size.toFloat()
        selectedGoal.targetValue != null && selectedGoal.targetValue > 0.0 ->
            (selectedGoal.currentValue / selectedGoal.targetValue).toFloat().coerceIn(0f, 1f)
        selectedGoal.isCompleted -> 1f
        else -> 0f
    }
    val pct = (progressFrac * 100f).roundToInt()
    val nextMilestone = milestones.firstOrNull { !it.isCompleted }?.title

    Column(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openGoalsIntent))) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (hideDetails) "Active Goal" else selectedGoal.title,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$pct%",
                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        GlanceLinearProgress(progressFrac, palette)
        if (sizeTier != LauncherWidgetSizeTier.WIDE_4X1 && showSecondary) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = when {
                    hideDetails -> "Details hidden for privacy"
                    nextMilestone != null -> "Next: $nextMilestone"
                    selectedGoal.targetDateIso != null -> "Target ${selectedGoal.targetDateIso}"
                    else -> "${milestones.count { it.isCompleted }}/${milestones.size} milestones"
                },
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                maxLines = 1
            )
        }
        if ((sizeTier == LauncherWidgetSizeTier.TALL_2X4 || sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) && !hideDetails && showSecondary) {
            Spacer(modifier = GlanceModifier.height(8.dp))
            LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(milestones.take(6)) { m ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(ColorProvider(palette.surfaceColor))
                            .cornerRadius(palette.innerRadiusDp.dp)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (m.isCompleted) "✓" else "○",
                            style = TextStyle(color = ColorProvider(if (m.isCompleted) palette.success else palette.accent), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = GlanceModifier.width(7.dp))
                        Text(
                            text = m.title,
                            style = TextStyle(color = ColorProvider(if (m.isCompleted) palette.textSecondary else palette.textPrimary), fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlanceScheduleAgendaContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    isMultiDay: Boolean,
    remindersOnly: Boolean,
    hideDetails: Boolean,
    context: Context
) {
    val openCalendarIntent = deepLinkIntent(context, "calendar/${s.todayIso}")
    val tomorrowIso = s.today.plusDays(1).toString()
    val nowMin = LocalTime.now().hour * 60 + LocalTime.now().minute

    if (hideDetails) {
        val activeCount = s.todayBlocks.size +
            s.scheduledToday.count { it.startTimeMinutes != null && it.id !in s.skippedHabitIds } +
            s.todayTasks.count { "${it.id}|${it.dateIso}" !in s.skippedTaskKeys }
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(openCalendarIntent)),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "$activeCount scheduled items today • Tap to view",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
        return
    }

    data class AgendaRow(val timeLabel: String, val title: String, val done: Boolean, val sortMin: Int, val targetDateIso: String)
    val rows = buildList {
        if (remindersOnly) {
            s.scheduledToday
                .filter { it.reminderEnabled && it.reminderTimeMinutes != null && it.id !in s.completedIds && it.id !in s.skippedHabitIds }
                .sortedBy { it.reminderTimeMinutes }
                .forEach { h ->
                    val rm = h.reminderTimeMinutes ?: 0
                    add(AgendaRow(formatTime12Hour(rm), h.name, false, rm, s.todayIso))
                }
        } else {
            s.todayBlocks.forEach { b ->
                add(AgendaRow(formatTime12Hour(b.startMinutes), b.title, b.isCompleted, b.startMinutes, s.todayIso))
            }
            s.scheduledToday.filter { it.startTimeMinutes != null && it.id !in s.skippedHabitIds }.forEach { h ->
                val sm = h.startTimeMinutes ?: 0
                add(AgendaRow(formatTime12Hour(sm), h.name, h.id in s.completedIds, sm, s.todayIso))
            }
            if (isMultiDay) {
                val tomorrow = s.today.plusDays(1)
                val tomorrowLogs = s.allLogsByDate[tomorrowIso].orEmpty()
                val tomorrowHabits = HabitScheduleEngine.habitsForDate(s.activeHabits, tomorrowLogs, tomorrow)
                tomorrowHabits.take(2).forEach { th ->
                    add(AgendaRow("Tomorrow", th.name, false, 2000 + (th.startTimeMinutes ?: 0), tomorrowIso))
                }
            }
        }
    }.sortedWith(compareBy<AgendaRow> { it.done }.thenBy { if (it.sortMin < nowMin) 1 else 0 }.thenBy { it.sortMin })

    if (rows.isEmpty()) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(openCalendarIntent)),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(stringResource(R.string.ui_clear_schedule_ahead_tap_to_plan),
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 12.sp),
                maxLines = 1
            )
        }
        return
    }

    val limit = when (sizeTier) {
        LauncherWidgetSizeTier.WIDE_4X1 -> 1
        LauncherWidgetSizeTier.SQUARE_2X2 -> 2
        else -> 8
    }

    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        items(rows.take(limit)) { row ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .background(ColorProvider(palette.surfaceColor))
                    .cornerRadius(palette.innerRadiusDp.dp)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .clickable(actionStartActivity(deepLinkIntent(context, "calendar/${row.targetDateIso}"))),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.timeLabel,
                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = row.title,
                    style = TextStyle(
                        color = ColorProvider(if (row.done) palette.textSecondary else palette.textPrimary),
                        fontSize = 12.sp,
                        textDecoration = if (row.done) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

@Composable
private fun GlanceQuickActionsContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    actionIds: List<String>,
    context: Context
) {
    val options = actionIds.mapNotNull { LauncherQuickActionOption.fromId(it) }
        .ifEmpty { LauncherQuickActionOption.DEFAULT_IDS.mapNotNull { LauncherQuickActionOption.fromId(it) } }
        .take(if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 2 else 4)

    @Composable
    fun ActionTile(opt: LauncherQuickActionOption, modifier: GlanceModifier) {
        val mod = if (opt == LauncherQuickActionOption.LOG_WATER && s.waterTrackerId != null) {
            modifier.clickable(
                actionRunCallback<LogHydrationWidgetAction>(
                    actionParametersOf(KEY_TRACKER_ID to s.waterTrackerId)
                )
            )
        } else {
            modifier.clickable(actionStartActivity(deepLinkIntent(context, opt.route)))
        }
        Column(
            modifier = mod
                .background(ColorProvider(palette.surfaceColor))
                .cornerRadius(palette.innerRadiusDp.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (opt) {
                    LauncherQuickActionOption.ADD_TASK -> "+"
                    LauncherQuickActionOption.START_FOCUS -> "●"
                    LauncherQuickActionOption.LOG_WATER -> "💧"
                    LauncherQuickActionOption.OPEN_JOURNAL -> "✎"
                    LauncherQuickActionOption.OPEN_CALENDAR -> "📅"
                },
                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = opt.shortLabel,
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 10.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }

    if (sizeTier == LauncherWidgetSizeTier.SQUARE_2X2 && options.size >= 3) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            val rows = options.chunked(2)
            rows.forEachIndexed { rIdx, pair ->
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    pair.forEachIndexed { cIdx, opt ->
                        ActionTile(opt, GlanceModifier.defaultWeight().fillMaxHeight())
                        if (cIdx == 0 && pair.size > 1) Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                }
                if (rIdx == 0 && rows.size > 1) Spacer(modifier = GlanceModifier.height(6.dp))
            }
        }
    } else {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, opt ->
                ActionTile(opt, GlanceModifier.defaultWeight().fillMaxHeight())
                if (idx < options.lastIndex) Spacer(modifier = GlanceModifier.width(6.dp))
            }
        }
    }
}

@Composable
private fun GlanceMonthlyConsistencyContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    centered: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    val ringBmp = LauncherWidgetVisualRenderer.renderProgressRingBitmap(
        fraction = s.consistency30Pct / 100f,
        palette = palette,
        sizePx = 140,
        centerText = "${s.consistency30Pct}%"
    )
    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = "${s.consistency30Pct}%",
                style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 20.sp else 26.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            if (showSecondary) {
                Text(
                    text = "30-day rate • ${s.currentStreak}d streak",
                    style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
            Image(
                provider = ImageProvider(ringBmp),
                contentDescription = stringResource(R.string.a11y_monthly_consistency),
                modifier = GlanceModifier.size(52.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun GlanceJournalIntentionContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    hideDetails: Boolean,
    isIntention: Boolean,
    showSecondary: Boolean,
    centered: Boolean,
    context: Context
) {
    val openJournalIntent = deepLinkIntent(context, if (isIntention) "daily_debrief" else "journal")
    val latest = s.todayJournals.lastOrNull()
    val headline = when {
        hideDetails -> "Private Reflection"
        latest != null && latest.title.isNotBlank() -> latest.title
        latest != null -> latest.content.take(72)
        isIntention -> "Set today's intention"
        else -> "Capture today's debrief"
    }
    val subline = when {
        hideDetails -> "Protected by privacy settings"
        latest != null -> "${s.todayJournals.size} ${if (s.todayJournals.size == 1) "entry" else "entries"} today"
        else -> "Tap to write"
    }
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(palette.surfaceColor))
            .cornerRadius(palette.innerRadiusDp.dp)
            .padding(11.dp)
            .clickable(actionStartActivity(openJournalIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = headline,
            style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 1 else 2
        )
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(
                text = subline,
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GlancePeakWindowContent(
    palette: LauncherWidgetPalette,
    s: UniversalGlanceSnapshot,
    sizeTier: LauncherWidgetSizeTier,
    showSecondary: Boolean,
    centered: Boolean,
    openRoute: String,
    context: Context
) {
    val openIntent = deepLinkIntent(context, openRoute)
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = s.bestTimeLabel,
            style = TextStyle(color = ColorProvider(palette.textPrimary), fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 15.sp else 18.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(stringResource(R.string.ui_highest_completion_window),
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 10.sp),
                maxLines = 1
            )
        }
    }
}

open class ThemedGalleryGlanceWidget(
    private val defaultKind: UniversalWidgetKind,
    private val defaultThemeKey: String = LauncherWidgetBindingStore.THEME_ORIGIN
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 56.dp),
            DpSize(110.dp, 110.dp),
            DpSize(220.dp, 56.dp),
            DpSize(220.dp, 110.dp),
            DpSize(110.dp, 200.dp),
            DpSize(220.dp, 200.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val defaultConfig = LauncherWidgetConfig.defaultFor(defaultKind, defaultThemeKey)
        val config = resolveWidgetConfigForGlance(context, id, defaultConfig)
        val edition = LauncherWidgetBindingStore.resolveEditionForBinding(config.themeKey, config.kind, prefs)
        val isDark = LauncherWidgetVisualRenderer.resolveDarkMode(context, config, prefs)
        val palette = LauncherWidgetVisualRenderer.resolvePalette(edition, isDark, config, prefs)
        val snapshot = loadUniversalGlanceSnapshot(context, prefs, config.kind)
        provideContent {
            UniversalGlanceWidgetContent(
                config = config,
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

class HabitChecklistWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class HabitChecklistWidgetReceiver : BaseGalleryWidgetReceiver(HabitChecklistWidget())

class DailyProgressWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class DailyProgressWidgetReceiver : BaseGalleryWidgetReceiver(DailyProgressWidget())

class TopPrioritiesWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.AURA_TOP_PRIORITIES,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class TopPrioritiesWidgetReceiver : BaseGalleryWidgetReceiver(TopPrioritiesWidget())

class QuickFocusWidget : ThemedGalleryGlanceWidget(
    defaultKind = UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
    defaultThemeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
)

class QuickFocusWidgetReceiver : BaseGalleryWidgetReceiver(QuickFocusWidget())

class QuickInboxWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 56.dp),
            DpSize(220.dp, 56.dp),
            DpSize(220.dp, 110.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = PreferencesRepository(context).getSnapshot()
        val config = LauncherWidgetConfig.defaultFor(
            kind = UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
            themeKey = LauncherWidgetBindingStore.THEME_FOLLOW_APP
        )
        val edition = prefs.appEdition
        val isDark = LauncherWidgetVisualRenderer.resolveDarkMode(context, config, prefs)
        val palette = LauncherWidgetVisualRenderer.resolvePalette(edition, isDark, config, prefs)
        val hideDetails = prefs.hideNotificationContent || prefs.appLockEnabled
        val items = if (!SessionWorkspaceBinder.isBound(context)) {
            // Signed out: empty locked state, the inbox database is never opened.
            emptyList()
        } else {
            runCatching {
                ExecutingDatabase.getInstance(context).inboxDao().getAllItems()
                    .map(SelectiveFieldProtector()::unprotectInboxItem)
            }.getOrDefault(emptyList())
        }
        val count = items.size
        val latest = items.firstOrNull { it.isPinned } ?: items.firstOrNull()

        provideContent {
            val captureIntent = deepLinkIntent(context, "quick_capture")
            val inboxIntent = deepLinkIntent(context, "inbox")
            val isWide = LocalSize.current.width >= 190.dp
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(palette.surfaceColor))
                    .cornerRadius(palette.innerRadiusDp.dp)
                    .padding(11.dp)
                    .clickable(actionStartActivity(captureIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hideDetails) "Inbox" else "Inbox ($count)",
                        style = TextStyle(
                            color = ColorProvider(palette.textPrimary),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                    Text(stringResource(R.string.ui_capture),
                        style = TextStyle(
                            color = ColorProvider(palette.accent),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                if (isWide) {
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    val previewText = when {
                        hideDetails -> "Privacy active · Tap to capture"
                        latest != null -> latest.content
                        else -> "Tap to dump a thought or task"
                    }
                    Text(
                        text = previewText,
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondary),
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(actionStartActivity(inboxIntent))
                    )
                }
            }
        }
    }
}

class QuickInboxWidgetReceiver : BaseGalleryWidgetReceiver(QuickInboxWidget())
