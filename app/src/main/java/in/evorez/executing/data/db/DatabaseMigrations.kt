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

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `inbox_items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `content` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `sourceType` TEXT NOT NULL,
                    `sourceLabel` TEXT NOT NULL,
                    `itemKind` TEXT NOT NULL,
                    `isPinned` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_inbox_items_isPinned` ON `inbox_items` (`isPinned`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_inbox_items_itemKind` ON `inbox_items` (`itemKind`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_inbox_items_createdAtMillis` ON `inbox_items` (`createdAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `timetable_batches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `semesterLabel` TEXT NOT NULL,
                    `sourceType` TEXT NOT NULL,
                    `startDateIso` TEXT NOT NULL,
                    `endDateIso` TEXT,
                    `isPaused` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_batches_isArchived` ON `timetable_batches` (`isArchived`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_batches_isPaused` ON `timetable_batches` (`isPaused`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_batches_createdAtMillis` ON `timetable_batches` (`createdAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `timetable_entries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `batchId` INTEGER NOT NULL,
                    `subject` TEXT NOT NULL,
                    `room` TEXT NOT NULL,
                    `instructor` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `dayOfWeek` INTEGER NOT NULL,
                    `startMinutes` INTEGER NOT NULL,
                    `endMinutes` INTEGER NOT NULL,
                    `category` TEXT NOT NULL,
                    `effectiveFromDateIso` TEXT NOT NULL,
                    `effectiveUntilDateIso` TEXT,
                    `reminderEnabled` INTEGER NOT NULL,
                    `reminderOffsetMinutes` INTEGER NOT NULL,
                    `isPaused` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `confidenceScore` REAL NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`batchId`) REFERENCES `timetable_batches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_entries_batchId` ON `timetable_entries` (`batchId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_entries_dayOfWeek` ON `timetable_entries` (`dayOfWeek`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_entries_startMinutes` ON `timetable_entries` (`startMinutes`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_entries_isArchived` ON `timetable_entries` (`isArchived`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `timetable_occurrence_overrides` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `entryId` INTEGER NOT NULL,
                    `dateIso` TEXT NOT NULL,
                    `isSkipped` INTEGER NOT NULL,
                    `overrideSubject` TEXT,
                    `overrideRoom` TEXT,
                    `overrideInstructor` TEXT,
                    `overrideStartMinutes` INTEGER,
                    `overrideEndMinutes` INTEGER,
                    `updatedAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`entryId`) REFERENCES `timetable_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_timetable_occurrence_overrides_entryId_dateIso` ON `timetable_occurrence_overrides` (`entryId`, `dateIso`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_timetable_occurrence_overrides_dateIso` ON `timetable_occurrence_overrides` (`dateIso`)")
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE habits ADD COLUMN emoji TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE habits ADD COLUMN customColorHex INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE habits ADD COLUMN reminderSoundUri TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE habits ADD COLUMN reminderVibrationEnabled INTEGER NOT NULL DEFAULT 1")

            db.execSQL("ALTER TABLE routines ADD COLUMN guidedModeEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE routines ADD COLUMN autoNextStep INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE routines ADD COLUMN transitionCountdownSeconds INTEGER NOT NULL DEFAULT 3")
            db.execSQL("ALTER TABLE routines ADD COLUMN stepSoundEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE routines ADD COLUMN stepHapticsEnabled INTEGER NOT NULL DEFAULT 1")

            db.execSQL("ALTER TABLE routine_habit_cross_ref ADD COLUMN stepDurationSeconds INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE routine_habit_cross_ref ADD COLUMN isTimedStep INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE habits ADD COLUMN streakProtectionEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE habits ADD COLUMN commitmentEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE habits ADD COLUMN commitmentText TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE habits ADD COLUMN commitmentDeadlineDays INTEGER NOT NULL DEFAULT 1")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `voice_journal_attachments` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `journalEntryId` INTEGER NOT NULL,
                    `dateIso` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `relativePath` TEXT NOT NULL,
                    `mimeType` TEXT NOT NULL,
                    `durationMs` INTEGER NOT NULL,
                    `sizeBytes` INTEGER NOT NULL,
                    `isEncryptedFile` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`journalEntryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_voice_journal_attachments_journalEntryId` ON `voice_journal_attachments` (`journalEntryId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_voice_journal_attachments_dateIso` ON `voice_journal_attachments` (`dateIso`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_voice_journal_attachments_createdAtMillis` ON `voice_journal_attachments` (`createdAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `commitment_challenges` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `habitId` INTEGER NOT NULL,
                    `habitNameSnapshot` TEXT NOT NULL,
                    `missedDateIso` TEXT NOT NULL,
                    `commitmentText` TEXT NOT NULL,
                    `deadlineDateIso` TEXT,
                    `status` TEXT NOT NULL,
                    `reminderSent` INTEGER NOT NULL,
                    `triggeredAtMillis` INTEGER NOT NULL,
                    `resolvedAtMillis` INTEGER,
                    `updatedAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_commitment_challenges_habitId_missedDateIso` ON `commitment_challenges` (`habitId`, `missedDateIso`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_commitment_challenges_status` ON `commitment_challenges` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_commitment_challenges_missedDateIso` ON `commitment_challenges` (`missedDateIso`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `guided_program_enrollments` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `programId` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `startDateIso` TEXT NOT NULL,
                    `durationDays` INTEGER NOT NULL,
                    `currentDayIndex` INTEGER NOT NULL,
                    `dailyTargetScalePercent` INTEGER NOT NULL,
                    `linkedHabitIdsCsv` TEXT NOT NULL,
                    `completedDaysCsv` TEXT NOT NULL,
                    `skippedDaysCsv` TEXT NOT NULL,
                    `recoveryDaysCsv` TEXT NOT NULL,
                    `weeklyReflectionsJson` TEXT NOT NULL,
                    `startedAtMillis` INTEGER NOT NULL,
                    `pausedAtMillis` INTEGER,
                    `completedAtMillis` INTEGER,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_guided_program_enrollments_programId` ON `guided_program_enrollments` (`programId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_guided_program_enrollments_status` ON `guided_program_enrollments` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_guided_program_enrollments_startedAtMillis` ON `guided_program_enrollments` (`startedAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reward_ledger` (
                    `ledgerKey` TEXT NOT NULL,
                    `dateIso` TEXT NOT NULL,
                    `sourceType` TEXT NOT NULL,
                    `xpDelta` INTEGER NOT NULL,
                    `rarityTier` TEXT,
                    `bonusQuoteId` INTEGER,
                    `achievementId` TEXT,
                    `cosmeticId` TEXT,
                    `isRevoked` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    PRIMARY KEY(`ledgerKey`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_ledger_dateIso` ON `reward_ledger` (`dateIso`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_ledger_sourceType` ON `reward_ledger` (`sourceType`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_ledger_isRevoked` ON `reward_ledger` (`isRevoked`)")
        }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `book_reading_states` (
                    `bookId` TEXT NOT NULL,
                    `isFavourite` INTEGER NOT NULL,
                    `isCompleted` INTEGER NOT NULL,
                    `completedAtMillis` INTEGER,
                    `lastOpenedAtMillis` INTEGER,
                    `readingDepth` TEXT NOT NULL,
                    `anchorSectionId` TEXT NOT NULL,
                    `anchorParagraphIndex` INTEGER NOT NULL,
                    `anchorCharOffset` INTEGER NOT NULL,
                    `progressPercent` REAL NOT NULL,
                    `totalReadingSeconds` INTEGER NOT NULL,
                    `lastContentVersion` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    PRIMARY KEY(`bookId`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_reading_states_isFavourite` ON `book_reading_states` (`isFavourite`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_reading_states_isCompleted` ON `book_reading_states` (`isCompleted`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_reading_states_lastOpenedAtMillis` ON `book_reading_states` (`lastOpenedAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `book_highlights` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `bookId` TEXT NOT NULL,
                    `contentVersion` INTEGER NOT NULL,
                    `sectionId` TEXT NOT NULL,
                    `paragraphIndex` INTEGER NOT NULL,
                    `startOffset` INTEGER NOT NULL,
                    `endOffset` INTEGER NOT NULL,
                    `selectedText` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `colorKey` TEXT NOT NULL,
                    `isAnchoredValid` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_highlights_bookId` ON `book_highlights` (`bookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_highlights_createdAtMillis` ON `book_highlights` (`createdAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `book_bookmarks` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `bookId` TEXT NOT NULL,
                    `contentVersion` INTEGER NOT NULL,
                    `sectionId` TEXT NOT NULL,
                    `paragraphIndex` INTEGER NOT NULL,
                    `charOffset` INTEGER NOT NULL,
                    `title` TEXT NOT NULL,
                    `previewSnippet` TEXT NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_bookmarks_bookId` ON `book_bookmarks` (`bookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_bookmarks_createdAtMillis` ON `book_bookmarks` (`createdAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `book_reading_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `bookId` TEXT NOT NULL,
                    `dateIso` TEXT NOT NULL,
                    `durationSeconds` INTEGER NOT NULL,
                    `startedAtMillis` INTEGER NOT NULL,
                    `endedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_reading_sessions_bookId` ON `book_reading_sessions` (`bookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_reading_sessions_dateIso` ON `book_reading_sessions` (`dateIso`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_reading_sessions_startedAtMillis` ON `book_reading_sessions` (`startedAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `book_applied_actions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `bookId` TEXT NOT NULL,
                    `sectionId` TEXT NOT NULL,
                    `lessonKey` TEXT NOT NULL,
                    `actionType` TEXT NOT NULL,
                    `targetEntityId` INTEGER,
                    `titleSnapshot` TEXT NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_book_applied_actions_bookId_lessonKey` ON `book_applied_actions` (`bookId`, `lessonKey`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_applied_actions_bookId` ON `book_applied_actions` (`bookId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_applied_actions_createdAtMillis` ON `book_applied_actions` (`createdAtMillis`)")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8
    )
}
