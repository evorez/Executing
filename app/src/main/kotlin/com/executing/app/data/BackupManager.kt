package com.executing.app.data

import android.content.Context
import android.net.Uri
import com.executing.app.core.BackupCodec
import com.executing.app.core.GlassQuality
import com.executing.app.core.BackupPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupManager(
    private val context: Context,
    private val dao: ExecutingDao,
    private val settings: SettingsRepository,
    private val uiSettings: UiSettingsRepository,
) {
    suspend fun exportTo(uri: Uri): Int = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            exportedAtEpochMilli = System.currentTimeMillis(),
            settings = settings.current().toSnapshot().copy(uiSettings = uiSettings.current()),
            habits = dao.allHabits(),
            habitLogs = dao.allHabitLogs(),
            timeBlockTemplates = dao.allTemplates(),
            dailyTimeBlocks = dao.allTimeBlocks(),
            dailyTasks = dao.allTasks(),
            dailyNotes = dao.allNotes(),
            weeklyReviews = dao.allWeeklyReviews(),
            goals = dao.allGoals(),
        )
        val json = BackupCodec.encode(payload)
        val stream = context.contentResolver.openOutputStream(uri)
            ?: error("Could not open the selected export file.")
        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        payload.recordCount
    }

    suspend fun importFrom(uri: Uri): Int = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: error("Could not open the selected backup file.")
        val json = stream.use { it.readBytes().toString(Charsets.UTF_8) }
        val payload = BackupCodec.decode(json)
        dao.replaceAll(payload)
        settings.restore(payload.settings)
        payload.settings.uiSettings?.let { snapshot ->
            // Frame-pacing results are device-specific. Preserve the user's visual choices,
            // but let Auto measure the device the backup is restored onto.
            uiSettings.restore(
                snapshot.copy(
                    autoResolvedQuality = GlassQuality.FULL,
                    autoQualityMeasured = false,
                ),
            )
        }
        payload.recordCount
    }
}
