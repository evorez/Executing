package `in`.evorez.executing

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupDataBody
import `in`.evorez.executing.data.backup.BackupEnvelope
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.InboxFilter
import `in`.evorez.executing.domain.engine.TimetableParsingEngine
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.platform.timetable.OcrLanguageMode
import `in`.evorez.executing.platform.timetable.OcrRecognitionResult
import `in`.evorez.executing.platform.timetable.RecognizedLineCandidate
import `in`.evorez.executing.platform.timetable.TesseractTimetableOcrProvider
import `in`.evorez.executing.platform.timetable.TimetableCropSpec
import `in`.evorez.executing.platform.timetable.TimetableImageProcessor
import `in`.evorez.executing.platform.timetable.buildOcrBlocksFromLines
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
class P1b1005aOcrAndAuditTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository

    private fun resolveRepoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // --- 1. Offline OCR Provider, Assets & Spatial Box Bridge (distinct from text-only parser tests) ---

    @Test
    fun `bundled tessdata_fast English and Hindi models exist and match expected SHA-256 integrity`() {
        val root = resolveRepoRoot()
        val eng = File(root, "app/src/main/assets/tessdata/eng.traineddata")
        val hin = File(root, "app/src/main/assets/tessdata/hin.traineddata")
        assertThat(eng.exists()).isTrue()
        assertThat(eng.length()).isEqualTo(4_113_088L)
        assertThat(hin.exists()).isTrue()
        assertThat(hin.length()).isEqualTo(1_122_751L)

        fun sha256(file: File): String =
            MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

        assertThat(sha256(eng)).isEqualTo(TesseractTimetableOcrProvider.EXPECTED_MODEL_SHA256["eng"])
        assertThat(sha256(hin)).isEqualTo(TesseractTimetableOcrProvider.EXPECTED_MODEL_SHA256["hin"])

        val importScreen = File(root, "app/src/main/java/in/evorez/executing/ui/screens/timetable/TimetableImportScreen.kt").readText()
        assertThat(importScreen).contains("TesseractTimetableOcrProvider")
        assertThat(importScreen).doesNotContain("OfflineOcrFallbackProvider")
    }

    @Test
    fun `TesseractTimetableOcrProvider degrades honestly without JNI native libs and never fabricates classes`() = runTest {
        val provider = TesseractTimetableOcrProvider(context)
        val bmp = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888)
        val result = provider.recognize(bmp, OcrLanguageMode.ENGLISH_AND_HINDI)

        // On Robolectric JVM without Android bionic libtesseract.so, must report Unavailable honestly
        if (!provider.isAvailable) {
            assertThat(result).isInstanceOf(OcrRecognitionResult.Unavailable::class.java)
            val unavail = result as OcrRecognitionResult.Unavailable
            assertThat(unavail.reasonCode).isAnyOf(
                TesseractTimetableOcrProvider.CODE_NATIVE_UNAVAILABLE,
                TesseractTimetableOcrProvider.CODE_MODEL_MISSING,
                TesseractTimetableOcrProvider.CODE_INIT_FAILED
            )
        }
    }

    @Test
    fun `buildOcrBlocksFromLines filters invalid boxes and feeds spatial timetable parser`() {
        // Simulates ResultIterator RIL_TEXTLINE outputs (pixel Rect + confidence 0..100)
        val simulatedIteratorLines = listOf(
            RecognizedLineCandidate("   \u0000 ", 10, 10, 50, 30, 88f),
            RecognizedLineCandidate("Degenerate", 100, 100, 100, 120, 90f),
            RecognizedLineCandidate("Monday", 180, 20, 310, 52, 95f),
            RecognizedLineCandidate("सोमवार", 350, 20, 480, 52, 84f),
            RecognizedLineCandidate("09:00 - 10:00", 20, 80, 150, 112, 92f),
            RecognizedLineCandidate("Algorithms\nRoom 204", 180, 80, 320, 124, 91f),
            RecognizedLineCandidate("गणित Lab 3", 350, 80, 490, 124, 79f)
        )

        val blocks = buildOcrBlocksFromLines(simulatedIteratorLines)
        assertThat(blocks).hasSize(5)
        assertThat(blocks.first().confidence).isWithin(0.01f).of(0.95f)
        assertThat(blocks.any { it.text == "Algorithms Room 204" }).isTrue()

        val parsed = TimetableParsingEngine.parseSpatialBlocks(blocks)
        assertThat(parsed.slots).hasSize(2)
        assertThat(parsed.slots.any { it.subject.contains("Algorithms") && it.dayOfWeek == 1 }).isTrue()
    }

    @Test
    fun `prepareForOcr upscales small crops and caps oversized images within MAX_EDGE_PX`() {
        val smallCrop = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
        val rotatedCrop = TimetableImageProcessor.applyCropAndRotation(
            smallCrop,
            TimetableCropSpec(0f, 0f, 1f, 1f, rotationDegrees = 90)
        )
        assertThat(rotatedCrop.width).isEqualTo(180)
        assertThat(rotatedCrop.height).isEqualTo(320)

        val preparedSmall = TimetableImageProcessor.prepareForOcr(rotatedCrop, targetMinEdgePx = 1200)
        assertThat(maxOf(preparedSmall.width, preparedSmall.height)).isEqualTo(1200)
        assertThat(preparedSmall.config).isEqualTo(Bitmap.Config.ARGB_8888)

        val largeSource = Bitmap.createBitmap(2600, 1400, Bitmap.Config.ARGB_8888)
        val preparedLarge = TimetableImageProcessor.prepareForOcr(largeSource)
        assertThat(maxOf(preparedLarge.width, preparedLarge.height)).isAtMost(TimetableImageProcessor.MAX_EDGE_PX)
    }

    // --- 2. Read Later, Quick Inbox Widget Refresh & Lint/Privacy Invariants ---

    @Test
    fun `Read Later classification and Links filtering separate cleanly`() {
        val article = InboxEngine.createItem(
            rawText = "Read https://developer.android.com/training/testing",
            sourceType = InboxSourceType.SHARE
        )
        val longMultiLineNote = InboxEngine.createItem(
            rawText = "Line 1\nLine 2\nLine 3\nLine 4\nhttps://example.com/ref",
            sourceType = InboxSourceType.MANUAL
        )
        assertThat(article.itemKind).isEqualTo(InboxItemKind.READ_LATER)
        assertThat(longMultiLineNote.itemKind).isEqualTo(InboxItemKind.LINK)

        val all = listOf(
            article.copy(id = 1L),
            longMultiLineNote.copy(id = 2L)
        )
        assertThat(InboxEngine.filterAndSort(all, InboxFilter.READ_LATER, "").map { it.id }).containsExactly(1L)
        assertThat(InboxEngine.filterAndSort(all, InboxFilter.LINKS, "").map { it.id }).containsExactly(2L, 1L)
    }

    @Test
    fun `QuickInboxWidget is targeted by HABITS and APPEARANCE refresh domains`() {
        val installed = mapOf(
            PlatformRefreshPolicy.PROVIDER_QUICK_INBOX to setOf(UniversalWidgetKind.CLASSIC_QUICK_ACTIONS)
        )
        assertThat(
            PlatformRefreshPolicy.targetProvidersForDomains(setOf(WidgetRefreshDomain.HABITS), installed)
        ).contains(PlatformRefreshPolicy.PROVIDER_QUICK_INBOX)
        assertThat(
            PlatformRefreshPolicy.targetProvidersForDomains(setOf(WidgetRefreshDomain.APPEARANCE), installed)
        ).contains(PlatformRefreshPolicy.PROVIDER_QUICK_INBOX)
    }

    @Test
    fun `legacy backup JSON without Inbox or Timetable fields restores cleanly on Room v5`() = runTest {
        val canonicalJson = Json { prettyPrint = false; ignoreUnknownKeys = false; encodeDefaults = true }
        val legacyBody = BackupDataBody()
        val digestBytes = MessageDigest.getInstance("SHA-256").digest(canonicalJson.encodeToString(legacyBody).toByteArray(Charsets.UTF_8))
        val sha = digestBytes.joinToString("") { "%02x".format(it) }
        val legacyJson = canonicalJson.encodeToString(
            BackupEnvelope(
                schemaVersion = 1,
                checksumSha256 = sha,
                data = legacyBody
            )
        )

        val validation = BackupManager.validateAndPreview(legacyJson)
        assertThat(validation).isInstanceOf(BackupValidationResult.Valid::class.java)

        val restore = BackupManager.restoreFromJson(legacyJson, db, prefs)
        assertThat(restore.isSuccess).isTrue()
        assertThat(db.inboxDao().getAllItems()).isEmpty()
        assertThat(db.timetableDao().getAllBatches()).isEmpty()
    }

    @Test
    fun `MIGRATION_4_5 preserves existing habits and tasks rows non-destructively`() {
        val dbName = "test_mig_4_5_preserve_${System.currentTimeMillis()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL)")
                        sqLiteDb.execSQL("INSERT INTO habits (id, name) VALUES (7, 'Morning Run')")
                        sqLiteDb.execSQL("INSERT INTO tasks (id, title) VALUES (12, 'Submit Thesis')")
                    }
                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        DatabaseMigrations.MIGRATION_4_5.migrate(rawDb)

        rawDb.query("SELECT name FROM habits WHERE id = 7").use { c ->
            assertThat(c.moveToFirst()).isTrue()
            assertThat(c.getString(0)).isEqualTo("Morning Run")
        }
        rawDb.query("SELECT title FROM tasks WHERE id = 12").use { c ->
            assertThat(c.moveToFirst()).isTrue()
            assertThat(c.getString(0)).isEqualTo("Submit Thesis")
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `manifest and QuickInbox widget XML preserve offline privacy and zero lint regressions`() {
        val root = resolveRepoRoot()
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertThat(manifest).doesNotContain("android.permission.INTERNET")
        assertThat(manifest).doesNotContain("android.permission.CAMERA")

        val baseWidgetXml = File(root, "app/src/main/res/xml/widget_quick_inbox_info.xml").readText()
        val v31WidgetXml = File(root, "app/src/main/res/xml-v31/widget_quick_inbox_info.xml").readText()
        assertThat(baseWidgetXml).doesNotContain("targetCellWidth")
        assertThat(baseWidgetXml).doesNotContain("targetCellHeight")
        assertThat(v31WidgetXml).contains("targetCellWidth")
        assertThat(v31WidgetXml).contains("targetCellHeight")

        val pngPreview = File(root, "app/src/main/res/drawable-nodpi/widget_preview_quick_inbox.png")
        val legacyVectorPreview = File(root, "app/src/main/res/drawable/widget_preview_quick_inbox.xml")
        assertThat(pngPreview.exists()).isTrue()
        assertThat(legacyVectorPreview.exists()).isFalse()
    }
}
