package `in`.evorez.executing.ui

// Habit actions live in their own file as extensions on ExecutingViewModel.
// Same module, same public surface: callers are unchanged, the ViewModel file
// stops carrying 600 lines that belong to one feature.
// Slice 1 of the god-ViewModel split (see CLAUDE.md). Next slices: tasks, focus, rewards.

import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CsvExporter
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.backup.ReportExporter
import `in`.evorez.executing.data.cloud.CloudAccountController
import `in`.evorez.executing.data.cloud.CloudAccountUiState
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.BookReadingSessionEntity
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.repository.HabitMutationOutcome
import `in`.evorez.executing.data.repository.InboxConversionUndoSnapshot
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.data.repository.TrackerMutationOutcome
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.billing.BillingEntitlementBridge
import `in`.evorez.executing.domain.billing.PlayBillingEntitlementAuthority
import `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig
import `in`.evorez.executing.domain.engine.ComebackEngine
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.DisabledStreakRescuePolicy
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.GuidedProgramCatalog
import `in`.evorez.executing.domain.engine.GuidedProgramDefinition
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.GuidedRoutinePhase
import `in`.evorez.executing.domain.engine.GuidedRoutineSessionState
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.MarkdownExportDataset
import `in`.evorez.executing.domain.engine.MarkdownExportEngine
import `in`.evorez.executing.domain.engine.MarkdownExportOptions
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEvaluationResult
import `in`.evorez.executing.domain.engine.StreakIntelligenceEngine
import `in`.evorez.executing.domain.engine.StreakIntelligenceSummary
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.SystemExecutingClock
import `in`.evorez.executing.domain.engine.TemporaryEditionPassEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassState
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.engine.WelcomeBackAction
import `in`.evorez.executing.domain.engine.WelcomeBackSuggestion
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.domain.model.TimetableInputSource
import `in`.evorez.executing.platform.display.LauncherIconManager
import `in`.evorez.executing.platform.display.LauncherIconVariant
import `in`.evorez.executing.platform.export.MarkdownExportWorker
import `in`.evorez.executing.platform.export.MarkdownSafStorage
import `in`.evorez.executing.platform.export.MarkdownSafWriteOutcome
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.focus.FocusTileService
import `in`.evorez.executing.platform.focus.FocusUsageSyncWorker
import `in`.evorez.executing.platform.inbox.InboxTileService
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.platform.routines.GuidedRoutineForegroundService
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.ui.screens.onboarding.OnboardingHabitPreset
import `in`.evorez.executing.widget.WidgetRefresher
import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal fun ExecutingViewModel.toggleHabit(habit: HabitEntity, dateIso: String = _currentDate.value.toString()) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "habit_toggle_${habit.id}_$dateIso"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val outcome = repo.toggleHabitCompletionGuarded(habit, dateIso, highest, cupMl)
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshHabitAndOptionalReminder(habit)
                    val wasDone = outcome.previousLog?.state == HabitDayState.COMPLETED
                    val gamificationKey = "habit_${habit.id}_$dateIso"
                    if (wasDone) {
                        revokeGamificationEvent(gamificationKey)
                    } else {
                        onCompletionGamificationEvent(gamificationKey)
                    }
                    reconcilePersonalGrowthState()
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = if (wasDone) "Marked incomplete: ${habit.name}" else "Completed: ${habit.name}",
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome,
                            gamificationEventKey = if (!wasDone) gamificationKey else null
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not update progress. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}

internal fun ExecutingViewModel.logHabitValue(habit: HabitEntity, dateIso: String, value: Double, note: String = "") {
    viewModelScope.launch {
        logHabitValueAwait(habit, dateIso, value, note, allowClearNote = false)
    }
}

internal suspend fun ExecutingViewModel.logHabitValueAwait(
    habit: HabitEntity,
    dateIso: String,
    value: Double,
    note: String = "",
    allowClearNote: Boolean = false
): String? {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return blockReasonMessage(eligibility.reason) ?: "Date is locked for logging"
    }
    val key = "habit_log_${habit.id}_$dateIso"
    if (!activeActionKeys.add(key)) return null
    return try {
        mutationMutex.withLock {
            val cupMl = settings.value.waterCupSizeMl
            val safeValue = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
            val existing = db.habitLogDao().getLog(habit.id, dateIso)
            val expectedState = HabitScheduleEngine.evaluateLogState(habit, safeValue)
            val trimmedNote = note.trim()
            val noteUnchanged = if (allowClearNote) {
                trimmedNote == (existing?.note?.trim().orEmpty())
            } else {
                trimmedNote.isEmpty() || trimmedNote == (existing?.note?.trim().orEmpty())
            }
            if (existing != null &&
                existing.state == expectedState &&
                kotlin.math.abs(existing.recordedValue - safeValue) < 0.0001 &&
                noteUnchanged
            ) {
                return@withLock null
            }
            val outcome = repo.logHabitValueGuarded(
                habit = habit,
                dateIso = dateIso,
                value = safeValue,
                note = note,
                highestObservedDate = highest,
                waterCupSizeMl = cupMl,
                allowClearNote = allowClearNote
            )
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
                blockReasonMessage(outcome.blockReason) ?: "Could not save progress"
            } else {
                prefs.recordObservedDateIfHigher(clock.today().toString())
                refreshHabitAndOptionalReminder(habit)
                val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                val qty = LinkedTrackerEngine.formatQuantity(safeValue, unitLabel)
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "${habit.name}: $qty",
                        habitId = habit.id,
                        dateIso = dateIso,
                        habitOutcome = outcome
                    )
                )
                null
            }
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        val msg = "Could not save progress. Please try again."
        _messages.tryEmit(msg)
        msg
    } finally {
        activeActionKeys.remove(key)
    }
}

internal fun ExecutingViewModel.incrementHabitQuickly(habit: HabitEntity, dateIso: String, delta: Double) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val outcome = repo.incrementHabitValueGuarded(habit.id, dateIso, delta, highest, cupMl)
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshHabitAndOptionalReminder(habit)
                    val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                    val target = HabitScheduleEngine.effectiveTargetValue(habit)
                    val msg = "${habit.name}: ${LinkedTrackerEngine.formatQuantity(outcome.newRecordedValue, unitLabel)} / ${LinkedTrackerEngine.formatQuantity(target, unitLabel)}"
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = msg,
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not update progress. Please try again.")
        }
    }
}

internal fun ExecutingViewModel.setHabitState(habit: HabitEntity, dateIso: String, state: HabitDayState, value: Double = 0.0) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "habit_state_${habit.id}_$dateIso"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val outcome = repo.setHabitExplicitStateGuarded(habit.id, dateIso, state, value, highest, cupMl)
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshHabitAndOptionalReminder(habit)
                    val undoLabel = when (state) {
                        HabitDayState.COMPLETED -> "Completed: ${habit.name}"
                        HabitDayState.INTENTIONALLY_SKIPPED -> "Skipped: ${habit.name}"
                        HabitDayState.PENDING -> "Reset: ${habit.name}"
                        else -> "Updated: ${habit.name}"
                    }
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = undoLabel,
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not update task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}

internal fun ExecutingViewModel.swipeCompleteHabit(habit: HabitEntity, dateIso: String) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "habit_swipe_${habit.id}_$dateIso"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val existing = db.habitLogDao().getLog(habit.id, dateIso)
                val target = HabitScheduleEngine.effectiveTargetValue(habit)
                val isNumeric = habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION
                val alreadyDone = if (isNumeric) {
                    existing?.state == HabitDayState.COMPLETED ||
                        (existing != null &&
                            existing.state != HabitDayState.INTENTIONALLY_SKIPPED &&
                            existing.recordedValue >= target)
                } else {
                    existing?.state == HabitDayState.COMPLETED
                }
                if (alreadyDone) return@withLock

                val outcome = if (isNumeric) {
                    repo.logHabitValueGuarded(
                        habit = habit,
                        dateIso = dateIso,
                        value = maxOf(existing?.recordedValue ?: 0.0, target),
                        note = existing?.note.orEmpty(),
                        highestObservedDate = highest,
                        waterCupSizeMl = cupMl
                    )
                } else {
                    repo.setHabitExplicitStateGuarded(
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = HabitDayState.COMPLETED,
                        value = 1.0,
                        highestObservedDate = highest,
                        waterCupSizeMl = cupMl
                    )
                }
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshHabitAndOptionalReminder(habit)
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Completed: ${habit.name}",
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not complete task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}

internal fun ExecutingViewModel.swipeSkipHabit(habit: HabitEntity, dateIso: String) {
    val highest = currentHighestObservedDate()
    val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
    if (!eligibility.allowed) {
        emitBlockReason(eligibility.reason)
        return
    }
    val key = "habit_swipe_${habit.id}_$dateIso"
    if (!activeActionKeys.add(key)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val existing = db.habitLogDao().getLog(habit.id, dateIso)
                if (existing?.state == HabitDayState.INTENTIONALLY_SKIPPED) return@withLock

                val outcome = repo.setHabitExplicitStateGuarded(
                    habitId = habit.id,
                    dateIso = dateIso,
                    state = HabitDayState.INTENTIONALLY_SKIPPED,
                    value = 0.0,
                    highestObservedDate = highest,
                    waterCupSizeMl = cupMl
                )
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshHabitAndOptionalReminder(habit)
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Skipped: ${habit.name}",
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome
                        )
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _messages.tryEmit("Could not skip task. Please try again.")
        } finally {
            activeActionKeys.remove(key)
        }
    }
}

internal fun ExecutingViewModel.saveHabit(habit: HabitEntity) {
    viewModelScope.launch {
        val result = saveHabitGuarded(habit)
        if (result.isFailure) {
            _messages.tryEmit(
                result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: "Could not save task. Please try again."
            )
        }
    }
}

internal suspend fun ExecutingViewModel.saveHabitGuarded(habit: HabitEntity): Result<Long> {
    return try {
        val savedId = mutationMutex.withLock {
            val resolvedIconKey = `in`.evorez.executing.ui.components.inferHabitIconKey(
                name = habit.name,
                category = habit.category,
                currentKey = habit.iconKey
            )
            val prevSettings = prefs.getSnapshot()
            if (habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE ||
                habit.emoji.isNotBlank() || habit.customColorHex != null
            ) {
                prefs.update { cur ->
                    var next = cur
                    if ((habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE) &&
                        !(cur.notificationsEnabled && cur.habitRemindersEnabled && cur.plannerRemindersEnabled)
                    ) {
                        next = next.copy(
                            notificationsEnabled = true,
                            habitRemindersEnabled = true,
                            plannerRemindersEnabled = true
                        )
                    }
                    if (habit.emoji.isNotBlank()) {
                        val updatedEmojis = (listOf(habit.emoji) + next.recentHabitEmojis.filterNot { it == habit.emoji }).take(12)
                        next = next.copy(recentHabitEmojis = updatedEmojis)
                    }
                    if (habit.customColorHex != null) {
                        val updatedColors = (listOf(habit.customColorHex) + next.recentHabitColorHexes.filterNot { it == habit.customColorHex }).take(8)
                        next = next.copy(recentHabitColorHexes = updatedColors)
                    }
                    next
                }
            }
            val id = withContext(Dispatchers.IO) {
                repo.saveHabit(
                    habit = habit.copy(iconKey = resolvedIconKey),
                    syncTrackerOnNewLinkDateIso = clock.today().toString(),
                    waterCupSizeMl = settings.value.waterCupSizeMl
                )
            }
            val updatedSettings = prefs.getSnapshot()
            val settingsReq = PlatformRefreshPolicy.classifySettingsChange(prevSettings, updatedSettings)
            enqueuePlatformRefresh(
                settingsReq.merge(
                    PlatformRefreshRequest(
                        widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                        reminderHabitIds = if (id > 0L) setOf(id) else emptySet()
                    )
                )
            )
            id
        }
        _messages.tryEmit("Task saved")
        Result.success(savedId)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}

internal fun ExecutingViewModel.duplicateHabit(habit: HabitEntity) {
    viewModelScope.launch {
        val duplicatedId = repo.duplicateHabit(habit)
        val hasReminder = habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                reminderHabitIds = if (hasReminder && duplicatedId > 0L) setOf(duplicatedId) else emptySet()
            )
        )
        _messages.tryEmit("Task duplicated")
    }
}

internal fun ExecutingViewModel.setHabitArchived(habitId: Long, archived: Boolean) {
    viewModelScope.launch {
        repo.setHabitArchived(habitId, archived)
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                reminderHabitIds = setOf(habitId)
            )
        )
        _messages.tryEmit(if (archived) "Task archived (history preserved)" else "Task restored")
    }
}

internal fun ExecutingViewModel.deleteHabit(habitId: Long) {
    viewModelScope.launch {
        repo.deleteHabit(habitId)
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                reminderHabitIds = setOf(habitId)
            )
        )
        _messages.tryEmit("Task deleted")
    }
}

internal fun ExecutingViewModel.reorderHabits(orderedIds: List<Long>) {
    viewModelScope.launch {
        repo.reorderHabits(orderedIds)
        refreshWidgets(WidgetRefreshDomain.HABITS)
    }
}

internal fun ExecutingViewModel.toggleHabitTopThree(habit: HabitEntity) {
    viewModelScope.launch {
        repo.toggleHabitTopThree(habit)
        refreshWidgets(WidgetRefreshDomain.HABITS)
    }
}

internal fun ExecutingViewModel.dismissAtRiskHabit(dismissKey: String) {
    if (dismissKey.isBlank()) return
    viewModelScope.launch {
        prefs.update { cur ->
            val updated = (cur.dismissedRiskHabitKeys + dismissKey).toList().takeLast(200).toSet()
            cur.copy(dismissedRiskHabitKeys = updated)
        }
    }
}

internal fun ExecutingViewModel.unskipHabit(habit: HabitEntity, dateIso: String) {
    setHabitState(habit, dateIso, HabitDayState.PENDING, 0.0)
}

internal fun ExecutingViewModel.linkHabitToTracker(
    habitId: Long,
    trackerId: Long,
    strategy: LinkResolutionStrategy,
    referenceDateIso: String = clock.today().toString()
) {
    viewModelScope.launch {
        val result = linkHabitToTrackerGuarded(habitId, trackerId, strategy, referenceDateIso)
        if (result.isFailure) {
            _messages.tryEmit(
                result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: "Could not link habit to tracker."
            )
        }
    }
}

internal suspend fun ExecutingViewModel.linkHabitToTrackerGuarded(
    habitId: Long,
    trackerId: Long,
    strategy: LinkResolutionStrategy,
    referenceDateIso: String = clock.today().toString()
): Result<Unit> {
    return try {
        val linked = mutationMutex.withLock {
            val cupMl = settings.value.waterCupSizeMl
            withContext(Dispatchers.IO) {
                repo.linkHabitToTracker(habitId, trackerId, strategy, referenceDateIso, cupMl)
            }
        }
        if (linked) {
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.TRACKERS, WidgetRefreshDomain.HABITS),
                    reminderHabitIds = setOf(habitId)
                )
            )
            _messages.tryEmit("Habit linked to tracker")
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Could not link habit to tracker."))
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}

internal fun ExecutingViewModel.unlinkHabitFromTracker(habitId: Long) {
    viewModelScope.launch {
        if (repo.unlinkHabitFromTracker(habitId)) {
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.TRACKERS, WidgetRefreshDomain.HABITS)
                )
            )
            _messages.tryEmit("Tracker unlinked (history preserved)")
        }
    }
}

internal fun ExecutingViewModel.prepareFocusForHabit(habit: HabitEntity, currentRecordedMinutes: Double = 0.0): Boolean {
    val cur = settings.value
    if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
        _messages.tryEmit("Active Focus session preserved")
        return false
    }
    val targetMin = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
    val remainingMin = (targetMin - currentRecordedMinutes.toInt()).coerceAtLeast(1).coerceAtMost(180)
    val mode = if (remainingMin in listOf(15, 25, 30, 45, 50, 60)) FocusModeType.POMODORO else FocusModeType.COUNTDOWN
    viewModelScope.launch {
        prefs.update {
            if (it.activeFocusRunning || it.activeFocusAccumulatedMs > 0L) {
                it
            } else {
                it.copy(
                    activeFocusMode = mode.name,
                    activeFocusPhase = FocusSessionPhase.WORK.name,
                    activeFocusPlannedSeconds = remainingMin * 60,
                    activeFocusLinkedHabitId = habit.id,
                    activeFocusLinkedTaskId = -1L,
                    activeFocusLinkedGoalId = habit.linkedGoalId ?: -1L,
                    activeFocusLinkedBlockId = -1L,
                    activeFocusLabel = habit.name
                )
            }
        }
    }
    return true
}

internal fun ExecutingViewModel.convertInboxItemToHabit(
    item: InboxItemEntity,
    scheduleType: ScheduleType = ScheduleType.DAILY,
    scheduleDaysMask: Int = 0b1111111,
    category: String = "Discipline"
) {
    viewModelScope.launch {
        mutationMutex.withLock {
            val snapshot = repo.convertInboxItemToHabit(
                item = item,
                scheduleType = scheduleType,
                scheduleDaysMask = scheduleDaysMask,
                category = category,
                removeInboxSource = true
            )
            if (snapshot.createdHabitIds.isNotEmpty()) {
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Added habit: ${item.content.take(28)}",
                        dateIso = clock.today().toString(),
                        inboxConversionSnapshot = snapshot
                    )
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }
}

internal fun ExecutingViewModel.applyDiaryReflectionAsHabit(title: String, sourceEntryId: Long?) {
    val clean = title.trim().ifBlank { return }
    viewModelScope.launch {
        val todayIso = clock.today().toString()
        val res = saveHabitGuarded(
            HabitEntity(
                name = clean,
                description = "Habit created from Digital Diary reflection",
                category = "Personal Growth",
                emoji = "✍️",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso,
                durationMinutes = 10
            )
        )
        val habitId = res.getOrNull()
        if (habitId != null && sourceEntryId != null && sourceEntryId > 0L) {
            val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == sourceEntryId }
                ?: DiaryEntryMetaEntity(journalEntryId = sourceEntryId, notebookId = 1L)
            repo.saveDiaryEntryMeta(existing.copy(linkedHabitId = habitId))
        }
        _messages.tryEmit("Created habit \"$clean\"")
    }
}
