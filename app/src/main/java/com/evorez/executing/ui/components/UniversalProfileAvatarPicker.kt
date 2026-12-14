package com.evorez.executing.ui.components

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class UniversalProfilePhotoController(
    val launchPicker: () -> Unit,
    val launchFilePicker: () -> Unit,
    val openActionMenu: () -> Unit
)

/**
 * Single authoritative crash-safe profile image action menu + Gallery/Files chooser +
 * OpenDocument/GetContent/PickVisualMedia compatibility shared across all 5 themes
 * (Basic, Vertex, Obsidian, Neon, Lumina).
 */
@Composable
fun rememberUniversalProfilePhotoController(
    currentPhotoPath: String,
    avatarBitmap: Bitmap?,
    onPhotoUpdated: (String) -> Unit,
    onError: ((String) -> Unit)? = null
): UniversalProfilePhotoController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = ExecutingTheme.colors

    var showActionMenu by rememberSaveable { mutableStateOf(false) }
    var showFullViewer by rememberSaveable { mutableStateOf(false) }
    var processing by remember { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val handlePickedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            processing = true
            errorMessage = null
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    AvatarImageHelper.saveDownsampledAvatarDetailed(context, uri)
                }
                processing = false
                when (res) {
                    is AvatarSaveResult.Success -> {
                        onPhotoUpdated(res.path)
                        Toast.makeText(context, "Profile photo updated", Toast.LENGTH_SHORT).show()
                    }
                    is AvatarSaveResult.Failure -> {
                        errorMessage = res.reason
                        onError?.invoke(res.reason)
                        Toast.makeText(context, res.reason, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val galleryChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val pickedUri = data?.data ?: data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            if (pickedUri != null) {
                handlePickedUri(pickedUri)
            } else {
                val msg = "No image was returned by the selected app."
                errorMessage = msg
                onError?.invoke(msg)
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val getContentFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedUri(uri) }

    val openDocumentFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri) }

    val pickVisualMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    val launchSafePicker: () -> Unit = {
        AppLockManager.suppressNextRelockForSystemActivity()
        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, false)
        }
        val galleryIntent = Intent(
            Intent.ACTION_PICK,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        ).apply {
            type = "image/*"
        }
        val chooserIntent = Intent.createChooser(getContentIntent, "Select Profile Photo").apply {
            if (galleryIntent.resolveActivity(context.packageManager) != null) {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(galleryIntent))
            }
        }

        val launched = runCatching {
            galleryChooserLauncher.launch(chooserIntent)
        }.isSuccess || runCatching {
            getContentFallback.launch("image/*")
        }.isSuccess || runCatching {
            openDocumentFallback.launch(arrayOf("image/*"))
        }.isSuccess || runCatching {
            pickVisualMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.isSuccess

        if (!launched) {
            val msg = "No photo picker is available on this device."
            errorMessage = msg
            onError?.invoke(msg)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    val launchFilePicker: () -> Unit = {
        AppLockManager.suppressNextRelockForSystemActivity()
        val launched = runCatching {
            openDocumentFallback.launch(arrayOf("image/*"))
        }.isSuccess || runCatching {
            getContentFallback.launch("image/*")
        }.isSuccess || runCatching {
            pickVisualMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.isSuccess

        if (!launched) {
            val msg = "No file picker is available on this device."
            errorMessage = msg
            onError?.invoke(msg)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    if (showActionMenu) {
        val hasPhoto = currentPhotoPath.isNotBlank() && avatarBitmap != null
        AlertDialog(
            onDismissRequest = { showActionMenu = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            title = {
                Text(
                    text = "Profile Photo",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (processing) {
                        Text(
                            text = "Processing photo...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent
                        )
                    }
                    errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger
                        )
                    }
                    ProfileMenuActionRow(
                        icon = Icons.Outlined.PhotoCamera,
                        label = if (hasPhoto) "Replace from Gallery" else "Choose from Gallery",
                        tint = colors.accent,
                        textColor = colors.textPrimary,
                        bgColor = colors.surfaceRecessed,
                        onClick = {
                            showActionMenu = false
                            launchSafePicker()
                        }
                    )
                    ProfileMenuActionRow(
                        icon = Icons.Outlined.FolderOpen,
                        label = "Browse Files",
                        tint = colors.accent,
                        textColor = colors.textPrimary,
                        bgColor = colors.surfaceRecessed,
                        onClick = {
                            showActionMenu = false
                            launchFilePicker()
                        }
                    )
                    if (hasPhoto) {
                        ProfileMenuActionRow(
                            icon = Icons.Outlined.Visibility,
                            label = "View Photo",
                            tint = colors.accent,
                            textColor = colors.textPrimary,
                            bgColor = colors.surfaceRecessed,
                            onClick = {
                                showActionMenu = false
                                showFullViewer = true
                            }
                        )
                        ProfileMenuActionRow(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Remove Photo",
                            tint = colors.danger,
                            textColor = colors.danger,
                            bgColor = colors.dangerSoft,
                            onClick = {
                                showActionMenu = false
                                AvatarImageHelper.deleteStoredAvatars(context, currentPhotoPath)
                                onPhotoUpdated("")
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActionMenu = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }

    if (showFullViewer && avatarBitmap != null) {
        Dialog(onDismissRequest = { showFullViewer = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceElevated
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        bitmap = avatarBitmap.asImageBitmap(),
                        contentDescription = "Profile photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(220.dp)
                            .clip(CircleShape)
                            .border(2.dp, colors.accent, CircleShape)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = {
                            showFullViewer = false
                            launchSafePicker()
                        }) {
                            Text("Replace", color = colors.accent)
                        }
                        TextButton(onClick = { showFullViewer = false }) {
                            Text("Done", color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }

    return remember(launchSafePicker, launchFilePicker) {
        UniversalProfilePhotoController(
            launchPicker = launchSafePicker,
            launchFilePicker = launchFilePicker,
            openActionMenu = { showActionMenu = true }
        )
    }
}

@Composable
private fun ProfileMenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = textColor
        )
    }
}
