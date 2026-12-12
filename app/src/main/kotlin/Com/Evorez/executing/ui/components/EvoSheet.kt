package Com.Evorez.executing.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens

/**
 * The one dialog surface in the app: a dark-themed bottom sheet.
 *
 * It keeps the `AlertDialog` parameter names on purpose, so a call site only changes the function
 * it calls. Every action is at least 48dp tall, the sheet keeps clear of the soft keyboard
 * (`imePadding`) and of the navigation bar, and long content can scroll inside the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvoSheetDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    text: @Composable () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") shape: Shape? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.card,
        contentColor = tokens.textPrimary,
        shape = RoundedCornerShape(topStart = EvoTokens.CardRadius, topEnd = EvoTokens.CardRadius),
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = EvoTokens.ScreenPadding)
                .padding(bottom = EvoTokens.Space16),
        ) {
            Box(Modifier.fillMaxWidth()) { title() }
            Spacer(Modifier.height(EvoTokens.Space8))
            Box(Modifier.fillMaxWidth()) { text() }
            Spacer(Modifier.height(EvoTokens.Space16))
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) { dismissButton() }
                Spacer(Modifier.width(EvoTokens.Space4))
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) { confirmButton() }
            }
        }
    }
}

/** A one-line title used by every sheet, so weight and colour never drift per call site. */
@Composable
fun EvoSheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = LocalExecutingTokens.current.textPrimary,
        modifier = modifier,
    )
}

/** A short explanation shown under a sheet title. */
@Composable
fun EvoSheetBody(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalExecutingTokens.current.textSecondary,
        modifier = modifier,
    )
}
