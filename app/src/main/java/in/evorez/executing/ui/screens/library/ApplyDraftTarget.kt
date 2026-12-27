package `in`.evorez.executing.ui.screens.library

import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.domain.model.BookApplyActionType

internal data class ActiveSelectionTarget(
    val sectionId: String,
    val paragraphIndex: Int,
    val fullParagraphText: String,
    val initialStart: Int,
    val initialEnd: Int,
    val existingHighlight: BookHighlightEntity?
)

internal data class ApplyDraftTarget(
    val lessonKey: String,
    val actionType: BookApplyActionType,
    val title: String,
    val notes: String,
    val minutes: Int,
    val targetValue: Double,
    val unit: String,
    val scheduleHint: String,
    val existingDuplicate: BookAppliedActionEntity?
)
