package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.DiaryTextMetrics
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The editor used to count words with a regex split on every keystroke. The fast counter that
 * replaced it has to agree with the old one on real text, or the word goal and the read time would
 * quietly drift — so the awkward cases are pinned here.
 */
class DiaryTextMetricsTest {

    private fun oldWay(text: String): Int =
        if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    @Test
    fun `empty and blank entries count as zero words`() {
        assertEquals(0, DiaryTextMetrics.countWords(""))
        assertEquals(0, DiaryTextMetrics.countWords("   "))
        assertEquals(0, DiaryTextMetrics.countWords("\n\n\t "))
    }

    @Test
    fun `a single word is one word`() {
        assertEquals(1, DiaryTextMetrics.countWords("hello"))
    }

    @Test
    fun `runs of whitespace count once, like the old split`() {
        assertEquals(3, DiaryTextMetrics.countWords("  a   bb \n\t ccc  "))
    }

    @Test
    fun `newlines separate words but do not invent them`() {
        assertEquals(4, DiaryTextMetrics.countWords("first line\nsecond line"))
        assertEquals(2, DiaryTextMetrics.countWords("first\n\nsecond"))
    }

    @Test
    fun `punctuation stays inside its word`() {
        // five whitespace-separated tokens; punctuation belongs to its word
        assertEquals(5, DiaryTextMetrics.countWords("hello, world! how are... you?"))
    }

    @Test
    fun `devanagari and urdu text counts by whitespace, not by script`() {
        assertEquals(4, DiaryTextMetrics.countWords("आज अच्छा दिन था"))
        assertEquals(4, DiaryTextMetrics.countWords("آج اچھا دن تھا"))
    }

    @Test
    fun `the fast counter agrees with the regex it replaced`() {
        val samples = listOf(
            "",
            " ",
            "one",
            "one two",
            "  one   two  three  ",
            "line one\nline two\n\nline three",
            "a\tb\tc",
            "आज अच्छा दिन था और लिखाई भी हुई",
            "mixed 123 456 abc"
        )
        samples.forEach { sample ->
            assertEquals("mismatch for ${sample.take(24)}", oldWay(sample), DiaryTextMetrics.countWords(sample))
        }
    }

    @Test
    fun `non-breaking spaces separate words instead of gluing them`() {
        // The regex this replaced used Pattern's ASCII \s, which does not match U+00A0, so
        // "non breaking space" pasted from a web page counted as two words. Kotlin's
        // Char.isWhitespace() treats a non-breaking space as whitespace, so it counts three —
        // a deliberate improvement, pinned here so nobody "fixes" it back.
        assertEquals(3, DiaryTextMetrics.countWords("\u00A0non breaking\u00A0space\u00A0"))
    }

    @Test
    fun `read time never reports zero minutes for a written entry`() {
        assertEquals(0, DiaryTextMetrics.readMinutes(0))
        assertEquals(1, DiaryTextMetrics.readMinutes(1))
        assertEquals(1, DiaryTextMetrics.readMinutes(180))
        assertEquals(2, DiaryTextMetrics.readMinutes(181))
    }
}
