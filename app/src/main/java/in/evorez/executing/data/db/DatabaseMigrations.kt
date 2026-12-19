package `in`.evorez.executing.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit non-destructive database migrations for EXECUTING.
 * Destructive fallback migrations are intentionally prohibited.
 */
object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE habits ADD COLUMN startTimeMinutes INTEGER")
            db.execSQL("ALTER TABLE habits ADD COLUMN durationMinutes INTEGER NOT NULL DEFAULT 30")
            db.execSQL("ALTER TABLE habits ADD COLUMN reminderMode TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL("ALTER TABLE habits ADD COLUMN isTopThree INTEGER NOT NULL DEFAULT 0")

            // Preserve existing habit reminder settings in the unified model
            db.execSQL(
                """
                UPDATE habits
                SET startTimeMinutes = reminderTimeMinutes,
                    reminderMode = 'NOTIFICATION'
                WHERE reminderEnabled = 1 AND reminderTimeMinutes IS NOT NULL
                """.trimIndent()
            )

            // Determine current max sortOrder so migrated items append cleanly
            var nextSortOrder = 0
            db.query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM habits").use { c ->
                if (c.moveToFirst()) nextSortOrder = c.getInt(0).coerceAtLeast(0)
            }

            // 1. Migrate legacy planner_blocks into unified habits
            db.query(
                """
                SELECT id, title, category, notes, dateIso, startMinutes, endMinutes,
                       reminderEnabled, recurrenceMask, linkedHabitId, linkedGoalId,
                       isCompleted, createdAtMillis
                FROM planner_blocks
                """.trimIndent()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val title = cursor.getString(1)
                    val category = cursor.getString(2).ifBlank { "Planning" }
                    val notes = cursor.getString(3).orEmpty()
                    val dateIso = cursor.getString(4)
                    val startMin = cursor.getInt(5).coerceIn(0, 1439)
                    val endMin = cursor.getInt(6).coerceIn(startMin + 5, 1440)
                    val duration = (endMin - startMin).coerceAtLeast(15)
                    val reminderOn = cursor.getInt(7) == 1
                    val recurrenceMask = cursor.getInt(8)
                    val linkedHabitId = if (cursor.isNull(9)) null else cursor.getLong(9)
                    val linkedGoalId = if (cursor.isNull(10)) null else cursor.getLong(10)
                    val isCompleted = cursor.getInt(11) == 1
                    val createdAt = cursor.getLong(12)

                    var targetHabitId: Long? = null
                    if (linkedHabitId != null) {
                        db.query("SELECT id, startTimeMinutes FROM habits WHERE id = ?", arrayOf(linkedHabitId)).use { hc ->
                            if (hc.moveToFirst()) {
                                targetHabitId = hc.getLong(0)
                                val existingStart = if (hc.isNull(1)) null else hc.getInt(1)
                                if (existingStart == null) {
                                    val upd = ContentValues().apply {
                                        put("startTimeMinutes", startMin)
                                        put("durationMinutes", duration)
                                        if (reminderOn) {
                                            put("reminderEnabled", 1)
                                            put("reminderTimeMinutes", startMin)
                                            put("reminderMode", "NOTIFICATION")
                                        }
                                    }
                                    db.update("habits", SQLiteDatabase.CONFLICT_ABORT, upd, "id = ?", arrayOf(targetHabitId))
                                }
                            }
                        }
                    }

                    if (targetHabitId == null) {
                        val isRecurring = recurrenceMask != 0
                        val cv = ContentValues().apply {
                            put("name", title)
                            put("description", notes)
                            put("category", category)
                            put("iconKey", "check")
                            put("colorKey", "ACCENT")
                            put("type", "BOOLEAN")
                            put("targetValue", 1.0)
                            put("unit", "")
                            put("scheduleType", if (isRecurring) "SELECTED_WEEKDAYS" else "ONCE")
                            put("scheduleDaysMask", if (isRecurring) recurrenceMask else 127)
                            put("restDaysMask", 0)
                            put("frequencyTarget", 1)
                            put("intervalDays", 2)
                            put("customDatesCsv", "")
                            put("startDateIso", dateIso)
                            putNull("endDateIso")
                            put("startTimeMinutes", startMin)
                            put("durationMinutes", duration)
                            put("reminderEnabled", if (reminderOn) 1 else 0)
                            if (reminderOn) put("reminderTimeMinutes", startMin) else putNull("reminderTimeMinutes")
                            put("reminderMode", if (reminderOn) "NOTIFICATION" else "NONE")
                            put("isTopThree", 0)
                            put("notes", notes)
                            if (linkedGoalId != null) put("linkedGoalId", linkedGoalId) else putNull("linkedGoalId")
                            put("sortOrder", nextSortOrder++)
                            put("isArchived", 0)
                            put("createdAtMillis", createdAt)
                        }
                        targetHabitId = db.insert("habits", SQLiteDatabase.CONFLICT_REPLACE, cv)
                    }

                    if (isCompleted && targetHabitId != null && targetHabitId > 0L) {
                        val logCv = ContentValues().apply {
                            put("habitId", targetHabitId)
                            put("dateIso", dateIso)
                            put("state", "COMPLETED")
                            put("recordedValue", 1.0)
                            put("note", "")
                            put("updatedAtMillis", createdAt)
                        }
                        db.insert("habit_logs", SQLiteDatabase.CONFLICT_IGNORE, logCv)
                    }
                }
            }
            db.execSQL("DELETE FROM planner_blocks")

            // 2. Migrate legacy standalone tasks into unified habits (with Top 3 star preserved)
            db.query(
                """
                SELECT id, title, notes, dateIso, isTopThree, isCompleted, completedAtMillis,
                       linkedHabitId, linkedGoalId, createdAtMillis
                FROM tasks
                """.trimIndent()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val title = cursor.getString(1)
                    val notes = cursor.getString(2).orEmpty()
                    val dateIso = cursor.getString(3)
                    val isTopThree = cursor.getInt(4) == 1
                    val isCompleted = cursor.getInt(5) == 1
                    val completedAt = if (cursor.isNull(6)) null else cursor.getLong(6)
                    val linkedHabitId = if (cursor.isNull(7)) null else cursor.getLong(7)
                    val linkedGoalId = if (cursor.isNull(8)) null else cursor.getLong(8)
                    val createdAt = cursor.getLong(9)

                    var targetHabitId: Long? = null
                    if (linkedHabitId != null) {
                        db.query("SELECT id FROM habits WHERE id = ?", arrayOf(linkedHabitId)).use { hc ->
                            if (hc.moveToFirst()) {
                                targetHabitId = hc.getLong(0)
                                if (isTopThree) {
                                    db.execSQL("UPDATE habits SET isTopThree = 1 WHERE id = ?", arrayOf(targetHabitId))
                                }
                            }
                        }
                    }

                    if (targetHabitId == null) {
                        val cv = ContentValues().apply {
                            put("name", title)
                            put("description", notes)
                            put("category", "Planning")
                            put("iconKey", "check")
                            put("colorKey", "ACCENT")
                            put("type", "BOOLEAN")
                            put("targetValue", 1.0)
                            put("unit", "")
                            put("scheduleType", "ONCE")
                            put("scheduleDaysMask", 127)
                            put("restDaysMask", 0)
                            put("frequencyTarget", 1)
                            put("intervalDays", 2)
                            put("customDatesCsv", "")
                            put("startDateIso", dateIso)
                            putNull("endDateIso")
                            putNull("startTimeMinutes")
                            put("durationMinutes", 30)
                            put("reminderEnabled", 0)
                            putNull("reminderTimeMinutes")
                            put("reminderMode", "NONE")
                            put("isTopThree", if (isTopThree) 1 else 0)
                            put("notes", notes)
                            if (linkedGoalId != null) put("linkedGoalId", linkedGoalId) else putNull("linkedGoalId")
                            put("sortOrder", nextSortOrder++)
                            put("isArchived", 0)
                            put("createdAtMillis", createdAt)
                        }
                        targetHabitId = db.insert("habits", SQLiteDatabase.CONFLICT_REPLACE, cv)
                    }

                    if (isCompleted && targetHabitId != null && targetHabitId > 0L) {
                        val logCv = ContentValues().apply {
                            put("habitId", targetHabitId)
                            put("dateIso", dateIso)
                            put("state", "COMPLETED")
                            put("recordedValue", 1.0)
                            put("note", "")
                            put("updatedAtMillis", completedAt ?: createdAt)
                        }
                        db.insert("habit_logs", SQLiteDatabase.CONFLICT_IGNORE, logCv)
                    }
                }
            }
            db.execSQL("DELETE FROM tasks")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reward_records` (
                    `rewardId` TEXT NOT NULL,
                    `milestoneId` TEXT NOT NULL,
                    `rewardType` TEXT NOT NULL,
                    `entitlementTier` TEXT,
                    `durationDays` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `earnedAtMillis` INTEGER,
                    `claimedAtMillis` INTEGER,
                    `activatedAtMillis` INTEGER,
                    `expiresAtMillis` INTEGER,
                    `verificationStatus` TEXT NOT NULL,
                    `verificationProofId` TEXT,
                    `updatedAtMillis` INTEGER NOT NULL,
                    PRIMARY KEY(`rewardId`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_records_milestoneId` ON `reward_records` (`milestoneId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_records_status` ON `reward_records` (`status`)")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE habits ADD COLUMN linkedTrackerId INTEGER DEFAULT NULL REFERENCES personal_trackers(id) ON DELETE SET NULL"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_linkedTrackerId` ON `habits` (`linkedTrackerId`)")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
}
