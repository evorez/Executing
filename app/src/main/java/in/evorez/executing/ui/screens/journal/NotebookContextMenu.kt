package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.DiaryCoverCatalog
import `in`.evorez.executing.domain.model.DiaryDefaultNotebookPreset
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.domain.model.DiaryLibraryLayout
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiarySortOrder
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.findFragmentActivity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun CompactNotebookRow(
    notebook: DiaryNotebookEntity,
    entryCount: Int,
    isUnlocked: Boolean,
    isTrash: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicateStructure: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLockNow: () -> Unit,
    onExportPdf: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val hideDetails = notebook.isLocked && !isUnlocked

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiaryCoverCanvas(
                title = notebook.title,
                coverId = notebook.coverId,
                customCoverPath = notebook.customCoverPath,
                customCoverConfig = parseCustomCoverConfig(notebook.customCoverConfigJson),
                ribbonColorHex = notebook.ribbonColorHex,
                isLocked = notebook.isLocked,
                isUnlocked = isUnlocked,
                compactMode = true,
                modifier = Modifier.width(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hideDetails) "Private Notebook" else notebook.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hideDetails) {
                        "Tap to unlock"
                    } else {
                        "${notebook.subtitle.ifBlank { "Personal Notebook" }} • $entryCount pages"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (notebook.isLocked) {
                Icon(
                    imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.a11y_notebook_actions))
                }
                NotebookContextMenu(
                    expanded = menuExpanded,
                    notebook = notebook,
                    isUnlocked = isUnlocked,
                    isTrash = isTrash,
                    onDismiss = { menuExpanded = false },
                    onEdit = onEdit,
                    onTogglePin = onTogglePin,
                    onToggleFavorite = onToggleFavorite,
                    onToggleArchive = onToggleArchive,
                    onDuplicateStructure = onDuplicateStructure,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onLockNow = onLockNow,
                    onExportPdf = onExportPdf,
                    onTrash = onTrash,
                    onRestore = onRestore,
                    onPermanentDelete = onPermanentDelete
                )
            }
        }
    }
}

@Composable
internal fun NotebookContextMenu(
    expanded: Boolean,
    notebook: DiaryNotebookEntity,
    isUnlocked: Boolean,
    isTrash: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicateStructure: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLockNow: () -> Unit,
    onExportPdf: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (isTrash) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_restore_notebook)) },
                leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onRestore()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_delete_permanently)) },
                leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onPermanentDelete()
                }
            )
        } else {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_customize_cover_lock)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (notebook.isPinned) "Unpin" else "Pin to Top") },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = { Text(if (notebook.isFavorite) "Remove Favorite" else "Mark Favorite") },
                leadingIcon = {
                    Icon(
                        if (notebook.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null
                    )
                },
                onClick = {
                    onDismiss()
                    onToggleFavorite()
                }
            )
            if (notebook.isLocked && isUnlocked) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_lock_now)) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    onClick = {
                        onDismiss()
                        onLockNow()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_export_notebook_pdf)) },
                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onExportPdf()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_duplicate_cover_paper)) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onDuplicateStructure()
                }
            )
            if (onMoveUp != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_move_earlier)) },
                    leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                    onClick = {
                        onDismiss()
                        onMoveUp()
                    }
                )
            }
            if (onMoveDown != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_move_later)) },
                    leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                    onClick = {
                        onDismiss()
                        onMoveDown()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(if (notebook.isArchived) "Unarchive" else "Archive") },
                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onToggleArchive()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_move_to_recently_deleted)) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onTrash()
                }
            )
        }
    }
}
