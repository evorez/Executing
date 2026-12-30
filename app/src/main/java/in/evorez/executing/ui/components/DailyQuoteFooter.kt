package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.domain.engine.DailyQuoteCatalog
import `in`.evorez.executing.domain.engine.DailyQuoteEngine
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import java.time.LocalDate

@Composable
fun DailyQuoteFooter(
    modifier: Modifier = Modifier,
    today: LocalDate = rememberCurrentLocalDate()
) {
    val settings = LocalAppSettings.current
    if (!settings.showDailyQuotes) return

    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val actions = LocalPhase4Actions.current
    var showSavedSheet by remember { mutableStateOf(false) }

    val quote = remember(today, settings.dailyQuoteRefreshOffset, settings.dailyQuoteRefreshDateIso) {
        DailyQuoteEngine.quoteForDate(
            date = today,
            refreshOffset = settings.dailyQuoteRefreshOffset,
            refreshDateIso = settings.dailyQuoteRefreshDateIso
        )
    }
    val isFavorite = DailyQuoteCatalog.isFavorite(quote, settings.favoriteQuoteIds)
    val savedCount = remember(settings.favoriteQuoteIds) {
        DailyQuoteCatalog.resolveFavoriteQuotes(settings.favoriteQuoteIds).size
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surface.copy(alpha = 0.72f),
        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = "“${quote.text}”",
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = quote.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    if (savedCount > 0) {
                        Text(
                            text = stringResource(R.string.ui_saved_count, savedCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    showSavedSheet = true
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            actions?.toggleFavoriteQuote?.invoke(quote.id.toString())
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.a11y_favorite_quote),
                            tint = if (isFavorite) colors.accent else colors.textTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.ui_daily_quote_title), quote.text))
                            Toast.makeText(context, context.getString(R.string.ui_quote_copied), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.a11y_copy_quote),
                            tint = colors.textTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            AppLockManager.suppressNextRelockForSystemActivity()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "“${quote.text}” — EXECUTING")
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share Quote"))
                            }.onFailure {
                                AppLockManager.clearSuppressRelock()
                            }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.a11y_share_quote),
                            tint = colors.textTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            actions?.refreshDailyQuote?.invoke()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.a11y_next_quote),
                            tint = colors.textTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            actions?.hideDailyQuotes?.invoke()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = stringResource(R.string.a11y_hide_daily_quotes),
                            tint = colors.textTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }

    if (showSavedSheet) {
        SavedQuotesSheet(
            favoriteQuoteIds = settings.favoriteQuoteIds,
            onRemoveFavorite = { quoteId ->
                actions?.toggleFavoriteQuote?.invoke(quoteId.toString())
            },
            onDismiss = { showSavedSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedQuotesSheet(
    favoriteQuoteIds: Set<Int>,
    onRemoveFavorite: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current

    val savedQuotes = remember(favoriteQuoteIds) {
        DailyQuoteCatalog.resolveFavoriteQuotes(favoriteQuoteIds)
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bookmarks,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Saved Quotes (${savedQuotes.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }

            if (savedQuotes.isEmpty()) {
                Text(stringResource(R.string.ui_no_saved_quotes_yet_tap_the_heart_icon_on_any_daily_quote),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(savedQuotes, key = { it.id }) { q ->
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.md),
                            color = colors.surface,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "“${q.text}”",
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = colors.textPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = q.category.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = {
                                                haptics.buttonPress()
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.ui_saved_quote_title), q.text))
                                                Toast.makeText(context, context.getString(R.string.ui_quote_copied), Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = stringResource(R.string.a11y_copy_saved_quote),
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.buttonPress()
                                                onRemoveFavorite(q.id)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.a11y_remove_saved_quote),
                                                tint = colors.danger,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
