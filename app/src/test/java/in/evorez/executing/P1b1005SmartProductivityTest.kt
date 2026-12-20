package `in`.evorez.executing

import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.InboxFilter
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.navigation.DeepLinkValidator
import `in`.evorez.executing.ui.navigation.ValidatedDeepLink
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b1005SmartProductivityTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)
    private val fixedClock = FixedExecutingClock(fixedDate)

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
        repo = ExecutingRepository(db, clock = fixedClock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // --- 1. InboxEngine Domain Logic ---

    @Test
    fun `sanitizeText strips invisible control chars and bounds length`() {
        val dirty = "Buy\u0000 milk\u0007 and\u001B eggs\n  Call mom\t"
        val cleaned = InboxEngine.sanitizeText(dirty, maxLength = 40)
        assertThat(cleaned).isEqualTo("Buy milk and eggs\n  Call mom")
        assertThat(InboxEngine.sanitizeText("a".repeat(200), maxLength = 50).length).isEqualTo(50)
    }

    @Test
    fun `extractSafeHttpUrl accepts http and https while rejecting unsafe schemes`() {
        assertThat(InboxEngine.extractSafeHttpUrl("Read https://example.com/article?id=1."))
            .isEqualTo("https://example.com/article?id=1")
        assertThat(InboxEngine.extractSafeHttpUrl("Visit http://docs.local/page)"))
            .isEqualTo("http://docs.local/page")
        assertThat(InboxEngine.extractSafeHttpUrl("javascript:alert(1)")).isNull()
        assertThat(InboxEngine.extractSafeHttpUrl("file:///etc/passwd")).isNull()
        assertThat(InboxEngine.extractSafeHttpUrl("content://media/external/images/1")).isNull()
    }

    @Test
    fun `classify detects links read later tasks and thoughts accurately`() {
        assertThat(InboxEngine.classify("https://developer.android.com/guide")).isEqualTo(InboxItemKind.READ_LATER)
        assertThat(InboxEngine.classify("Buy groceries tomorrow")).isEqualTo(InboxItemKind.TASK)
        assertThat(InboxEngine.classify("Maybe explore Rust macros sometime")).isEqualTo(InboxItemKind.THOUGHT)
    }

    @Test
    fun `extractSharedPayload handles subject URL and empty inputs safely`() {
        val shared = InboxEngine.extractSharedPayload(
            rawExtraText = "https://kotlinlang.org/docs/coroutines-overview.html",
            rawExtraSubject = "Kotlin Coroutines Guide"
        )
        assertThat(shared.isValid).isTrue()
        assertThat(shared.extractedUrl).isEqualTo("https://kotlinlang.org/docs/coroutines-overview.html")
        assertThat(shared.suggestedKind).isEqualTo(InboxItemKind.READ_LATER)

        val empty = InboxEngine.extractSharedPayload("   \u0000 ", null)
        assertThat(empty.isValid).isFalse()
    }

    @Test
    fun `findDuplicate normalizes whitespace and case`() {
        val existing = listOf(
            InboxItemEntity(id = 1, content = "Submit   lab report")
        )
        assertThat(InboxEngine.findDuplicate("submit lab report", existing)?.id).isEqualTo(1L)
        assertThat(InboxEngine.findDuplicate("submit physics homework", existing)).isNull()
    }

    @Test
    fun `filterAndSort keeps pinned items first and applies kind and query filters`() {
        val items = listOf(
            InboxItemEntity(id = 1, content = "Unpinned older", itemKind = InboxItemKind.THOUGHT, isPinned = false, createdAtMillis = 100L),
            InboxItemEntity(id = 2, content = "Pinned task", itemKind = InboxItemKind.TASK, isPinned = true, createdAtMillis = 50L),
            InboxItemEntity(id = 3, content = "Article link", itemKind = InboxItemKind.READ_LATER, sourceUrl = "https://example.com", createdAtMillis = 200L)
        )
        val sortedAll = InboxEngine.filterAndSort(items, InboxFilter.ALL, "")
        assertThat(sortedAll.map { it.id }).containsExactly(2L, 3L, 1L).inOrder()
        assertThat(InboxEngine.filterAndSort(items, InboxFilter.LINKS, "").map { it.id }).containsExactly(3L)
        assertThat(InboxEngine.filterAndSort(items, InboxFilter.PINNED, "").map { it.id }).containsExactly(2L)
        assertThat(InboxEngine.filterAndSort(items, InboxFilter.ALL, "article").map { it.id }).containsExactly(3L)
    }

    @Test
    fun `eveningReview gating respects count enabled flag time dismissal and quiet hours`() {
        val base = AppSettings(
            eveningInboxReviewEnabled = true,
            eveningInboxReviewHour = 20,
            eveningInboxReviewMinute = 0,
            quietHoursEnabled = true,
            quietHoursStartMinutes = 22 * 60,
            quietHoursEndMinutes = 7 * 60
        )
        assertThat(InboxEngine.shouldPromptEveningReview(0, base, 20 * 60 + 30, "2026-12-11")).isFalse()
        assertThat(InboxEngine.shouldPromptEveningReview(3, base, 19 * 60 + 59, "2026-12-11")).isFalse()
        assertThat(InboxEngine.shouldPromptEveningReview(3, base, 20 * 60 + 15, "2026-12-11")).isTrue()
        assertThat(InboxEngine.shouldPromptEveningReview(3, base, 22 * 60 + 30, "2026-12-11")).isFalse()
        assertThat(
            InboxEngine.shouldPromptEveningReview(
                3,
                base.copy(lastDismissedEveningInboxDateIso = "2026-12-11"),
                20 * 60 + 30,
                "2026-12-11"
            )
        ).isFalse()
    }

    // --- 2. Repository Conversions & Undo ---

    @Test
    fun `convertInboxItemsToTasks creates dated ONCE tasks removes inbox source and supports full Undo`() = runTest {
        val id1 = repo.saveInboxItem(InboxItemEntity(content = "Prepare slides", itemKind = InboxItemKind.TASK))
        val id2 = repo.saveInboxItem(InboxItemEntity(content = "Email advisor", note = "Attach PDF", itemKind = InboxItemKind.TASK))
        val items = repo.getAllInboxItems()
        assertThat(items).hasSize(2)

        val undo = repo.convertInboxItemsToTasks(items, targetDateIso = "2026-12-12", isTopThree = true)
        assertThat(undo.createdHabitIds).hasSize(2)
        assertThat(repo.getAllInboxItems()).isEmpty()
        val createdHabits = repo.getAllHabits()
        assertThat(createdHabits).hasSize(2)
        assertThat(createdHabits.all { it.scheduleType == ScheduleType.ONCE && it.startDateIso == "2026-12-12" && it.isTopThree }).isTrue()

        repo.undoInboxConversion(undo)
        assertThat(repo.getAllHabits()).isEmpty()
        assertThat(repo.getAllInboxItems().map { it.content }).containsExactly("Prepare slides", "Email advisor")
        assertThat(id1).isGreaterThan(0L)
        assertThat(id2).isGreaterThan(0L)
    }

    @Test
    fun `convertInboxItemToHabit creates recurring habit with zero artificial completions and supports Undo`() = runTest {
        repo.saveInboxItem(InboxItemEntity(content = "Read 20 pages", itemKind = InboxItemKind.THOUGHT))
        val item = repo.getAllInboxItems().single()

        val undo = repo.convertInboxItemToHabit(item, scheduleType = ScheduleType.DAILY)
        assertThat(undo.createdHabitIds).hasSize(1)
        assertThat(repo.getAllInboxItems()).isEmpty()
        assertThat(db.habitLogDao().getAllLogs()).isEmpty()
        val habit = repo.getAllHabits().single()
        assertThat(habit.name).isEqualTo("Read 20 pages")
        assertThat(habit.scheduleType).isEqualTo(ScheduleType.DAILY)

        repo.undoInboxConversion(undo)
        assertThat(repo.getAllHabits()).isEmpty()
        assertThat(repo.getAllInboxItems()).hasSize(1)
    }

    @Test
    fun `convertInboxItemsToJournal creates a separate journal entry without overwriting existing ones`() = runTest {
        repo.saveJournalEntryImmediate(
            JournalEntryEntity(
                dateIso = "2026-12-11",
                title = "Existing Entry",
                content = "Keep me intact",
                style = JournalStyle.PERSONAL_THOUGHTS
            )
        )
        repo.saveInboxItem(InboxItemEntity(content = "Reflection from evening walk"))
        val inboxItem = repo.getAllInboxItems().single()

        val undo = repo.convertInboxItemsToJournal(listOf(inboxItem), dateIso = "2026-12-11")
        assertThat(undo.createdJournalId).isNotNull()
        val journals = db.journalDao().getAllEntries()
        assertThat(journals).hasSize(2)
        assertThat(journals.any { it.title == "Existing Entry" && it.content == "Keep me intact" }).isTrue()
        assertThat(journals.any { it.content.contains("Reflection from evening walk") }).isTrue()

        repo.undoInboxConversion(undo)
        assertThat(db.journalDao().getAllEntries()).hasSize(1)
        assertThat(repo.getAllInboxItems()).hasSize(1)
    }

    @Test
    fun `bulkSetInboxKind and bulk delete update and undo cleanly`() = runTest {
        val a = repo.saveInboxItem(InboxItemEntity(content = "Thought A", itemKind = InboxItemKind.THOUGHT))
        val b = repo.saveInboxItem(InboxItemEntity(content = "Thought B", itemKind = InboxItemKind.THOUGHT))

        val prev = repo.bulkSetInboxKind(listOf(a, b), InboxItemKind.READ_LATER)
        assertThat(prev).hasSize(2)
        assertThat(repo.getAllInboxItems().all { it.itemKind == InboxItemKind.READ_LATER }).isTrue()

        val deleted = repo.deleteInboxItems(listOf(a, b))
        assertThat(deleted).hasSize(2)
        assertThat(repo.getAllInboxItems()).isEmpty()

        repo.restoreInboxItems(deleted)
        assertThat(repo.getAllInboxItems()).hasSize(2)
    }

    // --- 3. Deep Links, Share Intent & Platform Wiring ---

    @Test
    fun `DeepLinkValidator accepts new Inbox Quick Capture Smart Paste and Timetable routes`() {
        listOf("quick_capture", "inbox", "inbox_review", "smart_paste", "timetable_import").forEach { route ->
            assertThat(DeepLinkValidator.parseRoute(route)).isEqualTo(ValidatedDeepLink.Static(route))
        }
        assertThat(DeepLinkValidator.parseRoute("evil_route")).isNull()
    }

    @Test
    fun `ShareReceiverActivity handles ACTION_SEND and ACTION_SEND_MULTIPLE without crashing`() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Study link")
            putExtra(Intent.EXTRA_TEXT, "https://example.org/notes")
        }
        val controller = Robolectric.buildActivity(ShareReceiverActivity::class.java, sendIntent).create()
        assertThat(controller.get()).isNotNull()

        val multiIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "text/plain"
            putStringArrayListExtra(Intent.EXTRA_TEXT, arrayListOf("Item 1", "Item 2"))
        }
        controller.newIntent(multiIntent)
        assertThat(controller.get().intent.action).isEqualTo(Intent.ACTION_SEND_MULTIPLE)
    }

    @Test
    fun `manifest and xml resources expose ShareReceiver InboxTile QuickInboxWidget and Shortcuts with zero forbidden permissions`() {
        val root = resolveRepoRoot()
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()

        assertThat(manifest).doesNotContain("android.permission.INTERNET")
        assertThat(manifest).doesNotContain("android.permission.CAMERA")
        assertThat(manifest).contains("ShareReceiverActivity")
        assertThat(manifest).contains("android.intent.action.SEND")
        assertThat(manifest).contains("InboxTileService")
        assertThat(manifest).contains("QuickInboxWidgetReceiver")
        assertThat(manifest).contains("android.app.shortcuts")

        val shortcutsXml = File(root, "app/src/main/res/xml/shortcuts.xml").readText()
        assertThat(shortcutsXml).contains("quick_capture")
        assertThat(shortcutsXml).contains("timetable_import")

        val filePathsXml = File(root, "app/src/main/res/xml/file_paths.xml").readText()
        assertThat(filePathsXml).contains("timetable_tmp/")
    }

    @Test
    fun `SmartProductivityActionStrip is wired across all six editions`() {
        val root = resolveRepoRoot()
        listOf(
            "app/src/main/java/in/evorez/executing/ui/screens/home/HomeScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/neon/NeonScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/vertex/VertexScreens.kt"
        ).forEach { rel ->
            val src = File(root, rel).readText()
            assertThat(src).contains("SmartProductivityActionStrip")
        }
    }
}
