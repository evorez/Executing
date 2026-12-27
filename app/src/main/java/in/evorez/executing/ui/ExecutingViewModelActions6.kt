package `in`.evorez.executing.ui
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.TaskEntity
import kotlinx.coroutines.launch

// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every
// call site keeps resolving without an import.

internal fun ExecutingViewModel.applyDiaryReflectionAsTask(title: String, sourceEntryId: Long?) {
    val clean = title.trim().ifBlank { return }
    viewModelScope.launch {
        val todayIso = clock.today().toString()
        val taskId = repo.saveTask(
            TaskEntity(
                title = clean,
                dateIso = todayIso,
                notes = "Created from Digital Diary reflection"
            )
        )
        if (sourceEntryId != null && sourceEntryId > 0L) {
            val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == sourceEntryId }
                ?: DiaryEntryMetaEntity(journalEntryId = sourceEntryId, notebookId = 1L)
            repo.saveDiaryEntryMeta(existing.copy(linkedTaskId = taskId))
        }
        _messages.tryEmit("Added task \"$clean\" to Today")
    }
}
internal fun ExecutingViewModel.applyDiaryReflectionAsGoal(title: String, sourceEntryId: Long?) {
    val clean = title.trim().ifBlank { return }
    viewModelScope.launch {
        val goalId = repo.saveGoal(
            GoalEntity(
                title = clean,
                description = "Goal created from Digital Diary reflection"
            )
        )
        if (sourceEntryId != null && sourceEntryId > 0L) {
            val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == sourceEntryId }
                ?: DiaryEntryMetaEntity(journalEntryId = sourceEntryId, notebookId = 1L)
            repo.saveDiaryEntryMeta(existing.copy(linkedGoalId = goalId))
        }
        _messages.tryEmit("Created goal \"$clean\"")
    }
}
