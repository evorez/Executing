package com.executing.app

import android.view.View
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
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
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
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            val bitmap = android.graphics.Bitmap.createBitmap(
                content.width.coerceAtLeast(1),
                content.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            // Exercise the complete draw path, including software-safe glass fallbacks.
            content.draw(android.graphics.Canvas(bitmap))
            val backgroundPixel = bitmap.getPixel(content.width / 2, content.height / 2)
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
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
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
                        initialTab = 4,
                    )
                }
            }
            repeat(20) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20)
            }
            val content = controller.get().findViewById<View>(android.R.id.content)
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            val bitmap = android.graphics.Bitmap.createBitmap(
                content.width.coerceAtLeast(1),
                content.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            content.draw(android.graphics.Canvas(bitmap))
            assertTrue(
                android.graphics.Color.red(bitmap.getPixel(content.width / 2, content.height / 2)) < 80,
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassHomeUiSmokeTest {
    @Test
    fun homeFifthTabComposesDashboardAndLayoutEditorState() {
        HomeSmokeHarness.launch()
    }
}
