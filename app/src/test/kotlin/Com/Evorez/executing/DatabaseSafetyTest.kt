package Com.Evorez.executing

import android.database.sqlite.SQLiteDatabase
import Com.Evorez.executing.data.ExecutingDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseSafetyTest {
    @Test
    fun unknownSchemaFailsClosedInsteadOfDeletingExistingTables() {
        val context = RuntimeEnvironment.getApplication()
        val file = context.getDatabasePath("non_destructive_migration.db")
        file.parentFile?.mkdirs()
        deleteDatabaseFiles(file)
        val sqlite = SQLiteDatabase.openOrCreateDatabase(file, null)
        sqlite.execSQL("PRAGMA user_version = 1")
        sqlite.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        sqlite.execSQL("INSERT INTO room_master_table (id, identity_hash) VALUES (42, 'not-the-expected-schema')")
        sqlite.execSQL("CREATE TABLE precious (value TEXT)")
        sqlite.execSQL("INSERT INTO precious (value) VALUES ('keep me')")
        sqlite.close()

        val database = ExecutingDatabase.createForTest(context, file.name)
        var failed = false
        try {
            database.openHelper.writableDatabase
        } catch (_: Exception) {
            failed = true
        }
        database.close()
        assertTrue("An unknown Room schema must not be destructively recreated", failed)

        val check = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        val cursor = check.rawQuery("SELECT value FROM precious", null)
        assertTrue(cursor.moveToFirst())
        assertEquals("keep me", cursor.getString(0))
        cursor.close()
        check.close()
        deleteDatabaseFiles(file)
    }

    private fun deleteDatabaseFiles(file: File) {
        listOf(file, File(file.path + "-wal"), File(file.path + "-shm")).forEach { it.delete() }
    }
}