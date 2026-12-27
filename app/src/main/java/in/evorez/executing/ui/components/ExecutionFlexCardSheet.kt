package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.ExecutionFlexCardGenerator
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.backup.FlexThemeMode
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FLEX_ACCENT_OPTIONS: List<Int?> = listOf(
    null,
    android.graphics.Color.parseColor("#E85D3A"),
    android.graphics.Color.parseColor("#3B82F6"),
    android.graphics.Color.parseColor("#00E5FF"),
    android.graphics.Color.parseColor("#8B5CF6"),
    android.graphics.Color.parseColor("#34D399"),
    android.graphics.Color.parseColor("#F472B6")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionFlexCardSheet(
    baseData: ExecutionFlexCardData,
    initialCategory: FlexCardCategory = baseData.category,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var format by remember { mutableStateOf(FlexCardFormat.STORY) }
    var edition by remember(baseData.edition) { mutableStateOf(baseData.edition) }
    var themeMode by remember { mutableStateOf(baseData.themeMode) }
    var customAccentArgb by remember { mutableStateOf<Int?>(baseData.customAccentArgb) }
    var showHabitNames by remember { mutableStateOf(false) }
    var showExactCounts by remember { mutableStateOf(true) }
    var showRankAndXp by remember { mutableStateOf(true) }
    var displayName by remember(baseData.displayName) { mutableStateOf(baseData.displayName) }
    var showQuote by remember { mutableStateOf(baseData.showQuote) }
    var showBranding by remember { mutableStateOf(baseData.showBranding) }
    var isBusy by remember { mutableStateOf(false) }

    val cardData = remember(
        baseData,
        category,
        edition,
        themeMode,
        customAccentArgb,
        showHabitNames,
        showExactCounts,
        showRankAndXp,
        displayName,
        showQuote,
        showBranding
    ) {
        baseData.copy(
            category = category,
            edition = edition,
            themeMode = themeMode,
            customAccentArgb = customAccentArgb,
            showHabitNames = showHabitNames,
            showExactCounts = showExactCounts,
            showRankAndXp = showRankAndXp,
            displayName = displayName,
            showQuote = showQuote,
            showBranding = showBranding
        )
    }

    val previewBitmap: Bitmap = remember(cardData, format) {
        ExecutionFlexCardGenerator.renderBitmap(
            data = cardData,
            format = format,
            scaleDivisor = 2
        )
    }
    DisposableEffect(previewBitmap) {
        onDispose {
            if (!previewBitmap.isRecycled) {
                previewBitmap.recycle()
            }
        }
    }

    val safSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        if (uri == null) return@rememberLauncherForActivityResult
        isBusy = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ExecutionFlexCardGenerator.writePngToOutputStream(cardData, format, out)
                    }
                    true
                }.getOrDefault(false)
            }
            isBusy = false
            Toast.makeText(
                context,
                if (saved) "Saved Flex Card image" else "Could not save Flex Card",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(stringResource(R.string.ui_share_execution_flex_card),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    "${format.dimensionsLabel} · Privacy-safe PNG · Habit names hidden by default",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            // Live Scaled Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 300.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!previewBitmap.isRecycled) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.a11y_execution_flex_card_preview),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(format.widthPx.toFloat() / format.heightPx.toFloat())
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                    )
                }
            }

            // Category Pills
            Text(stringResource(R.string.ui_category), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlexCardCategory.entries.forEach { cat ->
                    ExecutingPillChip(
                        label = cat.label,
                        selected = category == cat,
                        onClick = {
                            haptics.buttonPress()
                            category = cat
                        }
                    )
                }
            }

            // Format + Theme Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlexCardFormat.entries.forEach { fmt ->
                    ExecutingPillChip(
                        label = fmt.label,
                        selected = format == fmt,
                        onClick = {
                            haptics.buttonPress()
                            format = fmt
                        }
                    )
                }
                FlexThemeMode.entries.forEach { mode ->
                    ExecutingPillChip(
                        label = mode.label,
                        selected = themeMode == mode,
                        onClick = {
                            haptics.buttonPress()
                            themeMode = mode
                        }
                    )
                }
            }

            // Edition Template Selector
            Text(stringResource(R.string.ui_edition_template), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppEdition.entries.forEach { ed ->
                    ExecutingPillChip(
                        label = ed.label,
                        selected = edition == ed,
                        onClick = {
                            haptics.buttonPress()
                            edition = ed
                        }
                    )
                }
            }

            // Accent Swatch Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_accent), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                FLEX_ACCENT_OPTIONS.forEach { argb ->
                    val selected = customAccentArgb == argb
                    val swatchColor = if (argb != null) Color(argb) else colors.accent
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) colors.textPrimary else colors.borderSubtle,
                                shape = CircleShape
                            )
                            .clickable {
                                haptics.buttonPress()
                                customAccentArgb = argb
                            }
                    )
                }
            }

            // Optional Display Name + Privacy & Personalization Controls
            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 28) displayName = it },
                label = { Text(stringResource(R.string.ui_display_name_optional)) },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlexPrivacyToggleRow("Show habit names (off by default)", showHabitNames) { showHabitNames = it }
                FlexPrivacyToggleRow("Show exact numbers", showExactCounts) { showExactCounts = it }
                FlexPrivacyToggleRow("Show Discipline Rank & XP", showRankAndXp) { showRankAndXp = it }
                if (baseData.quoteText.isNotBlank()) {
                    FlexPrivacyToggleRow("Include daily quote", showQuote) { showQuote = it }
                }
                FlexPrivacyToggleRow("Show EXECUTING branding", showBranding) { showBranding = it }
            }

            // Save + Share Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isBusy) return@OutlinedButton
                        haptics.buttonPress()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            isBusy = true
                            scope.launch {
                                val savedUri = withContext(Dispatchers.IO) {
                                    ExecutionFlexCardGenerator.saveToPicturesMediaStore(context, cardData, format)
                                }
                                isBusy = false
                                Toast.makeText(
                                    context,
                                    if (savedUri != null) "Saved to Pictures/Executing" else "Save failed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            AppLockManager.suppressNextRelockForSystemActivity()
                            safSaveLauncher.launch("executing_flex_${System.currentTimeMillis()}.png")
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ui_save_image))
                }

                Button(
                    onClick = {
                        if (isBusy) return@Button
                        isBusy = true
                        haptics.buttonPress()
                        scope.launch {
                            runCatching {
                                val uri = withContext(Dispatchers.IO) {
                                    ExecutionFlexCardGenerator.generatePngShareUri(context, cardData, format)
                                }
                                AppLockManager.suppressNextRelockForSystemActivity()
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(
                                            ExecutionFlexCardGenerator.buildShareIntent(uri, cardData),
                                            "Share Execution Flex Card"
                                        )
                                    )
                                }.onFailure {
                                    AppLockManager.clearSuppressRelock()
                                }
                            }
                            isBusy = false
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBusy) "Exporting…" else "Share", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun FlexPrivacyToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
