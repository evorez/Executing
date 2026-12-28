package `in`.evorez.executing

import android.content.Context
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
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.InboxFilter
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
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

/**
 * Post-OCR restoration & regression verification tests (P1-B10.0.5C).
 * Confirms Tesseract OCR dependencies/assets are completely removed while all
 * smart productivity, lint, migration, backup, and cleanup fixes remain intact.
 */
@RunWith(RobolectricTestRunner::class)
class P1b1005cAuditAndRegressionTest {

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

    @Test
    fun `manual-only timetable architecture has zero Tesseract, OCR bridge, camera, or gallery image scanning`() {
        val root = resolveRepoRoot()
        assertThat(File(root, "app/src/main/assets/tessdata").exists()).isFalse()
        assertThat(File(root, "app/src/main/java/in/evorez/executing/platform/timetable").exists()).isFalse()
        assertThat(File(root, "app/build.gradle.kts").readText()).doesNotContain("tesseract4android")
        assertThat(File(root, "gradle/libs.versions.toml").readText()).doesNotContain("tesseract4android")
        assertThat(settingsFile(root).readText()).doesNotContain("jitpack.io")
        assertThat(File(root, "app/proguard-rules.pro").readText()).doesNotContain("com.googlecode.tesseract")

        val timetableScreen = File(
            root,
            "app/src/main/java/in/evorez/executing/ui/screens/timetable/TimetableImportScreen.kt"
        ).readText()
        assertThat(timetableScreen).doesNotContain("OfflineOcrFallbackProvider")
        assertThat(timetableScreen).doesNotContain("TimetableImageProcessor")
        assertThat(timetableScreen).doesNotContain("PickVisualMedia")
        assertThat(timetableScreen).doesNotContain("TakePicture")
        assertThat(timetableScreen).contains("ManualTimetableDraftSlot")
        assertThat(timetableScreen).contains("TimetableSlotKind")
    }

    private fun settingsFile(root: File): File = File(root, "settings.gradle.kts")

    @Test
    fun `system bar and edge-to-edge dialog contracts use ConfigureEdgeToEdgeDialogWindow and safe area insets`() {
        val root = resolveRepoRoot()
        val mainActivity = File(root, "app/src/main/java/in/evorez/executing/MainActivity.kt").readText()
        val components = File(root, "app/src/main/java/in/evorez/executing/ui/components/ExecutingComponents.kt").readText()
        val timePicker = File(root, "app/src/main/java/in/evorez/executing/ui/components/ExecutingTimePickerDialog.kt").readText()
        val editionPreview = File(root, "app/src/main/java/in/evorez/executing/ui/components/premium/EditionHomePreview.kt").readText()

        assertThat(mainActivity).contains("LAYOUT_IN_DISPLAY_CUTOUT_MODE")
        assertThat(components).contains("fun ConfigureEdgeToEdgeDialogWindow")
        assertThat(components).contains("DialogWindowProvider")
        assertThat(timePicker).contains("ConfigureEdgeToEdgeDialogWindow(")
        assertThat(timePicker).doesNotContain(".statusBarsPadding()")
        assertThat(editionPreview).contains("ConfigureEdgeToEdgeDialogWindow(")
    }

    @Test
    fun `premium screen restores compact pricing-first layout with minimal gold and collapsible sections`() {
        val root = resolveRepoRoot()
        val premium = File(
            root,
            "app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt"
        ).readText()

        // Copy moved into res/values/strings.xml (hi/ur/ru as well); the layout invariant is that
        // this screen reads those three strings from resources.
        assertThat(premium).contains("R.string.ui_choose_your")
        assertThat(premium).contains("R.string.ui_experience")
        assertThat(premium).contains("R.string.ui_continue_free")
        assertThat(premium).contains("R.drawable.executing_logo")
        assertThat(premium).contains("EditionPreviewCarousel(")
        assertThat(premium).contains("FullScreenEditionPreview(")
        assertThat(premium).contains("ExecutingSystemBarsEffect(")
        assertThat(premium).doesNotContain("PremiumHeroCenterpiece")
        assertThat(premium).doesNotContain("LaunchOfferBanner")
        assertThat(premium).doesNotContain("PremiumTrialSlot")
        assertThat(premium).doesNotContain(".statusBarsPadding()")
        assertThat(premium).doesNotContain(".navigationBarsPadding()")
    }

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
    fun `manifest, ShareReceiver, ViewModel, and QuickInbox widget XML preserve privacy boundaries and post-OCR fixes`() {
        val root = resolveRepoRoot()
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertThat(manifest).contains("android.permission.INTERNET")
        assertThat(manifest).doesNotContain("com.google.android.gms.permission.AD_ID")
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

        val shareActivity = File(root, "app/src/main/java/in/evorez/executing/ShareReceiverActivity.kt").readText()
        assertThat(shareActivity).contains("settings.shareDefaultDestination == \"READ_LATER\"")
        assertThat(shareActivity).contains("InboxTileService.requestRefresh")

        val viewModel = File(root, "app/src/main/java/in/evorez/executing/ui/ExecutingViewModel.kt").readText()
        assertThat(viewModel).contains("InboxTileService.requestRefresh(app)")
    }
}
