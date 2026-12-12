package Com.Evorez.executing.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import Com.Evorez.executing.ui.theme.LocalLedgerPalette
import kotlinx.coroutines.delay

/** Lightweight, offline tooltip used by axis emoji and ellipsized habit titles. */
@Composable
fun InfoTooltip(
    text: String,
    modifier: Modifier = Modifier,
    showOnTap: Boolean = false,
    showOnLongPress: Boolean = false,
    onTap: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalLedgerPalette.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(2_500L)
            visible = false
        }
    }
    Box(modifier) {
        Box(
            Modifier.pointerInput(text, showOnTap, showOnLongPress, onTap) {
                detectTapGestures(
                    onTap = {
                        if (showOnTap) visible = true
                        onTap?.invoke()
                    },
                    onLongPress = {
                        if (showOnLongPress) visible = true
                    },
                )
            },
        ) { content() }
        if (visible) {
            Popup(
                alignment = androidx.compose.ui.Alignment.TopCenter,
                offset = IntOffset(0, -96),
                onDismissRequest = { visible = false },
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.ink,
                    contentColor = palette.surface,
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = text,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp).widthIn(max = 280.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
