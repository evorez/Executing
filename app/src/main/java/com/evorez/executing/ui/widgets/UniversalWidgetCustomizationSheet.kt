package com.evorez.executing.ui.widgets

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.db.PersonalTrackerEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.UniversalWidgetLayoutEngine
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.UniversalWidgetWorkspaceConfig
import com.evorez.executing.domain.model.WidgetInstance
import com.evorez.executing.domain.model.WidgetScreenScope
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalWidgetCustomizationSheet(
    visible: Boolean,
    settings: AppSettings,
    screenScope: WidgetScreenScope,
    workspaceConfig: UniversalWidgetWorkspaceConfig,
    focusedWidget: WidgetInstance?,
    trackers: List<PersonalTrackerEntity>,
    onUpdateFocusedWidget: (WidgetInstance) -> Unit,
    onUpdateWorkspaceConfig: (UniversalWidgetWorkspaceConfig) -> Unit,
    onCopyFromEdition: (AppEdition) -> Unit,
    onResetCurrentScreen: () -> Unit,
    onRestoreAllDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val onUpdateSettings = LocalUniversalWidgetSettingsUpdater.current
    val tokens = rememberUniversalWidgetThemeTokens(settings, workspaceConfig.globalCardCornerRadiusDp)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var importJsonText by remember { mutableStateOf("") }

    val accentSwatches = remember {
        listOf(
            "Default" to null,
            "Crimson" to "#FF2E3B",
            "Emerald" to "#10B981",
            "Cyan" to "#00F0FF",
            "Violet" to "#A855F7",
            "Lime" to "#7CFF1B",
            "Amber" to "#F59E0B",
            "Coral" to "#FF6B6B",
            "Sapphire" to "#38BDF8"
        )
    }
    val surfaceSwatches = remember {
        listOf(
            "Auto" to "",
            "Pure Black" to "#000000",
            "Obsidian" to "#0A0A0F",
            "Deep Navy" to "#071024",
            "Forest" to "#0A140A",
            "Clean White" to "#FFFFFF",
            "Warm Cream" to "#FFFBF5"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surfaceElevatedColor,
        contentColor = tokens.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = focusedWidget?.let { "Customize · ${it.type.title}" } ?: "Workspace & Style",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "${settings.appEdition.label} Edition · ${screenScope.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.inkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.inkSecondary)
                }
            }

            if (focusedWidget != null) {
                val ov = focusedWidget.overrides
                var customTitle by remember(focusedWidget.id) { mutableStateOf(ov.customTitle ?: "") }
                var customBody by remember(focusedWidget.id) { mutableStateOf(ov.customBody ?: "") }

                SectionLabel("Per-Widget Accent", tokens)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    accentSwatches.forEach { (label, hex) ->
                        val selected = ov.customAccentHex == hex
                        val swatchColor = parseHexColorOrNull(hex) ?: tokens.accentColor
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(if (selected) 2.5.dp else 1.dp, if (selected) tokens.inkPrimary else tokens.borderColor, CircleShape)
                                    .clickable {
                                        onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(customAccentHex = hex)))
                                    }
                            )
                            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Gradient Surface", style = MaterialTheme.typography.bodyMedium, color = tokens.inkPrimary)
                        Text("Ignored automatically in Lite Mode", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                    }
                    Switch(
                        checked = ov.useGradientBackground,
                        onCheckedChange = {
                            onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(useGradientBackground = it)))
                        }
                    )
                }

                val currentRadius = (ov.cornerRadiusOverrideDp ?: workspaceConfig.globalCardCornerRadiusDp ?: settings.customCardCornerRadiusDp).toFloat()
                Text("Corner Radius: ${currentRadius.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                Slider(
                    value = currentRadius.coerceIn(0f, 36f),
                    onValueChange = { r ->
                        onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(cornerRadiusOverrideDp = r.roundToInt())))
                    },
                    valueRange = 0f..36f
                )

                val currentOpacity = ov.glassOpacityOverride ?: settings.customGlassOpacity
                Text("Glass Opacity: ${(currentOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                Slider(
                    value = currentOpacity.coerceIn(0.10f, 1.0f),
                    onValueChange = { a ->
                        onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(glassOpacityOverride = a)))
                    },
                    valueRange = 0.10f..1.0f
                )

                var customAccentInput by remember(focusedWidget.id) { mutableStateOf(ov.customAccentHex ?: "") }
                OutlinedTextField(
                    value = customAccentInput,
                    onValueChange = { hex ->
                        customAccentInput = hex
                        val parsed = parseHexColorOrNull(hex)
                        onUpdateFocusedWidget(
                            focusedWidget.copy(
                                overrides = ov.copy(
                                    customAccentHex = if (hex.isBlank()) null else if (parsed != null) hex.trim() else ov.customAccentHex
                                )
                            )
                        )
                    },
                    label = { Text("Custom Accent Hex (e.g. #00F0FF)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customTitle,
                    onValueChange = {
                        customTitle = it
                        onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(customTitle = it.ifBlank { null })))
                    },
                    label = { Text("Custom Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customBody,
                    onValueChange = {
                        customBody = it
                        onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(customBody = it.ifBlank { null })))
                    },
                    label = { Text("Custom Note / Mantra (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (focusedWidget.type == com.evorez.executing.domain.model.WidgetType.CUSTOM_TRACKER && trackers.isNotEmpty()) {
                    SectionLabel("Bind Personal Tracker", tokens)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        trackers.forEach { tr ->
                            val selected = ov.trackerId == tr.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) tokens.accentColor else tokens.surfaceRecessedColor)
                                    .clickable {
                                        onUpdateFocusedWidget(focusedWidget.copy(overrides = ov.copy(trackerId = tr.id)))
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(tr.name, style = MaterialTheme.typography.labelMedium, color = if (selected) tokens.accentColor.contrastOnAccent() else tokens.inkPrimary)
                            }
                        }
                    }
                }
            }

            if (settings.appEdition == AppEdition.CUSTOM) {
                SectionLabel("Customisable Theme Builder", tokens)
                var bgHexInput by remember(settings.customBackgroundHex) { mutableStateOf(settings.customBackgroundHex) }
                var surfaceHexInput by remember(settings.customSurfaceHex) { mutableStateOf(settings.customSurfaceHex) }
                var themeAccentInput by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    surfaceSwatches.forEach { (label, hex) ->
                        val selected = settings.customBackgroundHex.equals(hex, ignoreCase = true)
                        OutlinedButton(
                            onClick = {
                                bgHexInput = hex
                                onUpdateSettings { it.copy(customBackgroundHex = hex) }
                            }
                        ) {
                            Text(if (selected) "✓ $label" else label)
                        }
                    }
                }

                OutlinedTextField(
                    value = bgHexInput,
                    onValueChange = { hex ->
                        bgHexInput = hex
                        if (hex.isBlank() || parseHexColorOrNull(hex) != null) {
                            onUpdateSettings { it.copy(customBackgroundHex = hex.trim()) }
                        }
                    },
                    label = { Text("Background Hex (blank = theme auto)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = surfaceHexInput,
                    onValueChange = { hex ->
                        surfaceHexInput = hex
                        if (hex.isBlank() || parseHexColorOrNull(hex) != null) {
                            onUpdateSettings { it.copy(customSurfaceHex = hex.trim()) }
                        }
                    },
                    label = { Text("Card Surface Hex (blank = theme auto)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = themeAccentInput,
                    onValueChange = { hex ->
                        themeAccentInput = hex
                        if (parseHexColorOrNull(hex) != null) {
                            onUpdateSettings { it.copy(customAccentHex = hex.trim()) }
                        }
                    },
                    label = { Text("Theme Accent Hex (e.g. #FF2E3B)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Global Corner Radius: ${settings.customCardCornerRadiusDp} dp", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                Slider(
                    value = settings.customCardCornerRadiusDp.toFloat().coerceIn(0f, 36f),
                    onValueChange = { r ->
                        val rounded = r.roundToInt()
                        onUpdateSettings { it.copy(customCardCornerRadiusDp = rounded) }
                        onUpdateWorkspaceConfig(workspaceConfig.copy(globalCardCornerRadiusDp = rounded))
                    },
                    valueRange = 0f..36f
                )

                Text("Global Glass Opacity: ${(settings.customGlassOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = tokens.inkSecondary)
                Slider(
                    value = settings.customGlassOpacity.coerceIn(0.10f, 1.0f),
                    onValueChange = { a -> onUpdateSettings { it.copy(customGlassOpacity = a) } },
                    valueRange = 0.10f..1.0f
                )
            }

            SectionLabel("Layout Scope & Theme Sync", tokens)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Share layout across all 5 themes", style = MaterialTheme.typography.bodyMedium, color = tokens.inkPrimary)
                    Text("Off = each theme keeps its own independent layout", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
                Switch(
                    checked = workspaceConfig.sharedLayoutAcrossThemes,
                    onCheckedChange = { shared ->
                        onUpdateWorkspaceConfig(workspaceConfig.copy(sharedLayoutAcrossThemes = shared))
                    }
                )
            }

            SectionLabel("Copy ${screenScope.label} Layout From Theme", tokens)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppEdition.entries.filter { it != settings.appEdition }.forEach { other ->
                    OutlinedButton(onClick = { onCopyFromEdition(other) }) {
                        Text(other.label)
                    }
                }
            }

            SectionLabel("Preset Backup (JSON)", tokens)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val json = UniversalWidgetLayoutEngine.encodeConfig(workspaceConfig)
                        clipboard.setText(AnnotatedString(json))
                        Toast.makeText(context, "Widget preset copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export Preset")
                }
                OutlinedButton(
                    onClick = {
                        val clipText = clipboard.getText()?.text
                        val target = importJsonText.ifBlank { clipText ?: "" }
                        val decoded = UniversalWidgetLayoutEngine.decodeConfig(target)
                        if (decoded.layouts.isNotEmpty()) {
                            onUpdateWorkspaceConfig(decoded)
                            Toast.makeText(context, "Widget preset imported", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Paste valid widget preset JSON first", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import Preset")
                }
            }
            OutlinedTextField(
                value = importJsonText,
                onValueChange = { importJsonText = it },
                label = { Text("Paste preset JSON (or leave empty to read clipboard)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onResetCurrentScreen, modifier = Modifier.weight(1f)) {
                    Text("Reset ${screenScope.label}")
                }
                Button(
                    onClick = onRestoreAllDefaults,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.warningColor.copy(alpha = 0.18f),
                        contentColor = tokens.warningColor
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Restore Defaults")
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, tokens: UniversalWidgetThemeTokens) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = tokens.accentColor
    )
}
