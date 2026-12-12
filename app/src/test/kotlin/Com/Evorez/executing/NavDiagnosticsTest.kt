package Com.Evorez.executing

import Com.Evorez.executing.core.NavQuality
import Com.Evorez.executing.core.NavStyle
import Com.Evorez.executing.ui.screens.effectiveNavQuality
import Com.Evorez.executing.ui.screens.navFallbackReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The diagnostics overlay is only useful if every branch names a real condition. This pins the
 * mapping so a device screenshot can be read without guessing.
 */
class NavDiagnosticsTest {

    @Test
    fun aWorkingGlassBarReportsNoFallback() {
        assertEquals(
            "none",
            navFallbackReason(
                material = NavStyle.LIQUID_GLASS,
                samplingEnabled = true,
                layerAvailable = true,
                hardwareAccelerated = true,
                sdkInt = 34,
            ),
        )
    }

    @Test
    fun everyUnsupportedConditionNamesItself() {
        assertEquals(
            "platform: RenderEffect needs Android 12 / API 31 (running API 30)",
            navFallbackReason(NavStyle.LIQUID_GLASS, true, true, true, sdkInt = 30),
        )
        assertEquals(
            "canvas: software rendering cannot draw a GraphicsLayer",
            navFallbackReason(NavStyle.LIQUID_GLASS, true, true, false, 34),
        )
        assertEquals(
            "backdrop: no page band was recorded for the glass",
            navFallbackReason(NavStyle.LIQUID_GLASS, true, false, true, 34),
        )
        assertEquals(
            "quality: sampling is off (Low, or Adaptive on a low-RAM device)",
            navFallbackReason(NavStyle.LIQUID_GLASS, false, true, true, 34),
        )
    }

    @Test
    fun solidMaterialsExplainThatTheySampleNothingByDesign() {
        assertEquals(
            "material: Classic draws an opaque bar by design (no sampling)",
            navFallbackReason(NavStyle.CLASSIC, true, true, true, 34),
        )
        assertEquals(
            "material: Minimal Floating samples nothing by design",
            navFallbackReason(NavStyle.MINIMAL, true, true, true, 34),
        )
    }

    @Test
    fun theMaterialDecisionWinsOverPlatformLimits() {
        // A Classic bar is not "broken glass"; it is Classic. The reason must say so even on an
        // old, software-rendered device, otherwise the overlay sends you chasing the wrong bug.
        assertEquals(
            "material: Classic draws an opaque bar by design (no sampling)",
            navFallbackReason(NavStyle.CLASSIC, false, false, false, sdkInt = 26),
        )
    }

    @Test
    fun adaptiveQualityDowngradesItselfOnLowRamDevices() {
        assertEquals(NavQuality.LOW, effectiveNavQuality(NavQuality.AUTO, lowRamDevice = true))
        assertEquals(NavQuality.HIGH, effectiveNavQuality(NavQuality.AUTO, lowRamDevice = false))
        assertEquals(NavQuality.HIGH, effectiveNavQuality(NavQuality.HIGH, lowRamDevice = true))
        assertEquals(NavQuality.LOW, effectiveNavQuality(NavQuality.LOW, lowRamDevice = false))
        assertTrue(NavStyle.choices.contains(NavStyle.LIQUID_GLASS))
    }
}
