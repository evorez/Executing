package `in`.evorez.executing.domain.engine

/**
 * Formats minutes since midnight (0..1439) in 12-hour clock with AM/PM.
 */
fun formatTime12Hour(minutesFromMidnight: Int): String {
    val safe = ((minutesFromMidnight % 1440) + 1440) % 1440
    val hour24 = safe / 60
    val minute = safe % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    return "$hour12:%02d $amPm".format(minute)
}

fun formatTimeRange12Hour(startMinutes: Int, endMinutes: Int): String {
    return "${formatTime12Hour(startMinutes)} – ${formatTime12Hour(endMinutes)}"
}
