package com.executing.app

import android.view.View
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private object GlassSmokeHarness {
    fun launch(visual: UiSettings) {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        val container: AppContainer = app.container
        runBlocking {
            container.settings.setOnboardingDone(true)
            container.uiSettings.restore(visual)
            // Warm both DataStore reads so the assertion reaches the ledger, not loading.
            container.settings.current()
            container.uiSettings.current()
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            repeat(12) {
                shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(20)
            }
            repeat(8) { shadowOf(android.os.Looper.getMainLooper()).idle() }
            val content = controller.get().findViewById<View>(android.R.id.content)
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            val bitmap = android.graphics.Bitmap.createBitmap(
                content.width.coerceAtLeast(1),
                content.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            // Exercise the complete draw path, including software-safe glass fallbacks.
            content.draw(android.graphics.Canvas(bitmap))
            val backgroundPixel = bitmap.getPixel(2, 2)
            if (visual.theme == UiTheme.LIGHT) {
                assertTrue(android.graphics.Color.red(backgroundPixel) > 200)
                assertTrue(android.graphics.Color.green(backgroundPixel) > 200)
            } else {
                assertTrue(android.graphics.Color.red(backgroundPixel) < 80)
            }
        } finally {
            controller.pause().stop().destroy()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassUiSmokeTest {
    @Test
    fun darkGlassRootComposesWithContentAndFloatingLayers() {
        GlassSmokeHarness.launch(
            UiSettings(theme = UiTheme.AMOLED, glassQuality = GlassQuality.FULL),
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassLightUiSmokeTest {
    @Test
    fun lightGlassOffRootComposesWithFallbackSurfaces() {
        GlassSmokeHarness.launch(
            UiSettings(theme = UiTheme.LIGHT, glassQuality = GlassQuality.OFF),
        )
    }
}
