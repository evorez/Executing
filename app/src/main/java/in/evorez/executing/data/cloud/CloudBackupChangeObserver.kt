package `in`.evorez.executing.data.cloud

import `in`.evorez.executing.core.BackgroundWork

import `in`.evorez.executing.core.AppLog

import android.content.Context
import androidx.room.InvalidationTracker
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.model.CloudAccountExtensionSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Observes meaningful Room table and DataStore preference changes without continuous polling
 * and schedules a debounced account-specific WorkManager cloud backup when auto-backup is active.
 *
 * - Automatically suppressed while local restore/wipe operations are mutating tables/prefs.
 * - Ignores cloud metadata (`cloudAccountV1`) and transient foreground-visit / active-timer fields
 *   so automatic backup status updates never self-trigger another backup loop.
 */
object CloudBackupChangeObserver {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + BackgroundWork.exceptionHandler)
    private val installed = AtomicBoolean(false)
    private val suppressed = AtomicBoolean(false)
    private var debounceJob: Job? = null

    private val observedTables = arrayOf(
        "goals",
        "milestones",
        "habits",
        "habit_logs",
        "routines",
        "routine_habit_cross_ref",
        "tasks",
        "planner_blocks",
        "journal_entries",
        "personal_trackers",
        "tracker_logs",
        "focus_sessions",
        "custom_templates",
        "review_records",
        "reward_records",
        "inbox_items",
        "timetable_batches",
        "timetable_entries",
        "timetable_occurrence_overrides",
        "voice_journal_attachments",
        "commitment_challenges",
        "guided_program_enrollments",
        "reward_ledger",
        "book_reading_states",
        "book_highlights",
        "book_bookmarks",
        "book_reading_sessions",
        "book_applied_actions",
        "diary_notebooks",
        "diary_entry_meta",
        "diary_attachments",
        "diary_decorations",
        "diary_sketches",
        "diary_bookmarks",
        "diary_templates"
    )

    internal fun observedTableNames(): List<String> = observedTables.toList()

    @Volatile
    private var attachedDb: ExecutingDatabase? = null

    @Volatile
    private var attachedObserver: InvalidationTracker.Observer? = null

    fun install(context: Context, db: ExecutingDatabase, prefs: PreferencesRepository) {
        if (!installed.compareAndSet(false, true)) {
            // A workspace switch replaced the database instance; rebind the observer to it so the
            // backup scheduler keeps seeing edits (the previous tracker belongs to a closed DB).
            rebind(db)
            return
        }
        val appContext = context.applicationContext
        appContextOverride = appContext
        prefsOverride = prefs
        val observer = object : InvalidationTracker.Observer(observedTables) {
            override fun onInvalidated(tables: Set<String>) {
                if (suppressed.get()) return
                scheduleDebounced(appContext, prefs)
            }
        }
        runCatching { db.invalidationTracker.addObserver(observer) }
        attachedDb = db
        attachedObserver = observer

        scope.launch {
            var lastSnapshot: AppSettings? = null
            prefs.settingsFlow.collect { current ->
                val prev = lastSnapshot
                lastSnapshot = current
                if (prev != null && !suppressed.get() && shouldTriggerBackupForSettingsChange(prev, current)) {
                    scheduleDebounced(appContext, prefs)
                }
            }
        }
    }

    /** Moves the invalidation observer onto [db] after the workspace file changed. */
    private fun rebind(db: ExecutingDatabase) {
        if (attachedDb === db) return
        val previousDb = attachedDb
        val previousObserver = attachedObserver
        if (previousDb != null && previousObserver != null) {
            runCatching { previousDb.invalidationTracker.removeObserver(previousObserver) }
        }
        val observer = object : InvalidationTracker.Observer(observedTables) {
            override fun onInvalidated(tables: Set<String>) {
                if (suppressed.get()) return
                scheduleDebounced(appContextOverride ?: return, prefsOverride ?: return)
            }
        }
        attachedDb = db
        attachedObserver = observer
        runCatching { db.invalidationTracker.addObserver(observer) }
    }

    @Volatile
    private var appContextOverride: Context? = null

    @Volatile
    private var prefsOverride: PreferencesRepository? = null

    internal fun shouldTriggerBackupForSettingsChange(prev: AppSettings, next: AppSettings): Boolean {
        val maskedPrev = maskTransientAndCloudMetadata(prev)
        val maskedNext = maskTransientAndCloudMetadata(next)
        return maskedPrev != maskedNext
    }

    private fun maskTransientAndCloudMetadata(s: AppSettings): AppSettings = s.copy(
        lastForegroundVisitEpochMs = 0L,
        welcomeBackPromptedInactivityKey = "",
        activeFocusRunning = false,
        activeFocusSessionId = "",
        activeFocusStartEpochMs = 0L,
        activeFocusElapsedRealtimeMs = 0L,
        activeFocusAccumulatedMs = 0L,
        activeFocusSessionAnchorMs = 0L,
        activeFocusPlannedSeconds = 0,
        activeFocusLinkedBlockId = -1L,
        focusPendingSessionJson = "",
        dailyQuoteRefreshOffset = 0,
        dailyQuoteRefreshDateIso = "",
        lastCloudSyncAtMillis = 0L,
        lastLocalBackupAtMillis = 0L,
        cloudAccountV1 = CloudAccountExtensionSettings()
    )

    private fun scheduleDebounced(appContext: Context, prefs: PreferencesRepository) {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(2_500L)
            if (suppressed.get()) return@launch
            val settings = runCatching { prefs.getSnapshot() }.getOrNull() ?: run {
                    AppLog.warn("CloudBackupChangeObserver", "settings snapshot unavailable - skipped the " +
                        "change-triggered backup")
                    return@launch
                }
            CloudBackupScheduler.scheduleDebouncedIfEligible(appContext, settings)
        }
    }

    suspend fun <T> runSuppressed(block: suspend () -> T): T {
        suppressed.set(true)
        debounceJob?.cancel()
        return try {
            block()
        } finally {
            suppressed.set(false)
        }
    }
}
