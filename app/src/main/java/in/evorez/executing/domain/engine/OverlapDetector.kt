package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.domain.model.TimeBlockOverlap

object OverlapDetector {

    fun detectOverlaps(blocks: List<PlannerBlockEntity>): List<TimeBlockOverlap> {
        if (blocks.size < 2) return emptyList()
        val sorted = blocks.sortedBy { it.startMinutes }
        val overlaps = mutableListOf<TimeBlockOverlap>()
        for (i in 0 until sorted.size) {
            val a = sorted[i]
            for (j in i + 1 until sorted.size) {
                val b = sorted[j]
                if (b.startMinutes >= a.endMinutes) break
                val overlapEnd = minOf(a.endMinutes, b.endMinutes)
                val overlapStart = maxOf(a.startMinutes, b.startMinutes)
                val mins = overlapEnd - overlapStart
                if (mins > 0) {
                    overlaps += TimeBlockOverlap(
                        firstBlockId = a.id,
                        secondBlockId = b.id,
                        firstTitle = a.title,
                        secondTitle = b.title,
                        overlapMinutes = mins
                    )
                }
            }
        }
        return overlaps
    }

    fun detectTimedTaskOverlaps(tasks: List<HabitEntity>): List<TimeBlockOverlap> {
        val timed = tasks.filter { it.startTimeMinutes != null }
            .sortedBy { it.startTimeMinutes ?: 0 }
        if (timed.size < 2) return emptyList()
        val overlaps = mutableListOf<TimeBlockOverlap>()
        for (i in timed.indices) {
            val a = timed[i]
            val aStart = a.startTimeMinutes ?: continue
            val aEnd = (aStart + a.durationMinutes.coerceAtLeast(15)).coerceAtMost(1440)
            for (j in i + 1 until timed.size) {
                val b = timed[j]
                val bStart = b.startTimeMinutes ?: continue
                if (bStart >= aEnd) break
                val bEnd = (bStart + b.durationMinutes.coerceAtLeast(15)).coerceAtMost(1440)
                val mins = minOf(aEnd, bEnd) - maxOf(aStart, bStart)
                if (mins > 0) {
                    overlaps += TimeBlockOverlap(
                        firstBlockId = a.id,
                        secondBlockId = b.id,
                        firstTitle = a.name,
                        secondTitle = b.name,
                        overlapMinutes = mins
                    )
                }
            }
        }
        return overlaps
    }
}
