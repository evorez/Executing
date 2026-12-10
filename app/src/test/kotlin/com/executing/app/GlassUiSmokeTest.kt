package com.executing.app

import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.executing.app.core.GlassQuality
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import com.executing.app.ui.screens.ExecutingRoot
import com.executing.app.ui.theme.ExecutingTheme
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
        val storedSettings = runBlocking {
            container.settings.setOnboardingDone(true)
            container.uiSettings.restore(visual)
            container.settings.current()
        }
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            // Exercise the glass root deterministically; activity preference collection is
            // covered separately by persistence tests.
            controller.get().setContent {
                ExecutingTheme(
                    uiSettings = visual,
                    effectiveGlassQuality = visual.glassQuality,
                ) {
                    ExecutingRoot(
                        container = container,
                        settings = storedSettings,
                        onExport = {},
                        onImport = {},
                        onRequestNotificationPermission = {},
                        uiSettings = visual,
                        effectiveGlassQuality = visual.glassQuality,
                    )
                }
            }
            repeat(20) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20)
            }
            val content = controller.get().findViewById<View>(android.R.id.content)
            content.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            val bitmap = android.graphics.Bitmap.createBitmap(
                content.width.coerceAtLeast(1),
                content.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            // Exercise the complete draw path, including software-safe glass fallbacks.
            // Sample the frame instead of a single pixel so text and hairline rules cannot
            // masquerade as the window background.
            content.draw(android.graphics.Canvas(bitmap))
            var lightPixels = 0
            var darkPixels = 0
            var samples = 0
            for (y in 0 until bitmap.height step 8) {
                for (x in 0 until bitmap.width step 8) {
                    val pixel = bitmap.getPixel(x, y)
                    if (android.graphics.Color.red(pixel) > 200 &&
                        android.graphics.Color.green(pixel) > 200 &&
                        android.graphics.Color.blue(pixel) > 200
                    ) lightPixels++
                    if (android.graphics.Color.red(pixel) < 80 &&
                        android.graphics.Color.green(pixel) < 100 &&
                        android.graphics.Color.blue(pixel) < 100
                    ) darkPixels++
                    samples++
                }
            }
            val lightFraction = lightPixels.toFloat() / samples
            val darkFraction = darkPixels.toFloat() / samples
            val centre = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
            val centreRgb = "${android.graphics.Color.red(centre)}," +
                "${android.graphics.Color.green(centre)},${android.graphics.Color.blue(centre)}"
            if (visual.theme == UiTheme.LIGHT) {
                assertTrue(
                    "Expected a mostly light frame; light=$lightFraction dark=$darkFraction centre=$centreRgb",
                    lightFraction > 0.50f,
                )
            } else {
                assertTrue(
                    "Expected a mostly dark frame; light=$lightFraction dark=$darkFraction centre=$centreRgb",
                    darkFraction > 0.50f,
                )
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

private object HomeSmokeHarness {
    fun launch() {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        val container: AppContainer = app.container
        val storedSettings = runBlocking {
            container.settings.setOnboardingDone(true)
            container.uiSettings.restore(
                UiSettings(theme = UiTheme.AMOLED, glassQuality = GlassQuality.FULL),
            )
            container.settings.current()
        }
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            controller.get().setContent {
                ExecutingTheme(
                    uiSettings = UiSettings(theme = UiTheme.AMOLED, glassQuality = GlassQuality.FULL),
                    effectiveGlassQuality = GlassQuality.FULL,
                ) {
                    ExecutingRoot(
                        container = container,
                        settings = storedSettings,
                        onExport = {},
                        onImport = {},
                        onRequestNotificationPermission = {},
                        initialTab = 0,
                    )
                }
            }
            repeat(20) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20)
            }
            val content = controller.get().findViewById<View>(android.R.id.content)
            content.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            val bitmap = android.graphics.Bitmap.createBitmap(
                content.width.coerceAtLeast(1),
                content.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            content.draw(android.graphics.Canvas(bitmap))
            var darkPixels = 0
            var samples = 0
            for (y in 0 until bitmap.height step 8) {
                for (x in 0 until bitmap.width step 8) {
                    val pixel = bitmap.getPixel(x, y)
                    if (android.graphics.Color.red(pixel) < 80 &&
                        android.graphics.Color.green(pixel) < 100 &&
                        android.graphics.Color.blue(pixel) < 100
                    ) darkPixels++
                    samples++
                }
            }
            val darkFraction = darkPixels.toFloat() / samples
            assertTrue("Home should render on the AMOLED background", darkFraction > 0.50f)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassLabUiSmokeTest {
    @Test
    fun nativeDiagnosticsRenderWithSoftwareSafeFallbacks() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            controller.get().setContent {
                ExecutingTheme(
                    uiSettings = UiSettings(theme = UiTheme.AMOLED, glassQuality = GlassQuality.FULL),
                    effectiveGlassQuality = GlassQuality.FULL,
                ) {
                    com.executing.app.ui.screens.GlassLabScreen(
                        settings = UiSettings(theme = UiTheme.AMOLED, glassQuality = GlassQuality.FULL),
                        effectiveGlassQuality = GlassQuality.FULL,
                        onBack = {},
                    )
                }
            }
            repeat(12) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20)
            }
            val content = controller.get().findViewById<View>(android.R.id.content)
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            content.draw(
                android.graphics.Canvas(
                    android.graphics.Bitmap.createBitmap(
                        content.width.coerceAtLeast(1),
                        content.height.coerceAtLeast(1),
                        android.graphics.Bitmap.Config.ARGB_8888,
                    ),
                ),
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
