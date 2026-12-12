package Com.Evorez.executing

import androidx.compose.runtime.mutableStateOf
import Com.Evorez.executing.ui.components.LoadState
import Com.Evorez.executing.ui.components.readyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LoadStateTest {
    @Test
    fun loadingIsDistinguishedFromAReadyValue() {
        val state = mutableStateOf<LoadState<String>>(LoadState.Loading)
        assertNull(state.readyState())

        state.value = LoadState.Ready("ledger")
        assertEquals("ledger", state.readyState()?.value)
    }

    @Test
    fun nullablePayloadStillCountsAsARealEmission() {
        val state = mutableStateOf<LoadState<String?>>(LoadState.Loading)
        assertNull(state.readyState())

        state.value = LoadState.Ready(null)
        assertNotNull(state.readyState())
        assertNull(state.readyState()?.value)
    }
}
