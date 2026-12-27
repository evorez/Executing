package `in`.evorez.executing.platform.export

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.MarkdownExportDataset
import `in`.evorez.executing.domain.engine.MarkdownExportEngine
import `in`.evorez.executing.domain.engine.MarkdownExportOptions
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.MarkdownExportScope
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Daily background WorkManager task exporting local Markdown summaries to the user's
 * explicitly granted SAF directory when automatic Markdown export is enabled.
 */
class MarkdownExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        val settings = prefs.getSnapshot()
        if (!settings.markdownExportEnabled || !settings.markdownAutoExportEnabled || settings.markdownExportUri.isBlank()) {
            return Result.success()
        }
        val treeUri = runCatching { Uri.parse(settings.markdownExportUri) }.getOrNull()
            ?: return Result.success()
        if (!SessionWorkspaceBinder.isBound(applicationContext)) {
            return Result.success()
        }

        val db = ExecutingDatabase.getInstance(applicationContext)
        val outcome = runExport(
            context = applicationContext,
            db = db,
            prefs = prefs,
            settings = settings,
            treeUri = treeUri,
            scope = MarkdownExportScope.DAILY_EXECUTION,
            targetDate = LocalDate.now()
        )
        return when (outcome) {
            is MarkdownSafWriteOutcome.Success -> Result.success()
            is MarkdownSafWriteOutcome.PermissionRevoked -> {
                prefs.update { it.copy(markdownAutoExportEnabled = false) }
                Result.success()
            }
            is MarkdownSafWriteOutcome.Failure -> Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "executing_daily_markdown_export"

        suspend fun runExport(
            context: Context,
            db: ExecutingDatabase,
            prefs: PreferencesRepository,
            settings: AppSettings,
            treeUri: Uri,
            scope: MarkdownExportScope,
            targetDate: LocalDate = LocalDate.now(),
            rangeStart: LocalDate = targetDate.minusDays(6),
            rangeEnd: LocalDate = targetDate,
            singleEntryId: Long? = null
        ): MarkdownSafWriteOutcome {
            val protector = SelectiveFieldProtector()
            val habits = db.habitDao().getAllHabits().map { protector.unprotectHabit(it) }
            val logs = db.habitLogDao().getAllLogs().map { protector.unprotectHabitLog(it) }
            val tasks = db.taskDao().getAllTasks().map { protector.unprotectTask(it) }
            val focusSessions = db.focusSessionDao().getAllSessions()
            val journalEntries = db.journalDao().getAllEntries().map { protector.unprotectJournalEntry(it) }
            val voiceAttachments = db.voiceJournalDao().getAllAttachments()
            val reviews = db.reviewRecordDao().getAllReviews().map { protector.unprotectReviewRecord(it) }
            val streak = StreakCalculator.calculateExecutionStreak(
                habits = habits,
                logs = logs,
                tasks = tasks,
                rescuedDateIsos = settings.streakRescuedDateIsos,
                today = targetDate
            )

            val docs = MarkdownExportEngine.generateDocuments(
                scope = scope,
                dataset = MarkdownExportDataset(
                    habits = habits,
                    logs = logs,
                    tasks = tasks,
                    focusSessions = focusSessions,
                    journalEntries = journalEntries,
                    voiceAttachments = voiceAttachments,
                    reviews = reviews,
                    executionStreak = streak,
                    protectionHistory = `in`.evorez.executing.domain.engine.StreakFreezeEngine.decodeHistory(settings.streakProtectionHistoryJson)
                ),
                options = MarkdownExportOptions(
                    includeFrontmatter = settings.markdownIncludeFrontmatter,
                    includeAudioLinks = settings.markdownIncludeAudioLinks,
                    firstDayOfWeek = settings.resolvedFirstDayOfWeek()
                ),
                targetDate = targetDate,
                rangeStart = rangeStart,
                rangeEnd = rangeEnd,
                singleEntryId = singleEntryId
            )

            if (docs.isEmpty()) {
                return MarkdownSafWriteOutcome.Success(0, 0, 0, 0, settings.markdownManifestJson)
            }

            val outcome = MarkdownSafStorage.writeDocumentsToSafTree(
                context = context,
                treeUri = treeUri,
                documents = docs,
                existingManifestJson = settings.markdownManifestJson
            )
            if (outcome is MarkdownSafWriteOutcome.Success) {
                prefs.update {
                    it.copy(
                        markdownManifestJson = outcome.updatedManifestJson,
                        lastMarkdownExportMillis = System.currentTimeMillis()
                    )
                }
            }
            return outcome
        }

        fun syncSchedule(context: Context, settings: AppSettings) {
            val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
            if (!settings.markdownExportEnabled || !settings.markdownAutoExportEnabled || settings.markdownExportUri.isBlank()) {
                runCatching { wm.cancelUniqueWork(UNIQUE_WORK_NAME) }
                return
            }
            val now = ZonedDateTime.now()
            val targetTime = LocalTime.of(
                (settings.markdownAutoExportTimeMinutes / 60).coerceIn(0, 23),
                (settings.markdownAutoExportTimeMinutes % 60).coerceIn(0, 59)
            )
            var nextRun = now.with(targetTime).withSecond(0).withNano(0)
            if (!nextRun.isAfter(now)) nextRun = nextRun.plusDays(1)
            val delayMin = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

            val request = PeriodicWorkRequestBuilder<MarkdownExportWorker>(24L, TimeUnit.HOURS)
                .setInitialDelay(delayMin, TimeUnit.MINUTES)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
