package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

enum class QuickLogKind {
    BOOLEAN,
    AVOIDANCE,
    NUMERICAL,
    DURATION,
    HYDRATION,
    MOOD,
    SLEEP,
    TRACKER_TARGET,
    TRACKER_UNBOUNDED
}

data class QuickLogPreset(
    val id: String,
    val label: String,
    val value: Double,
    val isAdditive: Boolean = false,
    val subLabel: String? = null
)

object QuickLogEngine {

    fun isHydrationHabitOrTracker(
        name: String,
        unit: String,
        trackerKey: String?
    ): Boolean {
        if (trackerKey == "water") return true
        val normName = name.lowercase()
        val parsedUnit = LinkedTrackerEngine.parseUnit(unit)
        val hasVolumeUnit = parsedUnit == CanonicalUnit.LITRE ||
            parsedUnit == CanonicalUnit.MILLILITRE ||
            parsedUnit == CanonicalUnit.CUP ||
            parsedUnit == CanonicalUnit.FL_OZ
        return hasVolumeUnit && (
            normName.contains("water") ||
                normName.contains("hydrat") ||
                normName.contains("drink") ||
                parsedUnit == CanonicalUnit.CUP ||
                parsedUnit == CanonicalUnit.MILLILITRE ||
                parsedUnit == CanonicalUnit.LITRE
            )
    }

    fun resolveHabitQuickLogKind(
        habit: HabitEntity,
        linkedTracker: PersonalTrackerEntity?
    ): QuickLogKind {
        return when (habit.type) {
            HabitType.BOOLEAN -> QuickLogKind.BOOLEAN
            HabitType.AVOIDANCE -> QuickLogKind.AVOIDANCE
            HabitType.DURATION -> QuickLogKind.DURATION
            HabitType.NUMERICAL -> {
                val unit = LinkedTrackerEngine.effectiveHabitUnit(habit)
                when {
                    linkedTracker?.key == "mood" -> QuickLogKind.MOOD
                    linkedTracker?.key == "sleep" -> QuickLogKind.SLEEP
                    isHydrationHabitOrTracker(habit.name, unit, linkedTracker?.key) -> QuickLogKind.HYDRATION
                    else -> QuickLogKind.NUMERICAL
                }
            }
        }
    }

    fun resolveTrackerQuickLogKind(tracker: PersonalTrackerEntity): QuickLogKind {
        return when (tracker.key) {
            "mood" -> QuickLogKind.MOOD
            "sleep" -> QuickLogKind.SLEEP
            "water" -> QuickLogKind.HYDRATION
            else -> if (tracker.dailyTarget != null && tracker.dailyTarget > 0.0) {
                QuickLogKind.TRACKER_TARGET
            } else {
                QuickLogKind.TRACKER_UNBOUNDED
            }
        }
    }

    fun isWholeNumber(value: Double): Boolean {
        if (!value.isFinite()) return false
        return abs(value - value.roundToInt().toDouble()) < 1e-6
    }

    fun computePercent(value: Double, target: Double?): Double {
        if (target == null || !target.isFinite() || target <= 0.0) return 0.0
        if (!value.isFinite() || value <= 0.0) return 0.0
        return ((value / target) * 100.0 * 10.0).roundToInt() / 10.0
    }

    fun formatPercent(value: Double, target: Double?): String {
        val pct = computePercent(value, target)
        return if (isWholeNumber(pct)) "${pct.roundToInt()}%" else "${pct}%"
    }

    fun formatDurationMinutes(totalMinutes: Double): String {
        val safe = totalMinutes.coerceAtLeast(0.0)
        if (!isWholeNumber(safe) && safe < 60.0) {
            return "${LinkedTrackerEngine.formatQuantity(safe)}m"
        }
        val rounded = safe.roundToInt()
        val hrs = rounded / 60
        val mins = rounded % 60
        return when {
            hrs <= 0 -> "${mins}m"
            mins == 0 -> "${hrs}h"
            else -> "${hrs}h ${mins}m"
        }
    }

    fun formatValueOnly(
        value: Double,
        unit: String,
        kind: QuickLogKind,
        preferWholeIntegers: Boolean = false
    ): String {
        val safe = value.coerceAtLeast(0.0)
        if (kind == QuickLogKind.MOOD) {
            val lvl = safe.roundToInt().coerceIn(1, 5)
            return "${`in`.evorez.executing.domain.model.MoodEmojis.emojiFor(lvl)} ${`in`.evorez.executing.domain.model.MoodEmojis.labelFor(lvl)}"
        }
        if (kind == QuickLogKind.DURATION) {
            val parsed = LinkedTrackerEngine.parseUnit(unit)
            val mins = if (parsed == CanonicalUnit.HOUR) safe * 60.0 else safe
            return formatDurationMinutes(mins)
        }
        val shown = if (preferWholeIntegers && isWholeNumber(safe)) {
            safe.roundToInt().toString()
        } else {
            LinkedTrackerEngine.formatQuantity(safe)
        }
        return if (unit.isNotBlank()) "$shown $unit" else shown
    }

    fun formatHeroReadout(
        value: Double,
        target: Double?,
        unit: String,
        kind: QuickLogKind
    ): String {
        if (kind == QuickLogKind.MOOD) {
            val lvl = value.roundToInt().coerceIn(1, 5)
            return "${`in`.evorez.executing.domain.model.MoodEmojis.emojiFor(lvl)} ${`in`.evorez.executing.domain.model.MoodEmojis.labelFor(lvl)}"
        }
        if (kind == QuickLogKind.DURATION) {
            val parsed = LinkedTrackerEngine.parseUnit(unit)
            val valMins = if (parsed == CanonicalUnit.HOUR) value * 60.0 else value
            val left = formatDurationMinutes(valMins)
            return if (target != null && target > 0.0) {
                val tgtMins = if (parsed == CanonicalUnit.HOUR) target * 60.0 else target
                "$left / ${formatDurationMinutes(tgtMins)}"
            } else {
                left
            }
        }
        val intMode = target != null && isWholeNumber(target) && isWholeNumber(value) &&
            LinkedTrackerEngine.parseUnit(unit) != CanonicalUnit.LITRE
        val left = if (intMode) value.roundToInt().toString() else LinkedTrackerEngine.formatQuantity(value)
        if (target == null || target <= 0.0) {
            return if (unit.isNotBlank()) "$left $unit" else left
        }
        val right = if (isWholeNumber(target) && LinkedTrackerEngine.parseUnit(unit) != CanonicalUnit.LITRE) {
            target.roundToInt().toString()
        } else {
            LinkedTrackerEngine.formatQuantity(target)
        }
        return if (unit.isNotBlank()) "$left / $right $unit" else "$left / $right"
    }

    private val continuousUnitTokens: Set<String> = setOf(
        "km", "kilometre", "kilometres", "kilometer", "kilometers",
        "m", "meter", "meters", "metre", "metres", "cm", "mm",
        "mi", "mile", "miles", "yd", "yard", "yards", "ft", "foot", "feet",
        "kg", "kilogram", "kilograms", "g", "gram", "grams", "mg",
        "lb", "lbs", "pound", "pounds",
        "l", "lt", "liter", "liters", "litre", "litres", "ml", "oz", "fl oz", "floz",
        "cup", "cups", "glass", "glasses",
        "hr", "hrs", "hour", "hours", "h", "min", "mins", "minute", "minutes", "sec", "secs", "second", "seconds",
        "cal", "kcal", "calorie", "calories", "%", "pct", "percent"
    )

    fun isContinuousMeasurementUnit(unit: String): Boolean {
        val norm = unit.trim().lowercase(java.util.Locale.US)
        if (norm.isEmpty()) return false
        if (LinkedTrackerEngine.parseUnit(norm) != CanonicalUnit.OTHER) return true
        return norm in continuousUnitTokens
    }

    /**
     * Binary 0 / 1 toggle controls should only appear for genuine single-count discrete
     * numerical targets (e.g. target == 1.0 with a count/empty unit and no over-target value),
     * never for fractional targets (0.25, 0.5) or continuous measurement units (1.0 L, 1.0 km, 1.0 hr).
     */
    fun isBinaryUnitTarget(
        kind: QuickLogKind,
        target: Double?,
        unit: String,
        currentValue: Double
    ): Boolean {
        if (kind != QuickLogKind.NUMERICAL) return false
        if (target == null || !target.isFinite()) return false
        if (abs(target - 1.0) >= 1e-6) return false
        if (isContinuousMeasurementUnit(unit)) return false
        return currentValue <= 1.0 + 1e-6
    }

    fun computeSliderMax(
        target: Double?,
        currentValue: Double,
        scaleMax: Double
    ): Double {
        val fallback = scaleMax.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        val baseMax = (target?.takeIf { it.isFinite() && it > 0.0 } ?: fallback).coerceAtLeast(0.05)
        if (currentValue <= baseMax) return baseMax
        val bumped = max(currentValue, baseMax)
        return if (isWholeNumber(baseMax) && baseMax >= 2.0) {
            ceil(bumped)
        } else {
            LinkedTrackerEngine.roundClean(bumped)
        }
    }

    fun stepAmountFor(
        kind: QuickLogKind,
        target: Double?,
        unit: String,
        waterCupSizeMl: Int = 250,
        trackerStep: Double? = null
    ): Double {
        if (kind == QuickLogKind.HYDRATION) {
            val cupMl = waterCupSizeMl.coerceIn(50, 1000).toDouble()
            return when (LinkedTrackerEngine.parseUnit(unit)) {
                CanonicalUnit.LITRE -> LinkedTrackerEngine.roundClean(cupMl / 1000.0)
                CanonicalUnit.MILLILITRE -> cupMl
                CanonicalUnit.CUP -> 1.0
                CanonicalUnit.FL_OZ -> LinkedTrackerEngine.roundClean(cupMl / 29.5735)
                else -> 1.0
            }
        }
        if (kind == QuickLogKind.DURATION) {
            val t = target ?: 30.0
            return when {
                LinkedTrackerEngine.parseUnit(unit) == CanonicalUnit.HOUR -> 0.25
                t < 15.0 -> 1.0
                else -> 5.0
            }
        }
        if (trackerStep != null && trackerStep > 0.0) return trackerStep
        val t = target ?: 10.0
        val continuous = isContinuousMeasurementUnit(unit)
        return when {
            !isWholeNumber(t) || continuous -> when {
                t <= 0.35 -> 0.05
                t < 1.0 -> 0.1
                t <= 3.0 -> 0.25
                else -> 0.5
            }
            t >= 1000.0 -> 100.0
            t >= 200.0 -> 25.0
            t >= 50.0 -> 5.0
            else -> 1.0
        }
    }

    fun snapSliderValue(
        fraction: Float,
        sliderMax: Double,
        target: Double?,
        kind: QuickLogKind,
        unit: String,
        trackerStep: Double? = null
    ): Double {
        val f = fraction.coerceIn(0f, 1f).toDouble()
        val safeMax = sliderMax.coerceAtLeast(0.05)
        val raw = f * safeMax
        if (f <= 0.005) return 0.0
        if (f >= 0.995) return if (isWholeNumber(safeMax)) safeMax.roundToInt().toDouble() else LinkedTrackerEngine.roundClean(safeMax)

        if (target != null && target > 0.0) {
            if (isBinaryUnitTarget(kind, target, unit, 0.0) && safeMax <= 1.0 + 1e-6) {
                return if (f >= 0.5) 1.0 else 0.0
            }
            if (abs(raw - target) <= safeMax * 0.02) {
                return if (isWholeNumber(target)) target.roundToInt().toDouble() else LinkedTrackerEngine.roundClean(target)
            }
        }

        if (kind == QuickLogKind.DURATION) {
            if (LinkedTrackerEngine.parseUnit(unit) == CanonicalUnit.HOUR) {
                val quarter = (raw * 4.0).roundToInt() / 4.0
                return LinkedTrackerEngine.roundClean(quarter.coerceIn(0.0, safeMax))
            }
            val snapped = if (safeMax > 120.0) {
                (raw / 5.0).roundToInt() * 5.0
            } else {
                raw.roundToInt().toDouble()
            }
            return snapped.coerceIn(0.0, safeMax)
        }

        val continuous = isContinuousMeasurementUnit(unit)
        val hasFractionalTarget = target != null && !isWholeNumber(target)
        val hasFractionalTrackerStep = trackerStep != null && !isWholeNumber(trackerStep)
        if (hasFractionalTarget || hasFractionalTrackerStep || continuous) {
            val granularity = when {
                trackerStep != null && trackerStep > 0.0 && trackerStep < 1.0 -> trackerStep
                safeMax <= 0.6 -> 0.05
                safeMax <= 5.0 -> 0.1
                else -> 0.25
            }
            val snapped = (raw / granularity).roundToInt() * granularity
            return LinkedTrackerEngine.roundClean(snapped.coerceIn(0.0, safeMax))
        }

        // Integer target rounding
        val snapUnit = when {
            safeMax >= 1000.0 -> 50.0
            safeMax >= 300.0 -> 10.0
            safeMax > 120.0 -> 5.0
            else -> 1.0
        }
        val snapped = (raw / snapUnit).roundToInt() * snapUnit
        return snapped.coerceIn(0.0, safeMax)
    }

    fun buildQuickPresets(
        kind: QuickLogKind,
        target: Double?,
        unit: String,
        waterCupSizeMl: Int = 250
    ): List<QuickLogPreset> {
        if (kind == QuickLogKind.BOOLEAN || kind == QuickLogKind.AVOIDANCE ||
            kind == QuickLogKind.MOOD || kind == QuickLogKind.SLEEP
        ) {
            return emptyList()
        }

        if (kind == QuickLogKind.HYDRATION) {
            val cupStep = stepAmountFor(kind, target, unit, waterCupSizeMl)
            val parsedUnit = LinkedTrackerEngine.parseUnit(unit)
            val list = mutableListOf<QuickLogPreset>()
            listOf(1, 2, 3).forEach { mult ->
                val delta = LinkedTrackerEngine.roundClean(cupStep * mult)
                val label = when (parsedUnit) {
                    CanonicalUnit.CUP -> "+$mult ${if (mult == 1) "cup" else "cups"}"
                    CanonicalUnit.MILLILITRE -> "+${delta.roundToInt()} ml"
                    CanonicalUnit.LITRE -> "+${LinkedTrackerEngine.formatQuantity(delta)} L"
                    CanonicalUnit.FL_OZ -> "+${LinkedTrackerEngine.formatQuantity(delta)} oz"
                    else -> "+${LinkedTrackerEngine.formatQuantity(delta, unit)}"
                }
                list += QuickLogPreset(
                    id = "water_add_$mult",
                    label = label,
                    value = delta,
                    isAdditive = true
                )
            }
            if (target != null && target > 1.0) {
                list += QuickLogPreset(
                    id = "water_100",
                    label = "100%",
                    value = target,
                    isAdditive = false
                )
            }
            return list
        }

        if (target == null || target <= 0.0 || isBinaryUnitTarget(kind, target, unit, 0.0)) {
            // Binary unit targets (0 / 1) and unbounded logs don't need percentage presets
            return emptyList()
        }

        if (kind == QuickLogKind.DURATION) {
            val parsed = LinkedTrackerEngine.parseUnit(unit)
            val targetMins = if (parsed == CanonicalUnit.HOUR) target * 60.0 else target
            val pcts = listOf(0.25, 0.50, 0.75, 1.0)
            val seen = HashSet<Double>()
            return pcts.mapNotNull { pct ->
                val rawMins = targetMins * pct
                val snappedMins = if (targetMins >= 20.0 && pct < 1.0) {
                    ((rawMins / 5.0).roundToInt() * 5.0).coerceAtLeast(1.0)
                } else {
                    rawMins.roundToInt().toDouble().coerceAtLeast(1.0)
                }
                val finalVal = if (parsed == CanonicalUnit.HOUR) {
                    LinkedTrackerEngine.roundClean(snappedMins / 60.0)
                } else {
                    snappedMins
                }
                if (!seen.add(finalVal)) return@mapNotNull null
                val pctLabel = "${(pct * 100).roundToInt()}%"
                QuickLogPreset(
                    id = "dur_${(pct * 100).roundToInt()}",
                    label = formatDurationMinutes(snappedMins),
                    value = finalVal,
                    isAdditive = false,
                    subLabel = pctLabel
                )
            }
        }

        // Numerical & Target Trackers (non-binary)
        val pcts = listOf(0.25, 0.50, 0.75, 1.0)
        val intTarget = isWholeNumber(target) && !isContinuousMeasurementUnit(unit)
        val seen = HashSet<Double>()
        return pcts.mapNotNull { pct ->
            val raw = target * pct
            val valOut = when {
                pct == 1.0 -> if (intTarget) target.roundToInt().toDouble() else LinkedTrackerEngine.roundClean(target)
                intTarget && target >= 4.0 -> raw.roundToInt().toDouble().coerceAtLeast(1.0)
                else -> LinkedTrackerEngine.roundClean(raw)
            }
            if (valOut <= 0.0 || !seen.add(valOut)) return@mapNotNull null
            val valueHint = if (isWholeNumber(valOut) && intTarget) {
                valOut.roundToInt().toString()
            } else {
                LinkedTrackerEngine.formatQuantity(valOut)
            }
            QuickLogPreset(
                id = "pct_${(pct * 100).roundToInt()}",
                label = "${(pct * 100).roundToInt()}%",
                value = valOut,
                isAdditive = false,
                subLabel = valueHint
            )
        }
    }

    fun resolveCompleteTargetValue(
        existingLogged: Double,
        draftValue: Double,
        target: Double
    ): Double {
        val safeTarget = target.coerceAtLeast(0.01)
        return max(safeTarget, max(existingLogged.coerceAtLeast(0.0), draftValue.coerceAtLeast(0.0)))
    }

    fun isDraftDirty(
        draftValue: Double,
        draftNote: String,
        persistedValue: Double,
        persistedNote: String
    ): Boolean {
        return abs(draftValue - persistedValue) > 0.001 ||
            draftNote.trim() != persistedNote.trim()
    }
}
