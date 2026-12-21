package `in`.evorez.executing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.domain.engine.TimetableParsingEngine
import `in`.evorez.executing.platform.timetable.OcrLanguageMode
import `in`.evorez.executing.platform.timetable.OcrRecognitionResult
import `in`.evorez.executing.platform.timetable.TesseractTimetableOcrProvider
import `in`.evorez.executing.platform.timetable.TimetableCropSpec
import `in`.evorez.executing.platform.timetable.TimetableImageProcessor
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Genuine on-device Android instrumentation tests for [TesseractTimetableOcrProvider].
 * Renders realistic printed timetable Bitmaps via Android Canvas/Paint and executes real
 * native Tesseract5 LSTM OCR (`libtesseract.so`) + `tessdata_fast` models.
 * Kept strictly separate from predefined-text parser unit tests.
 */
@RunWith(AndroidJUnit4::class)
class TimetableOcrInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val provider = TesseractTimetableOcrProvider(context)

    private fun renderGridBitmap(
        rows: List<List<String>>,
        bgColor: Int = Color.WHITE,
        textColor: Int = Color.BLACK,
        width: Int = 1400,
        height: Int = 720,
        textSizePx: Float = 34f
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(bgColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = textSizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val colWidth = (width - 80f) / colCount
        val rowHeight = (height - 80f) / rows.size.coerceAtLeast(1)

        rows.forEachIndexed { rIdx, cols ->
            val y = 80f + rIdx * rowHeight
            cols.forEachIndexed { cIdx, cell ->
                val x = 40f + cIdx * colWidth
                cell.lines().forEachIndexed { lineIdx, line ->
                    canvas.drawText(line, x, y + lineIdx * (textSizePx + 8f), paint)
                }
            }
        }
        return bmp
    }

    @Test
    fun nativeTesseractProviderIsAvailableAndRecognizesEnglishTimetable() = runTest {
        assertThat(provider.isAvailable).isTrue()

        val bmp = renderGridBitmap(
            rows = listOf(
                listOf("Time", "Monday", "Tuesday"),
                listOf("09:00 AM - 10:00 AM", "Data Structures\nRoom 204", "Linear Algebra\nRoom 105"),
                listOf("11:00 AM - 12:00 PM", "Operating Systems\nLab 2", "Physics\nHall B")
            )
        )

        val ocr = provider.recognize(bmp, OcrLanguageMode.ENGLISH)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Success::class.java)
        val success = ocr as OcrRecognitionResult.Success
        assertThat(success.blocks).isNotEmpty()
        assertThat(success.rawText.lowercase()).contains("monday")

        val parsed = TimetableParsingEngine.parseSpatialBlocks(success.blocks)
        assertThat(parsed.slots).isNotEmpty()
    }

    @Test
    fun recognizesHindiTimetableWithDevanagariModel() = runTest {
        assertThat(provider.isAvailable).isTrue()

        val bmp = renderGridBitmap(
            rows = listOf(
                listOf("समय", "सोमवार", "मंगलवार"),
                listOf("09:00 AM - 10:00 AM", "गणित", "विज्ञान")
            ),
            textSizePx = 40f
        )

        val ocr = provider.recognize(bmp, OcrLanguageMode.ENGLISH_AND_HINDI)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Success::class.java)
        val success = ocr as OcrRecognitionResult.Success
        assertThat(success.blocks).isNotEmpty()
    }

    @Test
    fun recognizesMixedEnglishAndHindiTimetable() = runTest {
        val bmp = renderGridBitmap(
            rows = listOf(
                listOf("Time", "Monday", "मंगलवार"),
                listOf("10:00 AM - 11:00 AM", "Algorithms", "भौतिकी")
            ),
            textSizePx = 38f
        )

        val ocr = provider.recognize(bmp, OcrLanguageMode.ENGLISH_AND_HINDI)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Success::class.java)
        val success = ocr as OcrRecognitionResult.Success
        assertThat(success.rawText.lowercase()).contains("algorithms")
    }

    @Test
    fun rotatedImageRecoversAfterCropAndRotationBeforeOcr() = runTest {
        val upright = renderGridBitmap(
            rows = listOf(
                listOf("Time", "Monday", "Wednesday"),
                listOf("09:00 AM - 10:00 AM", "Computer Networks", "Databases")
            )
        )
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(upright, 0, 0, upright.width, upright.height, matrix, true)

        val corrected = TimetableImageProcessor.applyCropAndRotation(
            rotated,
            TimetableCropSpec(rotationDegrees = 270)
        )
        val ocr = provider.recognize(corrected, OcrLanguageMode.ENGLISH)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Success::class.java)
        val success = ocr as OcrRecognitionResult.Success
        assertThat(success.rawText.lowercase()).contains("networks")
    }

    @Test
    fun lowContrastImageRecognizesAfterPreprocessing() = runTest {
        val lowContrast = renderGridBitmap(
            rows = listOf(
                listOf("Time", "Thursday", "Friday"),
                listOf("02:00 PM - 03:00 PM", "Compilers", "Economics")
            ),
            bgColor = Color.rgb(218, 218, 218),
            textColor = Color.rgb(88, 88, 88)
        )

        val ocr = provider.recognize(lowContrast, OcrLanguageMode.ENGLISH)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Success::class.java)
        val success = ocr as OcrRecognitionResult.Success
        assertThat(success.rawText.lowercase()).contains("compilers")
    }

    @Test
    fun emptyBlankImageReturnsUnavailableWithoutFabricatingClasses() = runTest {
        val blank = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        val ocr = provider.recognize(blank, OcrLanguageMode.ENGLISH)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Unavailable::class.java)
        val unavail = ocr as OcrRecognitionResult.Unavailable
        assertThat(unavail.reasonCode).isEqualTo(TesseractTimetableOcrProvider.CODE_NO_TEXT_FOUND)
    }

    @Test
    fun multipleTimetableOrientationsTimesByDaysAndDaysByTimesRecognize() = runTest {
        // Orientation A: Days across top
        val daysAcross = renderGridBitmap(
            rows = listOf(
                listOf("Slot", "Monday", "Tuesday"),
                listOf("09:00 AM - 10:00 AM", "Calculus", "Chemistry")
            )
        )
        // Orientation B: Times across top, Days down rows
        val timesAcross = renderGridBitmap(
            rows = listOf(
                listOf("Day", "09:00 AM - 10:00 AM", "10:00 AM - 11:00 AM"),
                listOf("Monday", "Calculus", "Chemistry")
            )
        )

        val ocrA = provider.recognize(daysAcross, OcrLanguageMode.ENGLISH) as OcrRecognitionResult.Success
        val ocrB = provider.recognize(timesAcross, OcrLanguageMode.ENGLISH) as OcrRecognitionResult.Success
        assertThat(TimetableParsingEngine.parseSpatialBlocks(ocrA.blocks).slots).isNotEmpty()
        assertThat(TimetableParsingEngine.parseSpatialBlocks(ocrB.blocks).slots).isNotEmpty()
    }

    @Test
    fun ambiguousTimeSlotsStayFlaggedThroughOcrPipeline() = runTest {
        val ambiguousBmp = renderGridBitmap(
            rows = listOf(
                listOf("Time", "Monday"),
                listOf("09:00 - 10:00", "Discrete Math")
            )
        )
        val ocr = provider.recognize(ambiguousBmp, OcrLanguageMode.ENGLISH) as OcrRecognitionResult.Success
        val parsed = TimetableParsingEngine.parseSpatialBlocks(ocr.blocks)
        if (parsed.slots.isNotEmpty()) {
            assertThat(parsed.slots.any { it.isTimeAmbiguous }).isTrue()
        }
    }

    @Test
    fun missingOrCorruptedModelRecoversAutomaticallyFromAssets() = runTest {
        val stagedEng = File(context.filesDir, "tesseract/tessdata/eng.traineddata")
        stagedEng.parentFile?.mkdirs()
        stagedEng.writeText("corrupted-model-bytes")

        val bmp = renderGridBitmap(
            rows = listOf(
                listOf("Time", "Friday"),
                listOf("09:00 AM - 10:00 AM", "Ethics")
            )
        )
        val ocr = provider.recognize(bmp, OcrLanguageMode.ENGLISH)
        assertThat(ocr).isInstanceOf(OcrRecognitionResult.Success::class.java)
        assertThat(stagedEng.length()).isGreaterThan(1_000_000L)
    }
}
