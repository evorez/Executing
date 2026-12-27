package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.engine.DiaryPaginationEngine
import `in`.evorez.executing.domain.model.CustomReaderTheme
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiaryOpeningAnimation
import `in`.evorez.executing.domain.model.DiaryReadingMode
import `in`.evorez.executing.domain.model.DiaryTemplateCatalog
import `in`.evorez.executing.domain.model.DiaryTextAlignment
import `in`.evorez.executing.domain.model.DiaryWeatherOption
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReaderPageAnimation
import `in`.evorez.executing.platform.journal.DiaryExportEngine
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.platform.journal.DiaryPdfThemeMode
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.findHostActivity
import `in`.evorez.executing.ui.screens.library.BookPageCurlCanvas
import `in`.evorez.executing.ui.screens.library.BookReaderThemeResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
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
