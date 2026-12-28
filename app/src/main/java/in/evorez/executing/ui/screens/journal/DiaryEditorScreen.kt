package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.domain.engine.DiaryTextMetrics
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.engine.DiaryPaginationEngine
import `in`.evorez.executing.domain.model.CustomReaderTheme
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiaryOpeningAnimation
import `in`.evorez.executing.domain.model.DiaryReadingMode
import `in`.evorez.executing.domain.model.DiaryTemplateCatalog
import `in`.evorez.executing.domain.model.DiaryTextAlignment
import `in`.evorez.executing.domain.model.DiaryWeatherOption
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReaderPageAnimation
import `in`.evorez.executing.platform.journal.DiaryExportEngine
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.platform.journal.DiaryPdfThemeMode
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.findHostActivity
import `in`.evorez.executing.ui.screens.library.BookPageCurlCanvas
import `in`.evorez.executing.ui.screens.library.BookReaderThemeResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryEditorScreen(
    notebook: DiaryNotebookEntity,
    allNotebooks: List<DiaryNotebookEntity>,
    entriesInNotebook: List<JournalEntryEntity>,
    entryMetaById: Map<Long, DiaryEntryMetaEntity>,
    attachmentsByEntryId: Map<Long, List<DiaryAttachmentEntity>>,
    decorationsByEntryId: Map<Long, List<DiaryDecorationEntity>>,
    sketchesByEntryId: Map<Long, List<DiarySketchEntity>>,
    voiceAttachmentsByEntryId: Map<Long, List<VoiceJournalAttachmentEntity>>,
    allDrafts: List<DiaryDraftEntity>,
    customTemplates: List<DiaryTemplateEntity>,
    diarySettings: DiaryExtensionSettings,
    initialEntryId: Long?,
    initialDateIso: String,
    initialTemplateId: String?,
    initialPresetTitle: String? = null,
    initialPresetBody: String? = null,
    initialPresetStyle: JournalStyle? = null,
    reduceMotion: Boolean,
    liteMode: Boolean,
    encryptAtRest: Boolean,
    appLockEnabled: Boolean,
    totalVoiceStorageText: String,
    onBack: () -> Unit,
    onSaveNotebook: (DiaryNotebookEntity) -> Unit,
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
    onSaveDraft: (DiaryDraftEntity) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onSaveVoiceAttachment: suspend (Long, File, Long, String) -> Long,
    onRenameVoiceAttachment: (Long, String) -> Unit,
    onDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit,
    onUndoDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit,
    onApplyReflectionAsTask: (String, Long?) -> Unit,
    onApplyReflectionAsHabit: (String, Long?) -> Unit,
    onApplyReflectionAsGoal: (String, Long?) -> Unit,
    onOpenFocusFromEntry: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var appearance by remember(notebook.id, notebook.appearanceJson) {
        mutableStateOf(DiaryExportEngine.parseAppearance(notebook.appearanceJson))
    }

    // Strict FLAG_SECURE while viewing a locked notebook
    val needsSecure = DiaryPrivacyGuard.requiresSecureFlag(
        openNotebook = notebook,
        screenshotProtectionEnabled = diarySettings.screenshotProtectionForLockedPages
    )
    DisposableEffect(needsSecure, appLockEnabled) {
        val activity = context.findHostActivity()
        if (needsSecure && activity != null) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (needsSecure && !appLockEnabled && activity != null) {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    // Optional Cover-Opening Transition (skippable on tap, respects Reduced Motion & Lite Mode)
    val shouldAnimateCover = remember(notebook.id, appearance.openingAnimation, reduceMotion, liteMode) {
        !reduceMotion && !liteMode && appearance.openingAnimation == DiaryOpeningAnimation.REALISTIC_COVER
    }
    var showOpeningOverlay by remember(notebook.id) { mutableStateOf(shouldAnimateCover) }
    val coverFlipProgress = remember(notebook.id) { Animatable(0f) }
    LaunchedEffect(notebook.id, showOpeningOverlay) {
        if (showOpeningOverlay) {
            coverFlipProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            showOpeningOverlay = false
        }
    }

    // Active Entry Resolution & Session Key (prevents 0L -> savedId from wiping live typing)
    val sortedEntries = remember(entriesInNotebook) {
        entriesInNotebook.sortedWith(
            compareByDescending<JournalEntryEntity> { entryMetaById[it.id]?.isPinned == true }
                .thenByDescending { it.dateIso }
                .thenByDescending { it.updatedAtMillis }
        )
    }
    var editorSessionKey by remember(notebook.id, initialEntryId) { mutableIntStateOf(0) }
    var activeEntryId by remember(notebook.id, initialEntryId) {
        mutableStateOf(
            initialEntryId ?: sortedEntries.firstOrNull { it.dateIso == initialDateIso }?.id ?: 0L
        )
    }

    val existingEntry = remember(activeEntryId, sortedEntries) {
        sortedEntries.firstOrNull { it.id == activeEntryId }
    }
    val existingMeta = remember(activeEntryId, entryMetaById) {
        entryMetaById[activeEntryId]
    }

    val initialTemplate = remember(initialTemplateId) {
        initialTemplateId?.let { DiaryTemplateCatalog.findBuiltIn(it) }
    }

    var dateIso by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingEntry?.dateIso ?: initialDateIso)
    }
    var title by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(
            existingEntry?.title ?: if (editorSessionKey == 0) initialPresetTitle.orEmpty() else ""
        )
    }
    var bodyField by remember(notebook.id, initialEntryId, editorSessionKey) {
        val text = existingEntry?.content
            ?: if (editorSessionKey == 0) (initialPresetBody ?: initialTemplate?.bodyTemplate ?: "") else ""
        val anchor = existingMeta?.lastCursorOffset?.coerceIn(0, text.length) ?: text.length
        mutableStateOf(TextFieldValue(text = text, selection = TextRange(anchor)))
    }
    var tagsCsv by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingEntry?.tagsCsv ?: "")
    }
    var moodLevel by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingEntry?.moodLevel)
    }
    var moodIntensity by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingMeta?.moodIntensity)
    }
    var weatherOption by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(DiaryWeatherOption.fromCode(existingMeta?.weatherCode))
    }
    var selectedStyle by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(
            existingEntry?.style
                ?: initialPresetStyle
                ?: initialTemplate?.defaultStyle
                ?: JournalStyle.FREE_WRITING
        )
    }
    var isFavorite by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingMeta?.isFavorite ?: false)
    }
    var isBookmarked by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingMeta?.isBookmarked ?: false)
    }
    var isPinned by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableStateOf(existingMeta?.isPinned ?: false)
    }
    var writingGoalWords by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableIntStateOf(existingMeta?.writingGoalWords ?: 0)
    }
    var lastReadPageAnchorOffset by remember(notebook.id, initialEntryId, editorSessionKey) {
        mutableIntStateOf(existingMeta?.lastReadPageAnchorOffset ?: 0)
    }

    // Bounded Undo / Redo Stack (capped both by snapshot count and total retained chars <= 300k)
    val undoStack = remember(notebook.id, initialEntryId, editorSessionKey) { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember(notebook.id, initialEntryId, editorSessionKey) { mutableStateListOf<TextFieldValue>() }
    var lastCommittedSnapshot by remember(notebook.id, initialEntryId, editorSessionKey) { mutableStateOf(bodyField.text) }

    val trimUndoBudget: () -> Unit = {
        val maxTotalChars = 300_000
        while (undoStack.size > 60 || (undoStack.size > 1 && undoStack.sumOf { it.text.length } > maxTotalChars)) {
            undoStack.removeAt(0)
        }
    }

    val updateBodyWithUndo: (TextFieldValue) -> Unit = { next ->
        if (next.text != bodyField.text) {
            if (undoStack.isEmpty() || (next.text.length - lastCommittedSnapshot.length).let { it < -1 || it > 1 } || undoStack.lastOrNull()?.text != bodyField.text) {
                undoStack.add(bodyField)
                trimUndoBudget()
                redoStack.clear()
                lastCommittedSnapshot = next.text
            }
        }
        bodyField = next
    }

    // Draft recovery check
    val draftKey = remember(notebook.id, activeEntryId, dateIso) {
        if (activeEntryId > 0L) "entry_$activeEntryId" else "new_${notebook.id}_$dateIso"
    }
    val pendingDraft = remember(allDrafts, draftKey, existingEntry?.updatedAtMillis, bodyField.text) {
        allDrafts.firstOrNull { d ->
            d.draftKey == draftKey &&
                d.content.isNotBlank() &&
                d.content != bodyField.text &&
                d.updatedAtMillis > (existingEntry?.updatedAtMillis ?: 0L)
        }
    }
    var dismissedDraftBanner by remember(draftKey) { mutableStateOf(false) }

    // Measured Text Layout Result for real baseline alignment
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // UI Sheets / Toggles
    var isDistractionFree by remember { mutableStateOf(false) }
    var isMarkdownPreview by remember { mutableStateOf(false) }
    var showAaStudio by remember { mutableStateOf(false) }
    var showEntryDrawer by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showStickerSheet by remember { mutableStateOf(false) }
    var editingSketch by remember { mutableStateOf<DiarySketchEntity?>(null) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var showMoveNotebookDialog by remember { mutableStateOf(false) }
    var showApplyReflectionSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showWritingGoalDialog by remember { mutableStateOf(false) }
    var showJumpToPageDialog by remember { mutableStateOf(false) }
    var deletedPhotoUndo by remember { mutableStateOf<DiaryAttachmentEntity?>(null) }
    var showSaveIndicator by remember(notebook.id, initialEntryId, editorSessionKey) { mutableStateOf(false) }
    var saveErrorMessage by remember(notebook.id, initialEntryId, editorSessionKey) { mutableStateOf<String?>(null) }
    var hasDirtyChanges by remember(notebook.id, initialEntryId, editorSessionKey) { mutableStateOf(false) }
    var editRevision by remember(notebook.id, initialEntryId, editorSessionKey) { mutableIntStateOf(0) }
    val persistMutex = remember { Mutex() }

    val markDirty: () -> Unit = {
        hasDirtyChanges = true
        editRevision++
        showSaveIndicator = false
        saveErrorMessage = null
    }

    val currentAttachments = attachmentsByEntryId[activeEntryId].orEmpty()
    val currentDecorations = decorationsByEntryId[activeEntryId].orEmpty()
    val currentSketches = sketchesByEntryId[activeEntryId].orEmpty()
    val currentVoices = voiceAttachmentsByEntryId[activeEntryId].orEmpty()

    val persistCurrentEntry: suspend () -> Long = {
        persistMutex.withLock {
            val now = System.currentTimeMillis()
            val targetSession = editorSessionKey
            val revAtStart = editRevision
            val snapEntryId = activeEntryId
            val snapDateIso = dateIso
            val snapTitle = title.trim()
            val snapBody = bodyField.text
            val snapStyle = selectedStyle
            val snapTags = tagsCsv.trim()
            val snapMood = moodLevel
            val snapMoodIntensity = moodIntensity
            val snapWeather = weatherOption.code
            val snapFav = isFavorite
            val snapBookmarked = isBookmarked
            val snapPinned = isPinned
            val snapGoal = writingGoalWords
            val snapCursor = bodyField.selection.start
            val snapPageAnchor = lastReadPageAnchorOffset
            val snapDraftKey = if (snapEntryId > 0L) "entry_$snapEntryId" else "new_${notebook.id}_$snapDateIso"

            val shouldPersist = snapEntryId > 0L || snapTitle.isNotBlank() || snapBody.isNotBlank()
            if (!shouldPersist) {
                0L
            } else {
                val baseEntry = (if (snapEntryId > 0L) sortedEntries.firstOrNull { it.id == snapEntryId } else null)
                    ?: JournalEntryEntity(
                        id = snapEntryId,
                        dateIso = snapDateIso,
                        content = snapBody,
                        createdAtMillis = now
                    )
                val updatedEntry = baseEntry.copy(
                    id = snapEntryId,
                    dateIso = snapDateIso,
                    title = snapTitle,
                    content = snapBody,
                    style = snapStyle,
                    tagsCsv = snapTags,
                    moodLevel = snapMood,
                    updatedAtMillis = now
                )
                val baseMeta = (if (snapEntryId > 0L) entryMetaById[snapEntryId] else null)
                    ?: DiaryEntryMetaEntity(
                        journalEntryId = snapEntryId,
                        notebookId = notebook.id
                    )
                val updatedMeta = baseMeta.copy(
                    journalEntryId = snapEntryId,
                    notebookId = notebook.id,
                    weatherCode = snapWeather,
                    moodIntensity = snapMoodIntensity,
                    isFavorite = snapFav,
                    isBookmarked = snapBookmarked,
                    isPinned = snapPinned,
                    writingGoalWords = snapGoal,
                    templateId = initialTemplateId ?: baseMeta.templateId,
                    lastCursorOffset = snapCursor,
                    lastReadPageAnchorOffset = snapPageAnchor,
                    updatedAtMillis = now
                )
                val saveRes = runCatching { onSaveEntryImmediate(updatedEntry, updatedMeta) }
                val savedId = saveRes.getOrNull() ?: 0L
                if (saveRes.isSuccess && savedId > 0L) {
                    if (editorSessionKey == targetSession) {
                        if (activeEntryId == 0L) {
                            activeEntryId = savedId
                        }
                        onDeleteDraft(snapDraftKey)
                        if (editRevision == revAtStart) {
                            hasDirtyChanges = false
                            showSaveIndicator = true
                            saveErrorMessage = null
                        }
                    }
                    savedId
                } else {
                    if (editorSessionKey == targetSession) {
                        showSaveIndicator = false
                        saveErrorMessage = "Save failed — tap to retry"
                    }
                    0L
                }
            }
        }
    }

    // Debounced Autosave to durable Draft + DB.
    //
    // The wait comes first, on purpose: this effect restarts on every keystroke, so writing the draft
    // before the delay meant one Room write per character — a stutter you can feel, and draft rows
    // churning while the user is still typing. Now nothing touches disk until typing pauses.
    LaunchedEffect(editRevision, editorSessionKey) {
        if (!hasDirtyChanges) return@LaunchedEffect
        delay(400)
        onSaveDraft(
            DiaryDraftEntity(
                draftKey = draftKey,
                journalEntryId = activeEntryId,
                notebookId = notebook.id,
                dateIso = dateIso,
                title = title,
                content = bodyField.text,
                tagsCsv = tagsCsv,
                moodLevel = moodLevel,
                moodIntensity = moodIntensity,
                weatherCode = weatherOption.code,
                styleName = selectedStyle.name,
                cursorOffset = bodyField.selection.start
            )
        )
        delay(450)
        persistCurrentEntry()
    }

    // Flush on lifecycle pause / stop
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if ((event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) && hasDirtyChanges) {
                scope.launch { persistCurrentEntry() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        scope.launch {
            deletedPhotoUndo?.let { onDeleteAttachment(it); deletedPhotoUndo = null }
            if (hasDirtyChanges) persistCurrentEntry()
            onBack()
        }
    }

    // Photo Picker & SAF Fallback (EXIF-stripped)
    val handleAddPhotoUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                val ensuredId = persistCurrentEntry().takeIf { it > 0L } ?: run {
                    val created = onSaveEntryImmediate(
                        JournalEntryEntity(dateIso = dateIso, title = title.ifBlank { "Photo Entry" }, content = bodyField.text),
                        DiaryEntryMetaEntity(journalEntryId = 0L, notebookId = notebook.id)
                    )
                    activeEntryId = created
                    created
                }
                val imported = withContext(Dispatchers.IO) {
                    DiaryMediaStorage.importStrippedImageFromUri(
                        context = context,
                        sourceUri = uri,
                        isCustomCover = false,
                        encryptAtRest = encryptAtRest || notebook.isLocked
                    )
                }
                if (imported != null) {
                    onSaveAttachment(
                        DiaryAttachmentEntity(
                            journalEntryId = ensuredId,
                            kind = "POLAROID",
                            relativePath = imported.first,
                            rotationDegrees = listOf(-2.5f, 1.8f, -1.2f, 2.2f).random(),
                            sortOrder = currentAttachments.size,
                            sizeBytes = imported.second,
                            isEncryptedFile = imported.third
                        )
                    )
                } else {
                    onShowMessage("Could not import image")
                }
            }
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handleAddPhotoUri
    )
    val safPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleAddPhotoUri
    )

    // Words & Reading stats — one pass over the text per change instead of a regex split that
    // allocated a list of every word on every keystroke (the stutter the owner reported).
    val wordsCount = remember(bodyField.text) { DiaryTextMetrics.countWords(bodyField.text) }
    val readMinutes = remember(wordsCount) { DiaryTextMetrics.readMinutes(wordsCount) }

    val paperTextColor = Color(appearance.inkColorHex).copy(alpha = appearance.penOpacity)
    val isDarkPaper = appearance.effectiveIsDarkPaper()
    val secondaryInk = if (isDarkPaper) Color(0xFFB4BAC6) else Color(0xFF5D626D)

    val safeInsets = rememberSafeAreaInsets()
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!isDistractionFree) {
                    TopAppBar(
                        windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                        title = {
                            Column(modifier = Modifier.clickable { showEntryDrawer = true }) {
                                Text(
                                    text = notebook.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = when {
                                        saveErrorMessage != null -> "Save failed • tap Save"
                                        hasDirtyChanges -> "Unsaved • $dateIso"
                                        showSaveIndicator -> "Saved • $dateIso"
                                        else -> "$dateIso • ${sortedEntries.size} pages"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (saveErrorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        deletedPhotoUndo?.let { onDeleteAttachment(it); deletedPhotoUndo = null }
                                        if (hasDirtyChanges) persistCurrentEntry()
                                        onBack()
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                            }
                        },
                        actions = {
                            if (hasDirtyChanges || saveErrorMessage != null) {
                                IconButton(onClick = { scope.launch { persistCurrentEntry() } }) {
                                    Icon(Icons.Rounded.Save, contentDescription = stringResource(R.string.a11y_save_now))
                                }
                            }
                            IconButton(onClick = { showEntryDrawer = true }) {
                                Icon(Icons.Rounded.ListAlt, contentDescription = stringResource(R.string.a11y_pages_in_notebook))
                            }
                            IconButton(
                                onClick = {
                                    val nextMode = if (appearance.readingMode == DiaryReadingMode.CONTINUOUS) {
                                        DiaryReadingMode.PHYSICAL_PAGES
                                    } else {
                                        DiaryReadingMode.CONTINUOUS
                                    }
                                    val updated = appearance.copy(readingMode = nextMode)
                                    appearance = updated
                                    val json = Json { encodeDefaults = true }.encodeToString(updated)
                                    onSaveNotebook(notebook.copy(appearanceJson = json))
                                }
                            ) {
                                Icon(
                                    imageVector = if (appearance.readingMode == DiaryReadingMode.PHYSICAL_PAGES) {
                                        Icons.Rounded.Edit
                                    } else {
                                        Icons.Rounded.MenuBook
                                    },
                                    contentDescription = stringResource(R.string.a11y_toggle_physical_pages_write)
                                )
                            }
                            IconButton(onClick = { isMarkdownPreview = !isMarkdownPreview }) {
                                Icon(
                                    imageVector = if (isMarkdownPreview) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                                    contentDescription = stringResource(R.string.a11y_toggle_markdown_preview)
                                )
                            }
                            // Compact type chip: 40dp visual footprint, Material3 keeps the 48dp touch target.
                            IconButton(
                                onClick = { showAaStudio = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.ui_aa),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { isDistractionFree = true }) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = stringResource(R.string.a11y_distraction_free_mode))
                            }
                            IconButton(onClick = { showExportSheet = true }) {
                                Icon(Icons.Rounded.IosShare, contentDescription = stringResource(R.string.a11y_export))
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (appearance.readingMode == DiaryReadingMode.PHYSICAL_PAGES) {
                    // PHYSICAL PAGES READING MODE (reusing BookPageCurlCanvas + DiaryPaginationEngine)
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val widthPx = with(density) { maxWidth.toPx() }
                        val heightPx = with(density) { maxHeight.toPx() }
                        val pages = remember(bodyField.text, appearance, widthPx, heightPx) {
                            DiaryPaginationEngine.paginate(
                                content = bodyField.text,
                                appearance = appearance,
                                viewportWidthPx = widthPx,
                                viewportHeightPx = heightPx,
                                density = density.density
                            )
                        }
                        var currentPageIndex by remember(editorSessionKey, pages.size) {
                            mutableIntStateOf(
                                DiaryPaginationEngine.resolvePageIndexForCharOffset(
                                    pages,
                                    if (lastReadPageAnchorOffset > 0) lastReadPageAnchorOffset else bodyField.selection.start
                                )
                            )
                        }
                        val clampedPage = currentPageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))

                        val readerTheme = remember(appearance.paperMaterial, appearance.customPaperHex, appearance.inkColorHex) {
                            BookReaderThemeResolver.fromCustom(
                                CustomReaderTheme(
                                    paperBgHex = appearance.effectivePaperHex(),
                                    textHex = appearance.inkColorHex,
                                    headingHex = appearance.inkColorHex
                                )
                            )
                        }

                        BookPageCurlCanvas(
                            currentPageIndex = clampedPage,
                            pageCount = pages.size,
                            animationMode = ReaderPageAnimation.PAPER_TURN,
                            directionRtl = false,
                            reduceMotion = reduceMotion,
                            liteMode = liteMode,
                            selectionActive = false,
                            theme = readerTheme,
                            onPageChange = { nextIdx ->
                                currentPageIndex = nextIdx
                                lastReadPageAnchorOffset = DiaryPaginationEngine.resolveCharOffsetForPage(pages, nextIdx)
                                markDirty()
                            },
                            onCenterTap = {
                                // Switch seamlessly back to Continuous Editing anchored at this page's start
                                val pageAnchor = pages.getOrNull(clampedPage)?.startCharOffset ?: 0
                                bodyField = bodyField.copy(
                                    selection = TextRange(pageAnchor.coerceIn(0, bodyField.text.length))
                                )
                                val updated = appearance.copy(readingMode = DiaryReadingMode.CONTINUOUS)
                                appearance = updated
                                onSaveNotebook(notebook.copy(appearanceJson = Json { encodeDefaults = true }.encodeToString(updated)))
                            },
                            onUserInteraction = {}
                        ) { pageIdx ->
                            val page = pages.getOrNull(pageIdx)
                            var pageTextLayout by remember(pageIdx) { mutableStateOf<TextLayoutResult?>(null) }
                            DiaryPaperSurface(
                                appearance = appearance,
                                textLayoutResult = pageTextLayout,
                                textVerticalPaddingPx = with(density) { 56.dp.toPx() },
                                liteMode = liteMode,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = appearance.horizontalMarginDp.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        if (appearance.showHeader && pageIdx == 0) {
                                            Text(
                                                text = "$dateIso  •  ${title.ifBlank { notebook.title }}",
                                                color = secondaryInk,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Spacer(Modifier.height(10.dp))
                                        }
                                        Text(
                                            text = page?.text.orEmpty(),
                                            color = paperTextColor,
                                            style = TextStyle(
                                                fontFamily = resolveDiaryFontFamily(appearance.fontCategory),
                                                fontSize = appearance.fontSizeSp.sp,
                                                fontWeight = FontWeight(appearance.textWeight),
                                                lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp,
                                                letterSpacing = appearance.letterSpacingEm.sp,
                                                textAlign = when (appearance.textAlignment) {
                                                    DiaryTextAlignment.CENTER -> TextAlign.Center
                                                    DiaryTextAlignment.END -> TextAlign.End
                                                    DiaryTextAlignment.JUSTIFY -> TextAlign.Justify
                                                    DiaryTextAlignment.START -> TextAlign.Start
                                                }
                                            ),
                                            onTextLayout = { result ->
                                                if (pageTextLayout?.layoutInput?.text != result.layoutInput.text) {
                                                    pageTextLayout = result
                                                }
                                            }
                                        )
                                    }
                                    if (appearance.showPageNumbers) {
                                        Text(
                                            text = "Page ${pageIdx + 1} of ${pages.size}  •  Tap to jump  •  Tap center to edit",
                                            color = secondaryInk,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showJumpToPageDialog = true }
                                        )
                                    }
                                }
                            }
                        }

                        if (showJumpToPageDialog) {
                            var pageInput by remember(clampedPage) { mutableStateOf("${clampedPage + 1}") }
                            AlertDialog(
                                onDismissRequest = { showJumpToPageDialog = false },
                                title = { Text("Jump to Page (1–${pages.size})") },
                                text = {
                                    OutlinedTextField(
                                        value = pageInput,
                                        onValueChange = { pageInput = it.filter(Char::isDigit).take(4) },
                                        label = { Text(stringResource(R.string.ui_page_number)) },
                                        singleLine = true
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            val target = (pageInput.toIntOrNull() ?: 1).coerceIn(1, pages.size) - 1
                                            currentPageIndex = target
                                            lastReadPageAnchorOffset = DiaryPaginationEngine.resolveCharOffsetForPage(pages, target)
                                            markDirty()
                                            showJumpToPageDialog = false
                                        }
                                    ) { Text(stringResource(R.string.ui_go)) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showJumpToPageDialog = false }) { Text(stringResource(R.string.a11y_cancel)) }
                                }
                            )
                        }
                    }
                } else {
                    // CONTINUOUS DISTRACTION-FREE WRITING CANVAS
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (saveErrorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { scope.launch { persistCurrentEntry() } }
                            ) {
                                Text(
                                    text = saveErrorMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Crash-safe Draft Recovery Banner
                        if (pendingDraft != null && !dismissedDraftBanner) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stringResource(R.string.ui_unsaved_draft_recovered),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            title = pendingDraft.title
                                            bodyField = TextFieldValue(
                                                text = pendingDraft.content,
                                                selection = TextRange(pendingDraft.cursorOffset.coerceIn(0, pendingDraft.content.length))
                                            )
                                            markDirty()
                                            dismissedDraftBanner = true
                                        }
                                    ) {
                                        Text(stringResource(R.string.ui_restore))
                                    }
                                    TextButton(
                                        onClick = {
                                            onDeleteDraft(draftKey)
                                            dismissedDraftBanner = true
                                        }
                                    ) {
                                        Text(stringResource(R.string.a11y_discard))
                                    }
                                }
                            }
                        }

                        // Find & Replace Bar
                        AnimatedVisibility(visible = showFindReplace) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = findQuery,
                                            onValueChange = { findQuery = it },
                                            placeholder = { Text(stringResource(R.string.ui_find)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = replaceQuery,
                                            onValueChange = { replaceQuery = it },
                                            placeholder = { Text(stringResource(R.string.ui_replace_2)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { showFindReplace = false }) {
                                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close_find))
                                        }
                                    }
                                    val matchCount = if (findQuery.isBlank()) 0 else {
                                        Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE)
                                            .findAll(bodyField.text).count()
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("$matchCount matches", fontSize = 12.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(
                                                enabled = matchCount > 0,
                                                onClick = {
                                                    val idx = bodyField.text.indexOf(findQuery, ignoreCase = true)
                                                    if (idx >= 0) {
                                                        val replaced = bodyField.text.replaceRange(idx, idx + findQuery.length, replaceQuery)
                                                        updateBodyWithUndo(TextFieldValue(replaced, TextRange(idx + replaceQuery.length)))
                                                        markDirty()
                                                    }
                                                }
                                            ) { Text(stringResource(R.string.ui_replace_1)) }
                                            TextButton(
                                                enabled = matchCount > 0,
                                                onClick = {
                                                    val replaced = bodyField.text.replace(findQuery, replaceQuery, ignoreCase = true)
                                                    updateBodyWithUndo(TextFieldValue(replaced, TextRange(replaced.length)))
                                                    markDirty()
                                                }
                                            ) { Text(stringResource(R.string.ui_replace_all)) }
                                        }
                                    }
                                }
                            }
                        }

                        // Scrollable Realistic Paper Surface
                        Box(modifier = Modifier.weight(1f)) {
                            val scrollState = rememberScrollState()
                            val headerReservePx = with(density) { 104.dp.toPx() }
                            DiaryPaperSurface(
                                appearance = appearance,
                                textLayoutResult = textLayoutResult,
                                textVerticalPaddingPx = headerReservePx,
                                liteMode = liteMode,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                        .padding(
                                            start = appearance.horizontalMarginDp.dp + safeInsets.start,
                                            end = appearance.horizontalMarginDp.dp + safeInsets.end,
                                            top = if (isDistractionFree) safeInsets.top + 16.dp else 16.dp,
                                            bottom = if (isDistractionFree) safeInsets.effectiveBottomWithIme + 16.dp else 16.dp
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Paper Header (Date, Weather, Mood, Favorite, Bookmark)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                append(dateIso)
                                                if (weatherOption != DiaryWeatherOption.NONE) append("  ${weatherOption.emoji}")
                                                moodLevel?.let { lvl ->
                                                    val e = mapOf(1 to "😔", 2 to "😕", 3 to "😌", 4 to "🙂", 5 to "✨")[lvl].orEmpty()
                                                    append("  $e")
                                                }
                                            },
                                            color = secondaryInk,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    isPinned = !isPinned
                                                    markDirty()
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = stringResource(R.string.a11y_pin_page),
                                                    tint = if (isPinned) Color(notebook.ribbonColorHex) else secondaryInk,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    isFavorite = !isFavorite
                                                    markDirty()
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                    contentDescription = stringResource(R.string.a11y_favorite_page),
                                                    tint = if (isFavorite) Color(0xFFF59E0B) else secondaryInk,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    isBookmarked = !isBookmarked
                                                    markDirty()
                                                    if (isBookmarked && activeEntryId > 0L) {
                                                        onSaveBookmark(
                                                            DiaryBookmarkEntity(
                                                                notebookId = notebook.id,
                                                                journalEntryId = activeEntryId,
                                                                label = title.ifBlank { dateIso },
                                                                charOffset = bodyField.selection.start
                                                            )
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                    contentDescription = stringResource(R.string.a11y_bookmark_page),
                                                    tint = if (isBookmarked) Color(notebook.ribbonColorHex) else secondaryInk,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Decorations Strip (Stickers, Washi, Sticky Notes, Stamps)
                                    DiaryDecorationStrip(
                                        decorations = currentDecorations,
                                        dateIso = dateIso,
                                        onUpdateDecoration = onSaveDecoration,
                                        onDeleteDecoration = onDeleteDecoration
                                    )

                                    // Entry Title directly on paper
                                    BasicTextField(
                                        value = title,
                                        onValueChange = {
                                            title = it.take(90)
                                            markDirty()
                                        },
                                        singleLine = true,
                                        cursorBrush = SolidColor(paperTextColor),
                                        textStyle = TextStyle(
                                            color = paperTextColor,
                                            fontFamily = resolveDiaryFontFamily(appearance.fontCategory),
                                            fontSize = (appearance.fontSizeSp + 4f).sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        decorationBox = { inner ->
                                            if (title.isEmpty()) {
                                                Text(stringResource(R.string.ui_page_title_optional),
                                                    color = secondaryInk.copy(alpha = 0.6f),
                                                    fontFamily = resolveDiaryFontFamily(appearance.fontCategory),
                                                    fontSize = (appearance.fontSizeSp + 4f).sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Main Distraction-Free Paper Editor with real measured TextLayoutResult
                                    val inkGlow = if (isDarkPaper && appearance.subtleGlowOnDarkPaper) {
                                        Shadow(color = paperTextColor.copy(alpha = 0.4f), blurRadius = 6f)
                                    } else {
                                        null
                                    }
                                    if (isMarkdownPreview) {
                                        DiaryMarkdownPreviewContent(
                                            markdown = bodyField.text,
                                            appearance = appearance,
                                            textColor = paperTextColor,
                                            secondaryInk = secondaryInk,
                                            accentColor = Color(notebook.ribbonColorHex),
                                            onToggleChecklistLine = { lineIndex ->
                                                val lines = bodyField.text.split("\n").toMutableList()
                                                if (lineIndex in lines.indices) {
                                                    val line = lines[lineIndex]
                                                    val toggled = when {
                                                        line.startsWith("- [ ] ") -> "- [x] " + line.removePrefix("- [ ] ")
                                                        line.startsWith("- [x] ", ignoreCase = true) -> "- [ ] " + line.substring(6)
                                                        else -> line
                                                    }
                                                    lines[lineIndex] = toggled
                                                    val nextText = lines.joinToString("\n")
                                                    updateBodyWithUndo(
                                                        TextFieldValue(
                                                            text = nextText,
                                                            selection = TextRange(nextText.length.coerceAtMost(bodyField.selection.start))
                                                        )
                                                    )
                                                    markDirty()
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 300.dp)
                                        )
                                    } else {
                                        BasicTextField(
                                            value = bodyField,
                                            onValueChange = { next ->
                                                updateBodyWithUndo(next)
                                                markDirty()
                                            },
                                            cursorBrush = SolidColor(paperTextColor),
                                            textStyle = TextStyle(
                                                color = paperTextColor,
                                                fontFamily = resolveDiaryFontFamily(appearance.fontCategory),
                                                fontSize = appearance.fontSizeSp.sp,
                                                fontWeight = FontWeight(appearance.textWeight),
                                                lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp,
                                                letterSpacing = appearance.letterSpacingEm.sp,
                                                shadow = inkGlow,
                                                textAlign = when (appearance.textAlignment) {
                                                    DiaryTextAlignment.CENTER -> TextAlign.Center
                                                    DiaryTextAlignment.END -> TextAlign.End
                                                    DiaryTextAlignment.JUSTIFY -> TextAlign.Justify
                                                    DiaryTextAlignment.START -> TextAlign.Start
                                                }
                                            ),
                                            // Writing state on every layout pass restarts composition and
                                            // shows up as the caret blinking/flickering while typing. Only
                                            // a genuinely new text layout is worth a state write.
                                            onTextLayout = { result ->
                                                if (textLayoutResult?.layoutInput?.text != result.layoutInput.text) {
                                                    textLayoutResult = result
                                                }
                                            },
                                            decorationBox = { inner ->
                                                if (bodyField.text.isEmpty()) {
                                                    Text(
                                                        text = initialTemplate?.prompts?.firstOrNull()
                                                            ?: "Begin writing freely...",
                                                        color = secondaryInk.copy(alpha = 0.55f),
                                                        fontFamily = resolveDiaryFontFamily(appearance.fontCategory),
                                                        fontSize = appearance.fontSizeSp.sp,
                                                        lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                                                    )
                                                }
                                                inner()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 300.dp)
                                        )
                                    }

                                    // Embedded Photos / Polaroids
                                    val undoTarget = deletedPhotoUndo
                                    if (undoTarget != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(stringResource(R.string.ui_photo_removed), fontSize = 12.sp)
                                                Row {
                                                    TextButton(
                                                        onClick = {
                                                            deletedPhotoUndo = null
                                                        }
                                                    ) { Text(stringResource(R.string.ui_restore)) }
                                                    TextButton(
                                                        onClick = {
                                                            onDeleteAttachment(undoTarget)
                                                            deletedPhotoUndo = null
                                                        }
                                                    ) { Text(stringResource(R.string.a11y_dismiss)) }
                                                }
                                            }
                                        }
                                    }
                                    if (currentAttachments.isNotEmpty()) {
                                        val sortedAtts = currentAttachments
                                            .filter { it.id != deletedPhotoUndo?.id }
                                            .sortedWith(compareBy<DiaryAttachmentEntity> { it.sortOrder }.thenBy { it.id })
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(sortedAtts, key = { it.id }) { att ->
                                                val idx = sortedAtts.indexOfFirst { it.id == att.id }
                                                DiaryPhotoCard(
                                                    attachment = att,
                                                    onTogglePolaroid = {
                                                        val nextKind = if (att.kind == "POLAROID") "PHOTO" else "POLAROID"
                                                        onSaveAttachment(att.copy(kind = nextKind))
                                                    },
                                                    onRotate = {
                                                        onSaveAttachment(att.copy(rotationDegrees = (att.rotationDegrees + 3f) % 9f - 4f))
                                                    },
                                                    onEditCaption = { cap ->
                                                        onSaveAttachment(att.copy(caption = cap))
                                                    },
                                                    onUpdateCrop = { cropJson ->
                                                        onSaveAttachment(att.copy(cropJson = cropJson))
                                                    },
                                                    onMoveEarlier = if (idx > 0) {
                                                        {
                                                            val prev = sortedAtts[idx - 1]
                                                            onSaveAttachment(att.copy(sortOrder = idx - 1))
                                                            onSaveAttachment(prev.copy(sortOrder = idx))
                                                        }
                                                    } else null,
                                                    onMoveLater = if (idx in 0 until sortedAtts.lastIndex) {
                                                        {
                                                            val next = sortedAtts[idx + 1]
                                                            onSaveAttachment(att.copy(sortOrder = idx + 1))
                                                            onSaveAttachment(next.copy(sortOrder = idx))
                                                        }
                                                    } else null,
                                                    onDelete = {
                                                        deletedPhotoUndo?.let { prev -> onDeleteAttachment(prev) }
                                                        deletedPhotoUndo = att
                                                    },
                                                    modifier = Modifier.width(176.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Embedded Vector Sketches
                                    if (currentSketches.isNotEmpty()) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(currentSketches, key = { it.id }) { sk ->
                                                Box(
                                                    modifier = Modifier
                                                        .width(140.dp)
                                                        .aspectRatio(0.85f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .border(1.dp, secondaryInk.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                                        .clickable { editingSketch = sk }
                                                ) {
                                                    DiarySketchPreviewThumbnail(
                                                        strokesJson = sk.strokesJson,
                                                        paperColorHex = appearance.effectivePaperHex(),
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    IconButton(
                                                        onClick = { onDeleteSketch(sk.id) },
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .size(26.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_delete_sketch), modifier = Modifier.size(15.dp), tint = secondaryInk)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Embedded Voice Diary Section (reuses existing VoiceJournalEditorSection)
                                    if (!isDistractionFree) {
                                        VoiceJournalEditorSection(
                                            attachments = currentVoices,
                                            totalVoiceStorageText = totalVoiceStorageText,
                                            encryptAudioFiles = encryptAtRest || notebook.isLocked,
                                            onEnsureEntrySaved = {
                                                val id = persistCurrentEntry()
                                                if (id > 0L) id else {
                                                    val created = onSaveEntryImmediate(
                                                        JournalEntryEntity(dateIso = dateIso, title = title.ifBlank { "Voice Note" }, content = bodyField.text),
                                                        DiaryEntryMetaEntity(journalEntryId = 0L, notebookId = notebook.id)
                                                    )
                                                    activeEntryId = created
                                                    created
                                                }
                                            },
                                            onSaveVoiceAttachment = onSaveVoiceAttachment,
                                            onRenameVoiceAttachment = onRenameVoiceAttachment,
                                            onDeleteVoiceAttachment = onDeleteVoiceAttachment,
                                            onUndoDeleteVoiceAttachment = onUndoDeleteVoiceAttachment
                                        )

                                        // Mood, Weather, Tags & Writing Stats Card
                                        Surface(
                                            color = if (isDarkPaper) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "$wordsCount words • ${bodyField.text.length} chars • ~$readMinutes min read",
                                                        fontSize = 11.sp,
                                                        color = secondaryInk
                                                    )
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        TextButton(onClick = { showWritingGoalDialog = true }) {
                                                            Text(
                                                                if (writingGoalWords > 0) "Goal: $writingGoalWords" else "Set Goal",
                                                                fontSize = 11.sp
                                                            )
                                                        }
                                                        TextButton(onClick = { showApplyReflectionSheet = true }) {
                                                            Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(stringResource(R.string.ui_apply), fontSize = 11.sp)
                                                        }
                                                    }
                                                }
                                                if (writingGoalWords > 0) {
                                                    val pct = (wordsCount.toFloat() / writingGoalWords.toFloat()).coerceIn(0f, 1f)
                                                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                                                }
                                                // Mood row
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(stringResource(R.string.ui_mood_2), fontSize = 11.sp, color = secondaryInk)
                                                    listOf(1 to "😔", 2 to "😕", 3 to "😌", 4 to "🙂", 5 to "✨").forEach { (lvl, em) ->
                                                        FilterChip(
                                                            selected = moodLevel == lvl,
                                                            onClick = {
                                                                moodLevel = if (moodLevel == lvl) null else lvl
                                                                markDirty()
                                                            },
                                                            label = { Text(em) }
                                                        )
                                                    }
                                                }
                                                // Weather row
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(stringResource(R.string.ui_weather), fontSize = 11.sp, color = secondaryInk)
                                                    DiaryWeatherOption.entries.filter { it != DiaryWeatherOption.NONE }.forEach { w ->
                                                        FilterChip(
                                                            selected = weatherOption == w,
                                                            onClick = {
                                                                weatherOption = if (weatherOption == w) DiaryWeatherOption.NONE else w
                                                                markDirty()
                                                            },
                                                            label = { Text("${w.emoji} ${w.label}", fontSize = 11.sp) }
                                                        )
                                                    }
                                                }
                                                // Tags
                                                OutlinedTextField(
                                                    value = tagsCsv,
                                                    onValueChange = {
                                                        tagsCsv = it.take(120)
                                                        markDirty()
                                                    },
                                                    label = { Text(stringResource(R.string.ui_tags_comma_separated)) },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(48.dp))
                                }
                            }

                            // Exit distraction-free floating chip
                            if (isDistractionFree) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = safeInsets.top + 8.dp, end = safeInsets.end + 12.dp)
                                ) {
                                    IconButton(onClick = { isDistractionFree = false }) {
                                        Icon(Icons.Rounded.FullscreenExit, contentDescription = stringResource(R.string.a11y_exit_distraction_free))
                                    }
                                }
                            }
                        }

                        // Subtle Formatting & Stationery Toolbar
                        if (!isDistractionFree) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .imePadding()
                                        .padding(bottom = safeInsets.bottom)
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        enabled = undoStack.isNotEmpty(),
                                        onClick = {
                                            if (undoStack.isNotEmpty()) {
                                                redoStack.add(bodyField)
                                                bodyField = undoStack.removeAt(undoStack.lastIndex)
                                                markDirty()
                                            }
                                        }
                                    ) { Icon(Icons.Rounded.Undo, contentDescription = stringResource(R.string.a11y_undo)) }
                                    IconButton(
                                        enabled = redoStack.isNotEmpty(),
                                        onClick = {
                                            if (redoStack.isNotEmpty()) {
                                                undoStack.add(bodyField)
                                                trimUndoBudget()
                                                bodyField = redoStack.removeAt(redoStack.lastIndex)
                                                markDirty()
                                            }
                                        }
                                    ) { Icon(Icons.Rounded.Redo, contentDescription = stringResource(R.string.a11y_redo)) }
                                    IconButton(onClick = { showFindReplace = !showFindReplace }) {
                                        Icon(Icons.Rounded.FindReplace, contentDescription = stringResource(R.string.a11y_find_replace))
                                    }

                                    // Markdown formatting chips
                                    listOf(
                                        "H1" to "# ",
                                        "H2" to "## ",
                                        "B" to "**bold**",
                                        "I" to "_italic_",
                                        "Hi" to "==highlight==",
                                        "Quote" to "> ",
                                        "•" to "- ",
                                        "1." to "1. ",
                                        "☑" to "- [ ] ",
                                        "Link" to "[link](https://)",
                                        "---" to "\n---\n"
                                    ).forEach { (label, token) ->
                                        TextButton(
                                            onClick = {
                                                val pos = bodyField.selection.start.coerceIn(0, bodyField.text.length)
                                                val nextText = bodyField.text.substring(0, pos) + token + bodyField.text.substring(pos)
                                                updateBodyWithUndo(TextFieldValue(nextText, TextRange(pos + token.length)))
                                                markDirty()
                                            }
                                        ) {
                                            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    }

                                    // Media & Stationery Actions
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }.onFailure {
                                                safPhotoLauncher.launch(arrayOf("image/*"))
                                            }
                                        }
                                    ) { Icon(Icons.Rounded.PhotoLibrary, contentDescription = stringResource(R.string.a11y_add_photo)) }

                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val ensuredId = persistCurrentEntry().takeIf { it > 0L } ?: run {
                                                    val created = onSaveEntryImmediate(
                                                        JournalEntryEntity(dateIso = dateIso, title = title.ifBlank { "Sketch Entry" }, content = bodyField.text),
                                                        DiaryEntryMetaEntity(journalEntryId = 0L, notebookId = notebook.id)
                                                    )
                                                    activeEntryId = created
                                                    created
                                                }
                                                editingSketch = DiarySketchEntity(journalEntryId = ensuredId, pageIndex = currentSketches.size)
                                            }
                                        }
                                    ) { Icon(Icons.Rounded.Draw, contentDescription = stringResource(R.string.a11y_handwriting_sketch)) }

                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val ensuredId = persistCurrentEntry().takeIf { it > 0L } ?: run {
                                                    val created = onSaveEntryImmediate(
                                                        JournalEntryEntity(dateIso = dateIso, title = title, content = bodyField.text),
                                                        DiaryEntryMetaEntity(journalEntryId = 0L, notebookId = notebook.id)
                                                    )
                                                    activeEntryId = created
                                                    created
                                                }
                                                activeEntryId = ensuredId
                                                showStickerSheet = true
                                            }
                                        }
                                    ) { Icon(Icons.Rounded.AutoAwesome, contentDescription = stringResource(R.string.a11y_stickers_stationery)) }

                                    IconButton(onClick = { showTemplatePicker = true }) {
                                        Icon(Icons.Rounded.HistoryEdu, contentDescription = stringResource(R.string.a11y_apply_template))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional Non-Blocking 3D Cover-Opening Transition Overlay (tap anywhere to skip)
        if (showOpeningOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - coverFlipProgress.value) * 0.65f))
                    .clickable { showOpeningOverlay = false },
                contentAlignment = Alignment.Center
            ) {
                DiaryCoverCanvas(
                    title = notebook.title,
                    subtitle = notebook.subtitle,
                    coverId = notebook.coverId,
                    customCoverPath = notebook.customCoverPath,
                    customCoverConfig = parseCustomCoverConfig(notebook.customCoverConfigJson),
                    ribbonColorHex = notebook.ribbonColorHex,
                    isLocked = false,
                    isUnlocked = true,
                    modifier = Modifier
                        .width(230.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            rotationY = -105f * coverFlipProgress.value
                            cameraDistance = 14f * density.density
                            alpha = (1f - coverFlipProgress.value * 0.85f).coerceIn(0f, 1f)
                        }
                )
            }
        }
    }

    // Aa Ink & Typography Studio
    if (showAaStudio) {
        DiaryTypographyStudioSheet(
            initialAppearance = appearance,
            onDismiss = { showAaStudio = false },
            onApply = { updated ->
                appearance = updated
                val json = Json { encodeDefaults = true }.encodeToString(updated)
                onSaveNotebook(notebook.copy(appearanceJson = json))
                showAaStudio = false
            }
        )
    }

    // Notebook Pages Switcher Drawer Sheet
    if (showEntryDrawer) {
        ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
            onDismissRequest = { showEntryDrawer = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pages in \"${notebook.title}\"", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = {
                            scope.launch {
                                if (hasDirtyChanges) persistCurrentEntry()
                                activeEntryId = 0L
                                editorSessionKey++
                                showEntryDrawer = false
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ui_new_page))
                    }
                }
                if (activeEntryId > 0L) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    persistCurrentEntry()
                                    val dupTitle = if (title.isBlank()) "Copy" else "${title.trim()} (Copy)".take(85)
                                    val now = System.currentTimeMillis()
                                    val newId = onSaveEntryImmediate(
                                        JournalEntryEntity(
                                            id = 0L,
                                            dateIso = dateIso,
                                            title = dupTitle,
                                            content = bodyField.text,
                                            style = selectedStyle,
                                            tagsCsv = tagsCsv,
                                            moodLevel = moodLevel,
                                            createdAtMillis = now,
                                            updatedAtMillis = now
                                        ),
                                        DiaryEntryMetaEntity(
                                            journalEntryId = 0L,
                                            notebookId = notebook.id,
                                            weatherCode = weatherOption.code,
                                            moodIntensity = moodIntensity,
                                            writingGoalWords = writingGoalWords,
                                            updatedAtMillis = now
                                        )
                                    )
                                    if (newId > 0L) {
                                        activeEntryId = newId
                                        editorSessionKey++
                                    }
                                    showEntryDrawer = false
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ui_duplicate))
                        }
                        OutlinedButton(onClick = { showEntryDrawer = false; showMoveNotebookDialog = true }) {
                            Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ui_move_page))
                        }
                        OutlinedButton(
                            onClick = {
                                onTrashEntry(activeEntryId)
                                showEntryDrawer = false
                                activeEntryId = 0L
                                editorSessionKey++
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ui_trash_page))
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedEntries, key = { it.id }) { e ->
                        val isCurrent = e.id == activeEntryId
                        Surface(
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        if (hasDirtyChanges) persistCurrentEntry()
                                        activeEntryId = e.id
                                        editorSessionKey++
                                        showEntryDrawer = false
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${e.dateIso} • ${e.title.ifBlank { "Untitled Page" }}",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = e.content.ifBlank { "(Empty page)" },
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Sketch Canvas Dialog
    val sketchTarget = editingSketch
    if (sketchTarget != null) {
        DiarySketchCanvasDialog(
            initialStrokesJson = sketchTarget.strokesJson,
            appearance = appearance,
            onDismiss = { editingSketch = null },
            onSave = { strokesJson ->
                onSaveSketch(sketchTarget.copy(strokesJson = strokesJson))
                editingSketch = null
            }
        )
    }

    // Stickers & Stationery Sheet
    if (showStickerSheet && activeEntryId > 0L) {
        DiaryStickersAndStationerySheet(
            journalEntryId = activeEntryId,
            dateIso = dateIso,
            onDismiss = { showStickerSheet = false },
            onAddDecoration = onSaveDecoration
        )
    }

    // Quick Template Applicator
    if (showTemplatePicker) {
        ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = { showTemplatePicker = false }) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Text(stringResource(R.string.ui_insert_diary_template), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(DiaryTemplateCatalog.BUILT_IN_TEMPLATES, key = { it.id }) { tpl ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextBody = if (bodyField.text.isBlank()) tpl.bodyTemplate else "${bodyField.text}\n\n${tpl.bodyTemplate}"
                                updateBodyWithUndo(TextFieldValue(nextBody, TextRange(nextBody.length)))
                                selectedStyle = tpl.defaultStyle
                                markDirty()
                                showTemplatePicker = false
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(tpl.name, fontWeight = FontWeight.SemiBold)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    // Move Entry to Another Notebook
    if (showMoveNotebookDialog && activeEntryId > 0L) {
        val candidates = allNotebooks.filter { !it.isTrashed && it.id != notebook.id }
        AlertDialog(
            onDismissRequest = { showMoveNotebookDialog = false },
            title = { Text(stringResource(R.string.ui_move_page_to_notebook)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (candidates.isEmpty()) {
                        Text(stringResource(R.string.ui_create_another_notebook_first_to_move_pages_between_noteb))
                    } else {
                        candidates.forEach { target ->
                            OutlinedButton(
                                onClick = {
                                    onMoveEntryToNotebook(activeEntryId, target.id)
                                    showMoveNotebookDialog = false
                                    onBack()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(target.title)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoveNotebookDialog = false }) { Text(stringResource(R.string.a11y_close)) }
            }
        )
    }

    // Apply This Reflection -> Task / Habit / Goal / Focus
    if (showApplyReflectionSheet) {
        var actionText by remember(bodyField.text, title) {
            mutableStateOf(title.ifBlank { bodyField.text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().take(70) })
        }
        AlertDialog(
            onDismissRequest = { showApplyReflectionSheet = false },
            title = { Text(stringResource(R.string.ui_apply_this_reflection)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = actionText,
                        onValueChange = { actionText = it.take(100) },
                        label = { Text(stringResource(R.string.ui_action_title)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = actionText.isNotBlank(),
                        onClick = {
                            onApplyReflectionAsTask(actionText.trim(), activeEntryId.takeIf { it > 0L })
                            showApplyReflectionSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.ui_create_task)) }
                    OutlinedButton(
                        enabled = actionText.isNotBlank(),
                        onClick = {
                            onApplyReflectionAsHabit(actionText.trim(), activeEntryId.takeIf { it > 0L })
                            showApplyReflectionSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.ui_create_habit)) }
                    OutlinedButton(
                        enabled = actionText.isNotBlank(),
                        onClick = {
                            onApplyReflectionAsGoal(actionText.trim(), activeEntryId.takeIf { it > 0L })
                            showApplyReflectionSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.a11y_create_goal)) }
                    OutlinedButton(
                        onClick = {
                            showApplyReflectionSheet = false
                            onOpenFocusFromEntry()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.shortcut_focus_long)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showApplyReflectionSheet = false }) { Text(stringResource(R.string.a11y_cancel)) }
            }
        )
    }

    // Export Sheet (PDF / Printable / Markdown / TXT / PNG — with privacy notice if notebook is locked)
    if (showExportSheet) {
        ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = { showExportSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.ui_export_share), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (notebook.isLocked) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp)) {
                        Text(stringResource(R.string.ui_this_notebook_is_protected_exported_files_outside_executi),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        scope.launch {
                            persistCurrentEntry()
                            val res = withContext(Dispatchers.IO) {
                                DiaryExportEngine.exportNotebookPdf(
                                    context = context,
                                    notebook = notebook,
                                    entries = sortedEntries,
                                    metaByEntryId = entryMetaById,
                                    attachmentsByEntryId = attachmentsByEntryId,
                                    sketchesByEntryId = sketchesByEntryId,
                                    themeMode = DiaryPdfThemeMode.NOTEBOOK_STYLE
                                )
                            }
                            showExportSheet = false
                            DiaryExportEngine.launchShareSheet(context, res, "Export Notebook PDF")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Notebook-Style PDF (${sortedEntries.size} pages)") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            persistCurrentEntry()
                            val res = withContext(Dispatchers.IO) {
                                DiaryExportEngine.exportNotebookPdf(
                                    context = context,
                                    notebook = notebook,
                                    entries = sortedEntries,
                                    metaByEntryId = entryMetaById,
                                    attachmentsByEntryId = attachmentsByEntryId,
                                    sketchesByEntryId = sketchesByEntryId,
                                    themeMode = DiaryPdfThemeMode.PRINTABLE_INK_SAVING
                                )
                            }
                            showExportSheet = false
                            DiaryExportEngine.launchShareSheet(context, res, "Printable PDF")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.ui_printable_clean_pdf)) }

                val snapshotEntry = existingEntry ?: JournalEntryEntity(
                    id = activeEntryId,
                    dateIso = dateIso,
                    title = title,
                    content = bodyField.text,
                    tagsCsv = tagsCsv
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    DiaryExportEngine.exportEntryPlainText(context, notebook.title, snapshotEntry, asMarkdown = true)
                                }
                                showExportSheet = false
                                DiaryExportEngine.launchShareSheet(context, res, "Export Markdown")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.ui_markdown_md)) }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    DiaryExportEngine.exportEntryPlainText(context, notebook.title, snapshotEntry, asMarkdown = false)
                                }
                                showExportSheet = false
                                DiaryExportEngine.launchShareSheet(context, res, "Export Text")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.ui_plain_text)) }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    DiaryExportEngine.exportEntryPngSnapshot(context, notebook, snapshotEntry)
                                }
                                showExportSheet = false
                                DiaryExportEngine.launchShareSheet(context, res, "Share Page Image")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.ui_png_page)) }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showWritingGoalDialog) {
        var goalText by remember(writingGoalWords) {
            mutableStateOf(if (writingGoalWords > 0) writingGoalWords.toString() else "500")
        }
        AlertDialog(
            onDismissRequest = { showWritingGoalDialog = false },
            title = { Text(stringResource(R.string.ui_page_writing_goal)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Off", 250 to "250w", 500 to "500w", 1000 to "1000w").forEach { (w, lbl) ->
                            FilterChip(
                                selected = writingGoalWords == w,
                                onClick = {
                                    writingGoalWords = w
                                    markDirty()
                                    showWritingGoalDialog = false
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.filter(Char::isDigit).take(5) },
                        label = { Text(stringResource(R.string.ui_custom_words)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        writingGoalWords = (goalText.toIntOrNull() ?: 0).coerceIn(0, 50_000)
                        markDirty()
                        showWritingGoalDialog = false
                    }
                ) { Text(stringResource(R.string.ui_set)) }
            },
            dismissButton = {
                TextButton(onClick = { showWritingGoalDialog = false }) { Text(stringResource(R.string.a11y_cancel)) }
            }
        )
    }
}

private fun parseDiaryInlineMarkdown(
    text: String,
    accentColor: Color
) = buildAnnotatedString {
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|_[^_]+_|==[^=]+==|`[^`]+`|\[[^\]]+\]\([^)]+\))""")
    var cursor = 0
    for (m in tokenRegex.findAll(text)) {
        if (m.range.first > cursor) {
            append(text.substring(cursor, m.range.first))
        }
        val raw = m.value
        when {
            raw.startsWith("**") && raw.endsWith("**") && raw.length > 4 -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(raw.substring(2, raw.length - 2))
                pop()
            }
            raw.startsWith("_") && raw.endsWith("_") && raw.length > 2 -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append(raw.substring(1, raw.length - 1))
                pop()
            }
            raw.startsWith("==") && raw.endsWith("==") && raw.length > 4 -> {
                pushStyle(SpanStyle(background = accentColor.copy(alpha = 0.24f)))
                append(raw.substring(2, raw.length - 2))
                pop()
            }
            raw.startsWith("`") && raw.endsWith("`") && raw.length > 2 -> {
                pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color.Gray.copy(alpha = 0.16f)))
                append(raw.substring(1, raw.length - 1))
                pop()
            }
            raw.startsWith("[") -> {
                val splitIdx = raw.indexOf("](")
                if (splitIdx > 1) {
                    pushStyle(SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline))
                    append(raw.substring(1, splitIdx))
                    pop()
                } else {
                    append(raw)
                }
            }
            else -> append(raw)
        }
        cursor = m.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

@Composable
private fun DiaryMarkdownPreviewContent(
    markdown: String,
    appearance: DiaryNotebookAppearance,
    textColor: Color,
    secondaryInk: Color,
    accentColor: Color,
    onToggleChecklistLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = resolveDiaryFontFamily(appearance.fontCategory)
    val lines = remember(markdown) { markdown.split("\n") }
    val numberedRegex = remember { Regex("""^(\d+\.)\s+(.*)$""") }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (markdown.isBlank()) {
            Text(stringResource(R.string.ui_nothing_to_preview_yet),
                color = secondaryInk.copy(alpha = 0.6f),
                fontFamily = fontFamily,
                fontSize = appearance.fontSizeSp.sp
            )
            return@Column
        }
        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trimStart()
            val numMatch = numberedRegex.matchEntire(trimmed)
            when {
                trimmed == "---" || trimmed == "***" -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(1.dp)
                        .background(secondaryInk.copy(alpha = 0.35f))
                )
                trimmed.startsWith("### ") -> Text(
                    text = parseDiaryInlineMarkdown(trimmed.removePrefix("### "), accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = (appearance.fontSizeSp + 2f).sp,
                    fontWeight = FontWeight.Bold
                )
                trimmed.startsWith("## ") -> Text(
                    text = parseDiaryInlineMarkdown(trimmed.removePrefix("## "), accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = (appearance.fontSizeSp + 4f).sp,
                    fontWeight = FontWeight.Bold
                )
                trimmed.startsWith("# ") -> Text(
                    text = parseDiaryInlineMarkdown(trimmed.removePrefix("# "), accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = (appearance.fontSizeSp + 6f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ", ignoreCase = true) -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val label = trimmed.substring(6)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistLine(idx) }
                            .padding(vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = if (checked) "Checked" else "Unchecked",
                            tint = if (checked) accentColor else secondaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = parseDiaryInlineMarkdown(label, accentColor),
                            color = if (checked) secondaryInk else textColor,
                            fontFamily = fontFamily,
                            fontSize = appearance.fontSizeSp.sp,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
                trimmed.startsWith("> ") -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = parseDiaryInlineMarkdown(trimmed.removePrefix("> "), accentColor),
                        color = textColor.copy(alpha = 0.9f),
                        fontFamily = fontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = appearance.fontSizeSp.sp
                    )
                }
                numMatch != null -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(numMatch.groupValues[1], color = accentColor, fontWeight = FontWeight.Bold, fontSize = appearance.fontSizeSp.sp)
                    Text(
                        text = parseDiaryInlineMarkdown(numMatch.groupValues[2], accentColor),
                        color = textColor,
                        fontFamily = fontFamily,
                        fontSize = appearance.fontSizeSp.sp,
                        lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                    )
                }
                trimmed.startsWith("- ") -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("•", color = accentColor, fontWeight = FontWeight.Bold, fontSize = appearance.fontSizeSp.sp)
                    Text(
                        text = parseDiaryInlineMarkdown(trimmed.removePrefix("- "), accentColor),
                        color = textColor,
                        fontFamily = fontFamily,
                        fontSize = appearance.fontSizeSp.sp,
                        lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                    )
                }
                else -> Text(
                    text = parseDiaryInlineMarkdown(rawLine.ifEmpty { " " }, accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = appearance.fontSizeSp.sp,
                    lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                )
            }
        }
    }
}
