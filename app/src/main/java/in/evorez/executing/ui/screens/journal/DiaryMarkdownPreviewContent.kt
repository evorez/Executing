package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance

internal fun parseDiaryInlineMarkdown(
    text: String,
    accentColor: Color
) = buildAnnotatedString {
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|_[^_]+_|==[^=]+==|`[^`]+`|\[[^\]]+\]\([^)]+\))""")
    var cursor = 0
    for (m in tokenRegex.findAll(text)) {
        if (m.range.first > cursor) {
            append(text.substring(cursor, m.range.first))
        }
        val raw = m.value
        when {
            raw.startsWith("**") && raw.endsWith("**") && raw.length > 4 -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(raw.substring(2, raw.length - 2))
                pop()
            }
            raw.startsWith("_") && raw.endsWith("_") && raw.length > 2 -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append(raw.substring(1, raw.length - 1))
                pop()
            }
            raw.startsWith("==") && raw.endsWith("==") && raw.length > 4 -> {
                pushStyle(SpanStyle(background = accentColor.copy(alpha = 0.24f)))
                append(raw.substring(2, raw.length - 2))
                pop()
            }
            raw.startsWith("`") && raw.endsWith("`") && raw.length > 2 -> {
                pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color.Gray.copy(alpha = 0.16f)))
                append(raw.substring(1, raw.length - 1))
                pop()
            }
            raw.startsWith("[") -> {
                val splitIdx = raw.indexOf("](")
                if (splitIdx > 1) {
                    pushStyle(SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline))
                    append(raw.substring(1, splitIdx))
                    pop()
                } else {
                    append(raw)
                }
            }
            else -> append(raw)
        }
        cursor = m.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

@Composable
internal fun DiaryMarkdownPreviewContent(
    markdown: String,
    appearance: DiaryNotebookAppearance,
    textColor: Color,
    secondaryInk: Color,
    accentColor: Color,
    onToggleChecklistLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = resolveDiaryFontFamily(appearance.fontCategory)
    val lines = remember(markdown) { markdown.split("\n") }
    val numberedRegex = remember { Regex("""^(\d+\.)\s+(.*)$""") }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (markdown.isBlank()) {
            Text(stringResource(R.string.ui_nothing_to_preview_yet),
                color = secondaryInk.copy(alpha = 0.6f),
                fontFamily = fontFamily,
                fontSize = appearance.fontSizeSp.sp
            )
            return@Column
        }
        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trimStart()
            val numMatch = numberedRegex.matchEntire(trimmed)
            when {
                trimmed == "---" || trimmed == "***" -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(1.dp)
                        .background(secondaryInk.copy(alpha = 0.35f))
                )
                trimmed.startsWith("### ") -> Text(
                    text = parseDiaryInlineMarkdown(trimmed.removePrefix("### "), accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = (appearance.fontSizeSp + 2f).sp,
                    fontWeight = FontWeight.Bold
                )
                trimmed.startsWith("## ") -> Text(
                    text = parseDiaryInlineMarkdown(trimmed.removePrefix("## "), accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = (appearance.fontSizeSp + 4f).sp,
                    fontWeight = FontWeight.Bold
                )
                trimmed.startsWith("# ") -> Text(
                    text = parseDiaryInlineMarkdown(trimmed.removePrefix("# "), accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = (appearance.fontSizeSp + 6f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ", ignoreCase = true) -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val label = trimmed.substring(6)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistLine(idx) }
                            .padding(vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = if (checked) "Checked" else "Unchecked",
                            tint = if (checked) accentColor else secondaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = parseDiaryInlineMarkdown(label, accentColor),
                            color = if (checked) secondaryInk else textColor,
                            fontFamily = fontFamily,
                            fontSize = appearance.fontSizeSp.sp,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
                trimmed.startsWith("> ") -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = parseDiaryInlineMarkdown(trimmed.removePrefix("> "), accentColor),
                        color = textColor.copy(alpha = 0.9f),
                        fontFamily = fontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = appearance.fontSizeSp.sp
                    )
                }
                numMatch != null -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(numMatch.groupValues[1], color = accentColor, fontWeight = FontWeight.Bold, fontSize = appearance.fontSizeSp.sp)
                    Text(
                        text = parseDiaryInlineMarkdown(numMatch.groupValues[2], accentColor),
                        color = textColor,
                        fontFamily = fontFamily,
                        fontSize = appearance.fontSizeSp.sp,
                        lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                    )
                }
                trimmed.startsWith("- ") -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("•", color = accentColor, fontWeight = FontWeight.Bold, fontSize = appearance.fontSizeSp.sp)
                    Text(
                        text = parseDiaryInlineMarkdown(trimmed.removePrefix("- "), accentColor),
                        color = textColor,
                        fontFamily = fontFamily,
                        fontSize = appearance.fontSizeSp.sp,
                        lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                    )
                }
                else -> Text(
                    text = parseDiaryInlineMarkdown(rawLine.ifEmpty { " " }, accentColor),
                    color = textColor,
                    fontFamily = fontFamily,
                    fontSize = appearance.fontSizeSp.sp,
                    lineHeight = (appearance.fontSizeSp * appearance.lineSpacingMultiplier).sp
                )
            }
        }
    }
}
