package `in`.evorez.executing.domain.time

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Locale-aware calendar labels.
 *
 * `DayOfWeek.name` and `Month.name` are Kotlin enum constants: they are always English
 * ("MONDAY", "JANUARY") no matter what locale the device runs in, so every place that
 * rendered a weekday or month from `.name` showed English to a Hindi, Arabic or Spanish
 * user. This is the one seam for those labels — deep module, tiny interface.
 *
 * java.time's [Month.getDisplayName] / [DayOfWeek.getDisplayName] need API 26, which is
 * this app's minSdk, so no desugaring or Robolectric is required in tests.
 */
object DateLabels {

    /** Full month name, e.g. "September" / "सितम्बर". */
    fun monthName(
        month: Month,
        locale: Locale = Locale.getDefault(),
        style: TextStyle = TextStyle.FULL
    ): String = capitalise(month.getDisplayName(style, locale), locale)

    /** Short month name, e.g. "Sep". */
    fun monthShort(month: Month, locale: Locale = Locale.getDefault()): String =
        capitalise(month.getDisplayName(TextStyle.SHORT, locale), locale)

    /** "September 2026" — the calendar header. */
    fun monthYear(month: Month, year: Int, locale: Locale = Locale.getDefault()): String =
        "${monthName(month, locale)} $year"

    /** "September 2026" for a date. */
    fun monthYear(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        monthYear(date.month, date.year, locale)

    /** "Mon" — the three-letter row label used above habit grids. */
    fun weekdayShort(dayOfWeek: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        capitalise(dayOfWeek.getDisplayName(TextStyle.SHORT, locale), locale)

    /** "M" — the single-glyph label used in compact widget rows. */
    fun weekdayNarrow(dayOfWeek: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        dayOfWeek.getDisplayName(TextStyle.NARROW, locale)


    /** "Monday" — the long label used in the Aura insight cards. */
    fun weekdayFull(dayOfWeek: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        capitalise(dayOfWeek.getDisplayName(TextStyle.FULL, locale), locale)

    /** Uppercases the first letter without breaking scripts that have no case. */
    private fun capitalise(raw: String, locale: Locale): String {
        val trimmed = raw.trim().trimEnd('.')
        if (trimmed.isEmpty()) return trimmed
        val first = trimmed[0]
        return if (first.isLowerCase()) {
            first.titlecase(locale) + trimmed.substring(1)
        } else {
            trimmed
        }
    }
}
