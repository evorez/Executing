package `in`.evorez.executing

import `in`.evorez.executing.data.backup.CloudBackupWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The roadmap promises "latest three snapshots" and the code kept five. The rule now lives in one
 * pure function so the promise and the behaviour cannot drift again, and so the nasty cases are
 * pinned: a user's own files, a tie in timestamps, and the file that was just written.
 */
class CloudBackupRetentionTest {

    private fun backup(name: String, modified: Long, id: String = name) =
        CloudBackupWriter.VersionedBackupRef(
            uriString = "content://drive/$id",
            displayName = name,
            lastModifiedMillis = modified
        )

    @Test
    fun `three is the number, not five`() {
        assertEquals(3, CloudBackupWriter.MAX_VERSIONED_BACKUPS)
    }

    @Test
    fun `under the limit nothing is deleted`() {
        val entries = listOf(
            backup("executing_backup_20261224_100000.execbak", 3),
            backup("executing_backup_20261224_090000.execbak", 2),
            backup("executing_backup_20261224_080000.execbak", 1)
        )
        assertTrue(CloudBackupWriter.selectVersionedBackupsToDelete(entries, keepUriString = null).isEmpty())
    }

    @Test
    fun `the oldest files past the limit are the ones that go`() {
        val entries = (1..5).map { backup("executing_backup_2026122${it}_090000.execbak", it.toLong()) }
        val doomed = CloudBackupWriter.selectVersionedBackupsToDelete(entries, keepUriString = null)

        assertEquals(2, doomed.size)
        assertTrue(doomed.contains("content://drive/executing_backup_20261221_090000.execbak"))
        assertTrue(doomed.contains("content://drive/executing_backup_20261222_090000.execbak"))
    }

    @Test
    fun `the file just written is never deleted, even if it looks oldest`() {
        // a clock that jumped backwards: the new file carries the oldest timestamp
        val justWritten = backup("executing_backup_20261201_090000.execbak", modified = 0)
        val others = (1..4).map { backup("executing_backup_2026120${it + 1}_090000.execbak", it.toLong()) }
        val doomed = CloudBackupWriter.selectVersionedBackupsToDelete(
            entries = others + justWritten,
            keepUriString = justWritten.uriString
        )
        assertFalse(doomed.contains(justWritten.uriString))
        assertEquals(2, doomed.size)
    }

    @Test
    fun `a user's own file in the same folder is never touched`() {
        val entries = listOf(
            backup("executing_backup_20261224_100000.execbak", 5),
            backup("executing_backup_20261224_090000.execbak", 4),
            backup("executing_backup_20261224_080000.execbak", 3),
            backup("my-own-backup.execbak", 1),
            backup("holiday-photos.zip", 0)
        )
        val doomed = CloudBackupWriter.selectVersionedBackupsToDelete(entries, keepUriString = null)
        assertFalse("only app-managed names are candidates", doomed.contains("content://drive/my-own-backup.execbak"))
        assertFalse(doomed.contains("content://drive/holiday-photos.zip"))
    }

    @Test
    fun `equal timestamps break the tie by name so the result is stable`() {
        val entries = listOf(
            backup("executing_backup_20261224_100000.execbak", 7),
            backup("executing_backup_20261224_090000.execbak", 7),
            backup("executing_backup_20261224_080000.execbak", 7),
            backup("executing_backup_20261224_070000.execbak", 7)
        )
        val first = CloudBackupWriter.selectVersionedBackupsToDelete(entries, keepUriString = null)
        val second = CloudBackupWriter.selectVersionedBackupsToDelete(entries.reversed(), keepUriString = null)
        assertEquals(first, second)
        assertEquals(listOf("content://drive/executing_backup_20261224_070000.execbak"), first)
    }

    @Test
    fun `json versions are pruned by the same rule as execbak`() {
        val entries = listOf(
            backup("executing_backup_20261224_100000.json", 5),
            backup("executing_backup_20261224_090000.json", 4),
            backup("executing_backup_20261224_080000.json", 3),
            backup("executing_backup_20261224_070000.json", 2)
        )
        assertEquals(1, CloudBackupWriter.selectVersionedBackupsToDelete(entries, keepUriString = null).size)
    }
}
