package `in`.evorez.executing.ui.screens.rewards

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun formatShortDate(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}
