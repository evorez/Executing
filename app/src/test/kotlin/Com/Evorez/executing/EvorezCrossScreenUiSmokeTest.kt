package Com.Evorez.executing

import Com.Evorez.executing.ui.screens.IconDiagnosticsScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EvorezCrossScreenUiSmokeTest {
    @Test
    fun everyPrimarySurfaceComposesAt360DpAnd130PercentText() {
        val (container, stored) = EvorezSmokeHarness.seed()
        EvorezSmokeHarness.draw("Home", EvorezSmokeHarness.root(container, stored, tab = 0))
        EvorezSmokeHarness.draw("Habits", EvorezSmokeHarness.root(container, stored, tab = 1))
        EvorezSmokeHarness.draw("Planner", EvorezSmokeHarness.root(container, stored, tab = 2))
        EvorezSmokeHarness.draw("Insights week", EvorezSmokeHarness.root(container, stored, tab = 3))
        EvorezSmokeHarness.draw(
            "Insights month",
            EvorezSmokeHarness.root(container, stored, tab = 3, statsPeriod = 1),
        )
        EvorezSmokeHarness.draw(
            "Insights year",
            EvorezSmokeHarness.root(container, stored, tab = 3, statsPeriod = 2),
        )
        EvorezSmokeHarness.draw(
            "Calendar",
            EvorezSmokeHarness.root(container, stored, tab = 1, calendarOpen = true),
        )
        EvorezSmokeHarness.draw(
            "Customize",
            EvorezSmokeHarness.root(container, stored, tab = 0, customizeOpen = true),
        )
        EvorezSmokeHarness.draw("Icon diagnostics") {
            IconDiagnosticsScreen(onBack = {})
        }
    }
}
