package `in`.evorez.executing.platform.journal

import android.os.SystemClock
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.JournalEntryEntity

/**
 * Central anti-leak privacy guard for locked notebooks.
 * Locked notebooks and their entries MUST NEVER appear in global search, calendar previews,
 * "On This Day" memories, home/dashboard previews, widgets, notifications, or automated exports
 * while locked.
 */
object DiaryPrivacyGuard {

    fun isNotebookCurrentlyUnlocked(
        notebook: DiaryNotebookEntity?,
        unlockedNotebookAtMs: Map<Long, Long>,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        if (notebook == null) return true
        if (!notebook.isLocked) return true
        val unlockedAt = unlockedNotebookAtMs[notebook.id] ?: return false
        val relockMinutes = notebook.autoRelockMinutes.coerceAtLeast(0)
        if (relockMinutes == 0) return true
        val elapsed = nowElapsedMs - unlockedAt
        return elapsed >= 0L && elapsed <= relockMinutes * 60_000L
    }

    fun isEntryExposedInSurface(
        entry: JournalEntryEntity,
        meta: DiaryEntryMetaEntity?,
        notebooksById: Map<Long, DiaryNotebookEntity>,
        unlockedNotebookAtMs: Map<Long, Long>,
        includeArchived: Boolean = false,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        if (meta?.isTrashed == true) return false
        if (!includeArchived && meta?.isArchived == true) return false
        val nbId = meta?.notebookId ?: 1L
        val nb = notebooksById[nbId]
        if (nb != null) {
            if (nb.isTrashed) return false
            if (!includeArchived && nb.isArchived) return false
            if (!isNotebookCurrentlyUnlocked(nb, unlockedNotebookAtMs, nowElapsedMs)) return false
        }
        return true
    }

    fun filterVisibleEntries(
        entries: List<JournalEntryEntity>,
        metaByEntryId: Map<Long, DiaryEntryMetaEntity>,
        notebooksById: Map<Long, DiaryNotebookEntity>,
        unlockedNotebookAtMs: Map<Long, Long>,
        includeArchived: Boolean = false,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): List<JournalEntryEntity> = entries.filter { entry ->
        isEntryExposedInSurface(
            entry = entry,
            meta = metaByEntryId[entry.id],
            notebooksById = notebooksById,
            unlockedNotebookAtMs = unlockedNotebookAtMs,
            includeArchived = includeArchived,
            nowElapsedMs = nowElapsedMs
        )
    }

    fun requiresSecureFlag(
        openNotebook: DiaryNotebookEntity?,
        screenshotProtectionEnabled: Boolean
    ): Boolean {
        if (openNotebook == null) return false
        return openNotebook.isLocked && screenshotProtectionEnabled
    }
}
