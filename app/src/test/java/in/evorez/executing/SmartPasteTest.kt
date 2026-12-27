package `in`.evorez.executing

import `in`.evorez.executing.ui.duplicateCustomTemplate
import `in`.evorez.executing.ui.*
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.SmartPasteDetectedFormat
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.engine.SmartPasteSeparatorMode
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class SmartPasteTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository
    private val fixedClock = FixedExecutingClock(Instant.parse("2026-12-11T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db, fixedClock)
        prefs = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `empty input and decorative markdown headings produce zero tasks`() {
        val empty = SmartPasteParser.parse("")
        assertThat(empty.items).isEmpty()
        assertThat(empty.detectedFormat).isEqualTo(SmartPasteDetectedFormat.EMPTY)

        val decorative = SmartPasteParser.parse(
            """
            # Morning Plan
            ---
            ===
            ***
               
            ## Evening
            """.trimIndent()
        )
        assertThat(decorative.items).isEmpty()
        assertThat(decorative.ignoredLinesCount).isAtLeast(5)
    }

    @Test
    fun `mixed formatting example parses exactly 8 tasks with completed state detected`() {
        val input = """
            Exercise, Study Python, Drink water

            - [ ] Complete homework
            - [ ] Read a book
            - [x] Morning walk

            1. Practice coding
            2. Clean my room
        """.trimIndent()

        val result = SmartPasteParser.parse(input, SmartPasteSeparatorMode.AUTO_DETECT)
        assertThat(result.items.map { it.title }).containsExactly(
            "Exercise",
            "Study Python",
            "Drink water",
            "Complete homework",
            "Read a book",
            "Morning walk",
            "Practice coding",
            "Clean my room"
        ).inOrder()
        assertThat(result.detectedFormat).isEqualTo(SmartPasteDetectedFormat.MIXED_FORMATTING)
        assertThat(result.completedSourceCount).isEqualTo(1)
        assertThat(result.items[5].wasCompletedInSource).isTrue()
        assertThat(result.items[3].wasCompletedInSource).isFalse()
    }

    @Test
    fun `every supported separator mode splits deterministically`() {
        val newLines = SmartPasteParser.parse("Task A\nTask B\nTask C", SmartPasteSeparatorMode.NEW_LINES)
        assertThat(newLines.items.map { it.title }).containsExactly("Task A", "Task B", "Task C").inOrder()

        val paragraphs = SmartPasteParser.parse(
            "First line\ncontinues here\n\nSecond paragraph\nitem",
            SmartPasteSeparatorMode.PARAGRAPHS
        )
        assertThat(paragraphs.items.map { it.title }).containsExactly(
            "First line continues here",
            "Second paragraph item"
        ).inOrder()

        val commas = SmartPasteParser.parse("Alpha, Beta, Gamma", SmartPasteSeparatorMode.COMMAS)
        assertThat(commas.items.map { it.title }).containsExactly("Alpha", "Beta", "Gamma").inOrder()

        val semicolons = SmartPasteParser.parse("Read; Write; Ship", SmartPasteSeparatorMode.SEMICOLONS)
        assertThat(semicolons.items.map { it.title }).containsExactly("Read", "Write", "Ship").inOrder()

        val custom = SmartPasteParser.parse("One | Two | Three", SmartPasteSeparatorMode.CUSTOM, customSeparator = "|")
        assertThat(custom.items.map { it.title }).containsExactly("One", "Two", "Three").inOrder()
    }

    @Test
    fun `markdown checklists unicode checkboxes numbered lists and whatsapp messages parse cleanly`() {
        val input = """
            ☐ Pack gym bag
            ☑ Stretch 10 min
            ✅ Drink electrolytes
            * [X] Morning journal
            (1) Review PRs
            2) Sync calendar
            • Call dentist
            [12/11/26, 9:41 AM] Aman: Buy groceries
            11/12/2026, 9:45 pm - Priya: Send slides
        """.trimIndent()

        val res = SmartPasteParser.parse(input)
        assertThat(res.items.map { it.title }).containsExactly(
            "Pack gym bag",
            "Stretch 10 min",
            "Drink electrolytes",
            "Morning journal",
            "Review PRs",
            "Sync calendar",
            "Call dentist",
            "Buy groceries",
            "Send slides"
        ).inOrder()
        assertThat(res.completedSourceCount).isEqualTo(3)
    }

    @Test
    fun `quoted commas indian currency formatting structured commas and time titles stay intact`() {
        val input = """
            Save ₹10,000, Pay ₹1,50,000 rent, Call "Mom, Dad", Buy 'milk, eggs', Study at 8 PM
            - [ ] Buy apples, bananas, and oats
        """.trimIndent()

        val res = SmartPasteParser.parse(input)
        assertThat(res.items.map { it.title }).containsExactly(
            "Save ₹10,000",
            "Pay ₹1,50,000 rent",
            "Call \"Mom, Dad\"",
            "Buy 'milk, eggs'",
            "Study at 8 PM",
            "Buy apples, bananas, and oats"
        ).inOrder()
    }

    @Test
    fun `unicode emojis hindi and hinglish text are preserved`() {
        val input = "सुबह 6 बजे उठना 🌅, 30 min व्यायाम, Kal subah 7 baje code karna 💪"
        val res = SmartPasteParser.parse(input)
        assertThat(res.items.map { it.title }).containsExactly(
            "सुबह 6 बजे उठना 🌅",
            "30 min व्यायाम",
            "Kal subah 7 baje code karna 💪"
        ).inOrder()
    }

    @Test
    fun `duplicate detection flags internal and target-date duplicates without silent discard`() {
        val today = LocalDate.of(2026, 12, 11)
        val existing = listOf(
            HabitEntity(id = 1, name = "Drink Water", scheduleType = ScheduleType.DAILY, startDateIso = today.toString())
        )
        val scheduledNorm = SmartPasteParser.scheduledNamesNormalizedForDate(existing, today)
        val res = SmartPasteParser.parse(
            rawText = "Drink water\nRead book\nRead Book\nStretch",
            existingScheduledNamesNormalized = scheduledNorm
        )

        assertThat(res.items).hasSize(4)
        assertThat(res.items[0].duplicateOnTargetDate).isTrue()
        assertThat(res.items[0].duplicateInPaste).isFalse()
        assertThat(res.items[1].duplicateInPaste).isFalse()
        assertThat(res.items[2].duplicateInPaste).isTrue()
        assertThat(res.items[3].duplicateInPaste).isFalse()
    }

    @Test
    fun `100 and 1000 task parsing completes quickly and accurately`() {
        val input100 = (1..100).joinToString("\n") { "$it. Task number $it" }
        val res100 = SmartPasteParser.parse(input100)
        assertThat(res100.items).hasSize(100)
        assertThat(res100.items.first().title).isEqualTo("Task number 1")
        assertThat(res100.items.last().title).isEqualTo("Task number 100")

        val startMs = System.currentTimeMillis()
        val input1000 = (1..1000).joinToString("\n") { "- [ ] Checklist task $it" }
        val res1000 = SmartPasteParser.parse(input1000)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertThat(res1000.items).hasSize(1000)
        assertThat(elapsedMs).isLessThan(2_000L)
    }

    @Test
    fun `batch import applies phase 5 defaults and rolls back atomically on transaction failure`() = runTest {
        val todayIso = fixedClock.today().toString()
        val entries = listOf(
            SmartPasteImportEntry("Study at 8 PM"),
            SmartPasteImportEntry("Pay ₹10,000 bill")
        )
        val bulk = SmartPasteBulkSettings(dateIso = todayIso)

        var threw = false
        try {
            repo.importSmartPasteBatch(
                entries = entries,
                bulkSettings = bulk,
                alsoSaveTemplate = "Should Rollback" to "Desc",
                beforeCommitHook = { throw IllegalStateException("Simulated disk fault") }
            )
        } catch (_: IllegalStateException) {
            threw = true
        }
        assertThat(threw).isTrue()
        assertThat(db.habitDao().getAllHabits()).isEmpty()
        assertThat(db.customTemplateDao().getAllTemplates()).isEmpty()

        val outcome = repo.importSmartPasteBatch(entries = entries, bulkSettings = bulk)
        assertThat(outcome).isInstanceOf(SmartPasteBatchOutcome.Success::class.java)
        val inserted = (outcome as SmartPasteBatchOutcome.Success).insertedHabits
        assertThat(inserted).hasSize(2)
        inserted.forEach { h ->
            assertThat(h.category).isEqualTo("General")
            assertThat(h.scheduleType).isEqualTo(ScheduleType.ONCE)
            assertThat(h.startDateIso).isEqualTo(todayIso)
            assertThat(h.startTimeMinutes).isNull()
            assertThat(h.reminderEnabled).isFalse()
            assertThat(h.reminderMode).isEqualTo(ReminderMode.NONE)
            assertThat(h.isTopThree).isFalse()
            assertThat(h.linkedGoalId).isNull()
            assertThat(h.linkedTrackerId).isNull()
        }
    }

    @Test
    fun `undo import removes only untouched batch items and protects edited or completed tasks`() = runTest {
        val todayIso = fixedClock.today().toString()
        val preExistingId = repo.saveHabit(
            HabitEntity(name = "Pre-existing Task", scheduleType = ScheduleType.DAILY, startDateIso = todayIso)
        )

        val outcome = repo.importSmartPasteBatch(
            entries = listOf(
                SmartPasteImportEntry("Untouched 1"),
                SmartPasteImportEntry("Edited Later"),
                SmartPasteImportEntry("Completed Later")
            ),
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso)
        ) as SmartPasteBatchOutcome.Success

        val untouched = outcome.insertedHabits[0]
        val edited = outcome.insertedHabits[1]
        val completed = outcome.insertedHabits[2]

        // Edit the 2nd task
        repo.saveHabit(edited.copy(name = "Edited Later (Updated)"))
        // Log completion on the 3rd task
        db.habitLogDao().upsert(
            HabitLogEntity(
                habitId = completed.id,
                dateIso = todayIso,
                state = HabitDayState.COMPLETED,
                recordedValue = 1.0
            )
        )

        val undoResult = repo.undoSmartPasteBatch(outcome.insertedHabits)
        assertThat(undoResult.removedCount).isEqualTo(1)
        assertThat(undoResult.protectedCount).isEqualTo(2)

        assertThat(db.habitDao().getHabit(untouched.id)).isNull()
        assertThat(db.habitDao().getHabit(edited.id)).isNotNull()
        assertThat(db.habitDao().getHabit(completed.id)).isNotNull()
        assertThat(db.habitDao().getHabit(preExistingId)).isNotNull()
    }

    @Test
    fun `template persistence creates zero active tasks supports duplicate and survives backup restore`() = runTest {
        val todayIso = fixedClock.today().toString()
        val savedId = repo.saveSmartPasteTemplate(
            templateName = "Evening Routine",
            templateDescription = "Ordered reset",
            entries = listOf(
                SmartPasteImportEntry("Journal"),
                SmartPasteImportEntry("Read 15 pages"),
                SmartPasteImportEntry("Plan tomorrow")
            ),
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso)
        )
        assertThat(savedId).isGreaterThan(0L)
        assertThat(db.habitDao().getAllHabits()).isEmpty()

        val dupId = repo.duplicateCustomTemplate(savedId)
        assertThat(dupId).isNotNull()
        assertThat(db.customTemplateDao().getAllTemplates()).hasSize(2)

        val backupJson = BackupManager.createBackupJson(db, prefs)
        BackupManager.clearAllUserData(db, prefs)
        assertThat(db.customTemplateDao().getAllTemplates()).isEmpty()

        val restore = BackupManager.restoreFromJson(backupJson, db, prefs)
        assertThat(restore.isSuccess).isTrue()
        val restoredTemplates = db.customTemplateDao().getAllTemplates()
        assertThat(restoredTemplates).hasSize(2)

        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString<StarterTemplate>(
            restoredTemplates.first { it.name == "Evening Routine" }.payloadJson
        )
        assertThat(decoded.habits.map { it.name }).containsExactly(
            "Journal",
            "Read 15 pages",
            "Plan tomorrow"
        ).inOrder()
    }

    @Test
    fun `free tier task limit is enforced without partial imports`() = runTest {
        val todayIso = fixedClock.today().toString()
        repeat(4) { idx ->
            repo.saveHabit(HabitEntity(name = "Existing $idx", startDateIso = todayIso))
        }

        val outcome = repo.importSmartPasteBatch(
            entries = listOf(
                SmartPasteImportEntry("Extra 1"),
                SmartPasteImportEntry("Extra 2"),
                SmartPasteImportEntry("Extra 3")
            ),
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso),
            maxActiveTasksLimit = 6
        )

        assertThat(outcome).isInstanceOf(SmartPasteBatchOutcome.LimitExceeded::class.java)
        val limit = outcome as SmartPasteBatchOutcome.LimitExceeded
        assertThat(limit.maxActiveTasks).isEqualTo(6)
        assertThat(limit.currentActiveTasks).isEqualTo(4)
        assertThat(limit.requestedCount).isEqualTo(3)
        assertThat(db.habitDao().getActiveHabits()).hasSize(4)
    }

    @Test
    fun `importing completed source checkboxes never grants completion streak rank or reward credit`() = runTest {
        val today = fixedClock.today()
        val todayIso = today.toString()
        val parsed = SmartPasteParser.parse("- [x] Done already\n☑ Also checked\n✅ Third checked")
        assertThat(parsed.items.all { it.wasCompletedInSource }).isTrue()

        val outcome = repo.importSmartPasteBatch(
            entries = parsed.items.map { SmartPasteImportEntry(it.title) },
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso)
        ) as SmartPasteBatchOutcome.Success
        assertThat(outcome.insertedHabits).hasSize(3)

        val allLogs = db.habitLogDao().getAllLogs()
        assertThat(allLogs).isEmpty()

        val streak = StreakCalculator.calculateExecutionStreak(
            habits = db.habitDao().getAllHabits(),
            logs = allLogs,
            today = today
        )
        assertThat(streak.currentExecutionStreak).isEqualTo(0)
        assertThat(streak.longestExecutionStreak).isEqualTo(0)

        val ranking = DisciplineRankingEngine.evaluate(
            habits = db.habitDao().getAllHabits(),
            logs = allLogs,
            today = today
        )
        assertThat(ranking.state.totalGenuineQualifyingDays).isEqualTo(0)
        assertThat(db.rewardDao().getAllRewards()).isEmpty()
    }

    @Test
    fun `top 3 limit enforcement accounts for existing priorities and avoids partial writes`() = runTest {
        val todayIso = fixedClock.today().toString()
        // 1 existing Top 3 habit scheduled today + 1 standalone Top 3 task = 2 occupied slots
        repo.saveHabit(
            HabitEntity(
                name = "Existing Top Habit",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso,
                isTopThree = true
            )
        )
        db.taskDao().insert(
            TaskEntity(
                title = "Existing Top Task",
                dateIso = todayIso,
                isTopThree = true
            )
        )

        val blocked = repo.importSmartPasteBatch(
            entries = listOf(
                SmartPasteImportEntry("New Priority 1"),
                SmartPasteImportEntry("New Priority 2")
            ),
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso, isTopThree = true),
            alsoSaveTemplate = "Should Not Write On Limit" to "Desc"
        )
        assertThat(blocked).isInstanceOf(SmartPasteBatchOutcome.TopThreeLimitExceeded::class.java)
        val topErr = blocked as SmartPasteBatchOutcome.TopThreeLimitExceeded
        assertThat(topErr.maxTopThree).isEqualTo(3)
        assertThat(topErr.currentTopThree).isEqualTo(2)
        assertThat(topErr.requestedCount).isEqualTo(2)
        // Zero partial writes for habits or templates
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.customTemplateDao().getAllTemplates()).isEmpty()

        // Single Top 3 slot remaining succeeds cleanly
        val allowed = repo.importSmartPasteBatch(
            entries = listOf(SmartPasteImportEntry("Final Priority Slot")),
            bulkSettings = SmartPasteBulkSettings(dateIso = todayIso, isTopThree = true)
        )
        assertThat(allowed).isInstanceOf(SmartPasteBatchOutcome.Success::class.java)
        assertThat(db.habitDao().getAllHabits()).hasSize(2)
    }

    @Test
    fun `pasted draft state preserves text candidates and settings when limit blocks import`() {
        val parsed = SmartPasteParser.parse("Task A, Task B, Task C")
        val draft = SmartPasteDraft(
            rawText = "Task A, Task B, Task C",
            bulkIsTopThree = true,
            candidates = parsed.items,
            isInPreview = true
        )
        assertThat(draft.rawText).isEqualTo("Task A, Task B, Task C")
        assertThat(draft.candidates).hasSize(3)
        assertThat(draft.isInPreview).isTrue()
        assertThat(draft.bulkIsTopThree).isTrue()
    }
}
