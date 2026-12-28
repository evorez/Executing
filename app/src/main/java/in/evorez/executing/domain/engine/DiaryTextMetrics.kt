package `in`.evorez.executing.domain.engine

/**
 * Word and read-time counting for the diary editor, without a regex per keystroke.
 *
 * Built 2026-12-24 for the owner's item "fix typing stutter": the editor ran
 * `text.trim().split(Regex("\\s+"))` inside a `remember(text)` on every character, which allocates a
 * list of every word in the entry each time a key goes down. On a long entry that is the stutter.
 *
 * These are single passes over the text with no allocation per word, and the behaviour is defined
 * here — with tests — instead of being an implementation detail of a composable.
 */
object DiaryTextMetrics {

    /** The 180 words a minute the editor has always shown — not a new claim about reading speed. */
    const val WORDS_PER_MINUTE = 180

    /**
     * Counts whitespace-separated tokens, matching what `trim().split(Regex("\\s+"))` counted for
     * real text: runs of whitespace count once, leading and trailing whitespace count for nothing,
     * and an empty or blank entry counts as zero words (not one).
     */
    fun countWords(text: CharSequence): Int {
        var count = 0
        var inWord = false
        for (i in 0 until text.length) {
            val ch = text[i]
            val isSpace = ch.isWhitespace()
            if (isSpace) {
                inWord = false
            } else if (!inWord) {
                inWord = true
                count++
            }
        }
        return count
    }

    /** Read time in whole minutes, never zero for a non-empty entry. */
    fun readMinutes(words: Int): Int {
        if (words <= 0) return 0
        return ((words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE).coerceAtLeast(1)
    }
}
