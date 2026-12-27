package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.DiaryCapability
import `in`.evorez.executing.domain.model.DiaryCapabilityPolicy
import `in`.evorez.executing.domain.model.DiaryCoverCatalog
import `in`.evorez.executing.domain.model.DiaryCoverTier
import `in`.evorez.executing.domain.model.DiaryCustomCoverConfig
import `in`.evorez.executing.domain.model.DiaryFontCategory
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiaryTitleAlignment
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val RIBBON_SWATCHES = listOf(
    0xFF9F1D2E,
    0xFFD4AF37,
    0xFF2563EB,
    0xFF15803D,
    0xFF7C3AED,
    0xFFEC4899,
    0xFF8C7355,
    0xFF18181B
)

private val COVER_TEXT_COLORS = listOf(
    0xFFFFFFFF,
    0xFFF7E7B4,
    0xFF1D1D20,
    0xFFE586A2,
    0xFF93C5FD
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryCoverEditorSheet(
    existingNotebook: DiaryNotebookEntity? = null,
    entitlementState: EntitlementState,
    encryptAtRest: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (DiaryNotebookEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(existingNotebook?.title ?: "") }
    var subtitle by remember { mutableStateOf(existingNotebook?.subtitle ?: "") }
    var coverId by remember { mutableStateOf(existingNotebook?.coverId ?: DiaryCoverCatalog.DEFAULT_COVER_ID) }
    val initialCustomCoverPath = remember(existingNotebook?.id) { existingNotebook?.customCoverPath ?: "" }
    var customCoverPath by remember { mutableStateOf(initialCustomCoverPath) }
    var pendingDeleteCoverPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var customConfig by remember {
        mutableStateOf(parseCustomCoverConfig(existingNotebook?.customCoverConfigJson ?: "{}"))
    }
    var ribbonColorHex by remember {
        mutableStateOf(
            existingNotebook?.ribbonColorHex
                ?: DiaryCoverCatalog.findById(coverId).defaultRibbonHex
        )
    }
    var isLocked by remember { mutableStateOf(existingNotebook?.isLocked ?: false) }
    var autoRelockMinutes by remember { mutableStateOf(existingNotebook?.autoRelockMinutes ?: 5) }
    var coverFilterTier by remember { mutableStateOf<DiaryCoverTier?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }

    val handleSelectedPhoto: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    DiaryMediaStorage.importStrippedImageFromUri(
                        context = context,
                        sourceUri = uri,
                        isCustomCover = true,
                        encryptAtRest = encryptAtRest
                    )
                }
                if (imported != null) {
                    if (customCoverPath.isNotBlank() && customCoverPath != imported.first) {
                        if (customCoverPath == initialCustomCoverPath) {
                            pendingDeleteCoverPaths = (pendingDeleteCoverPaths + customCoverPath).distinct()
                        } else {
                            DiaryMediaStorage.deleteRelativeFile(context, customCoverPath)
                        }
                    }
                    customCoverPath = imported.first
                    importError = null
                } else {
                    importError = "Could not import image. Please try another photo."
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handleSelectedPhoto
    )
    val safFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleSelectedPhoto
    )

    val filteredCovers = remember(coverFilterTier) {
        when (coverFilterTier) {
            DiaryCoverTier.FREE -> DiaryCoverCatalog.ALL_COVERS.filter { it.tier == DiaryCoverTier.FREE }
            DiaryCoverTier.PREMIUM -> DiaryCoverCatalog.ALL_COVERS.filter { it.tier == DiaryCoverTier.PREMIUM }
            null -> DiaryCoverCatalog.ALL_COVERS
        }
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = {
            if (customCoverPath.isNotBlank() && customCoverPath != initialCustomCoverPath) {
                DiaryMediaStorage.deleteRelativeFile(context, customCoverPath)
            }
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingNotebook == null) "Create New Notebook" else "Customize Notebook",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close))
                }
            }

            // Live 3D-feel Cover Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiaryCoverCanvas(
                    title = title.ifBlank { "My Diary" },
                    subtitle = subtitle,
                    coverId = coverId,
                    customCoverPath = customCoverPath,
                    customCoverConfig = customConfig,
                    ribbonColorHex = ribbonColorHex,
                    isLocked = isLocked,
                    isUnlocked = true,
                    modifier = Modifier.width(126.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(42) },
                        label = { Text(stringResource(R.string.ui_notebook_title)) },
                        placeholder = { Text(stringResource(R.string.ui_e_g_midnight_thoughts)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it.take(64) },
                        label = { Text(stringResource(R.string.ui_subtitle_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Cover Gallery (30 procedural covers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Notebook Cover (${DiaryCoverCatalog.ALL_COVERS.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = coverFilterTier == null,
                        onClick = { coverFilterTier = null },
                        label = { Text(stringResource(R.string.ui_all)) }
                    )
                    FilterChip(
                        selected = coverFilterTier == DiaryCoverTier.FREE,
                        onClick = { coverFilterTier = DiaryCoverTier.FREE },
                        label = { Text(stringResource(R.string.ui_free_8)) }
                    )
                    FilterChip(
                        selected = coverFilterTier == DiaryCoverTier.PREMIUM,
                        onClick = { coverFilterTier = DiaryCoverTier.PREMIUM },
                        label = { Text(stringResource(R.string.ui_designer_22)) }
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredCovers, key = { it.id }) { spec ->
                    val isSelected = customCoverPath.isBlank() && coverId == spec.id
                    val accessible = DiaryCapabilityPolicy.isCoverAccessible(spec.id, entitlementState)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(86.dp)
                            .clickable {
                                if (accessible) {
                                    coverId = spec.id
                                    customCoverPath = ""
                                    ribbonColorHex = spec.defaultRibbonHex
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(3.dp)
                        ) {
                            DiaryCoverCanvas(
                                title = spec.title,
                                coverId = spec.id,
                                compactMode = true,
                                modifier = Modifier.width(74.dp)
                            )
                            if (spec.tier == DiaryCoverTier.PREMIUM) {
                                Surface(
                                    color = Color(0xFFD4AF37),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .size(16.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = stringResource(R.string.a11y_designer),
                                        tint = Color(0xFF1A1405),
                                        modifier = Modifier.padding(2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${spec.number}. ${spec.title}",
                            fontSize = 10.sp,
                            maxLines = 2,
                            lineHeight = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Custom Photo Cover Studio
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_custom_cover_photo), fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.ui_exif_location_metadata_is_stripped_automatically),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }.onFailure {
                                        safFallbackLauncher.launch(arrayOf("image/*"))
                                    }
                                },
                                enabled = DiaryCapabilityPolicy.isCapabilityAvailable(
                                    DiaryCapability.CUSTOM_COVER_PHOTO,
                                    entitlementState
                                )
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (customCoverPath.isBlank()) "Choose" else "Replace")
                            }
                            if (customCoverPath.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        if (customCoverPath == initialCustomCoverPath) {
                                            pendingDeleteCoverPaths = (pendingDeleteCoverPaths + customCoverPath).distinct()
                                        } else {
                                            DiaryMediaStorage.deleteRelativeFile(context, customCoverPath)
                                        }
                                        customCoverPath = ""
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.a11y_remove_custom_cover))
                                }
                            }
                        }
                    }

                    if (importError != null) {
                        Text(importError.orEmpty(), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }

                    if (customCoverPath.isNotBlank()) {
                        Text("Crop Zoom (${String.format("%.1fx", customConfig.cropZoom)})", fontSize = 12.sp)
                        Slider(
                            value = customConfig.cropZoom,
                            onValueChange = { customConfig = customConfig.copy(cropZoom = it) },
                            valueRange = 1.0f..2.6f
                        )
                        Text(stringResource(R.string.ui_horizontal_vertical_position), fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Slider(
                                value = customConfig.cropOffsetX,
                                onValueChange = { customConfig = customConfig.copy(cropOffsetX = it) },
                                valueRange = -1f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            Slider(
                                value = customConfig.cropOffsetY,
                                onValueChange = { customConfig = customConfig.copy(cropOffsetY = it) },
                                valueRange = -1f..1f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text("Image Dimming (${(customConfig.imageDimming * 100).toInt()}%)", fontSize = 12.sp)
                        Slider(
                            value = customConfig.imageDimming,
                            onValueChange = { customConfig = customConfig.copy(imageDimming = it) },
                            valueRange = 0f..0.65f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_show_title_on_cover), fontSize = 13.sp)
                            Switch(
                                checked = customConfig.titleVisible,
                                onCheckedChange = { customConfig = customConfig.copy(titleVisible = it) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_decorative_frame), fontSize = 13.sp)
                            Switch(
                                checked = customConfig.showDecorativeBorder,
                                onCheckedChange = { customConfig = customConfig.copy(showDecorativeBorder = it) }
                            )
                        }
                        if (customConfig.titleVisible) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DiaryTitleAlignment.entries.forEach { al ->
                                    FilterChip(
                                        selected = customConfig.titleAlignment == al,
                                        onClick = { customConfig = customConfig.copy(titleAlignment = al) },
                                        label = { Text(al.label) }
                                    )
                                }
                                DiaryFontCategory.entries.forEach { fc ->
                                    FilterChip(
                                        selected = customConfig.fontCategory == fc,
                                        onClick = { customConfig = customConfig.copy(fontCategory = fc) },
                                        label = { Text(fc.label) }
                                    )
                                }
                            }
                            TextButton(
                                onClick = { customConfig = DiaryCustomCoverConfig() }
                            ) {
                                Text(stringResource(R.string.ui_reset_cover_adjustments))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                COVER_TEXT_COLORS.forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (customConfig.textColorHex == hex) 2.5.dp else 1.dp,
                                                color = if (customConfig.textColorHex == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                                shape = CircleShape
                                            )
                                            .clickable { customConfig = customConfig.copy(textColorHex = hex) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bookmark Ribbon Accent Color
            Text(stringResource(R.string.ui_bookmark_ribbon), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RIBBON_SWATCHES.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (ribbonColorHex == hex) 2.5.dp else 1.dp,
                                color = if (ribbonColorHex == hex) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { ribbonColorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (ribbonColorHex == hex) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.a11y_selected_ribbon),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Individual Notebook Privacy Lock
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Column {
                                Text(stringResource(R.string.ui_lock_this_notebook), fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.ui_require_biometric_or_device_pin_hide_cover_previews),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isLocked,
                            onCheckedChange = { isLocked = it }
                        )
                    }
                    if (isLocked) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Immediate", 1 to "1 min", 5 to "5 min", 15 to "15 min").forEach { (mins, label) ->
                                FilterChip(
                                    selected = autoRelockMinutes == mins,
                                    onClick = { autoRelockMinutes = mins },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val cleanTitle = title.trim().ifBlank { "My Diary" }
                    val configJson = runCatching {
                        Json { encodeDefaults = true }.encodeToString(customConfig)
                    }.getOrDefault("{}")
                    val defaultAppearance = existingNotebook?.appearanceJson?.takeIf { it.isNotBlank() }
                        ?: runCatching {
                            Json { encodeDefaults = true }.encodeToString(DiaryNotebookAppearance())
                        }.getOrDefault("{}")
                    val result = (existingNotebook ?: DiaryNotebookEntity(
                        title = cleanTitle,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                        lastActivityAtMillis = now
                    )).copy(
                        title = cleanTitle,
                        subtitle = subtitle.trim(),
                        coverId = coverId,
                        customCoverPath = customCoverPath,
                        customCoverConfigJson = configJson,
                        appearanceJson = defaultAppearance,
                        ribbonColorHex = ribbonColorHex,
                        isLocked = isLocked,
                        autoRelockMinutes = autoRelockMinutes,
                        updatedAtMillis = now
                    )
                    pendingDeleteCoverPaths.forEach { oldPath ->
                        if (oldPath != customCoverPath) {
                            DiaryMediaStorage.deleteRelativeFile(context, oldPath)
                        }
                    }
                    onSave(result)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (existingNotebook == null) "Create Notebook" else "Save Notebook")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
