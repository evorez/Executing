package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.domain.model.DiaryDecorationKind
import `in`.evorez.executing.domain.model.DiaryStickerCatalog
import `in`.evorez.executing.domain.model.DiaryStickerCategory
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.ui.theme.ExecutingFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class DiaryPhotoCropConfig(
    val zoom: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

fun parsePhotoCrop(raw: String): DiaryPhotoCropConfig {
    if (raw.isBlank() || raw == "{}") return DiaryPhotoCropConfig()
    return runCatching {
        Json { ignoreUnknownKeys = true }.decodeFromString<DiaryPhotoCropConfig>(raw)
    }.getOrDefault(DiaryPhotoCropConfig())
}

@Composable
fun DiaryPhotoCard(
    attachment: DiaryAttachmentEntity,
    onTogglePolaroid: () -> Unit,
    onRotate: () -> Unit,
    onEditCaption: (String) -> Unit,
    onUpdateCrop: (String) -> Unit = {},
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(attachment.relativePath, attachment.isEncryptedFile) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(attachment.relativePath, attachment.isEncryptedFile) {
        bitmap = withContext(Dispatchers.IO) {
            DiaryMediaStorage.decodeBoundedBitmap(
                context = context,
                relativePath = attachment.relativePath,
                maxDimensionPx = 900,
                isEncryptedFile = attachment.isEncryptedFile
            )
        }
    }

    val crop = remember(attachment.cropJson) { parsePhotoCrop(attachment.cropJson) }
    val isPolaroid = attachment.kind == "POLAROID"
    var editingCaption by remember { mutableStateOf(false) }
    var captionDraft by remember(attachment.caption) { mutableStateOf(attachment.caption) }
    var showFullPreview by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }

    Surface(
        color = if (isPolaroid) Color(0xFFFAF8F4) else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(if (isPolaroid) 4.dp else 14.dp),
        modifier = modifier
            .rotate(if (isPolaroid) attachment.rotationDegrees else 0f)
            .shadow(if (isPolaroid) 6.dp else 2.dp, RoundedCornerShape(if (isPolaroid) 4.dp else 14.dp))
    ) {
        Column(
            modifier = Modifier.padding(
                start = if (isPolaroid) 10.dp else 6.dp,
                end = if (isPolaroid) 10.dp else 6.dp,
                top = if (isPolaroid) 10.dp else 6.dp,
                bottom = if (isPolaroid) 16.dp else 8.dp
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .clip(RoundedCornerShape(if (isPolaroid) 2.dp else 10.dp))
                    .background(Color(0xFF222428))
                    .clickable { if (bitmap != null) showFullPreview = true },
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = attachment.caption.ifBlank { "Diary photo" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val z = crop.zoom.coerceIn(1f, 3f)
                                scaleX = z
                                scaleY = z
                                translationX = crop.offsetX * size.width * 0.3f
                                translationY = crop.offsetY * size.height * 0.3f
                            }
                    )
                } else {
                    Icon(Icons.Rounded.Photo, contentDescription = null, tint = Color.White.copy(alpha = 0.5f))
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    if (onMoveEarlier != null) {
                        IconButton(onClick = onMoveEarlier, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_move_photo_left), tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                    if (onMoveLater != null) {
                        IconButton(onClick = onMoveLater, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.ArrowForward, contentDescription = stringResource(R.string.a11y_move_photo_right), tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                    IconButton(onClick = { showCropDialog = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Crop, contentDescription = stringResource(R.string.a11y_crop_photo), tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onRotate, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.RotateRight, contentDescription = stringResource(R.string.a11y_rotate), tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.a11y_remove), tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            if (editingCaption) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = captionDraft,
                        onValueChange = { captionDraft = it.take(80) },
                        placeholder = { Text(stringResource(R.string.ui_write_caption)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onEditCaption(captionDraft.trim())
                            editingCaption = false
                        }
                    ) {
                        Text(stringResource(R.string.ui_save), fontSize = 11.sp)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = attachment.caption.ifBlank { "Tap to add caption..." },
                        fontFamily = if (isPolaroid) ExecutingFonts.PatrickHandFamily else ExecutingFonts.InterFamily,
                        fontSize = if (isPolaroid) 14.sp else 12.sp,
                        color = if (isPolaroid) Color(0xFF2B2825) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { editingCaption = true }
                    )
                    Text(
                        text = if (isPolaroid) "Polaroid" else "Frame",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(onClick = onTogglePolaroid)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    val fullBmp = bitmap
    if (showFullPreview && fullBmp != null) {
        Dialog(
            onDismissRequest = { showFullPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFullPreview = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = fullBmp.asImageBitmap(),
                    contentDescription = attachment.caption,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                )
            }
        }
    }

    if (showCropDialog) {
        var zoom by remember(crop) { mutableFloatStateOf(crop.zoom) }
        var ox by remember(crop) { mutableFloatStateOf(crop.offsetX) }
        var oy by remember(crop) { mutableFloatStateOf(crop.offsetY) }
        AlertDialog(
            onDismissRequest = { showCropDialog = false },
            title = { Text(stringResource(R.string.ui_crop_reframe_photo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Zoom: ${String.format("%.1fx", zoom)}", fontSize = 12.sp)
                    Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1.0f..2.6f)
                    Text(stringResource(R.string.ui_horizontal_offset), fontSize = 12.sp)
                    Slider(value = ox, onValueChange = { ox = it }, valueRange = -1f..1f)
                    Text(stringResource(R.string.ui_vertical_offset), fontSize = 12.sp)
                    Slider(value = oy, onValueChange = { oy = it }, valueRange = -1f..1f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val json = runCatching {
                            Json { encodeDefaults = true }.encodeToString(DiaryPhotoCropConfig(zoom, ox, oy))
                        }.getOrDefault("{}")
                        onUpdateCrop(json)
                        showCropDialog = false
                    }
                ) {
                    Text(stringResource(R.string.ui_apply))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            zoom = 1.0f
                            ox = 0f
                            oy = 0f
                        }
                    ) { Text(stringResource(R.string.a11y_reset)) }
                    TextButton(onClick = { showCropDialog = false }) { Text(stringResource(R.string.a11y_cancel)) }
                }
            }
        )
    }
}

@Composable
fun DiaryDecorationStrip(
    decorations: List<DiaryDecorationEntity>,
    dateIso: String,
    onUpdateDecoration: (DiaryDecorationEntity) -> Unit = {},
    onDeleteDecoration: (Long) -> Unit
) {
    if (decorations.isEmpty()) return
    var inspectingDec by remember { mutableStateOf<DiaryDecorationEntity?>(null) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(decorations.sortedBy { it.zIndex }, key = { it.id }) { dec ->
            val sticker = DiaryStickerCatalog.STICKERS.firstOrNull { it.key == dec.assetKey }
            val preset = DiaryStickerCatalog.STATIONERY_PRESETS.firstOrNull { it.key == dec.assetKey }
            val bgColor = when {
                preset != null -> Color(preset.primaryHex).copy(alpha = 0.85f)
                sticker != null -> Color(sticker.tintHex).copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.secondaryContainer
            }
            val labelText = when (dec.decorationType) {
                DiaryDecorationKind.DATE_STAMP.name -> "STAMP • $dateIso"
                DiaryDecorationKind.STICKY_NOTE.name -> dec.textContent.ifBlank { "Sticky Note" }
                else -> sticker?.let { "${it.glyph} ${it.label}" } ?: preset?.label ?: dec.assetKey
            }
            Surface(
                color = bgColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .rotate(dec.rotationDegrees.coerceIn(-12f, 12f))
                    .clickable { inspectingDec = dec }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = labelText,
                        fontSize = (12f * dec.scale.coerceIn(0.8f, 1.35f)).sp,
                        fontWeight = FontWeight.Medium,
                        color = if (preset != null) Color(0xFF1F1D1A) else MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.a11y_remove_decoration),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onDeleteDecoration(dec.id) }
                    )
                }
            }
        }
    }

    val target = inspectingDec
    if (target != null) {
        var posX by remember(target.id) { mutableFloatStateOf(target.posXFraction.coerceIn(0.04f, 0.92f)) }
        var posY by remember(target.id) { mutableFloatStateOf(target.posYFraction.coerceIn(0.04f, 0.92f)) }
        var scale by remember(target.id) { mutableFloatStateOf(target.scale.coerceIn(0.6f, 1.8f)) }
        var rot by remember(target.id) { mutableFloatStateOf(target.rotationDegrees.coerceIn(-25f, 25f)) }
        var zIdx by remember(target.id) { mutableStateOf(target.zIndex) }
        AlertDialog(
            onDismissRequest = { inspectingDec = null },
            title = { Text(stringResource(R.string.ui_adjust_decoration)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Horizontal Anchor: ${(posX * 100).toInt()}%", fontSize = 12.sp)
                    Slider(value = posX, onValueChange = { posX = it }, valueRange = 0.04f..0.92f)
                    Text("Vertical Anchor: ${(posY * 100).toInt()}%", fontSize = 12.sp)
                    Slider(value = posY, onValueChange = { posY = it }, valueRange = 0.04f..0.92f)
                    Text("Scale: ${String.format("%.1fx", scale)}", fontSize = 12.sp)
                    Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.6f..1.8f)
                    Text("Rotation: ${rot.toInt()}°", fontSize = 12.sp)
                    Slider(value = rot, onValueChange = { rot = it }, valueRange = -25f..25f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = false, onClick = { zIdx += 1 }, label = { Text("Bring Forward ($zIdx)") })
                        FilterChip(selected = false, onClick = { zIdx = (zIdx - 1).coerceAtLeast(0) }, label = { Text(stringResource(R.string.ui_send_back)) })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDecoration(
                            target.copy(
                                posXFraction = posX.coerceIn(0.04f, 0.92f),
                                posYFraction = posY.coerceIn(0.04f, 0.92f),
                                scale = scale.coerceIn(0.6f, 1.8f),
                                rotationDegrees = rot.coerceIn(-25f, 25f),
                                zIndex = zIdx,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                        inspectingDec = null
                    }
                ) {
                    Text(stringResource(R.string.ui_save))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            posX = 0.5f
                            posY = 0.15f
                            scale = 1.0f
                            rot = 0f
                            zIdx = 0
                        }
                    ) { Text(stringResource(R.string.a11y_reset)) }
                    TextButton(onClick = { inspectingDec = null }) { Text(stringResource(R.string.a11y_cancel)) }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryStickersAndStationerySheet(
    journalEntryId: Long,
    dateIso: String,
    onDismiss: () -> Unit,
    onAddDecoration: (DiaryDecorationEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(DiaryStickerCategory.EMOTIONS) }
    var stickyNoteText by remember { mutableStateOf("") }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_stickers_stationery), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close))
                }
            }

            // 12 Sticker Categories
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DiaryStickerCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, fontSize = 12.sp) }
                    )
                }
            }

            val itemsInCategory = remember(selectedCategory) {
                DiaryStickerCatalog.STICKERS.filter { it.category == selectedCategory }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsInCategory.forEach { st ->
                    Surface(
                        color = Color(st.tintHex).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .border(1.dp, Color(st.tintHex).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable {
                                onAddDecoration(
                                    DiaryDecorationEntity(
                                        journalEntryId = journalEntryId,
                                        decorationType = DiaryDecorationKind.STICKER.name,
                                        assetKey = st.key,
                                        rotationDegrees = listOf(-4f, -2f, 0f, 3f).random()
                                    )
                                )
                                onDismiss()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(st.glyph, fontSize = 24.sp)
                            Text(st.label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Text(stringResource(R.string.ui_washi_tape_clips_corners_stamps), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiaryStickerCatalog.STATIONERY_PRESETS.filter { it.kind != DiaryDecorationKind.STICKY_NOTE }.forEach { preset ->
                    Surface(
                        color = Color(preset.primaryHex).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable {
                            onAddDecoration(
                                DiaryDecorationEntity(
                                    journalEntryId = journalEntryId,
                                    decorationType = preset.kind.name,
                                    assetKey = preset.key,
                                    textContent = if (preset.kind == DiaryDecorationKind.DATE_STAMP) dateIso else "",
                                    rotationDegrees = -2f
                                )
                            )
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = preset.label,
                            color = Color(0xFF1F1D1A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Text(stringResource(R.string.ui_add_sticky_note), fontWeight = FontWeight.SemiBold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = stickyNoteText,
                    onValueChange = { stickyNoteText = it.take(80) },
                    placeholder = { Text(stringResource(R.string.ui_quick_margin_note)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onAddDecoration(
                            DiaryDecorationEntity(
                                journalEntryId = journalEntryId,
                                decorationType = DiaryDecorationKind.STICKY_NOTE.name,
                                assetKey = "sticky_butter",
                                textContent = stickyNoteText.trim().ifBlank { "Note" },
                                rotationDegrees = 1.5f
                            )
                        )
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.ui_stick))
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
