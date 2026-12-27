package `in`.evorez.executing.domain.engine

import java.math.BigInteger
import java.time.LocalDate

enum class QuoteCategory(val label: String) {
    DISCIPLINE("Discipline"),
    CONSISTENCY("Consistency"),
    FOCUS("Focus"),
    RESILIENCE("Resilience"),
    GROWTH("Growth"),
    LEARNING("Learning"),
    PATIENCE("Patience"),
    SELF_CONTROL("Self-control")
}

data class DailyQuote(
    val id: Int,
    val text: String,
    val category: QuoteCategory
)

/**
 * Pure deterministic Daily Quote engine backed by [DailyQuoteCatalog] (>= 365 original quotes).
 * Uses a coprime stride permutation over the catalog so consecutive days never repeat.
 */
object DailyQuoteEngine {

    private fun coprimeStride(count: Int): Int {
        if (count <= 2) return 1
        var candidate = (count / 2) - 15
        if (candidate < 1) candidate = 1
        val countBi = BigInteger.valueOf(count.toLong())
        while (candidate < count) {
            if (BigInteger.valueOf(candidate.toLong()).gcd(countBi) == BigInteger.ONE) {
                return candidate
            }
            candidate++
        }
        return 1
    }

    fun quoteForDate(
        date: LocalDate = LocalDate.now(),
        refreshOffset: Int = 0,
        refreshDateIso: String = ""
    ): DailyQuote {
        val quotes = DailyQuoteCatalog.ALL_QUOTES
        val count = quotes.size
        val effectiveOffset = if (refreshDateIso == date.toString()) {
            refreshOffset.coerceAtLeast(0)
        } else {
            0
        }
        val stride = coprimeStride(count)
        val daySeed = Math.floorMod(date.toEpochDay(), count.toLong()).toInt()
        val permuted = Math.floorMod(daySeed * stride + effectiveOffset, count)
        return quotes[permuted]
    }

    fun favoriteQuotes(favoriteIds: Set<Int>): List<DailyQuote> =
        DailyQuoteCatalog.resolveFavoriteQuotes(favoriteIds)
}
