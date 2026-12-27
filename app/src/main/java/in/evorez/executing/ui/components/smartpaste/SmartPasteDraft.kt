package `in`.evorez.executing.ui.components.smartpaste

import `in`.evorez.executing.domain.engine.CompletedHandlingMode
import `in`.evorez.executing.domain.engine.DuplicateHandlingMode
import `in`.evorez.executing.domain.engine.SmartPasteCandidate
import `in`.evorez.executing.domain.engine.SmartPasteSeparatorMode
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.LocalDate

enum class SmartPasteImportAction(val label: String) {
    ADD_AS_TASKS("Add as Tasks"),
    SAVE_TO_INBOX("Save to Brain Dump Inbox"),
    SAVE_AS_TEMPLATE("Save as Reusable Template"),
    SAVE_TEMPLATE_AND_ADD("Save Template & Add Tasks")
}

data class SmartPasteDraft(
    val rawText: String = "",
    val separatorMode: SmartPasteSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
    val customSeparator: String = "",
    val duplicateMode: DuplicateHandlingMode = DuplicateHandlingMode.KEEP_ALL,
    val completedMode: CompletedHandlingMode = CompletedHandlingMode.IMPORT_AS_PENDING,
    val importAction: SmartPasteImportAction = SmartPasteImportAction.ADD_AS_TASKS,
    val templateName: String = "",
    val templateDescription: String = "",
    val bulkCategory: String = "General",
    val bulkSchedule: ScheduleType = ScheduleType.ONCE,
    val bulkDateIso: String = LocalDate.now().toString(),
    val bulkTimeMinutes: Int? = null,
    val bulkReminderMode: ReminderMode = ReminderMode.NONE,
    val bulkIsTopThree: Boolean = false,
    val candidates: List<SmartPasteCandidate> = emptyList(),
    val isInPreview: Boolean = false
)

internal enum class SmartPasteStep {
    INPUT,
    PREVIEW
}

internal val BulkCategories = listOf(
    "General", "Discipline", "Work", "Study", "Health", "Fitness", "Mindfulness", "Planning"
)

internal val BulkSchedules = listOf(
    ScheduleType.ONCE to "One-time",
    ScheduleType.DAILY to "Daily",
    ScheduleType.WEEKLY_FREQUENCY to "Weekly",
    ScheduleType.MONTHLY_FREQUENCY to "Monthly"
)
