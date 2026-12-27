package `in`.evorez.executing.ui.screens.library

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import `in`.evorez.executing.data.backup.KnowledgeCardData
import `in`.evorez.executing.data.backup.KnowledgeCardKind
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.domain.engine.BookContentAnchor
import `in`.evorez.executing.domain.engine.BookPage
import `in`.evorez.executing.domain.engine.BookPageSlice
import `in`.evorez.executing.domain.engine.BookPaginationEngine
import `in`.evorez.executing.domain.engine.MeasuredTextLayout
import `in`.evorez.executing.domain.engine.PaginationSpec
import `in`.evorez.executing.domain.engine.ActiveReadingSessionTracker
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.theme.ExecutingFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

internal fun PhysicalBookPageContent(
    book: BookContent,
    page: BookPage,
    totalPages: Int,
    isLastPage: Boolean,
    isCompleted: Boolean,
    highlights: List<BookHighlightEntity>,
    activeSelection: ActivePageSelectionState?,
    theme: ResolvedReaderTheme,
    textGlowShadow: Shadow?,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontWeight: FontWeight,
    textAlign: androidx.compose.ui.text.style.TextAlign,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    paragraphSpacingDp: Float,
    horizontalMarginDp: Float,
    onLongPressSliceWord: (BookPageSlice, Int, Int) -> Unit,
    onTapHighlight: (BookPageSlice, BookHighlightEntity) -> Unit,
    onDragSelectionStart: (Int) -> Unit,
    onDragSelectionEnd: (Int) -> Unit,
    onUserInteraction: () -> Unit,
    onMarkCompleted: () -> Unit,
    onOpenKnowledgeCard: () -> Unit,
    onOpenBookDetails: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalMarginDp.dp, vertical = 14.dp)
    ) {
        // Restrained running header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = page.sectionTitle,
                color = theme.textSecondary.copy(alpha = 0.72f),
                fontFamily = ExecutingFonts.InterFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Main paper body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(paragraphSpacingDp.dp)
        ) {
            page.slices.forEach { slice ->
                if (slice.isSectionHeading) {
                    Text(
                        text = slice.text,
                        style = TextStyle(
                            color = theme.headingColor,
                            fontFamily = ExecutingFonts.SourceSerif4Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = (fontSizeSp + 3.5f).sp,
                            lineHeight = ((fontSizeSp + 3.5f) * 1.25f).sp,
                            shadow = textGlowShadow
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                } else {
                    val sec = book.sections.firstOrNull { it.id == slice.sectionId }
                    val fullPara = sec?.paragraphs?.getOrNull(slice.paragraphIndex) ?: slice.text
                    val sliceHighlights = highlights.filter {
                        it.isAnchoredValid &&
                            it.sectionId == slice.sectionId &&
                            it.paragraphIndex == slice.paragraphIndex
                    }
                    SelectableReaderText(
                        text = slice.text,
                        fullParagraphText = fullPara,
                        charStartInParagraph = slice.charStart,
                        sectionId = slice.sectionId,
                        paragraphIndex = slice.paragraphIndex,
                        highlights = sliceHighlights,
                        activeSelection = activeSelection,
                        style = TextStyle(
                            color = theme.textPrimary,
                            fontFamily = fontFamily,
                            fontWeight = fontWeight,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
                            textAlign = textAlign,
                            shadow = textGlowShadow
                        ),
                        theme = theme,
                        onLongPressWord = { startOff, endOff -> onLongPressSliceWord(slice, startOff, endOff) },
                        onTapExistingHighlight = { hl -> onTapHighlight(slice, hl) },
                        onDragStartHandle = onDragSelectionStart,
                        onDragEndHandle = onDragSelectionEnd,
                        onUserInteraction = onUserInteraction
                    )
                }
            }

            if (isLastPage) {
                Spacer(Modifier.height(8.dp))
                EndOfBookActionsFooter(
                    book = book,
                    isCompleted = isCompleted,
                    theme = theme,
                    onToggleComplete = onMarkCompleted,
                    onOpenKnowledgeCard = onOpenKnowledgeCard,
                    onOpenBookDetails = onOpenBookDetails
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Restrained running footer: page number + delicate progress bar
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = book.title,
                    color = theme.textSecondary.copy(alpha = 0.65f),
                    fontFamily = ExecutingFonts.InterFamily,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${page.pageIndex + 1} / ${totalPages.coerceAtLeast(1)}",
                    color = theme.textSecondary,
                    fontFamily = ExecutingFonts.InterFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            LinearProgressIndicator(
                progress = {
                    if (totalPages <= 1) 1f else ((page.pageIndex + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
                },
                color = theme.accent.copy(alpha = 0.78f),
                trackColor = theme.divider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }
    }
}

@Composable
internal fun EndOfBookActionsFooter(
    book: BookContent,
    isCompleted: Boolean,
    theme: ResolvedReaderTheme,
    onToggleComplete: () -> Unit,
    onOpenKnowledgeCard: () -> Unit,
    onOpenBookDetails: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = theme.pageBackside.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isCompleted) "Completed: ${book.title}" else "End of Reading Selection",
                color = theme.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(stringResource(R.string.ui_turn_your_insights_into_action_or_mark_this_book_complete),
                color = theme.textSecondary,
                fontSize = 12.5.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onToggleComplete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCompleted) "Completed ✓" else "Mark Completed", fontSize = 12.sp)
                }
                TextButton(onClick = onOpenKnowledgeCard) {
                    Text(stringResource(R.string.ui_knowledge_card), color = theme.accent, fontSize = 12.sp)
                }
            }
            TextButton(onClick = onOpenBookDetails) {
                Text(stringResource(R.string.ui_open_7_day_plan_applied_actions), color = theme.accent, fontSize = 12.sp)
            }
        }
    }
}
