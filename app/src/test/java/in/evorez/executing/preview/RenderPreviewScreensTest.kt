package `in`.evorez.executing.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.premium.EditionHomePreview
import `in`.evorez.executing.ui.components.premium.EditionPreviewData
import `in`.evorez.executing.ui.components.premium.EditionPreviewHabit
import `in`.evorez.executing.ui.theme.ExecutingTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.Duration as JavaDuration

/**
 * Phase 00 — the rendered-preview pipeline.
 *
 * A screenshot enters the gallery only through this code path: a real `ComposeView` hosted by a
 * real Robolectric activity, composed by the real Compose runtime, drawn through `View.draw` and
 * written as PNG. Nothing here is an HTML mock-up, a generated image, or a file carried over from
 * an earlier phase.
 *
 * Deliberate limits, recorded so the gallery can state them honestly:
 *  - Robolectric's native graphics mode rasterises Compose but does not run the device GPU. This
 *    proves layout, type, colour and hierarchy; it does not prove blur, animation or frame pacing.
 *  - No Compose test rule is used: `ui-test-junit4` is an `androidTest` dependency here, and a new
 *    `testImplementation` would be a new dependency. `View.draw` needs none.
 *  - The surface is the app's own `EditionHomePreview`, the same composable its edition gallery
 *    uses, fed `PreviewFixtures` — never a live account.
 *
 * `@Config(sdk = [35])` matches the offline Robolectric runtime cached in CI
 * (`android-all-instrumented-15-...`), so nothing here reaches the network.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class RenderPreviewScreensTest {

    /** Editions this rebuild may change. MOCHI and LUMINA are frozen and never rendered here. */
    private val editableEditions =
        listOf(AppEdition.CLASSIC, AppEdition.VERTEX, AppEdition.NEON, AppEdition.AURA)

    /** 390dp at xhdpi — the mid-point of the 360/390/412dp range the checklist requires. */
    private val captureWidthPx = 780
    private val captureHeightPx = 1688

    private val outputDir: File by lazy {
        File(System.getProperty("preview.output.dir") ?: "build/previews").apply { mkdirs() }
    }

    @Test
    fun everyEditableEdition_rendersHomeInLightAndDark() {
        editableEditions.forEach { edition ->
            listOf(false, true).forEach { isDark ->
                val mode = if (isDark) "dark" else "light"
                writePng(
                    render(edition, isDark, PreviewFixtures.DataSet.STANDARD),
                    "${edition.name.lowercase()}_home_$mode.png"
                )
            }
        }
    }

    @Test
    fun editableEditions_coverEmptyAndHeavyAccounts() {
        editableEditions.forEach { edition ->
            PreviewFixtures.DataSet.entries.forEach { set ->
                writePng(
                    render(edition, isDark = true, scenario = set),
                    "${edition.name.lowercase()}_dataset_${set.name.lowercase()}.png"
                )
            }
        }
    }

    private fun dataFor(
        edition: AppEdition,
        isDark: Boolean,
        scenario: PreviewFixtures.DataSet
    ): EditionPreviewData {
        val items = PreviewFixtures.itemsFor(scenario)
        val (done, total) = PreviewFixtures.progressFor(scenario)
        return EditionPreviewData(
            edition = edition,
            isDark = isDark,
            dateLabel = "Friday · Today",
            greeting = PreviewFixtureCopy.greetingFor(edition),
            executionScore = if (total == 0) 0 else (done * 100 / total).coerceIn(0, 100),
            scoreDeltaLabel = if (total == 0) "No history yet" else "+6% vs last week",
            streakDays = if (total == 0) 0 else 14,
            bestStreakDays = if (total == 0) 0 else 21,
            completedCount = done,
            totalCount = total,
            focusMinutesToday = PreviewFixtures.focusMinutesFor(scenario),
            rankTitle = if (total == 0) "Unranked" else "Vanguard",
            highlights = PreviewFixtureCopy.highlightsFor(edition),
            weeklyTrend = listOf(0.56f, 0.68f, 0.74f, 0.62f, 0.86f, 0.78f, 0.84f),
            habits = items.mapIndexed { index, item ->
                EditionPreviewHabit(
                    id = "fixture_${scenario.name.lowercase()}_$index",
                    name = item.name,
                    category = item.category,
                    detail = item.detail,
                    completedDetail = item.detail,
                    iconKey = item.iconKey,
                    completed = item.state == PreviewFixtures.FixtureItem.State.DONE
                )
            }
        )
    }

    /** Hosts the real home preview, lets Compose finish a frame, then rasterises the view tree. */
    private fun render(
        edition: AppEdition,
        isDark: Boolean,
        scenario: PreviewFixtures.DataSet
    ): Bitmap {
        // ComponentActivity is registered on the debug variant by ui-test-manifest, the same
        // activity the instrumented Compose tests host themselves in.
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val composeView = ComposeView(activity)
        activity.setContentView(composeView)
        composeView.setContent {
            ExecutingTheme(settings = AppSettings(appEdition = edition)) {
                Box(Modifier.size(390.dp, 844.dp)) {
                    EditionHomePreview(
                        data = dataFor(edition, isDark, scenario),
                        showFloatingNavBar = false,
                        interactive = false
                    )
                }
            }
        }

        // Compose composes and lays out on its own frame; advance the Robolectric clock so the
        // first frame actually occurs before we rasterise it.
        idleFor(32)

        val widthSpec = View.MeasureSpec.makeMeasureSpec(captureWidthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(captureHeightPx, View.MeasureSpec.EXACTLY)
        composeView.measure(widthSpec, heightSpec)
        composeView.layout(0, 0, captureWidthPx, captureHeightPx)
        idleFor(32)

        val bitmap = Bitmap.createBitmap(captureWidthPx, captureHeightPx, Bitmap.Config.ARGB_8888)
        composeView.draw(Canvas(bitmap))

        controller.pause().stop().destroy()
        return bitmap
    }

    private fun idleFor(millis: Long) {
        shadowOf(android.os.Looper.getMainLooper()).idleFor(JavaDuration.ofMillis(millis))
    }

    private fun writePng(bitmap: Bitmap, fileName: String) {
        val file = File(outputDir, fileName)
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        check(file.length() > 0L) { "Render produced an empty PNG: ${file.absolutePath}" }
        check(!isFlat(bitmap)) {
            "Render is a single flat colour — Compose never drew to the bitmap: ${file.absolutePath}"
        }
        println("PREVIEW_RENDERED\t$fileName\t${file.length()}")
    }

    /**
     * A blank or single-colour bitmap means the Compose frame never landed. Sampling the grid
     * catches that without depending on any particular pixel's exact colour.
     */
    private fun isFlat(bitmap: Bitmap): Boolean {
        val first = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if (bitmap.getPixel(x, y) != first) return false
                x += stepX
            }
            y += stepY
        }
        return true
    }
}

/** Per-edition copy that stays with the render harness rather than the app's string resources. */
object PreviewFixtureCopy {
    fun greetingFor(edition: AppEdition): String = when (edition) {
        AppEdition.CLASSIC -> "Today"
        AppEdition.VERTEX -> "Command"
        AppEdition.NEON -> "Protocol"
        AppEdition.AURA -> "Studio"
        AppEdition.LUMINA -> "Good morning"
        AppEdition.MOCHI -> "Today's flow"
    }

    fun highlightsFor(edition: AppEdition): List<String> = when (edition) {
        AppEdition.CLASSIC -> listOf("Today", "Streak", "Focus")
        AppEdition.VERTEX -> listOf("Score", "Trend", "Top 3")
        AppEdition.NEON -> listOf("Dial", "Streak", "Momentum")
        AppEdition.AURA -> listOf("Today", "Agenda", "Reflection")
        AppEdition.LUMINA -> listOf("Dawn", "Focus", "Calm")
        AppEdition.MOCHI -> listOf("Flow", "Soft", "Daily")
    }
}
