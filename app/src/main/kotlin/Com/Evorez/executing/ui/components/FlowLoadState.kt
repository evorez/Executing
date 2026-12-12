package Com.Evorez.executing.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.ui.theme.LocalLedgerPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<out T>(val value: T) : LoadState<T>
}

/** Read the wrapper first; casting the State object itself silently leaves screens stuck loading. */
fun <T> State<LoadState<T>>.readyState(): LoadState.Ready<T>? =
    value as? LoadState.Ready<T>

/** A Flow state whose initial value is LOADING, never an empty domain collection. */
@Composable
fun <T> Flow<T>.collectAsLoadState(): State<LoadState<T>> {
    // Keep the last real emission if a Room/DataStore Flow instance is recreated during
    // recomposition. Resetting to Loading on every new Flow object causes an empty flash.
    val state = remember { mutableStateOf<LoadState<T>>(LoadState.Loading) }
    LaunchedEffect(this) {
        collect { value -> state.value = LoadState.Ready(value) }
    }
    return state
}

/** Deliberately blank: loading is not an empty-state message and has no spinner. */
@Composable
fun BlankLoadingCard(modifier: Modifier = Modifier) {
    val palette = LocalLedgerPalette.current
    Card(
        modifier = modifier.fillMaxWidth().height(180.dp).evoGeometry("loading-card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Spacer(Modifier.fillMaxWidth())
    }
}
