package `in`.evorez.executing.domain.engine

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
}
