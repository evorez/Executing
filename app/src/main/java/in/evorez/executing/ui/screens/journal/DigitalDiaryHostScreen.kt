package `in`.evorez.executing.ui.screens.journal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.platform.journal.DiaryExportEngine
import `in`.evorez.executing.platform.journal.DiaryPdfThemeMode
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.findFragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface DiaryRouteDestination {
    data object Library : DiaryRouteDestination
    data object Calendar : DiaryRouteDestination
    data object Search : DiaryRouteDestination
    data object Templates : DiaryRouteDestination
    data class Editor(
        val notebookId: Long,
        val entryId: Long? = null,
        val dateIso: String,
        val templateId: String? = null,
        val presetTitle: String? = null,
        val presetBody: String? = null,
        val presetStyle: JournalStyle? = null
    ) : DiaryRouteDestination
}

@Composable
fun DigitalDiaryHostScreen(
    notebooks: List<DiaryNotebookEntity>,
    entries: List<JournalEntryEntity>,
    entryMetaList: List<DiaryEntryMetaEntity>,
    attachments: List<DiaryAttachmentEntity>,
    decorations: List<DiaryDecorationEntity>,
    sketches: List<DiarySketchEntity>,
    bookmarks: List<DiaryBookmarkEntity>,
    voiceAttachments: List<VoiceJournalAttachmentEntity>,
    drafts: List<DiaryDraftEntity>,
    customTemplates: List<DiaryTemplateEntity>,
    diarySettings: DiaryExtensionSettings,
    entitlementState: EntitlementState,
    unlockedNotebookAtMs: Map<Long, Long>,
    todayIso: String,
    reduceMotion: Boolean,
    liteMode: Boolean,
    encryptAtRest: Boolean,
    appLockEnabled: Boolean,
    onEnsureDefaultNotebook: () -> Unit,
    onMarkNotebookUnlocked: (Long) -> Unit,
    onLockNotebookSession: (Long) -> Unit,
    onSaveNotebook: (DiaryNotebookEntity) -> Unit,
    onDuplicateNotebookStructure: (DiaryNotebookEntity) -> Unit = {},
    onTrashNotebook: (Long) -> Unit,
    onRestoreNotebook: (Long) -> Unit,
    onPermanentDeleteNotebook: (Long, Long?) -> Unit,
    onSaveEntryImmediate: suspend (JournalEntryEntity, DiaryEntryMetaEntity) -> Long,
    onMoveEntryToNotebook: (Long, Long) -> Unit,
    onTrashEntry: (Long) -> Unit,
    onSaveAttachment: (DiaryAttachmentEntity) -> Unit,
    onDeleteAttachment: (DiaryAttachmentEntity) -> Unit,
    onSaveDecoration: (DiaryDecorationEntity) -> Unit,
    onDeleteDecoration: (Long) -> Unit,
    onSaveSketch: (DiarySketchEntity) -> Unit,
    onDeleteSketch: (Long) -> Unit,
    onSaveBookmark: (DiaryBookmarkEntity) -> Unit,
    onSaveTemplate: (DiaryTemplateEntity) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onSaveDraft: (DiaryDraftEntity) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onSaveVoiceAttachment: suspend (Long, String, File, Long, String) -> Long,
    onRenameVoiceAttachment: (Long, String) -> Unit,
    onDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit,
    onUndoDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit,
    onApplyReflectionAsTask: (String, Long?) -> Unit,
    onApplyReflectionAsHabit: (String, Long?) -> Unit,
    onApplyReflectionAsGoal: (String, Long?) -> Unit,
    onOpenFocusFromEntry: () -> Unit,
    onUpdateDiarySettings: ((DiaryExtensionSettings) -> DiaryExtensionSettings) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(notebooks.isEmpty()) {
        if (notebooks.isEmpty()) {
            onEnsureDefaultNotebook()
        }
    }

    var destination by remember { mutableStateOf<DiaryRouteDestination>(DiaryRouteDestination.Library) }

    val metaByEntryId = remember(entryMetaList) { entryMetaList.associateBy { it.journalEntryId } }
    val attachmentsByEntryId = remember(attachments) { attachments.groupBy { it.journalEntryId } }
    val decorationsByEntryId = remember(decorations) { decorations.groupBy { it.journalEntryId } }
    val sketchesByEntryId = remember(sketches) { sketches.groupBy { it.journalEntryId } }
    val voiceByEntryId = remember(voiceAttachments) { voiceAttachments.groupBy { it.journalEntryId } }
    val totalVoiceStorageText = remember(voiceAttachments) {
        val total = voiceAttachments.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        VoiceJournalStorage.formatBytesCompact(total)
    }

    val openNotebookWithAuthIfNeeded: (DiaryNotebookEntity, () -> Unit) -> Unit = { targetNb, onUnlocked ->
        if (DiaryPrivacyGuard.isNotebookCurrentlyUnlocked(targetNb, unlockedNotebookAtMs)) {
            onUnlocked()
        } else {
            val activity = context.findFragmentActivity()
            if (activity == null || !AppLockManager.isDeviceAuthAvailable(context)) {
                onShowMessage("Set up a biometric or device PIN screen lock in Android Settings to unlock this notebook.")
            } else {
                AppLockManager.authenticate(
                    activity = activity,
                    title = "Unlock Private Notebook",
                    subtitle = "Verify your identity to open this notebook",
                    onSuccess = {
                        onMarkNotebookUnlocked(targetNb.id)
                        onUnlocked()
                    },
                    onError = { msg -> onShowMessage(msg) }
                )
            }
        }
    }

    when (val dest = destination) {
        DiaryRouteDestination.Library -> {
            DiaryLibraryScreen(
                notebooks = notebooks,
                entries = entries,
                entryMetaList = entryMetaList,
                diarySettings = diarySettings,
                entitlementState = entitlementState,
                encryptAtRest = encryptAtRest,
                unlockedNotebookAtMs = unlockedNotebookAtMs,
                todayIso = todayIso,
                onOpenNotebook = { nb ->
                    onUpdateDiarySettings { it.copy(lastOpenedNotebookId = nb.id) }
                    destination = DiaryRouteDestination.Editor(
                        notebookId = nb.id,
                        entryId = nb.lastOpenedEntryId,
                        dateIso = todayIso
                    )
                },
                onQuickWriteToday = { nb ->
                    onUpdateDiarySettings { it.copy(lastOpenedNotebookId = nb.id) }
                    val todayEntry = entries.firstOrNull { e ->
                        val meta = metaByEntryId[e.id]
                        (meta?.notebookId ?: 1L) == nb.id && meta?.isTrashed != true && e.dateIso == todayIso
                    }
                    destination = DiaryRouteDestination.Editor(
                        notebookId = nb.id,
                        entryId = todayEntry?.id,
                        dateIso = todayIso
                    )
                },
                onMarkNotebookUnlocked = onMarkNotebookUnlocked,
                onLockNotebookSession = onLockNotebookSession,
                onSaveNotebook = onSaveNotebook,
                onDuplicateNotebookStructure = onDuplicateNotebookStructure,
                onTrashNotebook = onTrashNotebook,
                onRestoreNotebook = onRestoreNotebook,
                onPermanentDeleteNotebook = onPermanentDeleteNotebook,
                onOpenCalendar = { destination = DiaryRouteDestination.Calendar },
                onOpenSearch = { destination = DiaryRouteDestination.Search },
                onOpenTemplates = { destination = DiaryRouteDestination.Templates },
                onOpenMemoryEntry = { entry, meta ->
                    val nbId = meta?.notebookId ?: 1L
                    destination = DiaryRouteDestination.Editor(
                        notebookId = nbId,
                        entryId = entry.id,
                        dateIso = entry.dateIso
                    )
                },
                onExportNotebookPdf = { nb ->
                    scope.launch {
                        val nbEntries = entries.filter { e ->
                            val m = metaByEntryId[e.id]
                            (m?.notebookId ?: 1L) == nb.id && m?.isTrashed != true
                        }
                        val res = withContext(Dispatchers.IO) {
                            DiaryExportEngine.exportNotebookPdf(
                                context = context,
                                notebook = nb,
                                entries = nbEntries,
                                metaByEntryId = metaByEntryId,
                                attachmentsByEntryId = attachmentsByEntryId,
                                sketchesByEntryId = sketchesByEntryId,
                                themeMode = DiaryPdfThemeMode.NOTEBOOK_STYLE
                            )
                        }
                        DiaryExportEngine.launchShareSheet(context, res, "Export ${nb.title}")
                    }
                },
                onUpdateDiarySettings = onUpdateDiarySettings,
                onShowMessage = onShowMessage
            )
        }

        DiaryRouteDestination.Calendar -> {
            DiaryCalendarScreen(
                notebooks = notebooks,
                entries = entries,
                entryMetaList = entryMetaList,
                unlockedNotebookAtMs = unlockedNotebookAtMs,
                todayIso = todayIso,
                onBack = { destination = DiaryRouteDestination.Library },
                onOpenEntry = { entry, meta ->
                    val nbId = meta?.notebookId ?: 1L
                    val targetNb = notebooks.firstOrNull { it.id == nbId }
                    if (targetNb != null) {
                        openNotebookWithAuthIfNeeded(targetNb) {
                            destination = DiaryRouteDestination.Editor(
                                notebookId = nbId,
                                entryId = entry.id,
                                dateIso = entry.dateIso
                            )
                        }
                    } else {
                        destination = DiaryRouteDestination.Editor(
                            notebookId = nbId,
                            entryId = entry.id,
                            dateIso = entry.dateIso
                        )
                    }
                },
                onWriteForDate = { selectedIso ->
                    val targetNb = notebooks.firstOrNull { !it.isTrashed && !it.isLocked }
                        ?: notebooks.firstOrNull { !it.isTrashed }
                    if (targetNb != null) {
                        openNotebookWithAuthIfNeeded(targetNb) {
                            destination = DiaryRouteDestination.Editor(
                                notebookId = targetNb.id,
                                entryId = null,
                                dateIso = selectedIso
                            )
                        }
                    }
                }
            )
        }

        DiaryRouteDestination.Search -> {
            DiarySearchScreen(
                notebooks = notebooks,
                entries = entries,
                entryMetaList = entryMetaList,
                attachments = attachments,
                voiceAttachments = voiceAttachments,
                sketches = sketches,
                unlockedNotebookAtMs = unlockedNotebookAtMs,
                onBack = { destination = DiaryRouteDestination.Library },
                onOpenEntry = { entry, meta ->
                    val nbId = meta?.notebookId ?: 1L
                    val targetNb = notebooks.firstOrNull { it.id == nbId }
                    if (targetNb != null) {
                        openNotebookWithAuthIfNeeded(targetNb) {
                            destination = DiaryRouteDestination.Editor(
                                notebookId = nbId,
                                entryId = entry.id,
                                dateIso = entry.dateIso
                            )
                        }
                    } else {
                        destination = DiaryRouteDestination.Editor(
                            notebookId = nbId,
                            entryId = entry.id,
                            dateIso = entry.dateIso
                        )
                    }
                }
            )
        }

        DiaryRouteDestination.Templates -> {
            DiaryTemplatesScreen(
                customTemplates = customTemplates,
                notebooks = notebooks,
                onBack = { destination = DiaryRouteDestination.Library },
                onUseTemplateInNotebook = { nbId, tplId, tplName, tplBody, style ->
                    val targetNb = notebooks.firstOrNull { it.id == nbId }
                    val launch = {
                        destination = DiaryRouteDestination.Editor(
                            notebookId = nbId,
                            entryId = null,
                            dateIso = todayIso,
                            templateId = tplId,
                            presetTitle = tplName,
                            presetBody = tplBody,
                            presetStyle = style
                        )
                    }
                    if (targetNb != null) {
                        openNotebookWithAuthIfNeeded(targetNb, launch)
                    } else {
                        launch()
                    }
                },
                onSaveCustomTemplate = onSaveTemplate,
                onDeleteCustomTemplate = onDeleteTemplate
            )
        }

        is DiaryRouteDestination.Editor -> {
            val nb = notebooks.firstOrNull { it.id == dest.notebookId }
                ?: notebooks.firstOrNull { !it.isTrashed }
                ?: DiaryNotebookEntity(id = 1L, title = "My Diary")
            // Enforce lock if auto-relock expired while editor is open
            if (!DiaryPrivacyGuard.isNotebookCurrentlyUnlocked(nb, unlockedNotebookAtMs)) {
                LaunchedEffect(nb.id) {
                    onLockNotebookSession(nb.id)
                    destination = DiaryRouteDestination.Library
                }
            } else {
                val entriesInNotebook = remember(entries, metaByEntryId, nb.id) {
                    entries.filter { e ->
                        val meta = metaByEntryId[e.id]
                        (meta?.notebookId ?: 1L) == nb.id && meta?.isTrashed != true
                    }
                }
                DiaryEditorScreen(
                    notebook = nb,
                    allNotebooks = notebooks,
                    entriesInNotebook = entriesInNotebook,
                    entryMetaById = metaByEntryId,
                    attachmentsByEntryId = attachmentsByEntryId,
                    decorationsByEntryId = decorationsByEntryId,
                    sketchesByEntryId = sketchesByEntryId,
                    voiceAttachmentsByEntryId = voiceByEntryId,
                    allDrafts = drafts,
                    customTemplates = customTemplates,
                    diarySettings = diarySettings,
                    initialEntryId = dest.entryId,
                    initialDateIso = dest.dateIso,
                    initialTemplateId = dest.templateId,
                    initialPresetTitle = dest.presetTitle,
                    initialPresetBody = dest.presetBody,
                    initialPresetStyle = dest.presetStyle,
                    reduceMotion = reduceMotion,
                    liteMode = liteMode,
                    encryptAtRest = encryptAtRest,
                    appLockEnabled = appLockEnabled,
                    totalVoiceStorageText = totalVoiceStorageText,
                    onBack = {
                        if (nb.isLocked && nb.autoRelockMinutes == 0) {
                            onLockNotebookSession(nb.id)
                        }
                        destination = DiaryRouteDestination.Library
                    },
                    onSaveNotebook = onSaveNotebook,
                    onSaveEntryImmediate = onSaveEntryImmediate,
                    onMoveEntryToNotebook = onMoveEntryToNotebook,
                    onTrashEntry = onTrashEntry,
                    onSaveAttachment = onSaveAttachment,
                    onDeleteAttachment = onDeleteAttachment,
                    onSaveDecoration = onSaveDecoration,
                    onDeleteDecoration = onDeleteDecoration,
                    onSaveSketch = onSaveSketch,
                    onDeleteSketch = onDeleteSketch,
                    onSaveBookmark = onSaveBookmark,
                    onSaveDraft = onSaveDraft,
                    onDeleteDraft = onDeleteDraft,
                    onSaveVoiceAttachment = { entryId, tempFile, dur, voiceTitle ->
                        onSaveVoiceAttachment(entryId, dest.dateIso, tempFile, dur, voiceTitle)
                    },
                    onRenameVoiceAttachment = onRenameVoiceAttachment,
                    onDeleteVoiceAttachment = onDeleteVoiceAttachment,
                    onUndoDeleteVoiceAttachment = onUndoDeleteVoiceAttachment,
                    onApplyReflectionAsTask = onApplyReflectionAsTask,
                    onApplyReflectionAsHabit = onApplyReflectionAsHabit,
                    onApplyReflectionAsGoal = onApplyReflectionAsGoal,
                    onOpenFocusFromEntry = onOpenFocusFromEntry,
                    onShowMessage = onShowMessage
                )
            }
        }
    }
}
