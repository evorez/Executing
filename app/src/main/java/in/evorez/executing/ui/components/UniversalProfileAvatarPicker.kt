package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.graphics.Bitmap
import android.widget.Toast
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
import androidx.compose.runtime.rememberUpdatedState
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
import `in`.evorez.executing.ui.theme.ExecutingTheme

@Stable
class UniversalProfilePhotoController(
    val launchPicker: () -> Unit,
    val launchFilePicker: () -> Unit,
    val openActionMenu: () -> Unit
)

/**
 * Shared profile image controller across all 6 editions (Classic, Vertex, Neon, Lumina, Mochi, Aura),
 * backed by [rememberPhotoPicker] (`OpenDocument` with `GetContent` fallback).
 */
@Composable
fun rememberUniversalProfilePhotoController(
    currentPhotoPath: String,
    avatarBitmap: Bitmap?,
    onPhotoUpdated: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onError: ((String) -> Unit)? = null
): UniversalProfilePhotoController {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors

    var showActionMenu by rememberSaveable { mutableStateOf(false) }
    var showFullViewer by rememberSaveable { mutableStateOf(false) }

    val latestOnPhotoUpdated by rememberUpdatedState(onPhotoUpdated)

    val pickPhoto = rememberPhotoPicker { savedPath ->
        latestOnPhotoUpdated(savedPath)
        Toast.makeText(context, "Profile photo updated", Toast.LENGTH_SHORT).show()
    }

    if (showActionMenu) {
        val hasPhoto = currentPhotoPath.isNotBlank() && avatarBitmap != null
        AlertDialog(
            onDismissRequest = { showActionMenu = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            title = {
                Text(stringResource(R.string.ui_profile_photo),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileMenuActionRow(
                        icon = Icons.Outlined.PhotoCamera,
                        label = if (hasPhoto) "Replace Photo" else "Choose from Photos",
                        tint = colors.accent,
                        textColor = colors.textPrimary,
                        bgColor = colors.surfaceRecessed,
                        onClick = {
                            showActionMenu = false
                            pickPhoto()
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
                                latestOnPhotoUpdated("")
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActionMenu = false }) {
                    Text(stringResource(R.string.a11y_close), color = colors.textSecondary)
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
                        contentDescription = stringResource(R.string.a11y_profile_photo_preview),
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
                            pickPhoto()
                        }) {
                            Text(stringResource(R.string.ui_replace), color = colors.accent)
                        }
                        TextButton(onClick = { showFullViewer = false }) {
                            Text(stringResource(R.string.a11y_done), color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }

    return remember(pickPhoto, currentPhotoPath, avatarBitmap) {
        UniversalProfilePhotoController(
            launchPicker = pickPhoto,
            launchFilePicker = pickPhoto,
            openActionMenu = {
                if (currentPhotoPath.isNotBlank() && avatarBitmap != null) {
                    showActionMenu = true
                } else {
                    pickPhoto()
                }
            }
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
