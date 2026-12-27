package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.domain.model.DiaryFontCategory
import `in`.evorez.executing.domain.model.DiaryInkOption
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiaryOpeningAnimation
import `in`.evorez.executing.domain.model.DiaryPaperMaterial
import `in`.evorez.executing.domain.model.DiaryPaperPattern
import `in`.evorez.executing.domain.model.DiaryReadingMode
import `in`.evorez.executing.domain.model.DiaryTextAlignment
import `in`.evorez.executing.domain.model.recommendedDefaultInkForPaper
import kotlin.math.pow

fun compositeArgbOver(fgArgb: Long, bgArgb: Long, extraOpacity: Float = 1f): Long {
    val fgAlpha = (((fgArgb ushr 24) and 0xFF) / 255.0) * extraOpacity.coerceIn(0f, 1f)
    val fgR = ((fgArgb shr 16) and 0xFF).toDouble()
    val fgG = ((fgArgb shr 8) and 0xFF).toDouble()
    val fgB = (fgArgb and 0xFF).toDouble()
    val bgR = ((bgArgb shr 16) and 0xFF).toDouble()
    val bgG = ((bgArgb shr 8) and 0xFF).toDouble()
    val bgB = (bgArgb and 0xFF).toDouble()
    val outR = (fgR * fgAlpha + bgR * (1.0 - fgAlpha)).toInt().coerceIn(0, 255)
    val outG = (fgG * fgAlpha + bgG * (1.0 - fgAlpha)).toInt().coerceIn(0, 255)
    val outB = (fgB * fgAlpha + bgB * (1.0 - fgAlpha)).toInt().coerceIn(0, 255)
    return 0xFF000000L or (outR.toLong() shl 16) or (outG.toLong() shl 8) or outB.toLong()
}

fun requiredWcagContrastRatio(fontSizeSp: Float, textWeight: Int): Double {
    val isLargeText = fontSizeSp >= 24f || (fontSizeSp >= 18f && textWeight >= 700)
    return if (isLargeText) 3.0 else 4.5
}

fun computeWcagContrastRatio(fgArgb: Long, bgArgb: Long, penOpacity: Float = 1f): Double {
    fun relLum(argb: Long): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ch(((argb shr 16) and 0xFF).toInt())
        val g = ch(((argb shr 8) and 0xFF).toInt())
        val b = ch((argb and 0xFF).toInt())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
    val compositedFg = compositeArgbOver(fgArgb, bgArgb, penOpacity)
    val l1 = relLum(compositedFg)
    val l2 = relLum(bgArgb)
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

fun parseHexColorInput(raw: String): Long? {
    val clean = raw.trim().removePrefix("#").uppercase()
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    return if (clean.length == 6) (0xFF000000L or parsed) else parsed
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryTypographyStudioSheet(
    initialAppearance: DiaryNotebookAppearance,
    onDismiss: () -> Unit,
    onApply: (DiaryNotebookAppearance) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var appState by remember { mutableStateOf(initialAppearance) }
    var customPaperHexText by remember {
        mutableStateOf(String.format("%06X", initialAppearance.customPaperHex and 0xFFFFFF))
    }
    var customLineHexText by remember {
        mutableStateOf(String.format("%06X", initialAppearance.customLineHex and 0xFFFFFF))
    }
    var customInkHexText by remember {
        mutableStateOf(String.format("%06X", initialAppearance.inkColorHex and 0xFFFFFF))
    }
    var previewLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val effectivePaperHex = appState.effectivePaperHex()
    val requiredContrast = remember(appState.fontSizeSp, appState.textWeight) {
        requiredWcagContrastRatio(appState.fontSizeSp, appState.textWeight)
    }
    val contrastRatio = remember(appState.inkColorHex, effectivePaperHex, appState.penOpacity) {
        computeWcagContrastRatio(appState.inkColorHex, effectivePaperHex, appState.penOpacity)
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDismiss,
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
                Text(stringResource(R.string.ui_aa_paper_ink_typography),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close))
                }
            }

            // Live Stationery Preview
            DiaryPaperSurface(
                appearance = appState,
                textLayoutResult = previewLayout,
                textVerticalPaddingPx = 28f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = "The quiet minutes before sleep reveal what truly mattered today.\nलिखना मन को शांत करता है।",
                    color = Color(appState.inkColorHex).copy(alpha = appState.penOpacity),
                    style = TextStyle(
                        fontFamily = resolveDiaryFontFamily(appState.fontCategory),
                        fontSize = appState.fontSizeSp.sp,
                        fontWeight = FontWeight(appState.textWeight),
                        lineHeight = (appState.fontSizeSp * appState.lineSpacingMultiplier).sp,
                        letterSpacing = appState.letterSpacingEm.sp
                    ),
                    onTextLayout = { previewLayout = it },
                    modifier = Modifier.padding(horizontal = appState.horizontalMarginDp.dp, vertical = 14.dp)
                )
            }

            // Contrast Guard Warning (WCAG 4.5:1 normal / 3.0:1 large text, composited ink over paper)
            if (contrastRatio < requiredContrast) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Low Ink Contrast (${String.format("%.1f:1", contrastRatio)} • Target ${String.format("%.1f:1", requiredContrast)})",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 13.sp
                            )
                            Text(stringResource(R.string.ui_text_may_be_hard_to_read_on_this_paper),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 11.sp
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val autoInk = recommendedDefaultInkForPaper(effectivePaperHex)
                                appState = appState.copy(inkColorHex = autoInk, penOpacity = 1f, hasExplicitCustomInk = false)
                                customInkHexText = String.format("%06X", autoInk and 0xFFFFFF)
                            }
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ui_fix), fontSize = 12.sp)
                        }
                    }
                }
            }

            // Paper Material & Color
            Text(stringResource(R.string.ui_paper_material_color), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiaryPaperMaterial.entries.forEach { mat ->
                    val selected = appState.paperMaterial == mat
                    Surface(
                        color = Color(mat.paperHex),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                val nextPaperHex = if (mat == DiaryPaperMaterial.CUSTOM_HEX) appState.customPaperHex else mat.paperHex
                                val nextInk = if (!appState.hasExplicitCustomInk) {
                                    recommendedDefaultInkForPaper(nextPaperHex)
                                } else {
                                    appState.inkColorHex
                                }
                                appState = appState.copy(
                                    paperMaterial = mat,
                                    paperTextureIntensity = mat.defaultTextureIntensity,
                                    inkColorHex = nextInk
                                )
                            }
                    ) {
                        Text(
                            text = mat.label,
                            color = if (mat.isDark) Color.White else Color(0xFF1F2024),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (appState.paperMaterial == DiaryPaperMaterial.CUSTOM_HEX) {
                OutlinedTextField(
                    value = customPaperHexText,
                    onValueChange = { raw ->
                        customPaperHexText = raw.take(8)
                        parseHexColorInput(raw)?.let { hex ->
                            appState = appState.copy(customPaperHex = hex)
                        }
                    },
                    label = { Text(stringResource(R.string.ui_custom_paper_hex_e_g_faf3e3)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Paper Pattern
            Text(stringResource(R.string.ui_paper_ruling_pattern), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DiaryPaperPattern.entries.forEach { pat ->
                    FilterChip(
                        selected = appState.paperPattern == pat,
                        onClick = { appState = appState.copy(paperPattern = pat) },
                        label = { Text(pat.label, fontSize = 12.sp) }
                    )
                }
            }

            // Ink Palette
            Text(stringResource(R.string.ui_ink_color), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiaryInkOption.entries.forEach { ink ->
                    val selected = appState.inkColorHex == ink.hex
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(ink.hex))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable {
                                appState = appState.copy(inkColorHex = ink.hex, hasExplicitCustomInk = true)
                                customInkHexText = String.format("%06X", ink.hex and 0xFFFFFF)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = ink.label,
                                tint = if (ink == DiaryInkOption.WHITE) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = customInkHexText,
                onValueChange = { raw ->
                    customInkHexText = raw.take(8)
                    parseHexColorInput(raw)?.let { hex ->
                        appState = appState.copy(inkColorHex = hex, hasExplicitCustomInk = true)
                    }
                },
                label = { Text(stringResource(R.string.ui_custom_ink_hex)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Font Category
            Text(stringResource(R.string.ui_typeface), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DiaryFontCategory.entries.forEach { fc ->
                    FilterChip(
                        selected = appState.fontCategory == fc,
                        onClick = { appState = appState.copy(fontCategory = fc) },
                        label = {
                            Text(
                                fc.label,
                                fontFamily = resolveDiaryFontFamily(fc),
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }

            // Typography & Paper Sliders
            Text(stringResource(R.string.ui_text_weight), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(300 to "Light", 400 to "Regular", 500 to "Medium", 700 to "Bold").forEach { (wt, label) ->
                    FilterChip(
                        selected = appState.textWeight == wt,
                        onClick = { appState = appState.copy(textWeight = wt) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            Text("Text Size: ${appState.fontSizeSp.toInt()}sp", fontSize = 13.sp)
            Slider(
                value = appState.fontSizeSp,
                onValueChange = { appState = appState.copy(fontSizeSp = it) },
                valueRange = 13f..26f
            )

            Text("Line Spacing: ${String.format("%.2fx", appState.lineSpacingMultiplier)}", fontSize = 13.sp)
            Slider(
                value = appState.lineSpacingMultiplier,
                onValueChange = { appState = appState.copy(lineSpacingMultiplier = it) },
                valueRange = 1.2f..2.1f
            )

            Text("Letter Spacing: ${String.format("%.2f", appState.letterSpacingEm)}", fontSize = 13.sp)
            Slider(
                value = appState.letterSpacingEm,
                onValueChange = { appState = appState.copy(letterSpacingEm = it) },
                valueRange = -0.02f..0.12f
            )

            Text("Paragraph Spacing: ${appState.paragraphSpacingDp.toInt()}dp", fontSize = 13.sp)
            Slider(
                value = appState.paragraphSpacingDp,
                onValueChange = { appState = appState.copy(paragraphSpacingDp = it) },
                valueRange = 0f..24f
            )

            Text("First-Line Indent: ${appState.firstLineIndentDp.toInt()}dp", fontSize = 13.sp)
            Slider(
                value = appState.firstLineIndentDp,
                onValueChange = { appState = appState.copy(firstLineIndentDp = it) },
                valueRange = 0f..32f
            )

            Text("Line Opacity: ${(appState.lineOpacity * 100).toInt()}%", fontSize = 13.sp)
            Slider(
                value = appState.lineOpacity,
                onValueChange = { appState = appState.copy(lineOpacity = it) },
                valueRange = 0.15f..1.0f
            )

            Text("Pen Ink Opacity: ${(appState.penOpacity * 100).toInt()}%", fontSize = 13.sp)
            Slider(
                value = appState.penOpacity,
                onValueChange = { appState = appState.copy(penOpacity = it) },
                valueRange = 0.65f..1.0f
            )

            Text("Side Margins: ${appState.horizontalMarginDp.toInt()}dp", fontSize = 13.sp)
            Slider(
                value = appState.horizontalMarginDp,
                onValueChange = { appState = appState.copy(horizontalMarginDp = it) },
                valueRange = 12f..44f
            )

            Text("Paper Texture: ${(appState.paperTextureIntensity * 100).toInt()}%", fontSize = 13.sp)
            Slider(
                value = appState.paperTextureIntensity,
                onValueChange = { appState = appState.copy(paperTextureIntensity = it) },
                valueRange = 0f..0.8f
            )

            Text("Spine Shadow: ${(appState.spineShadowIntensity * 100).toInt()}%", fontSize = 13.sp)
            Slider(
                value = appState.spineShadowIntensity,
                onValueChange = { appState = appState.copy(spineShadowIntensity = it) },
                valueRange = 0f..0.8f
            )

            // Alignment & Reading Mode & Opening Animation
            Text(stringResource(R.string.ui_text_alignment), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DiaryTextAlignment.entries.forEach { al ->
                    FilterChip(
                        selected = appState.textAlignment == al,
                        onClick = { appState = appState.copy(textAlignment = al) },
                        label = { Text(al.label) }
                    )
                }
            }

            Text(stringResource(R.string.ui_reading_mode), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DiaryReadingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = appState.readingMode == mode,
                        onClick = { appState = appState.copy(readingMode = mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text(stringResource(R.string.ui_notebook_opening_transition), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DiaryOpeningAnimation.entries.forEach { anim ->
                    FilterChip(
                        selected = appState.openingAnimation == anim,
                        onClick = { appState = appState.copy(openingAnimation = anim) },
                        label = { Text(anim.label, fontSize = 11.sp) }
                    )
                }
            }

            // Custom Line Color & Visual Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_custom_line_color), fontSize = 13.sp)
                Switch(
                    checked = appState.useCustomLineColor,
                    onCheckedChange = { appState = appState.copy(useCustomLineColor = it) }
                )
            }
            if (appState.useCustomLineColor) {
                OutlinedTextField(
                    value = customLineHexText,
                    onValueChange = { raw ->
                        customLineHexText = raw.take(8)
                        parseHexColorInput(raw)?.let { hex ->
                            appState = appState.copy(customLineHex = hex)
                        }
                    },
                    label = { Text(stringResource(R.string.ui_line_color_hex)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_left_margin_rule), fontSize = 13.sp)
                Switch(
                    checked = appState.showLeftMarginLine,
                    onCheckedChange = { appState = appState.copy(showLeftMarginLine = it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_decorative_page_border), fontSize = 13.sp)
                Switch(
                    checked = appState.showDecorativeBorder,
                    onCheckedChange = { appState = appState.copy(showDecorativeBorder = it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_show_page_numbers), fontSize = 13.sp)
                Switch(
                    checked = appState.showPageNumbers,
                    onCheckedChange = { appState = appState.copy(showPageNumbers = it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_subtle_ink_glow_on_dark_paper), fontSize = 13.sp)
                Switch(
                    checked = appState.subtleGlowOnDarkPaper,
                    onCheckedChange = { appState = appState.copy(subtleGlowOnDarkPaper = it) }
                )
            }

            Button(
                onClick = { onApply(appState) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.ui_apply_stationery_style))
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
