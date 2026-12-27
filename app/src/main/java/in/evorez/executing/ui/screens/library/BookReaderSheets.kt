package `in`.evorez.executing.ui.screens.library

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.domain.engine.BookPaginationEngine
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.BookSection
import `in`.evorez.executing.domain.model.CustomReaderTheme
import `in`.evorez.executing.domain.model.HighlightColorOption
import `in`.evorez.executing.domain.model.ReaderFontFamilyOption
import `in`.evorez.executing.domain.model.ReaderPageAnimation
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderTextAlignOption
import `in`.evorez.executing.domain.model.ReaderThemeId
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderAaSettingsSheet(
    prefs: ReaderPreferencesState,
    reduceMotion: Boolean,
    liteMode: Boolean,
    onUpdatePrefs: ((ReaderPreferencesState) -> ReaderPreferencesState) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomThemeEditor by remember { mutableStateOf(prefs.themeId == ReaderThemeId.CUSTOM) }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_reading_appearance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onUpdatePrefs { ReaderPreferencesState() } }) {
                    Text(stringResource(R.string.a11y_reset))
                }
            }

            // 9 Original Reading Themes + Custom
            Text(stringResource(R.string.ui_paper_theme), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReaderThemeId.entries.forEach { themeId ->
                    val resolved = BookReaderThemeResolver.resolve(prefs.copy(themeId = themeId))
                    val selected = prefs.themeId == themeId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onUpdatePrefs { it.copy(themeId = themeId) }
                                showCustomThemeEditor = themeId == ReaderThemeId.CUSTOM
                            }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(resolved.pageBackground)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else resolved.textSecondary.copy(alpha = 0.35f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (themeId == ReaderThemeId.CUSTOM) {
                                Icon(Icons.Filled.Tune, contentDescription = null, tint = resolved.textPrimary, modifier = Modifier.size(18.dp))
                            } else {
                                Text(stringResource(R.string.ui_aa), color = resolved.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            resolved.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            if (showCustomThemeEditor || prefs.themeId == ReaderThemeId.CUSTOM) {
                CustomThemeEditorCard(
                    custom = prefs.customTheme,
                    onChange = { nextCustom ->
                        onUpdatePrefs { it.copy(themeId = ReaderThemeId.CUSTOM, customTheme = nextCustom) }
                    }
                )
            }

            HorizontalDivider()

            // Typography (independent from global app typography)
            Text(stringResource(R.string.ui_typeface), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReaderFontFamilyOption.entries.forEach { opt ->
                    FilterChip(
                        selected = prefs.fontFamily == opt,
                        onClick = { onUpdatePrefs { it.copy(fontFamily = opt) } },
                        label = {
                            Text(
                                opt.label,
                                fontFamily = BookReaderThemeResolver.fontFamilyFor(opt)
                            )
                        }
                    )
                }
            }

            // Font Size & Weight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Font Size: ${prefs.fontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(400 to "Reg", 500 to "Med", 600 to "Bold").forEach { (w, lbl) ->
                        FilterChip(
                            selected = prefs.fontWeight == w,
                            onClick = { onUpdatePrefs { it.copy(fontWeight = w) } },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
            }
            Slider(
                value = prefs.fontSizeSp,
                onValueChange = { v -> onUpdatePrefs { it.copy(fontSizeSp = v.coerceIn(13f, 30f)) } },
                valueRange = 13f..30f
            )

            // Line Spacing, Paragraph Spacing, Margins
            Text(
                "Line Spacing: ${String.format(Locale.US, "%.2fx", prefs.lineSpacingMultiplier)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = prefs.lineSpacingMultiplier,
                onValueChange = { v -> onUpdatePrefs { it.copy(lineSpacingMultiplier = v.coerceIn(1.2f, 2.2f)) } },
                valueRange = 1.2f..2.2f
            )

            Text(
                "Margins: ${prefs.horizontalMarginDp.roundToInt()} dp  •  Paragraph Gap: ${prefs.paragraphSpacingDp.roundToInt()} dp",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = prefs.horizontalMarginDp,
                    onValueChange = { v -> onUpdatePrefs { it.copy(horizontalMarginDp = v.coerceIn(12f, 48f)) } },
                    valueRange = 12f..48f,
                    modifier = Modifier.weight(1f)
                )
                Slider(
                    value = prefs.paragraphSpacingDp,
                    onValueChange = { v -> onUpdatePrefs { it.copy(paragraphSpacingDp = v.coerceIn(6f, 28f)) } },
                    valueRange = 6f..28f,
                    modifier = Modifier.weight(1f)
                )
            }

            // Alignment & Text Direction
            Text(stringResource(R.string.ui_alignment_reading_flow), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ReaderTextAlignOption.entries.forEach { align ->
                    FilterChip(
                        selected = prefs.textAlign == align,
                        onClick = { onUpdatePrefs { it.copy(textAlign = align) } },
                        label = { Text(align.label) }
                    )
                }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = prefs.directionRtl,
                    onClick = { onUpdatePrefs { it.copy(directionRtl = !it.directionRtl) } },
                    label = { Text(if (prefs.directionRtl) "RTL" else "LTR") }
                )
            }

            // Page Turn Animation & Scroll Mode
            Text(stringResource(R.string.ui_page_turn_mode), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReaderPageAnimation.entries.forEach { anim ->
                    FilterChip(
                        selected = prefs.pageAnimation == anim && !prefs.verticalScrollMode,
                        onClick = { onUpdatePrefs { it.copy(pageAnimation = anim, verticalScrollMode = false) } },
                        label = { Text(anim.label) }
                    )
                }
                FilterChip(
                    selected = prefs.verticalScrollMode,
                    onClick = { onUpdatePrefs { it.copy(verticalScrollMode = !it.verticalScrollMode) } },
                    label = { Text(stringResource(R.string.ui_vertical_scroll)) }
                )
            }
            if ((reduceMotion || liteMode) && prefs.pageAnimation == ReaderPageAnimation.PAPER_TURN && !prefs.verticalScrollMode) {
                Text(stringResource(R.string.ui_reduced_motion_lite_mode_active_curl_physics_automaticall),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Window Brightness Override (window-only, no WRITE_SETTINGS) & Keep Screen Awake
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bLabel = if (prefs.brightnessOverride < 0f) "System Default" else "${(prefs.brightnessOverride * 100).roundToInt()}%"
                Text("Reader Brightness: $bLabel", style = MaterialTheme.typography.bodyMedium)
                if (prefs.brightnessOverride >= 0f) {
                    TextButton(onClick = { onUpdatePrefs { it.copy(brightnessOverride = -1f) } }) {
                        Text(stringResource(R.string.ui_use_system))
                    }
                }
            }
            Slider(
                value = if (prefs.brightnessOverride < 0f) 0.55f else prefs.brightnessOverride,
                onValueChange = { v -> onUpdatePrefs { it.copy(brightnessOverride = v.coerceIn(0.05f, 1f)) } },
                valueRange = 0.05f..1f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_keep_screen_awake), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.ui_applies_only_while_reading_inside_the_reader),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.keepScreenAwake,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(keepScreenAwake = checked) } }
                )
            }
        }
    }
}

@Composable
private fun CustomThemeEditorCard(
    custom: CustomReaderTheme,
    onChange: (CustomReaderTheme) -> Unit
) {
    val ratio = BookPaginationEngine.calculateContrastRatio(custom.textHex, custom.paperBgHex)
    val passesAa = ratio >= 4.5f
    val bgSwatches = listOf(
        0xFFFDF8EE to "Cream",
        0xFFFAF2DF to "Warm",
        0xFFEFE4CE to "Parchment",
        0xFF000000 to "Black",
        0xFF181A1F to "Charcoal",
        0xFF0C1814 to "Deep Pine",
        0xFF101626 to "Ink Blue"
    )
    val fgSwatches = listOf(
        0xFF1E1A16 to "Espresso",
        0xFF2B241C to "Sepia Ink",
        0xFF111827 to "Slate",
        0xFFECE6D8 to "Ivory",
        0xFFF1F3FF to "Luminous"
    )
    val headingSwatches = listOf(0xFF0A0A0A, 0xFF7C2D12, 0xFF1E3A8A, 0xFFFFFFFF, 0xFF93C5FD)
    val accentSwatches = listOf(0xFF8C5327, 0xFF2B59C3, 0xFF2F855A, 0xFFD4A853, 0xFF818CF8)
    val highlightSwatches = listOf(0xFFFDE68A, 0xFFBBF7D0, 0xFFBFDBFE, 0xFFFBCFE8, 0xFF312E81)
    val glowSwatches = listOf(0xFF93C5FD, 0xFFA5B4FC, 0xFFFDE68A, 0xFF6EE7B7, 0xFFF9A8D4)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(custom.paperBgHex),
        border = BorderStroke(1.dp, Color(custom.accentHex).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_custom_theme_preview),
                    color = Color(custom.headingHex),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (passesAa) Color(0xFF1E6B43) else Color(0xFF9B2C2C)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f:1 %s", ratio, if (passesAa) "AA Pass" else "Low Contrast"),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(stringResource(R.string.ui_sample_sentence_small_daily_standards_compound_quietly_in),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(custom.textHex),
                    shadow = if (custom.glowIntensity > 0.05f) {
                        androidx.compose.ui.graphics.Shadow(
                            color = Color(custom.glowHex).copy(alpha = 0.65f * custom.glowIntensity),
                            blurRadius = 10f * custom.glowIntensity
                        )
                    } else null
                )
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(custom.highlightHex).copy(alpha = 0.55f)
            ) {
                Text(stringResource(R.string.ui_custom_highlight_preview),
                    color = Color(custom.textHex),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Text(stringResource(R.string.ui_background), color = Color(custom.textHex).copy(alpha = 0.78f), fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bgSwatches.forEach { (hex, _) ->
                    ColorDot(hex, custom.paperBgHex == hex) { onChange(custom.copy(paperBgHex = hex)) }
                }
            }

            Text(stringResource(R.string.ui_text_ink), color = Color(custom.textHex).copy(alpha = 0.78f), fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fgSwatches.forEach { (hex, _) ->
                    ColorDot(hex, custom.textHex == hex) { onChange(custom.copy(textHex = hex)) }
                }
            }

            Text(stringResource(R.string.ui_heading_accent), color = Color(custom.textHex).copy(alpha = 0.78f), fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                headingSwatches.forEach { hex ->
                    ColorDot(hex, custom.headingHex == hex) { onChange(custom.copy(headingHex = hex)) }
                }
                Spacer(Modifier.width(8.dp))
                accentSwatches.take(3).forEach { hex ->
                    ColorDot(hex, custom.accentHex == hex) { onChange(custom.copy(accentHex = hex)) }
                }
            }

            Text(stringResource(R.string.ui_highlight_tint_glow), color = Color(custom.textHex).copy(alpha = 0.78f), fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                highlightSwatches.forEach { hex ->
                    ColorDot(hex, custom.highlightHex == hex) { onChange(custom.copy(highlightHex = hex)) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onChange(CustomReaderTheme()) }) {
                    Text(stringResource(R.string.ui_reset_custom), color = Color(custom.accentHex), fontSize = 12.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ui_glow), color = Color(custom.textHex).copy(alpha = 0.78f), fontSize = 11.sp)
                glowSwatches.forEach { hex ->
                    ColorDot(hex, custom.glowHex == hex) { onChange(custom.copy(glowHex = hex)) }
                }
            }
            Slider(
                value = custom.glowIntensity,
                onValueChange = { v -> onChange(custom.copy(glowIntensity = v.coerceIn(0f, 1f))) },
                valueRange = 0f..1f
            )

            Text("Paper Texture (${(custom.paperTextureIntensity * 100).roundToInt()}%)", color = Color(custom.textHex).copy(alpha = 0.78f), fontSize = 11.sp)
            Slider(
                value = custom.paperTextureIntensity,
                onValueChange = { v -> onChange(custom.copy(paperTextureIntensity = v.coerceIn(0f, 1f))) },
                valueRange = 0f..1f
            )
        }
    }
}

@Composable
private fun ColorDot(argb: Long, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color(0xFF3B82F6) else Color.Gray.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderTocAndNotesSheet(
    sections: List<BookSection>,
    currentSectionId: String,
    bookmarks: List<BookBookmarkEntity>,
    highlights: List<BookHighlightEntity>,
    onSelectSection: (String) -> Unit,
    onSelectBookmark: (BookBookmarkEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onSelectHighlight: (BookHighlightEntity) -> Unit,
    onDeleteHighlight: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(bottom = 20.dp)
        ) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Contents (${sections.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Bookmarks (${bookmarks.size})") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Highlights (${highlights.size})") })
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tabIndex) {
                    0 -> sections.forEach { sec ->
                        val active = sec.id == currentSectionId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSection(sec.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    sec.title,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (active) {
                                    Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.a11y_current), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    1 -> if (bookmarks.isEmpty()) {
                        Text(stringResource(R.string.ui_no_bookmarks_yet_tap_the_bookmark_icon_in_the_reader_bar),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bookmarks.forEach { bm ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectBookmark(bm) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.title.ifBlank { "Saved Bookmark" }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        if (bm.previewSnippet.isNotBlank()) {
                                            Text(
                                                bm.previewSnippet,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.a11y_delete_bookmark), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    else -> if (highlights.isEmpty()) {
                        Text(stringResource(R.string.ui_long_press_any_paragraph_while_reading_to_highlight_add_n),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        highlights.forEach { hl ->
                            val hlColor = HighlightColorOption.fromKey(hl.colorKey)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectHighlight(hl) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(hlColor.dotHex))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (hl.isAnchoredValid) hlColor.label else "${hlColor.label} • Edition updated",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onDeleteHighlight(hl.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.a11y_delete_highlight), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text("\"${hl.selectedText}\"", style = MaterialTheme.typography.bodyMedium)
                                    if (hl.note.isNotBlank()) {
                                        Text("Note: ${hl.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextSelectionActionSheet(
    paragraphText: String,
    initialStartOffset: Int,
    initialEndOffset: Int,
    existingHighlight: BookHighlightEntity?,
    canShareExcerpt: Boolean,
    onSaveHighlight: (startOffset: Int, endOffset: Int, selectedText: String, color: HighlightColorOption, note: String) -> Unit,
    onDeleteHighlight: ((Long) -> Unit)?,
    onCopy: (String) -> Unit,
    onShareExcerpt: (String) -> Unit,
    onApplyLesson: (String) -> Unit,
    onSystemLookup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val words = remember(paragraphText) {
        Regex("\\S+").findAll(paragraphText).map { it.range.first to (it.range.last + 1) }.toList()
    }
    val initialWordStart = remember(words, initialStartOffset) {
        words.indexOfFirst { it.second > initialStartOffset }.coerceAtLeast(0)
    }
    val initialWordEnd = remember(words, initialEndOffset) {
        words.indexOfLast { it.first < initialEndOffset }.let { if (it < initialWordStart) (words.lastIndex).coerceAtLeast(0) else it }
    }

    var startWordIdx by remember { mutableIntStateOf(initialWordStart) }
    var endWordIdx by remember { mutableIntStateOf(initialWordEnd.coerceAtLeast(initialWordStart)) }
    var selectedColor by remember { mutableStateOf(existingHighlight?.let { HighlightColorOption.fromKey(it.colorKey) } ?: HighlightColorOption.YELLOW) }
    var noteText by remember { mutableStateOf(existingHighlight?.note ?: "") }
    var showNoteField by remember { mutableStateOf(existingHighlight?.note?.isNotBlank() == true) }

    val startChar = words.getOrNull(startWordIdx)?.first ?: 0
    val endChar = words.getOrNull(endWordIdx)?.second ?: paragraphText.length
    val selectedExcerpt = paragraphText.substring(
        startChar.coerceIn(0, paragraphText.length),
        endChar.coerceIn(startChar.coerceIn(0, paragraphText.length), paragraphText.length)
    ).trim()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (existingHighlight != null) "Edit Highlight & Note" else "Passage Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(selectedColor.lightFillHex).copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = selectedExcerpt.ifBlank { paragraphText },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (words.size > 2) {
                Text("Adjust selection span (${endWordIdx - startWordIdx + 1} words)", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = startWordIdx > 0,
                        onClick = { startWordIdx = (startWordIdx - 1).coerceAtLeast(0) }
                    ) { Text(stringResource(R.string.ui_start_2)) }
                    TextButton(
                        enabled = startWordIdx < endWordIdx,
                        onClick = { startWordIdx = (startWordIdx + 1).coerceAtMost(endWordIdx) }
                    ) { Text(stringResource(R.string.ui_start_3)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = endWordIdx > startWordIdx,
                        onClick = { endWordIdx = (endWordIdx - 1).coerceAtLeast(startWordIdx) }
                    ) { Text(stringResource(R.string.ui_end_2)) }
                    TextButton(
                        enabled = endWordIdx < words.lastIndex,
                        onClick = { endWordIdx = (endWordIdx + 1).coerceAtMost(words.lastIndex) }
                    ) { Text(stringResource(R.string.ui_end_3)) }
                }
            }

            // 5 Highlight colors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_highlight), style = MaterialTheme.typography.labelMedium)
                HighlightColorOption.entries.forEach { color ->
                    val active = selectedColor == color
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(color.dotHex))
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { selectedColor = color }
                    )
                }
            }

            if (showNoteField) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(stringResource(R.string.ui_personal_note)) },
                    placeholder = { Text(stringResource(R.string.ui_how_does_this_connect_to_your_routine)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Utility action row: Copy, Note, Lookup, Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopy(selectedExcerpt); onDismiss() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_copy), fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showNoteField = !showNoteField },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_note), fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onSystemLookup(selectedExcerpt) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_lookup), fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onApplyLesson(selectedExcerpt) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.ui_apply_this_lesson), fontSize = 12.sp)
                }
                if (canShareExcerpt) {
                    OutlinedButton(
                        onClick = { onShareExcerpt(selectedExcerpt) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ui_share), fontSize = 12.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingHighlight != null && onDeleteHighlight != null) {
                    TextButton(
                        onClick = { onDeleteHighlight(existingHighlight.id); onDismiss() }
                    ) {
                        Text(stringResource(R.string.a11y_remove), color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        onSaveHighlight(startChar, endChar, selectedExcerpt, selectedColor, noteText.trim())
                        onDismiss()
                    }
                ) {
                    Text(if (existingHighlight != null) "Update Highlight" else "Save Highlight")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApplyLessonSheet(
    bookTitle: String,
    lessonKey: String,
    initialType: BookApplyActionType,
    initialTitle: String,
    initialNotes: String,
    initialMinutes: Int,
    initialTargetValue: Double,
    initialUnit: String,
    initialScheduleHint: String,
    existingDuplicate: BookAppliedActionEntity?,
    onConfirm: (
        actionType: BookApplyActionType,
        title: String,
        notes: String,
        minutes: Int,
        targetValue: Double,
        unit: String,
        scheduleLabel: String,
        allowDuplicate: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf(initialTitle) }
    var notes by remember { mutableStateOf(initialNotes) }
    var minutesText by remember { mutableStateOf(initialMinutes.coerceAtLeast(5).toString()) }
    var scheduleHint by remember { mutableStateOf(initialScheduleHint.ifBlank { "Daily" }) }
    var allowDupConfirmed by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.ui_apply_this_lesson), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Turn insight from $bookTitle into an active item in Executing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (existingDuplicate != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Already applied as \"${existingDuplicate.titleSnapshot}\" (${existingDuplicate.actionType}).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.ui_create_another_separate_copy), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = allowDupConfirmed, onCheckedChange = { allowDupConfirmed = it })
                        }
                    }
                }
            }

            Text(stringResource(R.string.ui_create_as), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BookApplyActionType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(t.label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.ui_title)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.ui_lesson_action_notes)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { v -> minutesText = v.filter { it.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.ui_minutes)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = scheduleHint,
                    onValueChange = { scheduleHint = it },
                    label = { Text(stringResource(R.string.ui_schedule_2)) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.a11y_cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = title.isNotBlank() && (existingDuplicate == null || allowDupConfirmed),
                    onClick = {
                        onConfirm(
                            selectedType,
                            title.trim(),
                            notes.trim(),
                            minutesText.toIntOrNull()?.coerceIn(2, 180) ?: initialMinutes,
                            initialTargetValue,
                            initialUnit,
                            scheduleHint.trim(),
                            allowDupConfirmed
                        )
                    }
                ) {
                    Text(
                        when (selectedType) {
                            BookApplyActionType.FOCUS -> "Start Focus Session"
                            else -> "Create ${selectedType.label}"
                        }
                    )
                }
            }
        }
    }
}
