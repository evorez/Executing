package `in`.evorez.executing.ui.components

import `in`.evorez.executing.ui.*
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.SmartNextRecommendation
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.ExecutingHapticsController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@Immutable
data class Phase4Actions(
    val openQuickLogForHabit: (HabitEntity, String) -> Unit = { _, _ -> },
    val openQuickLogForTracker: (PersonalTrackerEntity, String) -> Unit = { _, _ -> },
    val incrementHabitQuickly: (HabitEntity, String, Double) -> Unit = { _, _, _ -> },
    val incrementTrackerQuickly: (Long, String, Double) -> Unit = { _, _, _ -> },
    val launchFocusForHabit: (HabitEntity, Double) -> Unit = { _, _ -> },
    val launchFocusForTask: (TaskEntity) -> Unit = {},
    val launchFocusForPlannerBlock: (PlannerBlockEntity) -> Unit = {},
    val launchFocusForRoutine: (RoutineWithHabits) -> Unit = {},
    val launchFocusForGoal: (GoalEntity) -> Unit = {},
    val openCreateHabitFromTemplate: (String) -> Unit = {},
    val openDayClosing: () -> Unit = {},
    val dismissSmartNextAction: (String) -> Unit = {},
    val executeSmartNextAction: (SmartNextRecommendation) -> Unit = {},
    val openSmartNextDetails: (SmartNextRecommendation) -> Unit = {},
    val linkHabitToTracker: (Long, Long, LinkResolutionStrategy, String) -> Unit = { _, _, _, _ -> },
    val unlinkHabitFromTracker: (Long) -> Unit = {},
    val openStreakDetails: () -> Unit = {},
    val openSmartPaste: (String?) -> Unit = {},
    val openQuickCapture: () -> Unit = {},
    val openInbox: () -> Unit = {},
    val openEveningInboxReview: () -> Unit = {},
    val openTimetableImport: () -> Unit = {},
    val dismissEveningInboxReviewToday: () -> Unit = {},
    val inboxCount: Int = 0,
    val shouldPromptEveningInboxReview: Boolean = false,
    val saveHabitGuarded: (suspend (HabitEntity) -> Result<Long>)? = null,
    val saveTaskGuarded: (suspend (TaskEntity) -> Result<Long>)? = null,
    val savePlannerBlockGuarded: (suspend (PlannerBlockEntity) -> Result<Long>)? = null,
    val linkHabitToTrackerGuarded: (suspend (Long, Long, LinkResolutionStrategy, String) -> Result<Unit>)? = null,
    val swipeCompleteHabit: (HabitEntity, String) -> Unit = { _, _ -> },
    val swipeSkipHabit: (HabitEntity, String) -> Unit = { _, _ -> },
    val unskipHabit: (HabitEntity, String) -> Unit = { _, _ -> },
    val swipeCompleteTask: (TaskEntity) -> Unit = {},
    val swipeSkipTask: (TaskEntity) -> Unit = {},
    val unskipTask: (TaskEntity) -> Unit = {},
    val skippedTaskKeys: Set<String> = emptySet(),
    val featuredBadgeRank: DisciplineRank? = null,
    val highestEarnedRank: DisciplineRank = DisciplineRank.UNRANKED,
    val isMaxAuraActive: Boolean = false,
    val dismissAtRiskHabit: (String) -> Unit = {},
    val openHabitDetailById: (Long) -> Unit = {},
    val toggleFavoriteQuote: (String) -> Unit = {},
    val refreshDailyQuote: () -> Unit = {},
    val hideDailyQuotes: () -> Unit = {},
    val openFlexCard: (`in`.evorez.executing.data.backup.FlexCardCategory) -> Unit = {},
    val openLibrary: () -> Unit = {},
    val openAccountCloudBackup: () -> Unit = {},
    val saveAccountabilityConfig: (Long, `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig) -> Unit = { _, _ -> }
)

val LocalPhase4Actions = staticCompositionLocalOf<Phase4Actions?> { null }

/**
 * Core async habit persistence + optional post-save tracker linking runner.
 *
 * Safety invariants:
 * - If [alreadySavedHabitId] > 0 and [postSaveLink] is present, retry ONLY executes linking
 *   with [alreadySavedHabitId] so a failed post-save link never recreates a duplicate habit.
 * - If [saveHabitGuarded] succeeds and linking fails, [onRecordPersistedHabitId] records the
 *   persisted ID, [onSubmittingChanged](false) resets the guard, drafts remain open, and
 *   [onSuccessHaptic] is NOT invoked.
 * - [CancellationException] is always rethrown after resetting [onSubmittingChanged].
 */
suspend fun executeHabitEditorSave(
    phase4Actions: Phase4Actions?,
    candidate: HabitEntity,
    alreadySavedHabitId: Long? = null,
    postSaveLink: Triple<Long, LinkResolutionStrategy, String>? = null,
    onRecordPersistedHabitId: (Long) -> Unit = {},
    onEnsureRemindersEnabled: (() -> Unit)? = null,
    onSuccessHaptic: () -> Unit = {},
    onFallbackSyncSave: (HabitEntity) -> Unit = {},
    onPersistedClose: (Long) -> Unit = {},
    onSubmittingChanged: (Boolean) -> Unit = {},
    onError: (String?) -> Unit = {}
) {
    onError(null)
    val guardedSave = phase4Actions?.saveHabitGuarded
    if (guardedSave == null) {
        try {
            onFallbackSyncSave(candidate)
            onSuccessHaptic()
        } catch (ce: CancellationException) {
            onSubmittingChanged(false)
            throw ce
        } catch (err: Throwable) {
            onSubmittingChanged(false)
            onError(
                err.message?.takeIf { it.isNotBlank() }
                    ?: "Could not save. Please try again."
            )
        }
        return
    }

    val safeCandidate = if (candidate.id == 0L && alreadySavedHabitId != null && alreadySavedHabitId > 0L) {
        candidate.copy(id = alreadySavedHabitId)
    } else {
        candidate
    }

    val savedId: Long = if (alreadySavedHabitId != null && alreadySavedHabitId > 0L && postSaveLink != null) {
        // Habit was already persisted in an earlier attempt where post-save linking failed.
        // Never re-insert or duplicate the habit on link retry.
        alreadySavedHabitId
    } else {
        val saveResult = try {
            guardedSave(safeCandidate)
        } catch (ce: CancellationException) {
            onSubmittingChanged(false)
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
        if (saveResult.isFailure) {
            onSubmittingChanged(false)
            onError(
                saveResult.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: "Could not save. Please try again."
            )
            return
        }
        val persistedId = saveResult.getOrDefault(safeCandidate.id)
        if (persistedId > 0L) {
            onRecordPersistedHabitId(persistedId)
        }
        persistedId
    }

    if (postSaveLink != null) {
        val (trackerId, strategy, dateIso) = postSaveLink
        val guardedLink = phase4Actions.linkHabitToTrackerGuarded
        if (guardedLink != null) {
            val linkResult = try {
                guardedLink(savedId, trackerId, strategy, dateIso)
            } catch (ce: CancellationException) {
                onSubmittingChanged(false)
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
            if (linkResult.isFailure) {
                onSubmittingChanged(false)
                onError(
                    linkResult.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                        ?: "Saved task, but failed to link tracker. Tap retry to link without duplicating."
                )
                return
            }
        } else {
            phase4Actions.linkHabitToTracker(savedId, trackerId, strategy, dateIso)
        }
    }

    if (safeCandidate.reminderEnabled || safeCandidate.reminderMode != ReminderMode.NONE) {
        onEnsureRemindersEnabled?.invoke()
    }
    onSuccessHaptic()
    onPersistedClose(savedId)
}

fun submitHabitEditorSave(
    scope: CoroutineScope,
    phase4Actions: Phase4Actions?,
    candidate: HabitEntity,
    alreadySavedHabitId: Long? = null,
    postSaveLink: Triple<Long, LinkResolutionStrategy, String>? = null,
    onRecordPersistedHabitId: (Long) -> Unit = {},
    onEnsureRemindersEnabled: (() -> Unit)?,
    haptics: ExecutingHapticsController?,
    onFallbackSyncSave: (HabitEntity) -> Unit,
    onPersistedClose: (Long) -> Unit,
    onSubmittingChanged: (Boolean) -> Unit,
    onError: (String?) -> Unit
) {
    scope.launch {
        executeHabitEditorSave(
            phase4Actions = phase4Actions,
            candidate = candidate,
            alreadySavedHabitId = alreadySavedHabitId,
            postSaveLink = postSaveLink,
            onRecordPersistedHabitId = onRecordPersistedHabitId,
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSuccessHaptic = { haptics?.saveSuccess() },
            onFallbackSyncSave = onFallbackSyncSave,
            onPersistedClose = onPersistedClose,
            onSubmittingChanged = onSubmittingChanged,
            onError = onError
        )
    }
}

suspend fun executeTaskEntitySave(
    saveTaskGuarded: (suspend (TaskEntity) -> Result<Long>)?,
    candidate: TaskEntity,
    onSuccessHaptic: () -> Unit = {},
    onFallbackSyncSave: (TaskEntity) -> Unit = {},
    onPersistedClose: (Long) -> Unit = {},
    onSubmittingChanged: (Boolean) -> Unit = {},
    onError: (String?) -> Unit = {}
) {
    onError(null)
    if (saveTaskGuarded == null) {
        try {
            onFallbackSyncSave(candidate)
            onSuccessHaptic()
            onPersistedClose(candidate.id)
        } catch (ce: CancellationException) {
            onSubmittingChanged(false)
            throw ce
        } catch (err: Throwable) {
            onSubmittingChanged(false)
            onError(err.message?.takeIf { it.isNotBlank() } ?: "Could not save task.")
        }
        return
    }
    val result = try {
        saveTaskGuarded(candidate)
    } catch (ce: CancellationException) {
        onSubmittingChanged(false)
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
    if (result.isSuccess) {
        onSuccessHaptic()
        onPersistedClose(result.getOrDefault(candidate.id))
    } else {
        onSubmittingChanged(false)
        onError(result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() } ?: "Could not save task.")
    }
}

suspend fun executePlannerBlockSave(
    savePlannerBlockGuarded: (suspend (PlannerBlockEntity) -> Result<Long>)?,
    candidate: PlannerBlockEntity,
    onSuccessHaptic: () -> Unit = {},
    onFallbackSyncSave: (PlannerBlockEntity) -> Unit = {},
    onPersistedClose: (Long) -> Unit = {},
    onSubmittingChanged: (Boolean) -> Unit = {},
    onError: (String?) -> Unit = {}
) {
    onError(null)
    if (savePlannerBlockGuarded == null) {
        try {
            onFallbackSyncSave(candidate)
            onSuccessHaptic()
            onPersistedClose(candidate.id)
        } catch (ce: CancellationException) {
            onSubmittingChanged(false)
            throw ce
        } catch (err: Throwable) {
            onSubmittingChanged(false)
            onError(err.message?.takeIf { it.isNotBlank() } ?: "Could not save time block.")
        }
        return
    }
    val result = try {
        savePlannerBlockGuarded(candidate)
    } catch (ce: CancellationException) {
        onSubmittingChanged(false)
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
    if (result.isSuccess) {
        onSuccessHaptic()
        onPersistedClose(result.getOrDefault(candidate.id))
    } else {
        onSubmittingChanged(false)
        onError(result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() } ?: "Could not save time block.")
    }
}
