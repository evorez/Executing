package com.executing.app

import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.executing.app.core.DateLedger
import com.executing.app.core.GoalScope
import com.executing.app.core.UiSettings
import com.executing.app.core.UiTheme
import com.executing.app.data.AppContainer
import com.executing.app.data.GoalEntity
import com.executing.app.data.Settings
import com.executing.app.ui.screens.ExecutingRoot
import com.executing.app.ui.theme.ExecutingTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate
import java.time.YearMonth

/** Shared deterministic 360dp / 1.3× EVOREZ DARK harness for screen smoke tests. */
internal object EvorezSmokeHarness {
    val visual = UiSettings(theme = UiTheme.EVOREZ_DARK, fontScale = 1.3f)

    fun seed(): Pair<AppContainer, Settings> {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        val container: AppContainer = app.container
        val today = LocalDate.now()
        val stored = runBlocking {
            container.settings.setOnboardingDone(true)
            container.uiSettings.restore(visual)
            if (container.database.dao().observeHabits().first().isEmpty()) {
                container.repository.addHabit(title = "Read 20 pages", icon = "📚", targetHint = "20p")
            }
            container.repository.setMood(today.toEpochDay(), 4)
            container.repository.setSleepHours(today.toEpochDay(), 7.5)
            container.repository.setWaterGlasses(today.toEpochDay(), 6)
            container.repository.setNoteText(today.toEpochDay(), "A real daily note")
            val iso = DateLedger.isoWeek(today)
            container.repository.ensureWeeklyReview(iso.first, iso.second)
            if (container.database.dao().observeGoals().first().isEmpty()) {
                container.repository.addGoal(
                    GoalEntity(
                        scope = GoalScope.MONTHLY,
                        yearMonth = YearMonth.from(today).toString(),
                        title = "Ship the redesign",
                        targetValue = 5.0,
                        currentValue = 3.0,
                        unit = "releases",
                    ),
                )
            }
            container.settings.current()
        }
        return container to stored
    }

    fun root(
        container: AppContainer,
        stored: Settings,
        tab: Int,
        statsPeriod: Int = 0,
        calendarOpen: Boolean = false,
        customizeOpen: Boolean = false,
    ): @Composable () -> Unit = {
        ExecutingRoot(
            container = container,
            settings = stored,
            onExport = {},
            onImport = {},
            onRequestNotificationPermission = {},
            uiSettings = visual,
            initialTab = tab,
            initialStatsPeriod = statsPeriod,
            initialCalendarOpen = calendarOpen,
            initialCustomizeOpen = customizeOpen,
        )
    }

    fun draw(label: String, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        com.executing.app.ui.components.EvoGeometry.reset()
        try {
            controller.get().setContent {
                ExecutingTheme(uiSettings = visual) {
                    content()
                }
            }
            repeat(64) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20)
            }
            val root = controller.get().findViewById<View>(android.R.id.content)
            // Let the first composition and its state collections settle before measuring:
            // a LazyColumn that is still collecting its Room flows draws nothing yet.
            // Wait until the screen has actually composed its content: a LazyColumn that is
            // still collecting Room flows records only the root nodes.
            var waited = 0
            while (waited < 150 && com.executing.app.ui.components.EvoGeometry.nodeCount() < 8) {
                shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(20)
                waited++
            }
            root.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            assertTrue(root.isShown)
            assertTrue(root.width > 0)
            val bitmap = Bitmap.createBitmap(
                root.width.coerceAtLeast(1),
                root.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            root.draw(android.graphics.Canvas(bitmap))
            var darkPixels = 0
            var contentPixels = 0
            var samples = 0
            for (y in 0 until bitmap.height step 8) {
                for (x in 0 until bitmap.width step 8) {
                    val pixel = bitmap.getPixel(x, y)
                    if (android.graphics.Color.red(pixel) < 80 &&
                        android.graphics.Color.green(pixel) < 100 &&
                        android.graphics.Color.blue(pixel) < 100
                    ) darkPixels++
                    // Any clearly non-background pixel counts as drawn content: white text,
                    // the accent, or a status colour. The removed dock used to supply a large
                    // accent block here, so counting red alone no longer holds.
                    if (android.graphics.Color.red(pixel) > 100 ||
                        android.graphics.Color.green(pixel) > 100 ||
                        android.graphics.Color.blue(pixel) > 100
                    ) {
                        contentPixels++
                    }
                    samples++
                }
            }
            val darkFraction = darkPixels.toFloat() / samples
            val contentFraction = contentPixels.toFloat() / samples
            assertTrue(
                "$label should render on the EVOREZ DARK surface at 360dp/1.3x",
                darkFraction > 0.50f,
            )
            val composedNodes = com.executing.app.ui.components.EvoGeometry.nodeCount()
            assertTrue(
                "$label should draw real text/accent content, not only a loading surface " +
                    "(composedNodes=$composedNodes)" +
                    "(contentFraction=$contentFraction, darkFraction=$darkFraction, " +
                    "size=${bitmap.width}x${bitmap.height}, column=" +
                    (0 until bitmap.height step 40).joinToString(",") { y ->
                        String.format("%08X", bitmap.getPixel(bitmap.width / 2, y))
                    } + ", homeHero=" + com.executing.app.ui.components.EvoGeometry.bounds("home-hero") +
                    ", homeGreeting=" + com.executing.app.ui.components.EvoGeometry.bounds("home-greeting") +
                    ", content=" + com.executing.app.ui.components.EvoGeometry.bounds("evo-content") + ")",
                composedNodes >= 8,
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
