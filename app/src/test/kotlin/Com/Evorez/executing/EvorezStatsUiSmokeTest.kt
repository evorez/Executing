package Com.Evorez.executing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import Com.Evorez.executing.ui.screens.SettingsPanel
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EvorezStatsUiSmokeTest {
    @Test
    fun statsScreensComposeAt360DpAnd130PercentText() {
        val (container, stored) = EvorezSmokeHarness.seed()
        EvorezSmokeHarness.draw("Insights week", EvorezSmokeHarness.root(container, stored, tab = 3))
        EvorezSmokeHarness.draw(
            "Insights month",
            EvorezSmokeHarness.root(container, stored, tab = 3, statsPeriod = 1),
        )
        EvorezSmokeHarness.draw(
            "Insights year",
            EvorezSmokeHarness.root(container, stored, tab = 3, statsPeriod = 2),
        )
        EvorezSmokeHarness.draw("Settings") {
            SettingsPanel(
                settings = stored,
                container = container,
                onExport = {},
                onImport = {},
                onRequestNotificationPermission = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}
