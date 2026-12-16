package `in`.evorez.executing.domain.engine

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Injectable clock abstraction for deterministic streak calculation,
 * midnight rollover handling, timezone transitions, and unit testing.
 */
interface ExecutingClock {
    fun today(): LocalDate
    fun nowMillis(): Long
    fun zoneId(): ZoneId
}

class JavaTimeExecutingClock(
    private val clockProvider: () -> Clock = { Clock.systemDefaultZone() }
) : ExecutingClock {
    override fun today(): LocalDate = LocalDate.now(clockProvider())
    override fun nowMillis(): Long = clockProvider().millis()
    override fun zoneId(): ZoneId = clockProvider().zone
}

object SystemExecutingClock : ExecutingClock {
    override fun today(): LocalDate = LocalDate.now(Clock.systemDefaultZone())
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}

class FixedExecutingClock(
    private var instant: Instant,
    private var zone: ZoneId = ZoneOffset.UTC
) : ExecutingClock {

    constructor(
        date: LocalDate,
        hour: Int = 12,
        minute: Int = 0,
        zone: ZoneId = ZoneOffset.UTC
    ) : this(date.atTime(hour, minute).atZone(zone).toInstant(), zone)

    fun setDate(date: LocalDate, hour: Int = 12, minute: Int = 0, newZone: ZoneId = zone) {
        zone = newZone
        instant = date.atTime(hour, minute).atZone(newZone).toInstant()
    }

    fun advanceDays(days: Long) {
        instant = instant.plusSeconds(days * 86_400L)
    }

    fun setInstant(newInstant: Instant, newZone: ZoneId = zone) {
        instant = newInstant
        zone = newZone
    }

    override fun today(): LocalDate = instant.atZone(zone).toLocalDate()
    override fun nowMillis(): Long = instant.toEpochMilli()
    override fun zoneId(): ZoneId = zone
}

/**
 * Reactive LocalDate for Compose screens so midnight rollovers, timezone switches,
 * and app resume transitions never freeze stale `remember { LocalDate.now() }` dates.
 */
@Composable
fun rememberCurrentLocalDate(clock: ExecutingClock = SystemExecutingClock): LocalDate {
    var current by remember(clock) { mutableStateOf(clock.today()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    androidx.compose.runtime.DisposableEffect(lifecycleOwner, clock) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START) {
                val refreshed = clock.today()
                if (refreshed != current) {
                    current = refreshed
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(clock) {
        while (true) {
            val refreshed = clock.today()
            if (refreshed != current) {
                current = refreshed
            }
            delay(15_000L)
        }
    }

    return current
}
