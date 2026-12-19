package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CanonicalUnitDimension {
    VOLUME,
    DURATION,
    NONE
}

enum class CanonicalUnit(val dimension: CanonicalUnitDimension) {
    LITRE(CanonicalUnitDimension.VOLUME),
    MILLILITRE(CanonicalUnitDimension.VOLUME),
    CUP(CanonicalUnitDimension.VOLUME),
    FL_OZ(CanonicalUnitDimension.VOLUME),
    MINUTE(CanonicalUnitDimension.DURATION),
    HOUR(CanonicalUnitDimension.DURATION),
    OTHER(CanonicalUnitDimension.NONE)
}

enum class LinkResolutionStrategy {
    KEEP_TRACKER_VALUE,
    KEEP_HABIT_VALUE,
    USE_HIGHER_VALUE
}

data class LinkConflictSummary(
    val hasConflict: Boolean,
    val dateIso: String,
    val habitValue: Double?,
    val habitUnit: String,
    val trackerValue: Double?,
    val trackerUnit: String,
    val trackerValueInHabitUnit: Double?
)

object LinkedTrackerEngine {

    private const val ML_PER_FL_OZ = 29.5735

    fun parseUnit(rawUnit: String?): CanonicalUnit {
        val norm = rawUnit.orEmpty().trim().lowercase(Locale.US)
        return when (norm) {
            "l", "lt", "liter", "liters", "litre", "litres" -> CanonicalUnit.LITRE
            "ml", "milliliter", "milliliters", "millilitre", "millilitres" -> CanonicalUnit.MILLILITRE
            "cup", "cups", "glass", "glasses" -> CanonicalUnit.CUP
            "oz", "fl oz", "floz", "ounce", "ounces" -> CanonicalUnit.FL_OZ
            "m", "min", "mins", "minute", "minutes" -> CanonicalUnit.MINUTE
            "h", "hr", "hrs", "hour", "hours" -> CanonicalUnit.HOUR
            else -> CanonicalUnit.OTHER
        }
    }

    fun effectiveHabitUnit(habit: HabitEntity): String {
        return when {
            habit.unit.isNotBlank() -> habit.unit.trim()
            habit.type == HabitType.DURATION -> "min"
            else -> ""
        }
    }

    fun isHabitTypeCompatible(habitType: HabitType): Boolean {
        return habitType == HabitType.NUMERICAL || habitType == HabitType.DURATION
    }

    fun isHabitCompatibleWithTracker(habit: HabitEntity, tracker: PersonalTrackerEntity): Boolean {
        if (!isHabitTypeCompatible(habit.type)) return false
        val hUnit = parseUnit(effectiveHabitUnit(habit))
        val tUnit = parseUnit(tracker.unit)
        val rawHabitUnit = effectiveHabitUnit(habit).trim().lowercase(Locale.US)
        val rawTrackerUnit = tracker.unit.trim().lowercase(Locale.US)
        if (tUnit.dimension != CanonicalUnitDimension.NONE) {
            if (hUnit.dimension != tUnit.dimension) {
                val allowBlankDuration = rawHabitUnit.isBlank() &&
                    habit.type == HabitType.DURATION &&
                    tUnit.dimension == CanonicalUnitDimension.DURATION
                if (!allowBlankDuration) return false
            }
        } else if (rawHabitUnit.isNotBlank() && rawTrackerUnit.isNotBlank() && rawHabitUnit != rawTrackerUnit) {
            val scaleAliases = setOf("/ 5", "/5", "/ 10", "/10", "score", "rating", "level", "pts", "points")
            if (!(rawHabitUnit in scaleAliases && rawTrackerUnit in scaleAliases)) {
                return false
            }
        }
        // Sleep / Screen time work cleanly with DURATION or NUMERICAL; mood/energy/water work with NUMERICAL
        return when (tracker.key) {
            "mood", "energy", "water" -> habit.type == HabitType.NUMERICAL
            "sleep", "screen_time" -> habit.type == HabitType.DURATION || habit.type == HabitType.NUMERICAL
            else -> true
        }
    }

    fun compatibleTrackersForHabit(
        habit: HabitEntity,
        trackers: List<PersonalTrackerEntity>
    ): List<PersonalTrackerEntity> {
        if (!isHabitTypeCompatible(habit.type)) return emptyList()
        return trackers.filter { isHabitCompatibleWithTracker(habit, it) }
    }

    fun convertValue(
        value: Double,
        fromUnitRaw: String?,
        toUnitRaw: String?,
        waterCupSizeMl: Int = 250
    ): Double {
        if (!value.isFinite() || value <= 0.0) return 0.0
        val cupMl = waterCupSizeMl.coerceIn(50, 1000).toDouble()
        val fromUnit = parseUnit(fromUnitRaw)
        val toUnit = parseUnit(toUnitRaw)

        if (fromUnit == toUnit) return roundClean(value)
        if (fromUnit.dimension == CanonicalUnitDimension.NONE ||
            toUnit.dimension == CanonicalUnitDimension.NONE ||
            fromUnit.dimension != toUnit.dimension
        ) {
            return roundClean(value)
        }

        val converted = when (fromUnit.dimension) {
            CanonicalUnitDimension.VOLUME -> {
                val ml = when (fromUnit) {
                    CanonicalUnit.LITRE -> value * 1000.0
                    CanonicalUnit.MILLILITRE -> value
                    CanonicalUnit.CUP -> value * cupMl
                    CanonicalUnit.FL_OZ -> value * ML_PER_FL_OZ
                    else -> value
                }
                when (toUnit) {
                    CanonicalUnit.LITRE -> ml / 1000.0
                    CanonicalUnit.MILLILITRE -> ml
                    CanonicalUnit.CUP -> ml / cupMl
                    CanonicalUnit.FL_OZ -> ml / ML_PER_FL_OZ
                    else -> ml
                }
            }

            CanonicalUnitDimension.DURATION -> {
                val mins = when (fromUnit) {
                    CanonicalUnit.HOUR -> value * 60.0
                    CanonicalUnit.MINUTE -> value
                    else -> value
                }
                when (toUnit) {
                    CanonicalUnit.HOUR -> mins / 60.0
                    CanonicalUnit.MINUTE -> mins
                    else -> mins
                }
            }

            CanonicalUnitDimension.NONE -> value
        }
        return roundClean(converted)
    }

    fun trackerValueToHabitValue(
        trackerValue: Double,
        tracker: PersonalTrackerEntity,
        habit: HabitEntity,
        waterCupSizeMl: Int = 250
    ): Double {
        return convertValue(
            value = trackerValue,
            fromUnitRaw = tracker.unit,
            toUnitRaw = effectiveHabitUnit(habit),
            waterCupSizeMl = waterCupSizeMl
        )
    }

    fun habitValueToTrackerValue(
        habitValue: Double,
        habit: HabitEntity,
        tracker: PersonalTrackerEntity,
        waterCupSizeMl: Int = 250
    ): Double {
        val converted = convertValue(
            value = habitValue,
            fromUnitRaw = effectiveHabitUnit(habit),
            toUnitRaw = tracker.unit,
            waterCupSizeMl = waterCupSizeMl
        )
        return converted.coerceIn(0.0, tracker.maxScale.coerceAtLeast(converted))
    }

    fun waterCupDeltaInTrackerUnit(
        tracker: PersonalTrackerEntity,
        waterCupSizeMl: Int = 250
    ): Double {
        val cupMl = waterCupSizeMl.coerceIn(50, 1000).toDouble()
        return when (parseUnit(tracker.unit)) {
            CanonicalUnit.LITRE -> roundClean(cupMl / 1000.0)
            CanonicalUnit.MILLILITRE -> cupMl
            CanonicalUnit.CUP -> 1.0
            CanonicalUnit.FL_OZ -> roundClean(cupMl / ML_PER_FL_OZ)
            else -> tracker.step.coerceAtLeast(0.25)
        }
    }

    fun quickStepForHabit(
        habit: HabitEntity,
        linkedTracker: PersonalTrackerEntity?,
        waterCupSizeMl: Int = 250
    ): Double {
        val target = HabitScheduleEngine.effectiveTargetValue(habit)
        if (linkedTracker?.key == "water") {
            return when (parseUnit(effectiveHabitUnit(habit))) {
                CanonicalUnit.LITRE -> roundClean(waterCupSizeMl.coerceIn(50, 1000) / 1000.0)
                CanonicalUnit.MILLILITRE -> waterCupSizeMl.coerceIn(50, 1000).toDouble()
                CanonicalUnit.CUP -> 1.0
                CanonicalUnit.FL_OZ -> roundClean(waterCupSizeMl.coerceIn(50, 1000) / ML_PER_FL_OZ)
                else -> 1.0
            }
        }
        return when (habit.type) {
            HabitType.DURATION -> when {
                target >= 45.0 -> 15.0
                target >= 20.0 -> 10.0
                else -> 5.0
            }
            HabitType.NUMERICAL -> when {
                linkedTracker != null && parseUnit(effectiveHabitUnit(habit)) == CanonicalUnit.HOUR -> 0.5
                target >= 1000.0 -> 250.0
                target >= 100.0 -> 25.0
                else -> 1.0
            }
            HabitType.BOOLEAN, HabitType.AVOIDANCE -> 1.0
        }
    }

    fun detectLinkConflict(
        habit: HabitEntity,
        tracker: PersonalTrackerEntity,
        habitLogs: List<HabitLogEntity>,
        trackerLogs: List<TrackerLogEntity>,
        dateIso: String,
        waterCupSizeMl: Int = 250
    ): LinkConflictSummary {
        val hLog = habitLogs.firstOrNull { it.habitId == habit.id && it.dateIso == dateIso }
        val tLog = trackerLogs.firstOrNull { it.trackerId == tracker.id && it.dateIso == dateIso }
        val hVal = hLog?.takeIf { it.recordedValue > 0.0 || it.state == HabitDayState.COMPLETED }?.recordedValue
        val tVal = tLog?.takeIf { it.value > 0.0 }?.value
        val convertedTracker = tVal?.let { trackerValueToHabitValue(it, tracker, habit, waterCupSizeMl) }

        val conflict = when {
            hVal != null && convertedTracker != null -> abs(hVal - convertedTracker) > 0.05
            hVal != null && tVal == null -> true
            hVal == null && tVal != null -> true
            else -> false
        }
        return LinkConflictSummary(
            hasConflict = conflict,
            dateIso = dateIso,
            habitValue = hVal,
            habitUnit = effectiveHabitUnit(habit),
            trackerValue = tVal,
            trackerUnit = tracker.unit,
            trackerValueInHabitUnit = convertedTracker
        )
    }

    /**
     * Resolves authoritative (habitValue, trackerValue) pair when linking an existing habit and tracker.
     */
    fun resolveConflictValues(
        habit: HabitEntity,
        tracker: PersonalTrackerEntity,
        habitValue: Double?,
        trackerValue: Double?,
        strategy: LinkResolutionStrategy,
        waterCupSizeMl: Int = 250
    ): Pair<Double, Double> {
        val hVal = habitValue ?: 0.0
        val tVal = trackerValue ?: 0.0
        val tInHabit = trackerValueToHabitValue(tVal, tracker, habit, waterCupSizeMl)
        val hInTracker = habitValueToTrackerValue(hVal, habit, tracker, waterCupSizeMl)

        return when (strategy) {
            LinkResolutionStrategy.KEEP_TRACKER_VALUE -> tInHabit to roundClean(tVal)
            LinkResolutionStrategy.KEEP_HABIT_VALUE -> roundClean(hVal) to hInTracker
            LinkResolutionStrategy.USE_HIGHER_VALUE -> {
                if (tInHabit >= hVal) tInHabit to roundClean(tVal)
                else roundClean(hVal) to hInTracker
            }
        }
    }

    fun shouldSyncHabitCompletionOnDate(habit: HabitEntity, date: LocalDate): Boolean {
        return HabitScheduleEngine.isScheduledOn(habit, date)
    }

    fun formatQuantity(value: Double, unit: String = ""): String {
        val clean = roundClean(value)
        val numText = if (abs(clean - clean.roundToInt()) < 0.0005) {
            clean.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.3f", clean).trimEnd('0').trimEnd('.')
        }
        return if (unit.isBlank()) numText else "$numText $unit"
    }

    fun roundClean(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 1000.0).roundToInt() / 1000.0
    }
}
