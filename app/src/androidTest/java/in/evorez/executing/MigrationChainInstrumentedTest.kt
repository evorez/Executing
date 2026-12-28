package `in`.evorez.executing

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Executes the v1 → CURRENT_VERSION upgrade chain the way a real user's device does it.
 *
 * `scripts/migration_audit.py` proves the chain *statically* (contiguous versions, every migration
 * registered, no destructive fallback). This test is the dynamic half: it opens each version from
 * the exported schema and validates the next migration against generated code.
 *
 * It is intentionally guarded by [assumeTrue]: the schema JSONs land in `app/schemas` only after a
 * Gradle build, and this repository (as of 2026-12-24) has no committed schema yet. A green run
 * that skipped is not proof — the skip reason says so explicitly, and the CI log will show it.
 */
@RunWith(AndroidJUnit4::class)
class MigrationChainInstrumentedTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ExecutingDatabase::class.java
    )

    private fun schemaAssetExists(version: Int): Boolean {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        return runCatching { assets.open("$version.json").close() }.isSuccess
    }

    @Test
    fun everyVersionUpgradesToCurrentWithoutDestructiveFallback() {
        assumeTrue(
            "Room schema 1.json is not committed yet — run a Gradle build and commit app/schemas/*.json",
            schemaAssetExists(1) && schemaAssetExists(ExecutingDatabase.CURRENT_VERSION)
        )

        assertTrue(
            "DatabaseMigrations.ALL_MIGRATIONS must cover 1..${ExecutingDatabase.CURRENT_VERSION}",
            DatabaseMigrations.ALL_MIGRATIONS.isNotEmpty()
        )

        for (from in 1 until ExecutingDatabase.CURRENT_VERSION) {
            val dbName = "migration-test-$from.db"
            helper.createDatabase(dbName, from).close()
            val migrated = helper.runMigrationsAndValidate(
                dbName,
                ExecutingDatabase.CURRENT_VERSION,
                true,
                *DatabaseMigrations.ALL_MIGRATIONS
            )
            migrated.close()
            helper.closeWhenFinished(migrated)
        }
    }
}
