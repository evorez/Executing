package `in`.evorez.executing.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.AppEdition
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
 * Phase 00/01/02 — rendered previews of the REAL production home page.
 *
 * Each render hosts the same composable the router calls for that edition: `HomeScreen` (CLASSIC),
 * `HomeScreen` is production; VERTEX/NEON/AURA go through `VertexHomeTab`, `NeonHomeTab`,
 * `AuraHomeTab` — all wrapped in `ProductionHome`, which applies the same `ExecutingTheme` and
 * edition palette provision the app shells do. There is no preview-only UI: if a redesign changes
 * the home screen, the screenshot changes.
 *
 * `@Config(sdk = [35])` matches the offline Android 15 Robolectric jar CI caches, so nothing
 * reaches the network. Robolectric's native graphics mode rasterises Compose but does not run the
 * device GPU: layout, type, colour and hierarchy are proven; blur, motion and device behaviour are
 * not, and stay marked as device verification.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class RenderPreviewScreensTest {

    /** Editions the rebuild may change. MOCHI and LUMINA are frozen and are never rendered here. */
    private val editableEditions =
        listOf(AppEdition.CLASSIC, AppEdition.VERTEX, AppEdition.NEON, AppEdition.AURA)

    /** 390dp at xhdpi — the mid-point of the 360/390/412dp range the checklist requires. */
    private val captureWidthPx = 780
    private val captureHeightPx = 1688

    private val outputDir: File by lazy {
        File(System.getProperty("preview.output.dir") ?: "build/previews").apply { mkdirs() }
    }

    @Test
    fun productionHome_rendersEveryEditableEditionInLightAndDark() {
        editableEditions.forEach { edition ->
            listOf(false, true).forEach { isDark ->
                val mode = if (isDark) "dark" else "light"
                writePng(
                    render(edition, isDark, ProductionFixtureData.DataSet.STANDARD),
                    "${edition.name.lowercase()}_home_$mode.png"
                )
            }
        }
    }

    @Test
    fun productionHome_coversEmptyAndHeavyAccounts() {
        editableEditions.forEach { edition ->
            listOf(ProductionFixtureData.DataSet.EMPTY, ProductionFixtureData.DataSet.HEAVY).forEach { set ->
                writePng(
                    render(edition, isDark = true, dataSet = set),
                    "${edition.name.lowercase()}_dataset_${set.name.lowercase()}.png"
                )
            }
        }
    }

    /**
     * Hosts the real production home, lets Compose settle a frame, then rasterises the view tree.
     */
    private fun render(
        edition: AppEdition,
        isDark: Boolean,
        dataSet: ProductionFixtureData.DataSet
    ): Bitmap {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val composeView = ComposeView(activity)
        activity.setContentView(composeView)
        composeView.setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                ProductionHome(edition = edition, isDark = isDark, dataSet = dataSet)
            }
        }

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
        shadowOf(Looper.getMainLooper()).idleFor(JavaDuration.ofMillis(millis))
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
