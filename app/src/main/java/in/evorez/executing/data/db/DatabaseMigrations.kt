package `in`.evorez.executing.data.db

import androidx.room.migration.Migration

/**
 * Explicit non-destructive database migrations for EXECUTING.
 * Future schema bumps (v1 -> v2, etc.) MUST register deterministic SQL migrations here.
 * Destructive fallback migrations are intentionally prohibited.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
