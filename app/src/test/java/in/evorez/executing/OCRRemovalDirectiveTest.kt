package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * Owner directive 2026-12-24: **OCR is permanently removed** — timetable scanner, OCR processing,
 * camera/gallery timetable scanning and every scan-specific dependency are gone for good, while
 * manual timetable creation, scheduling and existing user data stay exactly as they were.
 *
 * This class is the machine check for that directive. It is deliberately file-level and does not
 * start Android, so it fails fast if anyone re-introduces an OCR engine, an image-picker scan path,
 * a camera permission or a scan-only resource.
 *
 * Scope note: the *photo picker* is still legitimate for the diary and the profile avatar — the user
 * chooses an image there, nothing reads text out of it. The assertions below therefore target the
 * timetable scan path and every OCR engine, not Compose icon names.
 */
class OCRRemovalDirectiveTest {

    private val root: File = run {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    private fun text(path: String): String = File(root, path).readText()

    private fun sourceFiles(): List<File> =
        File(root, "app/src/main/java").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun resourceFiles(): List<File> =
        File(root, "app/src/main/res").walkTopDown().filter { it.isFile }.toList()

    // ---------------------------------------------------------------- dependencies

    @Test
    fun `no OCR or camera-analysis dependency exists in any build file`() {
        val buildFiles = listOf(
            "app/build.gradle.kts",
            "build.gradle.kts",
            "settings.gradle.kts",
            "gradle/libs.versions.toml"
        )
        val forbidden = listOf(
            "tesseract4android",
            "tess-two",
            "com.googlecode.tesseract",
            "mlkit",
            "ml-kit",
            "text-recognition",
            "play-services-mlkit",
            "androidx.camera",
            "camera-core",
            "camera-camera2",
            "camera-lifecycle",
            "firebase-ml",
            "jitpack.io"
        )
        buildFiles.forEach { file ->
            val body = text(file)
            forbidden.forEach { token ->
                assertThat(body.lowercase()).doesNotContain(token.lowercase())
            }
        }
    }

    @Test
    fun `no OCR engine artefacts, models or packages survive in the source tree`() {
        assertThat(File(root, "app/src/main/assets/tessdata").exists()).isFalse()
        assertThat(File(root, "app/src/main/java/in/evorez/executing/platform/timetable").exists()).isFalse()
        assertThat(File(root, "app/proguard-rules.pro").readText()).doesNotContain("tesseract")
        assertThat(sourceFiles().none { it.name.contains("OCR", ignoreCase = true) }).isTrue()
        assertThat(sourceFiles().none { it.name.contains("Tesseract", ignoreCase = true) }).isTrue()
    }

    @Test
    fun `no production source can reach an OCR engine, an image analyser or a scan pipeline`() {
        val forbidden = listOf(
            "OfflineOcrFallbackProvider",
            "TimetableImageProcessor",
            "Tesseract",
            "ImageAnalysis",
            "ImageProxy",
            "androidx.camera",
            "com.google.mlkit",
            "TextRecognition"
        )
        sourceFiles().forEach { file ->
            val body = file.readText()
            forbidden.forEach { token ->
                assertWithMessage("${file.name} must not reference $token")
                    .that(body.contains(token))
                    .isFalse()
            }
        }
    }

    @Test
    fun `the timetable importer offers manual entry only - no camera or gallery scanning`() {
        val screen = text("app/src/main/java/in/evorez/executing/ui/screens/timetable/TimetableImportScreen.kt")

        listOf("PickVisualMedia", "TakePicture", "ImageAnalysis", "androidx.camera", "Tesseract", "OfflineOcr")
            .forEach { assertThat(screen).doesNotContain(it) }

        // The manual path stays intact.
        assertThat(screen).contains("ManualTimetableDraftSlot")
        assertThat(screen).contains("TimetableSlotKind")
    }

    // ---------------------------------------------------------------- manifest

    @Test
    fun `no camera or broad-storage permission is declared`() {
        val manifest = text("app/src/main/AndroidManifest.xml")

        assertThat(manifest).doesNotContain("android.permission.CAMERA")
        assertThat(manifest).doesNotContain("READ_MEDIA_IMAGES")
        assertThat(manifest).doesNotContain("READ_EXTERNAL_STORAGE")
        assertThat(manifest).doesNotContain("WRITE_EXTERNAL_STORAGE")
        // No camera hardware requirement either — the app must stay installable without a camera.
        assertThat(manifest).doesNotContain("android.hardware.camera")
    }

    // ---------------------------------------------------------------- resources

    @Test
    fun `no scan-only resource survives`() {
        val suspicious = resourceFiles().filter { file ->
            val n = file.name.lowercase()
            n.contains("ocr") || n.contains("tesseract") || n.contains("scanner") || n.contains("timetable_scan")
        }
        assertThat(suspicious.map { it.path }).isEmpty()
    }

    // ---------------------------------------------------------------- manual path + user data

    @Test
    fun `manual timetable creation, parsing and scheduling are preserved`() {
        // Parsing and validation of a pasted timetable are still the way in.
        val parser = text("app/src/main/java/in/evorez/executing/domain/engine/TimetableParsingEngine.kt")
        assertThat(parser).contains("fun parseTimetableText")
        assertThat(parser).contains("fun extractSubjectRoomInstructor")

        // Conflict detection survives the scan removal.
        assertThat(
            File(root, "app/src/main/java/in/evorez/executing/domain/engine/TimetableConflictDetector.kt").exists()
        ).isTrue()

        // Scheduling/reminder path untouched.
        assertThat(
            File(root, "app/src/main/java/in/evorez/executing/domain/engine/TimetableScheduleResolver.kt").exists()
        ).isTrue()
    }

    @Test
    fun `existing timetable data keeps its schema - nothing is dropped by the removal`() {
        val entities = text("app/src/main/java/in/evorez/executing/data/db/Entities.kt")
        listOf("subject", "room", "instructor", "dayOfWeek", "startMinutes", "endMinutes").forEach {
            assertThat(entities).contains(it)
        }
        assertThat(entities).contains("TimetableEntryEntity")

        // The migration chain still creates the timetable tables for existing installs.
        val migrations = text("app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt")
        assertThat(migrations.lowercase()).contains("timetable")
    }
}
