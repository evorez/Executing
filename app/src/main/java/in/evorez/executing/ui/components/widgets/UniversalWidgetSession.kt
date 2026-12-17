package `in`.evorez.executing.ui.components.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.theme.LocalResolvedAppearance

data class WidgetGalleryRequest(
    val edition: AppEdition,
    val placement: UniversalWidgetPlacement,
    val replacingWidgetId: String? = null
)

@Stable
class UniversalWidgetEditSession(
    private val getSettings: () -> AppSettings,
    private val onPersistLayout: (AppEdition, List<UniversalWidgetInstance>) -> Unit,
    private val onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    var isEditing by mutableStateOf(false)
        private set
    var editingEdition by mutableStateOf<AppEdition?>(null)
        private set
    var activePlacement by mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM)
        private set
    var draftLayout by mutableStateOf<List<UniversalWidgetInstance>>(emptyList())
        private set

    private var undoStack by mutableStateOf<List<List<UniversalWidgetInstance>>>(emptyList())
    private var redoStack by mutableStateOf<List<List<UniversalWidgetInstance>>>(emptyList())

    var galleryRequest by mutableStateOf<WidgetGalleryRequest?>(null)
    var personalizeWidgetId by mutableStateOf<String?>(null)
    var showResetConfirmation by mutableStateOf(false)
    var showSavePresetDialog by mutableStateOf(false)
    var lockedNoticeVisible by mutableStateOf(false)
    var recentlyRemovedWidget by mutableStateOf<Pair<UniversalWidgetInstance, Int>?>(null)

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val isLocked: Boolean get() = getSettings().widgetLayoutLocked

    fun enterEdit(
        edition: AppEdition,
        currentCommittedLayout: List<UniversalWidgetInstance>,
        placement: UniversalWidgetPlacement
    ): Boolean {
        if (getSettings().widgetLayoutLocked) {
            lockedNoticeVisible = true
            return false
        }
        lockedNoticeVisible = false
        if (!isEditing || editingEdition != edition) {
            editingEdition = edition
            draftLayout = currentCommittedLayout
            undoStack = emptyList()
            redoStack = emptyList()
            recentlyRemovedWidget = null
        }
        activePlacement = placement
        isEditing = true
        return true
    }

    fun updateActivePlacement(placement: UniversalWidgetPlacement) {
        activePlacement = placement
    }

    fun applyChange(nextLayout: List<UniversalWidgetInstance>, clearRemovedBanner: Boolean = true) {
        if (nextLayout == draftLayout) return
        undoStack = (undoStack + listOf(draftLayout)).takeLast(40)
        redoStack = emptyList()
        draftLayout = nextLayout
        if (clearRemovedBanner) recentlyRemovedWidget = null
    }

    fun previewLiveReorder(nextLayout: List<UniversalWidgetInstance>) {
        if (nextLayout != draftLayout) {
            draftLayout = nextLayout
        }
    }

    fun commitLiveReorder(preDragSnapshot: List<UniversalWidgetInstance>) {
        if (draftLayout != preDragSnapshot) {
            undoStack = (undoStack + listOf(preDragSnapshot)).takeLast(40)
            redoStack = emptyList()
            recentlyRemovedWidget = null
        }
    }

    fun cancelLiveReorder(preDragSnapshot: List<UniversalWidgetInstance>) {
        draftLayout = preDragSnapshot
    }

    fun removeWithUndoBanner(id: String) {
        val idx = draftLayout.indexOfFirst { it.id == id }
        if (idx < 0) return
        val target = draftLayout[idx]
        undoStack = (undoStack + listOf(draftLayout)).takeLast(40)
        redoStack = emptyList()
        draftLayout = draftLayout.filterNot { it.id == id }
        recentlyRemovedWidget = target to idx
    }

    fun undoLastRemoval() {
        val removed = recentlyRemovedWidget ?: return
        val mutable = draftLayout.toMutableList()
        val insertAt = removed.second.coerceIn(0, mutable.size)
        mutable.add(insertAt, removed.first)
        undoStack = (undoStack + listOf(draftLayout)).takeLast(40)
        redoStack = emptyList()
        draftLayout = mutable
        recentlyRemovedWidget = null
    }

    fun undo() {
        val prev = undoStack.lastOrNull() ?: return
        undoStack = undoStack.dropLast(1)
        redoStack = (redoStack + listOf(draftLayout)).takeLast(40)
        draftLayout = prev
        recentlyRemovedWidget = null
    }

    fun redo() {
        val next = redoStack.lastOrNull() ?: return
        redoStack = redoStack.dropLast(1)
        undoStack = (undoStack + listOf(draftLayout)).takeLast(40)
        draftLayout = next
        recentlyRemovedWidget = null
    }

    fun openGallery(
        edition: AppEdition,
        placement: UniversalWidgetPlacement = activePlacement,
        replacingWidgetId: String? = null
    ) {
        if (!isEditing) {
            val committed = UniversalWidgetLayoutStore.decodeForEdition(getSettings(), edition)
            if (!enterEdit(edition, committed, placement)) return
        }
        activePlacement = placement
        galleryRequest = WidgetGalleryRequest(edition, placement, replacingWidgetId)
    }

    fun openPersonalize(widgetId: String) {
        personalizeWidgetId = widgetId
    }

    fun applyBuiltInPreset(preset: WidgetLayoutPreset) {
        val ed = editingEdition ?: getSettings().appEdition
        applyChange(UniversalWidgetLayoutStore.buildPreset(preset, ed))
    }

    fun saveCustomPreset(name: String) {
        val trimmed = name.trim().ifBlank { "Custom Preset" }
        val existing = UniversalWidgetLayoutStore.decodeSavedPresets(getSettings().savedWidgetPresetsJson)
        val created = SavedWidgetLayoutPreset(
            id = "preset_${System.currentTimeMillis()}",
            name = trimmed,
            items = draftLayout,
            createdAtMs = System.currentTimeMillis()
        )
        val updated = (listOf(created) + existing).take(12)
        val encoded = UniversalWidgetLayoutStore.encodeSavedPresets(updated)
        onUpdateSettings { it.copy(savedWidgetPresetsJson = encoded) }
        showSavePresetDialog = false
    }

    fun applyCustomPreset(preset: SavedWidgetLayoutPreset) {
        val refreshed = UniversalWidgetLayoutStore.ensureUniqueIds(
            preset.items.map { it.copy(id = UniversalWidgetLayoutStore.generateWidgetId(it.kind)) }
        )
        applyChange(refreshed)
    }

    fun deleteCustomPreset(presetId: String) {
        val existing = UniversalWidgetLayoutStore.decodeSavedPresets(getSettings().savedWidgetPresetsJson)
        val encoded = UniversalWidgetLayoutStore.encodeSavedPresets(existing.filterNot { it.id == presetId })
        onUpdateSettings { it.copy(savedWidgetPresetsJson = encoded) }
    }

    fun resetLayoutToDefault() {
        val ed = editingEdition ?: getSettings().appEdition
        applyChange(UniversalWidgetLayoutStore.defaultLayoutFor(ed))
        showResetConfirmation = false
    }

    fun toggleLock(locked: Boolean) {
        onUpdateSettings { it.copy(widgetLayoutLocked = locked) }
        if (locked) {
            commitAndExit()
        } else {
            lockedNoticeVisible = false
        }
    }

    fun cancelEdit() {
        isEditing = false
        editingEdition = null
        draftLayout = emptyList()
        undoStack = emptyList()
        redoStack = emptyList()
        galleryRequest = null
        personalizeWidgetId = null
        showResetConfirmation = false
        showSavePresetDialog = false
        recentlyRemovedWidget = null
    }

    fun commitAndExit() {
        val ed = editingEdition
        val toSave = draftLayout
        isEditing = false
        editingEdition = null
        draftLayout = emptyList()
        undoStack = emptyList()
        redoStack = emptyList()
        galleryRequest = null
        personalizeWidgetId = null
        showResetConfirmation = false
        showSavePresetDialog = false
        recentlyRemovedWidget = null
        if (ed != null) {
            onPersistLayout(ed, toSave)
        }
    }
}

val LocalUniversalWidgetSession = staticCompositionLocalOf<UniversalWidgetEditSession?> { null }

@Composable
fun UniversalWidgetSessionOverlay(
    session: UniversalWidgetEditSession,
    settings: AppSettings,
    data: UniversalWidgetBoardData,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = LocalResolvedAppearance.current
    val activeEdition = session.editingEdition ?: settings.appEdition
    val tokens = resolveThemeSurfaceTokens(activeEdition)
    val savedPresets = remember(settings.savedWidgetPresetsJson) {
        UniversalWidgetLayoutStore.decodeSavedPresets(settings.savedWidgetPresetsJson)
    }
    var overflowMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        // Locked notice banner (if user long-presses while locked)
        AnimatedVisibility(
            visible = session.lockedNoticeVisible && !session.isEditing,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.border),
                shadowElevation = if (resolved.liteMode) 0.dp else 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Widget layout is locked",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.inkPrimary
                    )
                    TextButton(
                        onClick = {
                            onUpdateSettings { it.copy(widgetLayoutLocked = false) }
                            session.lockedNoticeVisible = false
                        }
                    ) {
                        Text("Unlock", color = tokens.accent, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = { session.lockedNoticeVisible = false },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss", tint = tokens.inkSecondary, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Single unified Floating Edit Toolbar at top (never collides with protected bottom navbar)
        AnimatedVisibility(
            visible = session.isEditing,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.4f)),
                    shadowElevation = if (resolved.liteMode) 1.dp else 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Add Widget
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentSoft,
                            modifier = Modifier.clickable {
                                session.openGallery(activeEdition, session.activePlacement)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add Widget", tint = tokens.accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.accent
                                )
                            }
                        }

                        // Undo
                        IconButton(
                            onClick = { session.undo() },
                            enabled = session.canUndo,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Undo",
                                tint = if (session.canUndo) tokens.inkPrimary else tokens.inkSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Redo
                        IconButton(
                            onClick = { session.redo() },
                            enabled = session.canRedo,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Redo,
                                contentDescription = "Redo",
                                tint = if (session.canRedo) tokens.inkPrimary else tokens.inkSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Layout presets / Lock / Reset menu
                        Box {
                            IconButton(
                                onClick = { overflowMenuExpanded = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.MoreVert,
                                    contentDescription = "Layout options",
                                    tint = tokens.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = overflowMenuExpanded,
                                onDismissRequest = { overflowMenuExpanded = false }
                            ) {
                                WidgetLayoutPreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text("${preset.label} Preset", fontWeight = FontWeight.SemiBold)
                                                Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            overflowMenuExpanded = false
                                            session.applyBuiltInPreset(preset)
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Save Current as Preset") },
                                    leadingIcon = { Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        overflowMenuExpanded = false
                                        session.showSavePresetDialog = true
                                    }
                                )
                                if (savedPresets.isNotEmpty()) {
                                    savedPresets.forEach { custom ->
                                        DropdownMenuItem(
                                            text = { Text("Restore: ${custom.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = { session.deleteCustomPreset(custom.id) },
                                                    modifier = Modifier.size(22.dp)
                                                ) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete preset", modifier = Modifier.size(15.dp))
                                                }
                                            },
                                            onClick = {
                                                overflowMenuExpanded = false
                                                session.applyCustomPreset(custom)
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(if (settings.widgetLayoutLocked) "Unlock Layout" else "Save & Lock Layout") },
                                    leadingIcon = {
                                        Icon(
                                            if (settings.widgetLayoutLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        overflowMenuExpanded = false
                                        session.toggleLock(!settings.widgetLayoutLocked)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Reset Layout…", color = Color(0xFFEF4444)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        overflowMenuExpanded = false
                                        session.showResetConfirmation = true
                                    }
                                )
                            }
                        }

                        // Cancel (discard unsaved)
                        Surface(
                            shape = CircleShape,
                            color = tokens.trackBg,
                            modifier = Modifier.clickable { session.cancelEdit() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Cancel", tint = tokens.inkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.inkSecondary
                                )
                            }
                        }

                        // Done (persist once & exit)
                        Surface(
                            shape = CircleShape,
                            color = tokens.accent,
                            modifier = Modifier.clickable { session.commitAndExit() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Accidental removal quick-undo pill
                val removed = session.recentlyRemovedWidget
                if (removed != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        shadowElevation = if (resolved.liteMode) 0.dp else 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Removed ${removed.first.kind.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.accent,
                                modifier = Modifier.clickable { session.undoLastRemoval() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Central Gallery Sheet (when opened from toolbar or context menu)
    val galleryReq = session.galleryRequest
    if (galleryReq != null) {
        val layoutForGallery = if (session.isEditing && session.editingEdition == galleryReq.edition) {
            session.draftLayout
        } else {
            UniversalWidgetLayoutStore.decodeForEdition(settings, galleryReq.edition)
        }
        UniversalWidgetGallerySheet(
            hostEdition = galleryReq.edition,
            currentLayout = layoutForGallery,
            data = data,
            initialPlacement = galleryReq.placement,
            replacingWidgetId = galleryReq.replacingWidgetId,
            favoriteKindNames = settings.widgetFavoriteKinds,
            recentKindNames = settings.widgetRecentKinds,
            onToggleFavoriteKind = { kind ->
                onUpdateSettings { s ->
                    val next = if (kind.name in s.widgetFavoriteKinds) {
                        s.widgetFavoriteKinds - kind.name
                    } else {
                        s.widgetFavoriteKinds + kind.name
                    }
                    s.copy(widgetFavoriteKinds = next)
                }
            },
            onAddWidgetWithSize = { kind, useOriginStyle, slot, chosenSize ->
                val next = UniversalWidgetLayoutStore.addWidget(layoutForGallery, kind, useOriginStyle, slot, chosenSize)
                session.applyChange(next)
                onUpdateSettings { s ->
                    val recent = (listOf(kind.name) + s.widgetRecentKinds).distinct().take(12)
                    s.copy(widgetRecentKinds = recent)
                }
                session.galleryRequest = null
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(layoutForGallery, targetId, newKind, useOriginStyle)
                session.applyChange(next)
                onUpdateSettings { s ->
                    val recent = (listOf(newKind.name) + s.widgetRecentKinds).distinct().take(12)
                    s.copy(widgetRecentKinds = recent)
                }
                session.galleryRequest = null
            },
            onDismiss = { session.galleryRequest = null }
        )
    }

    // Individual Widget Personalization Panel
    val personalizeId = session.personalizeWidgetId
    val personalizeTarget = personalizeId?.let { id -> session.draftLayout.firstOrNull { it.id == id } }
    if (personalizeTarget != null) {
        UniversalWidgetPersonalizationSheet(
            hostEdition = activeEdition,
            widget = personalizeTarget,
            data = data,
            onUpdateWidget = { updated ->
                session.applyChange(
                    session.draftLayout.map { if (it.id == updated.id) updated else it }
                )
            },
            onDismiss = { session.personalizeWidgetId = null }
        )
    }

    // Reset Confirmation Dialog
    if (session.showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { session.showResetConfirmation = false },
            title = { Text("Reset widget layout?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will restore the default widgets and placements for ${activeEdition.name.lowercase().replaceFirstChar { it.uppercase() }}. You can still Undo or Cancel before tapping Done.")
            },
            confirmButton = {
                TextButton(onClick = { session.resetLayoutToDefault() }) {
                    Text("Reset", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { session.showResetConfirmation = false }) {
                    Text("Keep Current")
                }
            }
        )
    }

    // Save Custom Preset Dialog
    if (session.showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { session.showSavePresetDialog = false },
            title = { Text("Save Layout Preset", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save your current widget arrangement across all tabs so you can restore it anytime.")
                    Spacer(Modifier.height(2.dp))
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        singleLine = true,
                        label = { Text("Preset name") },
                        placeholder = { Text("e.g. Deep Focus Morning") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { session.saveCustomPreset(presetName) }) {
                    Text("Save Preset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { session.showSavePresetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
