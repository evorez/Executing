package `in`.evorez.executing.ui.screens.library

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.backup.KnowledgeCardData
import `in`.evorez.executing.data.backup.KnowledgeCardGenerator
import `in`.evorez.executing.data.backup.KnowledgeCardKind
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderThemeId
import `in`.evorez.executing.platform.security.AppLockManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeCardSheet(
    initialData: KnowledgeCardData,
    availableTakeaways: List<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var kind by remember { mutableStateOf(initialData.kind) }
    var format by remember { mutableStateOf(FlexCardFormat.PORTRAIT) }
    var themeId by remember {
        mutableStateOf(
            if (initialData.readerTheme == ReaderThemeId.CUSTOM) ReaderThemeId.PAPER else initialData.readerTheme
        )
    }
    var primaryText by remember { mutableStateOf(initialData.primaryText) }
    var reflectionText by remember { mutableStateOf(initialData.personalReflectionText) }
    var includeReflection by remember { mutableStateOf(false) } // Privacy-first: off by default!
    var showBranding by remember { mutableStateOf(initialData.showBranding) }
    var isBusy by remember { mutableStateOf(false) }

    val cardData = remember(kind, themeId, primaryText, reflectionText, includeReflection, showBranding, initialData) {
        initialData.copy(
            kind = kind,
            readerTheme = themeId,
            primaryText = primaryText,
            personalReflectionText = reflectionText,
            includePersonalReflection = includeReflection,
            showBranding = showBranding
        )
    }

    val previewBitmap: Bitmap? = remember(cardData, format) {
        runCatching { KnowledgeCardGenerator.renderBitmap(cardData, format, scaleDivisor = 2) }.getOrNull()
    }
    DisposableEffect(previewBitmap) {
        onDispose { previewBitmap?.recycle() }
    }

    val safSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            KnowledgeCardGenerator.writePngToOutputStream(cardData, format, out)
                        } != null
                    }.getOrDefault(false)
                }
                isBusy = false
                Toast.makeText(context, if (ok) "Knowledge Card saved" else "Save failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.a11y_share_knowledge_card), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            // Preview Image
            if (previewBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.a11y_knowledge_card_preview),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .aspectRatio(format.widthPx.toFloat() / format.heightPx.toFloat())
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }

            // Card Type
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KnowledgeCardKind.entries.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        label = { Text(k.label) }
                    )
                }
            }

            // Format
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlexCardFormat.entries.forEach { f ->
                    FilterChip(
                        selected = format == f,
                        onClick = { format = f },
                        label = { Text(f.label) }
                    )
                }
            }

            // Theme Swatches
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    ReaderThemeId.PAPER,
                    ReaderThemeId.SEPIA,
                    ReaderThemeId.SNOW,
                    ReaderThemeId.OBSIDIAN,
                    ReaderThemeId.MIDNIGHT,
                    ReaderThemeId.FOREST,
                    ReaderThemeId.PINE,
                    ReaderThemeId.AMOLED
                ).forEach { tid ->
                    val resolved = BookReaderThemeResolver.resolve(ReaderPreferencesState(themeId = tid))
                    val selected = themeId == tid
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(resolved.pageBackground)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else resolved.textSecondary.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { themeId = tid }
                    )
                }
            }

            // Quick pick from takeaways
            if (availableTakeaways.isNotEmpty()) {
                Text(stringResource(R.string.ui_select_takeaway), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableTakeaways.forEachIndexed { idx, t ->
                        FilterChip(
                            selected = primaryText == t,
                            onClick = { primaryText = t },
                            label = { Text("Takeaway ${idx + 1}") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = primaryText,
                onValueChange = { if (it.length <= 260) primaryText = it },
                label = { Text(stringResource(R.string.ui_card_message)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            // Privacy-first explicit consent for personal reflection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_include_personal_reflection), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.ui_off_by_default_to_protect_private_notes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = includeReflection, onCheckedChange = { includeReflection = it })
            }

            if (includeReflection) {
                OutlinedTextField(
                    value = reflectionText,
                    onValueChange = { if (it.length <= 220) reflectionText = it },
                    label = { Text(stringResource(R.string.ui_personal_reflection_to_share)) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_show_executing_branding), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showBranding, onCheckedChange = { showBranding = it })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            isBusy = true
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    KnowledgeCardGenerator.saveToPicturesMediaStore(context, cardData, format)
                                }
                                isBusy = false
                                Toast.makeText(
                                    context,
                                    if (saved != null) "Saved to Pictures/Executing" else "Save failed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            safSaveLauncher.launch("executing_knowledge_${System.currentTimeMillis()}.png")
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ui_save_png))
                }

                Button(
                    enabled = !isBusy,
                    onClick = {
                        isBusy = true
                        scope.launch {
                            val uri = withContext(Dispatchers.IO) {
                                runCatching { KnowledgeCardGenerator.generatePngShareUri(context, cardData, format) }.getOrNull()
                            }
                            isBusy = false
                            if (uri != null) {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                val intent = KnowledgeCardGenerator.buildShareIntent(uri, cardData)
                                context.startActivity(Intent.createChooser(intent, "Share Knowledge Card"))
                            } else {
                                Toast.makeText(context, "Could not prepare share image", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ui_share))
                }
            }
        }
    }
}
