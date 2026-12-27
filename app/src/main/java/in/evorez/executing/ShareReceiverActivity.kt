package `in`.evorez.executing

import `in`.evorez.executing.ui.updateSmartPasteDraft
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.inbox.InboxTileService
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DeviceCredentialStatus
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingWordmark
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class ShareDestination(val label: String) {
    INBOX("Save to Inbox"),
    READ_LATER("Read Later"),
    TASK_TODAY("Add as Today's Task"),
    JOURNAL("Save to Journal"),
    SMART_IMPORT("Open Smart Import")
}

class ShareReceiverActivity : FragmentActivity() {

    private val viewModel: ExecutingViewModel by viewModels()
    private var lockError by mutableStateOf<String?>(null)
    private var sharedRawText by mutableStateOf("")
    private var sharedSubject by mutableStateOf("")

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        extractIncomingIntent(intent)

        setContent {
            val loadedSettings by viewModel.loadedSettings.collectAsStateWithLifecycle()
            val isUnlocked by AppLockManager.isUnlocked.collectAsStateWithLifecycle()
            val settings = loadedSettings

            if (settings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0A0B0E))
                )
                return@setContent
            }

            LaunchedEffect(settings.appLockEnabled) {
                AppLockManager.applySecureWindowFlag(window, settings.appLockEnabled)
            }

            LaunchedEffect(settings.appLockEnabled, isUnlocked) {
                if (!settings.appLockEnabled) {
                    AppLockManager.unlock()
                    lockError = null
                } else if (!isUnlocked) {
                    val status = AppLockManager.checkDeviceCredentialStatus(this@ShareReceiverActivity)
                    if (status != DeviceCredentialStatus.CREDENTIAL_REMOVED) {
                        promptUnlock()
                    } else {
                        lockError = "No screen lock is configured on this device."
                    }
                }
            }

            ExecutingTheme(settings = settings) {
                val colors = ExecutingTheme.colors
                val scope = rememberCoroutineScope()

                if (settings.appLockEnabled && !isUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .safeDrawingPadding()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = executingWordmark("EXECUTING Locked"),
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = lockError ?: "Unlock to save shared content safely.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { finish() },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) { Text(stringResource(R.string.a11y_cancel), color = colors.textPrimary) }
                                Button(
                                    onClick = { promptUnlock() },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent
                                    )
                                ) { Text(stringResource(R.string.ui_unlock)) }
                            }
                        }
                    }
                    return@ExecutingTheme
                }

                val payload = remember(sharedRawText, sharedSubject) {
                    InboxEngine.extractSharedPayload(sharedRawText, sharedSubject)
                }

                var editableText by remember(payload.content) { mutableStateOf(payload.content) }
                var note by remember(payload.note) { mutableStateOf(payload.note) }
                var splitMultiline by remember { mutableStateOf(false) }
                var destination by remember(payload.suggestedKind, settings.shareDefaultDestination) {
                    mutableStateOf(
                        when {
                            payload.suggestedKind == InboxItemKind.READ_LATER ||
                                payload.suggestedKind == InboxItemKind.LINK -> ShareDestination.READ_LATER
                            settings.shareDefaultDestination == "READ_LATER" -> ShareDestination.READ_LATER
                            settings.shareDefaultDestination == "TASK_TODAY" -> ShareDestination.TASK_TODAY
                            settings.shareDefaultDestination == "JOURNAL" -> ShareDestination.JOURNAL
                            else -> ShareDestination.INBOX
                        }
                    )
                }
                var isSaving by remember { mutableStateOf(false) }
                var errorMsg by remember { mutableStateOf<String?>(null) }

                val multilineParts = remember(editableText) {
                    InboxEngine.splitMultilineCapture(editableText)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = 0.96f))
                        .safeDrawingPadding()
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ExecutingCard(
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(stringResource(R.string.ui_share_to_executing),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(stringResource(R.string.ui_offline_capture_zero_background_tracking),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                TextButton(onClick = { finish() }) {
                                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                                }
                            }

                            if (!payload.isValid && editableText.isBlank()) {
                                Text(stringResource(R.string.ui_no_shareable_text_was_provided_by_the_sending_app),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.danger
                                )
                            }

                            OutlinedTextField(
                                value = editableText,
                                onValueChange = {
                                    editableText = it.take(InboxEngine.MAX_ITEM_CHARS * 4)
                                    errorMsg = null
                                },
                                label = { Text(stringResource(R.string.ui_shared_content)) },
                                minLines = 3,
                                maxLines = 7,
                                colors = executingTextFieldColors(),
                                shape = RoundedCornerShape(ExecutingRadii.md),
                                modifier = Modifier.fillMaxWidth()
                            )

                            payload.extractedUrl?.let { url ->
                                Text(
                                    text = "Detected link: $url",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it.take(InboxEngine.MAX_NOTE_CHARS) },
                                label = { Text(stringResource(R.string.ui_optional_note)) },
                                singleLine = false,
                                maxLines = 3,
                                colors = executingTextFieldColors(),
                                shape = RoundedCornerShape(ExecutingRadii.md),
                                modifier = Modifier.fillMaxWidth()
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ShareDestination.entries.forEach { dest ->
                                    val selected = dest == destination
                                    Surface(
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        color = if (selected) colors.accentSoft else colors.surfaceElevated,
                                        border = BorderStroke(
                                            ExecutingBorders.standard,
                                            if (selected) colors.accent else colors.border
                                        ),
                                        modifier = Modifier.clickable(role = Role.RadioButton) {
                                            destination = dest
                                        }
                                    ) {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            if (multilineParts.size > 1 &&
                                (destination == ShareDestination.INBOX || destination == ShareDestination.READ_LATER)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Split ${multilineParts.size} lines into separate Inbox items",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = splitMultiline,
                                        onCheckedChange = { splitMultiline = it }
                                    )
                                }
                            }

                            errorMsg?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Button(
                                onClick = {
                                    val clean = InboxEngine.sanitizeText(editableText, InboxEngine.MAX_ITEM_CHARS * 4)
                                    if (clean.isBlank()) {
                                        errorMsg = "Add or paste some text before saving."
                                        return@Button
                                    }
                                    if (destination == ShareDestination.SMART_IMPORT) {
                                        viewModel.updateSmartPasteDraft(SmartPasteDraft(rawText = clean))
                                        startActivity(
                                            Intent(this@ShareReceiverActivity, MainActivity::class.java).apply {
                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                                putExtra("navigate_to", "smart_paste")
                                            }
                                        )
                                        finish()
                                        return@Button
                                    }

                                    isSaving = true
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val db = ExecutingDatabase.getInstance(applicationContext)
                                                val repo = ExecutingRepository(db)
                                                val todayIso = LocalDate.now().toString()
                                                val cleanNote = InboxEngine.sanitizeText(note, InboxEngine.MAX_NOTE_CHARS)
                                                when (destination) {
                                                    ShareDestination.INBOX,
                                                    ShareDestination.READ_LATER -> {
                                                        val explicitKind = if (destination == ShareDestination.READ_LATER) {
                                                            InboxItemKind.READ_LATER
                                                        } else {
                                                            null
                                                        }
                                                        if (splitMultiline && multilineParts.size > 1) {
                                                            val batch = multilineParts.map { line ->
                                                                InboxEngine.createItem(
                                                                    rawText = line,
                                                                    note = cleanNote,
                                                                    sourceType = InboxSourceType.SHARE,
                                                                    explicitKind = explicitKind
                                                                )
                                                            }
                                                            repo.addInboxItemsBatch(batch)
                                                        } else {
                                                            val item = InboxEngine.createItem(
                                                                rawText = clean,
                                                                note = cleanNote,
                                                                sourceType = InboxSourceType.SHARE,
                                                                explicitKind = explicitKind
                                                            )
                                                            repo.saveInboxItem(item)
                                                        }
                                                    }
                                                    ShareDestination.TASK_TODAY -> {
                                                        val firstLine = clean.lines().firstOrNull().orEmpty().trim()
                                                        val rest = clean.lines().drop(1).joinToString("\n").trim()
                                                        val fullNote = listOf(rest, cleanNote).filter { it.isNotBlank() }.joinToString("\n")
                                                        repo.saveHabit(
                                                            HabitEntity(
                                                                name = InboxEngine.sanitizeText(firstLine, 240),
                                                                description = fullNote,
                                                                category = "Planning",
                                                                type = HabitType.BOOLEAN,
                                                                scheduleType = ScheduleType.ONCE,
                                                                startDateIso = todayIso,
                                                                notes = fullNote
                                                            )
                                                        )
                                                    }
                                                    ShareDestination.JOURNAL -> {
                                                        val now = System.currentTimeMillis()
                                                        val firstLine = clean.lines().firstOrNull().orEmpty().trim()
                                                        repo.saveJournalEntry(
                                                            JournalEntryEntity(
                                                                dateIso = todayIso,
                                                                title = if (firstLine.length <= 64) firstLine else "Shared Note",
                                                                content = listOf(clean, cleanNote).filter { it.isNotBlank() }.joinToString("\n\n"),
                                                                style = JournalStyle.PERSONAL_THOUGHTS,
                                                                tagsCsv = "shared",
                                                                createdAtMillis = now,
                                                                updatedAtMillis = now
                                                            )
                                                        )
                                                    }
                                                    ShareDestination.SMART_IMPORT -> Unit
                                                }
                                                WidgetRefresher.refreshForDomains(
                                                    applicationContext,
                                                    setOf(WidgetRefreshDomain.HABITS)
                                                )
                                                InboxTileService.requestRefresh(applicationContext)
                                                true
                                            }.getOrDefault(false)
                                        }
                                        isSaving = false
                                        if (ok) {
                                            Toast.makeText(
                                                this@ShareReceiverActivity,
                                                "Saved to ${destination.label}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            finish()
                                        } else {
                                            errorMsg = "Could not save shared content."
                                        }
                                    }
                                },
                                enabled = !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                )
                            ) {
                                Text(
                                    text = if (isSaving) "Saving..." else destination.label,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        val appLockEnabled = viewModel.loadedSettings.value?.appLockEnabled == true
        AppLockManager.onActivityStopped(isChangingConfigurations, appLockEnabled)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppLockManager.onActivityWindowFocusGained()
        }
    }

    private fun extractIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        val action = incoming.action
        val subject = incoming.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val rawText = when (action) {
            Intent.ACTION_SEND -> incoming.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            Intent.ACTION_SEND_MULTIPLE -> incoming.getStringArrayListExtra(Intent.EXTRA_TEXT)
                ?.joinToString("\n")
                .orEmpty()
            else -> ""
        }
        sharedSubject = subject
        sharedRawText = rawText
    }

    private fun promptUnlock() {
        if (AppLockManager.isAuthenticating) return
        AppLockManager.authenticate(
            activity = this,
            title = "Unlock EXECUTING",
            subtitle = "Verify your identity to save shared content",
            onSuccess = { lockError = null },
            onError = { err -> lockError = err }
        )
    }
}
