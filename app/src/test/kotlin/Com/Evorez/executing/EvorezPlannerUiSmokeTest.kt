package Com.Evorez.executing

import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import Com.Evorez.executing.core.BlockColorTag
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.UiTheme
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.ui.screens.ExecutingRoot
import Com.Evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.flow.first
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
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp", application = ExecutingApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EvorezPlannerUiSmokeTest {
    @Test
    fun plannerTabComposesDarkScheduleAt360DpAnd130PercentText() {
        val app = RuntimeEnvironment.getApplication() as ExecutingApplication
        val container: AppContainer = app.container
        val visual = UiSettings(theme = UiTheme.EVOREZ_DARK, fontScale = 1.3f)
        val today = LocalDate.now()
        val stored = runBlocking {
            container.settings.setOnboardingDone(true)
            container.uiSettings.restore(visual)
            if (container.database.dao().observeHabits().first().isEmpty()) {
                container.repository.addHabit(
                    title = "Read",
                    icon = "📚",
                    cellMode = HabitCellMode.TIME_OR_VALUE,
                    targetHint = "20p",
                )
            }
            if (container.database.dao().observeTimeBlocks(today.toEpochDay()).first().isEmpty()) {
                container.repository.saveTimeBlock(
                    DailyTimeBlockEntity(
                        epochDay = today.toEpochDay(),
                        startTime = "08:00",
                        endTime = "09:30",
                        title = "Deep work",
                        colorTag = BlockColorTag.DEEP_WORK.name,
                        sortOrder = 0,
                    ),
                )
                container.repository.saveTimeBlock(
                    DailyTimeBlockEntity(
                        epochDay = today.toEpochDay(),
                        startTime = "10:00",
                        endTime = "10:30",
                        title = "Break",
                        colorTag = BlockColorTag.BREAK.name,
                        sortOrder = 1,
                    ),
                )
            }
            container.repository.setMood(today.toEpochDay(), 4)
            container.repository.setNoteText(today.toEpochDay(), "A real planner note")
            container.settings.current()
        }
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            controller.get().setContent {
                ExecutingTheme(uiSettings = visual) {
                    ExecutingRoot(
                        container = container,
                        settings = stored,
                        onExport = {},
                        onImport = {},
                        onRequestNotificationPermission = {},
                        uiSettings = visual,
                                    initialTab = 2,
                    )
                }
            }
            repeat(24) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20)
            }
            val content = controller.get().findViewById<View>(android.R.id.content)
            content.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            assertTrue(content.isShown)
            assertTrue(content.width > 0)
            val bitmap = Bitmap.createBitmap(
                content.width.coerceAtLeast(1),
                content.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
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
            assertTrue(
                "Planner should render on the EVOREZ DARK surface at 360dp/1.3x",
                darkFraction > 0.50f,
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }
}