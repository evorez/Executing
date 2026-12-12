package Com.Evorez.executing

import Com.Evorez.executing.core.MoodDefaults
import Com.Evorez.executing.core.MoodLabelSet
import Com.Evorez.executing.core.MoodScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodScaleTest {
    private val labels = MoodLabelSet(
        clean = listOf("C5", "C4", "C3", "C2", "C1"),
        raw = listOf("R6", "R5", "R4", "R3", "R2", "R1"),
    )

    @Test
    fun cleanScaleIsFiveHighToLowAndUsesFixedEmoji() {
        val levels = MoodScale.levels(MoodScale.CLEAN_5, labels)
        assertEquals(listOf(5, 4, 3, 2, 1), levels.map { it.score })
        assertEquals(listOf("😄", "🙂", "😐", "😕", "😞"), levels.map { it.emoji })
        assertEquals(labels.clean, levels.map { it.label })
        assertEquals("😄", levels.first().emoji)
        assertEquals("😞", levels.last().emoji)
        assertEquals(MoodScale.Band.MINT, levels.first().band)
        assertEquals(MoodScale.Band.PINK, levels.last().band)
    }

    @Test
    fun rawScaleIsSixHighToLowAndUsesFixedEmoji() {
        val levels = MoodScale.levels(MoodScale.RAW_6, labels)
        assertEquals(listOf(6, 5, 4, 3, 2, 1), levels.map { it.score })
        assertEquals(listOf("😄", "🙂", "😟", "😢", "😔", "😵"), levels.map { it.emoji })
        assertEquals(labels.raw, levels.map { it.label })
        assertEquals("😄", levels.first().emoji)
        assertEquals("😵", levels.last().emoji)
        assertEquals(MoodScale.Band.LAVENDER, levels.last().band)
    }

    @Test
    fun emotionOrderIsMonotonicAndScaleLookupsNeverCrossOver() {
        val happinessRank = mapOf("😄" to 6, "🙂" to 5, "😐" to 4, "😕" to 3, "😟" to 3, "😢" to 2, "😔" to 1, "😞" to 1, "😵" to 0)
        val clean = MoodScale.levels(MoodScale.CLEAN_5, labels)
        val raw = MoodScale.levels(MoodScale.RAW_6, labels)
        assertTrue(clean.zipWithNext { a, b -> happinessRank.getValue(a.emoji) > happinessRank.getValue(b.emoji) }.all { it })
        assertTrue(raw.zipWithNext { a, b -> happinessRank.getValue(a.emoji) > happinessRank.getValue(b.emoji) }.all { it })

        assertEquals("C3", MoodScale.levelForScore(MoodScale.CLEAN_5, 3, labels)?.label)
        assertEquals("R3", MoodScale.levelForScore(MoodScale.RAW_6, 3, labels)?.label)
        assertNull(MoodScale.levelForScore(MoodScale.CLEAN_5, 6, labels))
        assertEquals("C4", MoodScale.levelForAverage(MoodScale.CLEAN_5, 3.6, labels).label)
        assertEquals("R4", MoodScale.levelForAverage(MoodScale.RAW_6, 3.6, labels).label)
    }

    @Test
    fun defaultLabelsMatchRequestedCleanAndRawScales() {
        val clean = MoodScale.levels(MoodScale.CLEAN_5, MoodLabelSet())
        val raw = MoodScale.levels(MoodScale.RAW_6, MoodLabelSet())
        assertEquals(MoodDefaults.CLEAN, clean.map { it.label })
        assertEquals(MoodDefaults.RAW, raw.map { it.label })
        assertEquals("Rock Bottom", raw.last().label)
        assertEquals("😵", raw.last().emoji)
    }
}
