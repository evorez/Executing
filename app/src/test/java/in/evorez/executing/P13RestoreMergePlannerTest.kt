package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupDataBody
import `in`.evorez.executing.data.backup.BackupEnvelope
import `in`.evorez.executing.data.backup.RestoreMergePlanner
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import kotlinx.serialization.json.Json
import org.junit.Test

/**
 * P1.3 — merge-mode restore rules, exercised as pure logic (no Android, no database).
 *
 * These are the guarantees the owner asked for in Change 4:
 *  - merging never duplicates a habit, task, journal entry or tracker,
 *  - merging the same backup twice is idempotent,
 *  - local records win when they are not older than the incoming copy,
 *  - brand-new records get fresh ids so foreign keys stay valid.
 */
class P13RestoreMergePlannerTest {

    private fun habit(id: Long, name: String, createdAt: Long = 1_000L) = HabitEntity(
        id = id,
        name = name,
        startDateIso = "2025-01-01",
        createdAtMillis = createdAt
    )

    private fun task(id: Long, title: String, date: String = "2025-01-02", createdAt: Long = 1_000L) =
        TaskEntity(id = id, title = title, dateIso = date, createdAtMillis = createdAt)

    private fun journal(id: Long, date: String, title: String, updated: Long = 1_000L) =
        JournalEntryEntity(id = id, dateIso = date, title = title, content = "body-$id", updatedAtMillis = updated)

    private fun tracker(id: Long, key: String, unit: String = "glasses", target: Double? = 8.0) =
        PersonalTrackerEntity(
            id = id,
            key = key,
            name = key.replaceFirstChar { it.uppercase() },
            unit = unit,
            dailyTarget = target
        )

    private fun body(
        habits: List<HabitEntity> = emptyList(),
        tasks: List<TaskEntity> = emptyList(),
        journals: List<JournalEntryEntity> = emptyList(),
        trackers: List<PersonalTrackerEntity> = emptyList(),
        goals: List<GoalEntity> = emptyList()
    ) = BackupDataBody(
        goals = goals,
        habits = habits,
        tasks = tasks,
        journalEntries = journals,
        personalTrackers = trackers
    )

    @Test
    fun mergingTheSameBackupTwiceChangesNothing() {
        val existing = body(habits = listOf(habit(1, "Meditate")))
        val incoming = body(
            habits = listOf(habit(1, "Meditate"), habit(2, "Read 20 pages")),
            tasks = listOf(task(1, "Pay bill")),
            journals = listOf(journal(1, "2025-01-05", "Morning")),
            trackers = listOf(tracker(1, "water", unit = "glasses", target = 8.0))
        )

        val first = RestoreMergePlanner.merge(existing, incoming)
        assertThat(first.body.habits).hasSize(2) // existing + one new, no duplicate of "Meditate"
        assertThat(first.body.tasks).hasSize(1)
        assertThat(first.body.journalEntries).hasSize(1)

        // Second merge of the exact same file must be a no-op.
        val second = RestoreMergePlanner.merge(first.body, incoming)
        assertThat(second.body.habits).hasSize(2)
        assertThat(second.body.tasks).hasSize(1)
        assertThat(second.body.journalEntries).hasSize(1)
        assertThat(second.body.personalTrackers).hasSize(1)
        assertThat(second.addedRecords).isEqualTo(0)
        assertThat(second.updatedRecords).isEqualTo(0)
    }

    @Test
    fun newRecordsGetFreshIdsAndNeverCollide() {
        val existing = body(habits = listOf(habit(1, "Meditate")))
        val incoming = body(habits = listOf(habit(1, "Read 20 pages"), habit(2, "Stretch")))

        val merged = RestoreMergePlanner.merge(existing, incoming).body

        assertThat(merged.habits).hasSize(3)
        val ids = merged.habits.map { it.id }
        assertThat(ids).containsNoDuplicates()
        // The local row keeps its id; everything else is above the local maximum.
        assertThat(merged.habits.first { it.name == "Meditate" }.id).isEqualTo(1L)
        assertThat(merged.habits.filter { it.id != 1L }.all { it.id > 1L }).isTrue()
    }

    @Test
    fun identicalContentIsNotDuplicatedEvenWhenIdsDiffer() {
        // Same habit saved on two devices: different ids, same identity.
        val existing = body(habits = listOf(habit(7, "Meditate")))
        val incoming = body(habits = listOf(habit(42, "Meditate")))

        val merged = RestoreMergePlanner.merge(existing, incoming).body

        assertThat(merged.habits).hasSize(1)
        assertThat(merged.habits.single().id).isEqualTo(7L)
    }

    @Test
    fun newerIncomingRecordWinsButKeepsTheLocalId() {
        val existing = body(journals = listOf(journal(3, "2025-02-01", "Evening", updated = 1_000L)))
        val incoming = body(journals = listOf(journal(99, "2025-02-01", "Evening", updated = 5_000L)))

        val merged = RestoreMergePlanner.merge(existing, incoming).body

        assertThat(merged.journalEntries).hasSize(1)
        val entry = merged.journalEntries.single()
        assertThat(entry.id).isEqualTo(3L)          // local id kept, references stay valid
        assertThat(entry.content).isEqualTo("body-99") // newer content won
    }

    @Test
    fun localTrackerConfigurationAlwaysWins() {
        val existing = body(trackers = listOf(tracker(1, "water", unit = "glasses", target = 10.0)))
        val incoming = body(trackers = listOf(tracker(5, "water", unit = "litres", target = 2.0)))

        val merged = RestoreMergePlanner.merge(existing, incoming).body

        assertThat(merged.personalTrackers).hasSize(1)
        assertThat(merged.personalTrackers.single().unit).isEqualTo("glasses")
        assertThat(merged.personalTrackers.single().dailyTarget).isEqualTo(10.0)
    }

    @Test
    fun settingsAreNeverReplacedByAMerge() {
        val existing = body()
        val incoming = BackupDataBody(settings = AppSettings(appLockEnabled = false))

        val merged = RestoreMergePlanner.merge(existing, incoming).body

        // existing.settings is the device's own settings object, untouched by the backup.
        assertThat(merged.settings).isEqualTo(existing.settings)
    }

    @Test
    fun backupsWithoutAppVersionStillDecode() {
        // A 1.0.0.4 payload has no appVersionName field; it must keep restoring.
        val legacyPayload = """
            {"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":2,
             "exportedAtMillis":1700000000000,"checksumSha256":"abc","data":{}}
        """.trimIndent()
        val envelope = Json { ignoreUnknownKeys = true }.decodeFromString(BackupEnvelope.serializer(), legacyPayload)
        assertThat(envelope.appVersionName).isEmpty()
        assertThat(envelope.schemaVersion).isEqualTo(2)
    }
}
