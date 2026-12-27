package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * Compact inline trigger row with live preview tile. Opens [HabitAppearancePickerSheet].
 */
@Composable
fun HabitAppearanceRow(
    habitName: String,
    category: String,
    emoji: String,
    iconKey: String,
    colorKey: String,
    customColorHex: Long?,
    recentEmojis: List<String>,
    recentColorHexes: List<Long>,
    onApply: (emoji: String, iconKey: String, colorKey: String, customColorHex: Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    var showSheet by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ExecutingRadii.md))
            .clickable { showSheet = true },
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surface,
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TaskIconTile(
                iconKey = iconKey,
                category = category,
                habitName = habitName,
                emoji = emoji,
                colorKey = colorKey,
                customColorHex = customColorHex,
                size = 38.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.ui_appearance),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = if (emoji.isNotBlank()) "Emoji · Tap to customize" else "Icon & accent · Tap to customize",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = stringResource(R.string.a11y_customize_appearance),
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showSheet) {
        HabitAppearancePickerSheet(
            habitName = habitName,
            category = category,
            initialEmoji = emoji,
            initialIconKey = iconKey,
            initialColorKey = colorKey,
            initialCustomColorHex = customColorHex,
            recentEmojis = recentEmojis,
            recentColorHexes = recentColorHexes,
            onDismiss = { showSheet = false },
            onSave = { e, i, ck, ch ->
                onApply(e, i, ck, ch)
                showSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitAppearancePickerSheet(
    habitName: String,
    category: String,
    initialEmoji: String,
    initialIconKey: String,
    initialColorKey: String,
    initialCustomColorHex: Long?,
    recentEmojis: List<String>,
    recentColorHexes: List<Long>,
    onDismiss: () -> Unit,
    onSave: (emoji: String, iconKey: String, colorKey: String, customColorHex: Long?) -> Unit
) {
    val colors = ExecutingTheme.colors
    var emoji by remember { mutableStateOf(initialEmoji) }
    var iconKey by remember { mutableStateOf(initialIconKey.ifBlank { "check" }) }
    var colorKey by remember { mutableStateOf(initialColorKey.ifBlank { "ACCENT" }) }
    var customColorHex by remember { mutableStateOf(initialCustomColorHex) }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Color, 1=Emoji, 2=Icon
    var emojiSearch by remember { mutableStateOf("") }
    var selectedEmojiCategory by remember { mutableStateOf("all") }
    var nativeEmojiInput by remember { mutableStateOf("") }

    var showCustomSliders by remember { mutableStateOf(initialCustomColorHex != null) }
    val initialArgb = (initialCustomColorHex ?: 0xFFEF4444L).toInt()
    var rVal by remember { mutableIntStateOf(android.graphics.Color.red(initialArgb)) }
    var gVal by remember { mutableIntStateOf(android.graphics.Color.green(initialArgb)) }
    var bVal by remember { mutableIntStateOf(android.graphics.Color.blue(initialArgb)) }

    val resolvedAccent = remember(colorKey, customColorHex, iconKey, category, colors.isDark, colors.accent, habitName) {
        HabitCustomizationCatalog.resolveHabitColor(
            colorKey = colorKey,
            customColorHex = customColorHex,
            iconKey = iconKey,
            category = category,
            isDark = colors.isDark,
            themeAccent = colors.accent,
            habitName = habitName
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_customize_habit), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                TextButton(
                    onClick = {
                        emoji = ""
                        iconKey = inferHabitIconKey(habitName, category, "")
                        colorKey = "ACCENT"
                        customColorHex = null
                        showCustomSliders = false
                    }
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.a11y_reset), color = colors.textSecondary)
                }
            }

            // Live preview card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(ExecutingRadii.md),
                color = colors.surface,
                border = BorderStroke(ExecutingBorders.hairline, resolvedAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TaskIconTile(
                        iconKey = iconKey,
                        category = category,
                        habitName = habitName,
                        emoji = emoji,
                        colorKey = colorKey,
                        customColorHex = customColorHex,
                        size = 42.dp
                    )
                    Text(
                        text = habitName.ifBlank { "Sample Habit" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                }
            }

            // Mode selector chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Color", "Emoji", "Icon").forEachIndexed { idx, label ->
                    ExecutingPillChip(
                        label = label,
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    // Theme Default + Swatches WITHOUT visible color names
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isDefaultSelected = HabitCustomizationCatalog.isThemeDefault(colorKey, customColorHex)
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (isDefaultSelected) colors.textPrimary else colors.surface,
                            border = BorderStroke(ExecutingBorders.hairline, colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable {
                                    colorKey = "ACCENT"
                                    customColorHex = null
                                    showCustomSliders = false
                                }
                        ) {
                            Text(stringResource(R.string.ui_theme_default),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDefaultSelected) colors.background else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (showCustomSliders) colors.textPrimary else colors.surface,
                            border = BorderStroke(ExecutingBorders.hairline, colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable {
                                    showCustomSliders = !showCustomSliders
                                    if (showCustomSliders && customColorHex == null) {
                                        val argb = Color(rVal / 255f, gVal / 255f, bVal / 255f).toArgb().toLong() and 0xFFFFFFFFL
                                        customColorHex = argb
                                    }
                                }
                        ) {
                            Text(stringResource(R.string.ui_custom),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showCustomSliders) colors.background else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HabitCustomizationCatalog.COLOR_SWATCHES.forEach { swatch ->
                            val selected = customColorHex == null && colorKey.equals(swatch.key, ignoreCase = true)
                            val swatchColor = Color(swatch.argb.toInt())
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) colors.textPrimary else colors.borderSubtle,
                                        shape = CircleShape
                                    )
                                    .clickable(role = Role.RadioButton) {
                                        colorKey = swatch.key
                                        customColorHex = null
                                        showCustomSliders = false
                                    }
                                    .semantics { contentDescription = swatch.accessibilityLabel },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = HabitCustomizationCatalog.readableOnColor(swatchColor),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (recentColorHexes.isNotEmpty()) {
                        Text(stringResource(R.string.ui_recent), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            recentColorHexes.take(6).forEach { hex ->
                                val selected = customColorHex == hex
                                val c = Color(hex.toInt())
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) colors.textPrimary else colors.borderSubtle,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            customColorHex = hex
                                            rVal = android.graphics.Color.red(hex.toInt())
                                            gVal = android.graphics.Color.green(hex.toInt())
                                            bVal = android.graphics.Color.blue(hex.toInt())
                                        }
                                        .semantics { contentDescription = "Recently used custom color" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = HabitCustomizationCatalog.readableOnColor(c),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showCustomSliders) {
                        fun updateRgb(r: Int, g: Int, b: Int) {
                            rVal = r; gVal = g; bVal = b
                            val argb = android.graphics.Color.rgb(r, g, b).toLong() and 0xFFFFFFFFL
                            customColorHex = argb
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Slider(
                                value = rVal.toFloat(),
                                onValueChange = { updateRgb(it.toInt(), gVal, bVal) },
                                valueRange = 0f..255f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFFEF4444), activeTrackColor = Color(0xFFEF4444))
                            )
                            Slider(
                                value = gVal.toFloat(),
                                onValueChange = { updateRgb(rVal, it.toInt(), bVal) },
                                valueRange = 0f..255f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF10B981), activeTrackColor = Color(0xFF10B981))
                            )
                            Slider(
                                value = bVal.toFloat(),
                                onValueChange = { updateRgb(rVal, gVal, it.toInt()) },
                                valueRange = 0f..255f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6))
                            )
                        }
                    }
                }

                1 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = emojiSearch,
                            onValueChange = { emojiSearch = it },
                            label = { Text(stringResource(R.string.ui_search_emoji)) },
                            singleLine = true,
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = nativeEmojiInput,
                            onValueChange = { typed ->
                                nativeEmojiInput = typed
                                val first = HabitCustomizationCatalog.firstGraphemeOrEmpty(typed)
                                if (first.isNotEmpty()) emoji = first
                            },
                            label = { Text(stringResource(R.string.ui_type)) },
                            singleLine = true,
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.width(88.dp)
                        )
                    }

                    if (recentEmojis.isNotEmpty() && emojiSearch.isBlank()) {
                        Text(stringResource(R.string.ui_recent), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentEmojis.forEach { rec ->
                                EmojiChipCell(
                                    emoji = rec,
                                    selected = emoji == rec,
                                    onClick = { emoji = if (emoji == rec) "" else rec }
                                )
                            }
                        }
                    }

                    if (emojiSearch.isBlank()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExecutingPillChip(
                                label = "All",
                                selected = selectedEmojiCategory == "all",
                                onClick = { selectedEmojiCategory = "all" }
                            )
                            HabitCustomizationCatalog.EMOJI_CATEGORIES.forEach { cat ->
                                ExecutingPillChip(
                                    label = cat.title,
                                    selected = selectedEmojiCategory == cat.id,
                                    onClick = { selectedEmojiCategory = cat.id }
                                )
                            }
                        }
                    }

                    val displayedEmojis = remember(emojiSearch, selectedEmojiCategory) {
                        if (emojiSearch.isNotBlank()) {
                            HabitCustomizationCatalog.filterEmojis(emojiSearch)
                        } else if (selectedEmojiCategory == "all") {
                            HabitCustomizationCatalog.EMOJI_CATEGORIES.flatMap { it.emojis.map { p -> p.first } }
                        } else {
                            HabitCustomizationCatalog.EMOJI_CATEGORIES
                                .firstOrNull { it.id == selectedEmojiCategory }
                                ?.emojis?.map { it.first }
                                .orEmpty()
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayedEmojis.forEach { item ->
                            EmojiChipCell(
                                emoji = item,
                                selected = emoji == item,
                                onClick = { emoji = if (emoji == item) "" else item }
                            )
                        }
                    }
                    if (emoji.isNotBlank()) {
                        TextButton(onClick = { emoji = "" }) {
                            Text(stringResource(R.string.ui_use_icon_instead_of_emoji), color = colors.textSecondary)
                        }
                    }
                }

                2 -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HabitCustomizationCatalog.ICON_OPTIONS.forEach { opt ->
                            val selected = emoji.isBlank() && iconKey.equals(opt.key, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.md),
                                color = if (selected) resolvedAccent.copy(alpha = 0.18f) else colors.surface,
                                border = BorderStroke(
                                    if (selected) ExecutingBorders.standard else ExecutingBorders.hairline,
                                    if (selected) resolvedAccent else colors.borderSubtle
                                ),
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(ExecutingRadii.md))
                                    .clickable {
                                        iconKey = opt.key
                                        emoji = ""
                                    }
                                    .semantics { contentDescription = opt.label }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(id = fluentHabitIconRes(opt.key)),
                                        contentDescription = opt.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(emoji, iconKey, colorKey, customColorHex) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text(stringResource(R.string.ui_apply_appearance))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun EmojiChipCell(
    emoji: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.sm),
        color = if (selected) colors.accentSoft else colors.surface,
        border = BorderStroke(
            if (selected) ExecutingBorders.standard else ExecutingBorders.hairline,
            if (selected) colors.accent else colors.borderSubtle
        ),
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(ExecutingRadii.sm))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Emoji $emoji" }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = emoji, fontSize = 20.sp)
        }
    }
}
