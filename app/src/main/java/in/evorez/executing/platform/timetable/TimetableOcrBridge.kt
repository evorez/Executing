package `in`.evorez.executing.platform.timetable

import android.graphics.Bitmap
import `in`.evorez.executing.domain.engine.OcrTextBlock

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
}

/**
 * Honest offline-first OCR bridge.
 * Never fabricates placeholder classes or pulls network/telemetry dependencies:
 * returns [OcrRecognitionResult.Unavailable] when no local OCR engine is bundled.
 */
object OfflineOcrFallbackProvider : TimetableOcrProvider {
    const val CODE_NOT_BUNDLED = "OCR_ENGINE_NOT_BUNDLED"

    override val providerId: String = "offline_fallback"
    override val isAvailable: Boolean = false

    override suspend fun recognize(bitmap: Bitmap): OcrRecognitionResult {
        return OcrRecognitionResult.Unavailable(
            reasonCode = CODE_NOT_BUNDLED,
            message = "Offline image OCR is not bundled in this APK to stay 100% tracker-free and compact. View your cropped timetable above while pasting schedule text or adding classes in Review."
        )
    }
}
