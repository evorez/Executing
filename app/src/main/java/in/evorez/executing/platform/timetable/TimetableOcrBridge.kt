package `in`.evorez.executing.platform.timetable

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import `in`.evorez.executing.domain.engine.OcrTextBlock
import `in`.evorez.executing.domain.engine.TimetableBoundingBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

enum class OcrLanguageMode(
    val tesseractLang: String,
    val displayLabel: String
) {
    ENGLISH("eng", "English"),
    ENGLISH_AND_HINDI("eng+hin", "English + Hindi")
}

sealed interface OcrRecognitionResult {
    data class Success(
        val blocks: List<OcrTextBlock>,
        val rawText: String
    ) : OcrRecognitionResult

    data class Unavailable(
        val reasonCode: String,
        val message: String
    ) : OcrRecognitionResult
}

interface TimetableOcrProvider {
    val providerId: String
    val isAvailable: Boolean
    suspend fun recognize(bitmap: Bitmap): OcrRecognitionResult
    suspend fun recognize(
        bitmap: Bitmap,
        languageMode: OcrLanguageMode = OcrLanguageMode.ENGLISH
    ): OcrRecognitionResult = recognize(bitmap)
}

internal data class RecognizedLineCandidate(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val confidencePercent: Float
)

internal fun buildOcrBlocksFromLines(lines: List<RecognizedLineCandidate>): List<OcrTextBlock> {
    return lines.mapNotNull { line ->
        val cleaned = line.text
            .replace('\u0000', ' ')
            .replace(Regex("[\\r\\n]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return@mapNotNull null
        if (line.right <= line.left || line.bottom <= line.top) return@mapNotNull null
        OcrTextBlock(
            text = cleaned,
            box = TimetableBoundingBox(
                left = line.left.toFloat(),
                top = line.top.toFloat(),
                right = line.right.toFloat(),
                bottom = line.bottom.toFloat()
            ),
            confidence = (line.confidencePercent / 100f).coerceIn(0f, 1f)
        )
    }
}

/**
 * Honest offline-first fallback provider for environments without native OCR binaries
 * (e.g., unit tests or explicit fallback mode). Never fabricates classes.
 */
object OfflineOcrFallbackProvider : TimetableOcrProvider {
    const val CODE_NOT_BUNDLED = "OCR_ENGINE_NOT_BUNDLED"

    override val providerId: String = "offline_fallback"
    override val isAvailable: Boolean = false

    override suspend fun recognize(bitmap: Bitmap): OcrRecognitionResult {
        return OcrRecognitionResult.Unavailable(
            reasonCode = CODE_NOT_BUNDLED,
            message = "Offline image OCR is not available in this environment. View your cropped timetable above while pasting schedule text or adding classes in Review."
        )
    }
}

/**
 * Genuine 100% on-device offline OCR powered by Tesseract4Android 4.9.0 (Apache-2.0) and bundled
 * `tessdata_fast` models (`eng.traineddata` and `hin.traineddata`).
 * Extracts text lines with spatial pixel bounding boxes for [TimetableParsingEngine.parseSpatialBlocks].
 * Thread-safe via [ocrMutex], cancellation-aware, verifies SHA-256 model integrity, performs zero
 * network calls, and collects zero telemetry.
 */
class TesseractTimetableOcrProvider(
    private val context: Context
) : TimetableOcrProvider {

    companion object {
        const val CODE_NATIVE_UNAVAILABLE = "OCR_NATIVE_UNAVAILABLE"
        const val CODE_MODEL_MISSING = "OCR_MODEL_MISSING"
        const val CODE_INIT_FAILED = "OCR_INIT_FAILED"
        const val CODE_NO_TEXT_FOUND = "OCR_NO_TEXT_FOUND"
        const val CODE_INVALID_BITMAP = "OCR_INVALID_BITMAP"
        private const val ASSETS_TESSDATA_DIR = "tessdata"

        internal val EXPECTED_MODEL_SHA256: Map<String, String> = mapOf(
            "eng" to "7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2",
            "hin" to "4c73ffc59d497c186b19d1e90f5d721d678ea6b2e277b719bee4e2af12271825"
        )

        private val nativeProbeResult: Boolean by lazy {
            runCatching {
                val probe = TessBaseAPI()
                probe.recycle()
                true
            }.getOrDefault(false)
        }
    }

    private val appContext = context.applicationContext
    private val ocrMutex = Mutex()
    private val tessRootDir: File get() = File(appContext.filesDir, "tesseract")
    private val tessDataDir: File get() = File(tessRootDir, "tessdata")

    override val providerId: String = "tesseract4android"

    override val isAvailable: Boolean
        get() = hasBundledModel("eng") && canLoadNativeLibrary()

    override suspend fun recognize(bitmap: Bitmap): OcrRecognitionResult =
        recognize(bitmap, OcrLanguageMode.ENGLISH)

    override suspend fun recognize(
        bitmap: Bitmap,
        languageMode: OcrLanguageMode
    ): OcrRecognitionResult = ocrMutex.withLock {
        withContext(Dispatchers.Default) {
            coroutineContext.ensureActive()

            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return@withContext OcrRecognitionResult.Unavailable(
                    reasonCode = CODE_INVALID_BITMAP,
                    message = "Image bitmap is invalid or empty. Please pick or capture the timetable again."
                )
            }

            if (!canLoadNativeLibrary()) {
                return@withContext OcrRecognitionResult.Unavailable(
                    reasonCode = CODE_NATIVE_UNAVAILABLE,
                    message = "On-device OCR native library could not be loaded on this runtime. Paste timetable text or enter classes manually."
                )
            }

            val engReady = withContext(Dispatchers.IO) { ensureTrainedDataStaged("eng") }
            if (!engReady) {
                return@withContext OcrRecognitionResult.Unavailable(
                    reasonCode = CODE_MODEL_MISSING,
                    message = "Offline English OCR model is missing from app assets. Paste timetable text or enter classes manually."
                )
            }

            val resolvedLang = if (languageMode == OcrLanguageMode.ENGLISH_AND_HINDI) {
                val hinReady = withContext(Dispatchers.IO) { ensureTrainedDataStaged("hin") }
                if (hinReady) "eng+hin" else "eng"
            } else {
                "eng"
            }

            coroutineContext.ensureActive()
            val preparedBitmap = TimetableImageProcessor.prepareForOcr(bitmap)
            var api: TessBaseAPI? = null
            try {
                coroutineContext.ensureActive()
                api = TessBaseAPI()
                val initialized = api.init(tessRootDir.absolutePath, resolvedLang, TessBaseAPI.OEM_LSTM_ONLY)
                if (!initialized) {
                    return@withContext OcrRecognitionResult.Unavailable(
                        reasonCode = CODE_INIT_FAILED,
                        message = "Unable to initialize offline OCR engine ($resolvedLang). Try rotating/cropping or entering classes manually."
                    )
                }

                api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                coroutineContext.ensureActive()
                api.setImage(preparedBitmap)

                coroutineContext.ensureActive()
                val rawText = api.getUTF8Text().orEmpty().trim()
                val lineCandidates = mutableListOf<RecognizedLineCandidate>()
                val iterator = api.getResultIterator()
                if (iterator != null) {
                    try {
                        iterator.begin()
                        while (coroutineContext.isActive) {
                            val lineText = iterator.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE).orEmpty()
                            val rect = iterator.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE)
                            val conf = iterator.confidence(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE)
                            lineCandidates += RecognizedLineCandidate(
                                text = lineText,
                                left = rect.left,
                                top = rect.top,
                                right = rect.right,
                                bottom = rect.bottom,
                                confidencePercent = conf
                            )
                            if (!iterator.next(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE)) break
                        }
                    } finally {
                        iterator.delete()
                    }
                }

                coroutineContext.ensureActive()
                val blocks = buildOcrBlocksFromLines(lineCandidates)
                if (blocks.isEmpty() && rawText.isBlank()) {
                    return@withContext OcrRecognitionResult.Unavailable(
                        reasonCode = CODE_NO_TEXT_FOUND,
                        message = "No readable timetable text was detected in this image. Try rotating, choosing a tighter crop, or pasting text manually."
                    )
                }

                OcrRecognitionResult.Success(
                    blocks = blocks,
                    rawText = rawText.ifBlank { blocks.joinToString("\n") { it.text } }
                )
            } catch (_: UnsatisfiedLinkError) {
                OcrRecognitionResult.Unavailable(
                    reasonCode = CODE_NATIVE_UNAVAILABLE,
                    message = "On-device OCR native library is unavailable in this environment. Paste timetable text or enter classes manually."
                )
            } catch (_: Throwable) {
                OcrRecognitionResult.Unavailable(
                    reasonCode = CODE_INIT_FAILED,
                    message = "Offline OCR failed to read this image. Try cropping tighter or entering classes manually."
                )
            } finally {
                runCatching { api?.recycle() }
                if (preparedBitmap !== bitmap && !preparedBitmap.isRecycled) {
                    runCatching { preparedBitmap.recycle() }
                }
            }
        }
    }

    internal fun hasBundledModel(langCode: String): Boolean {
        return runCatching {
            appContext.assets.open("$ASSETS_TESSDATA_DIR/$langCode.traineddata").use { true }
        }.getOrDefault(false)
    }

    internal fun ensureTrainedDataStaged(langCode: String): Boolean {
        val target = File(tessDataDir, "$langCode.traineddata")
        val expectedSha = EXPECTED_MODEL_SHA256[langCode]
        if (target.exists() && target.length() > 100_000L) {
            if (expectedSha == null || sha256Hex(target) == expectedSha) {
                return true
            }
        }
        return runCatching {
            tessDataDir.mkdirs()
            val tmp = File(tessDataDir, "$langCode.traineddata.tmp")
            appContext.assets.open("$ASSETS_TESSDATA_DIR/$langCode.traineddata").use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (!tmp.exists() || tmp.length() <= 100_000L) {
                tmp.delete()
                return@runCatching false
            }
            if (expectedSha != null && sha256Hex(tmp) != expectedSha) {
                tmp.delete()
                return@runCatching false
            }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun canLoadNativeLibrary(): Boolean = nativeProbeResult
}
