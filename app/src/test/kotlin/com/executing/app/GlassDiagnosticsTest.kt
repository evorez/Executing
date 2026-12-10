package com.executing.app

import com.executing.app.core.GlassQuality
import com.executing.app.ui.glass.FrameTimeSummary
import com.executing.app.ui.glass.GlassEngineMode
import com.executing.app.ui.glass.formatFrameMillis
import com.executing.app.ui.glass.resolveGlassEngineStatus
import com.executing.app.ui.glass.summarizeFrameTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassDiagnosticsTest {
    @Test
    fun reportsFullOnlyWhenTheRealLensIsActive() {
        val full = resolveGlassEngineStatus(
            requestedQuality = GlassQuality.FULL,
            effectiveQuality = GlassQuality.FULL,
            sdkInt = 34,
            hardwareAccelerated = true,
            batterySaver = false,
            lensEnabled = true,
        )
        assertEquals(GlassEngineMode.FULL, full.mode)

        val p1 = resolveGlassEngineStatus(
            requestedQuality = GlassQuality.FULL,
            effectiveQuality = GlassQuality.FULL,
            sdkInt = 34,
            hardwareAccelerated = true,
            batterySaver = false,
            lensEnabled = false,
        )
        assertEquals(GlassEngineMode.BLUR, p1.mode)
        assertTrue(p1.reason.contains("P1"))
    }

    @Test
    fun reportsBlurOnAndroid12AndHonestFallbackBeforeIt() {
        val android12 = resolveGlassEngineStatus(
            requestedQuality = GlassQuality.AUTO,
            effectiveQuality = GlassQuality.FULL,
            sdkInt = 31,
            hardwareAccelerated = true,
            batterySaver = false,
            lensEnabled = true,
        )
        assertEquals(GlassEngineMode.BLUR, android12.mode)

        val old = resolveGlassEngineStatus(
            requestedQuality = GlassQuality.AUTO,
            effectiveQuality = GlassQuality.FULL,
            sdkInt = 30,
            hardwareAccelerated = true,
            batterySaver = false,
            lensEnabled = false,
        )
        assertEquals(GlassEngineMode.SOLID, old.mode)
        assertTrue(old.reason.contains("API 30"))
    }

    @Test
    fun automaticLiteAndBatteryStateAreNotMisreportedAsRealGlass() {
        val lite = resolveGlassEngineStatus(
            requestedQuality = GlassQuality.AUTO,
            effectiveQuality = GlassQuality.LITE,
            sdkInt = 34,
            hardwareAccelerated = true,
            batterySaver = true,
            lensEnabled = true,
        )
        assertEquals(GlassEngineMode.SOLID, lite.mode)
        assertTrue(lite.reason.contains("Auto resolved to Lite"))
        assertTrue(lite.reason.contains("Battery saver"))

        val software = resolveGlassEngineStatus(
            requestedQuality = GlassQuality.FULL,
            effectiveQuality = GlassQuality.FULL,
            sdkInt = 34,
            hardwareAccelerated = false,
            batterySaver = false,
            lensEnabled = false,
        )
        assertEquals(GlassEngineMode.SOLID, software.mode)
        assertTrue(software.reason.contains("Software"))
    }

    @Test
    fun framePercentilesUseSortedFrameIntervals() {
        val intervals = listOf(8_000_000L, 32_000_000L, 16_000_000L, 24_000_000L)
        val summary = summarizeFrameTimes(intervals)
        assertEquals(FrameTimeSummary(count = 4, p50Millis = 16f, p95Millis = 32f), summary)
        assertEquals("16.0 ms", formatFrameMillis(summary.p50Millis))
        assertEquals(FrameTimeSummary(0, 0f, 0f), summarizeFrameTimes(emptyList()))
    }
}