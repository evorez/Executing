package Com.Evorez.executing.core

/**
 * Value habits keep whatever the user typed in the cell ("5", "7.5h", "2-3L"). The Today card has
 * to count those strings, so every read and every "+1" goes through here: one parser, one format,
 * and the stored text keeps the unit the user originally typed.
 */
object HabitValueMath {
    private val number = Regex("""\d+(?:[.,]\d+)?""")

    /** The number stored in a cell value, or null when the cell has no number yet. */
    fun currentValue(shortValue: String?): Double? {
        val text = shortValue?.trim().orEmpty()
        if (text.isEmpty()) return null
        return number.find(text)?.value?.replace(',', '.')?.toDoubleOrNull()
    }

    /**
     * The target in a habit hint. "8 glasses" is 8, "30 pages" is 30, and a range such as "2-3L"
     * counts its upper bound, because that is the number a completed day has to reach.
     */
    fun target(targetHint: String?): Double? {
        val text = targetHint?.trim().orEmpty()
        if (text.isEmpty()) return null
        return number.findAll(text)
            .mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }
            .maxOrNull()
    }

    /**
     * The cell value one step further along, keeping the unit the user typed. A range such as
     * "2-3L" moves both ends, so the stored text stays a range.
     */
    fun increment(shortValue: String?, step: Int = 1): String {
        val text = shortValue?.trim().orEmpty()
        val matches = number.findAll(text).toList()
        if (matches.isEmpty()) {
            val replacement = format(step.coerceAtLeast(0).toDouble())
            return if (text.isEmpty()) replacement else "$replacement $text"
        }
        if (matches.size == 2) {
            val first = matches[0]
            val second = matches[1]
            val between = text.substring(first.range.last + 1, second.range.first)
            if (between.trim() == "-") {
                val low = stepUp(first.value, step)
                val high = stepUp(second.value, step)
                return text.substring(0, first.range.first) + low + between + high +
                    text.substring(second.range.last + 1)
            }
        }
        val match = matches.first()
        return text.substring(0, match.range.first) + stepUp(match.value, step) +
            text.substring(match.range.last + 1)
    }

    private fun stepUp(raw: String, step: Int): String {
        val current = raw.replace(',', '.').toDoubleOrNull() ?: 0.0
        return format((current + step).coerceAtLeast(0.0))
    }

    /** Whole numbers stay whole ("5"), halves keep their half ("7.5"). */
    fun format(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

    /** "5/8" once the hint carries a target, "5" when it does not, null when nothing is logged. */
    fun progressText(shortValue: String?, targetHint: String?): String? {
        val current = currentValue(shortValue) ?: return null
        val target = target(targetHint)
        return if (target == null || target <= 0.0) format(current) else "${format(current)}/${format(target)}"
    }

    /** The share of the target that is logged, clamped to 0..1 for a progress bar. */
    fun progressFraction(shortValue: String?, targetHint: String?): Float {
        val current = currentValue(shortValue) ?: return 0f
        val target = target(targetHint) ?: return 0f
        if (target <= 0.0) return 0f
        return (current / target).toFloat().coerceIn(0f, 1f)
    }
}
