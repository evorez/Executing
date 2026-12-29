package `in`.evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.workspace.AccountWorkspace
import `in`.evorez.executing.domain.model.HabitDayState
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * P12 · database race conditions.
 *
 * Real threads, real Room, real SQLite (Robolectric) — not a simulation of concurrency. Each test
 * either completes with a consistent result or fails; anything unrecovered (`SQLiteConstraint`,
 * `SQLiteDatabaseLocked`, a dropped write) surfaces as a test failure instead of a user losing a
 * log entry in the field.
 *
 * The barriers and latches are deliberate: they force the writes to overlap, so the test proves
 * something even on a single-core CI box.
 */
@RunWith(RobolectricTestRunner::class)
class P12DatabaseConcurrencyTest {

    private lateinit var ctx: Context
    private lateinit var db: ExecutingDatabase
    private val today = "2026-12-24"

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        AccountWorkspace.bindLegacy(ctx)
        ExecutingDatabase.closeAllInstances()
        db = Room.inMemoryDatabaseBuilder(ctx, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        runCatching { db.close() }
        ExecutingDatabase.closeAllInstances()
        listOf(
            AccountWorkspace.LEGACY_DB_NAME,
            AccountWorkspace.accountDatabaseName("google_sub:aaa"),
            AccountWorkspace.accountDatabaseName("google_sub:bbb")
        ).forEach { runCatching { ctx.deleteDatabase(it) } }
    }

    // ------------------------------------------------------- one row per habit-day

    @Test
    fun `concurrent writes for the same habit and day leave exactly one row`() = runBlocking {
        val habitId = db.habitDao().insert(HabitEntity(name = "Read", startDateIso = today))
        val workers = 16
        val start = CountDownLatch(1)

        val results = (1..workers).map { i ->
            async(Dispatchers.IO) {
                start.await()
                withContext(Dispatchers.IO) {
                    // Half the writers race to create, half race to update — the classic
                    // "tap the habit twice while the widget toggles it" collision.
                    db.habitLogDao().upsert(
                        HabitLogEntity(
                            habitId = habitId,
                            dateIso = today,
                            state = if (i % 2 == 0) HabitDayState.COMPLETED else HabitDayState.INTENTIONALLY_SKIPPED,
                            recordedValue = i.toDouble()
                        )
                    )
                }
            }
        }
        start.countDown()
        results.awaitAll()

        val logs = db.habitLogDao().getLogsForDate(today)
        assertThat(logs).hasSize(1)
        assertThat(logs.first().habitId).isEqualTo(habitId)
    }

    @Test
    fun `unique index still holds when every writer inserts directly`() = runBlocking {
        val habitId = db.habitDao().insert(HabitEntity(name = "Meditate", startDateIso = today))
        val workers = 24
        val start = CountDownLatch(1)

        val inserted = (1..workers).map {
            async(Dispatchers.IO) {
                start.await()
                db.habitLogDao().insertLogIgnore(
                    HabitLogEntity(habitId = habitId, dateIso = today, state = HabitDayState.COMPLETED)
                )
            }
        }
        start.countDown()
        inserted.awaitAll()

        assertThat(db.habitLogDao().getLogsForDate(today)).hasSize(1)
    }

    // ------------------------------------------------------- no dropped writes

    @Test
    fun `two hundred concurrent inserts all land`() = runBlocking {
        val total = 200
        val start = CountDownLatch(1)

        val writes = (1..total).map { i ->
            async(Dispatchers.IO) {
                start.await()
                db.habitDao().insert(HabitEntity(name = "Habit $i", startDateIso = today))
            }
        }
        start.countDown()
        writes.awaitAll()

        val stored = db.habitDao().getAllHabits()
        assertThat(stored).hasSize(total)
        assertThat(stored.map { it.name }.toSet()).hasSize(total)
    }

    @Test
    fun `reads during a write storm never throw or see a partial row`() = runBlocking {
        val habitId = db.habitDao().insert(HabitEntity(name = "Write target", startDateIso = today))
        val failures = Collections.synchronizedList(mutableListOf<Throwable>())
        val reads = AtomicInteger()
        val stop = CountDownLatch(1)

        val reader = async(Dispatchers.IO) {
            while (stop.count > 0L) {
                runCatching { db.habitLogDao().getLogsForDate(today) }
                    .onSuccess { reads.incrementAndGet() }
                    .onFailure { failures += it }
            }
        }
        val writers = (1..50).map {
            async(Dispatchers.IO) {
                db.habitLogDao().upsert(
                    HabitLogEntity(
                        habitId = habitId,
                        dateIso = today,
                        // Distinct dates would be unrealistic; same row, many writers.
                        state = HabitDayState.COMPLETED
                    )
                )
            }
        }
        writers.awaitAll()
        stop.countDown()
        reader.await()

        assertThat(failures.map { it::class.java.simpleName }).isEmpty()
        assertThat(reads.get()).isGreaterThan(0)
        assertThat(db.habitLogDao().getLogsForDate(today)).hasSize(1)
    }

    // ------------------------------------------------------- workspace races

    @Test
    fun `concurrent getInstance hands every thread the same database`() {
        AccountWorkspace.bindAccount(ctx, "google_sub:aaa")
        val pool = Executors.newFixedThreadPool(12)
        val results = Collections.synchronizedSet(mutableSetOf<ExecutingDatabase>())
        val latch = CountDownLatch(1)
        val start = CountDownLatch(1)
        repeat(48) {
            pool.execute {
                latch.countDown()
                start.await()
                runCatching { ExecutingDatabase.getInstance(ctx) }.onSuccess { results += it }
            }
        }
        latch.await(10, TimeUnit.SECONDS)
        start.countDown()
        pool.shutdown()
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue()

        assertThat(results).hasSize(1)
        assertThat(ExecutingDatabase.activeDatabaseName(ctx))
            .isEqualTo(AccountWorkspace.accountDatabaseName("google_sub:aaa"))
    }

    @Test
    fun `parallel writers in two workspaces never mix rows`() = runBlocking {
        val dbA = openWorkspace("google_sub:aaa")
        val dbB = openWorkspace("google_sub:bbb")
        val start = CountDownLatch(1)

        val jobs = listOf(
            async(Dispatchers.IO) {
                start.await()
                repeat(40) { i -> dbA.habitDao().insert(HabitEntity(name = "A$i", startDateIso = today)) }
            },
            async(Dispatchers.IO) {
                start.await()
                repeat(40) { i -> dbB.habitDao().insert(HabitEntity(name = "B$i", startDateIso = today)) }
            }
        )
        start.countDown()
        jobs.awaitAll()

        val namesA = dbA.habitDao().getAllHabits().map { it.name }
        val namesB = dbB.habitDao().getAllHabits().map { it.name }
        assertThat(namesA).hasSize(40)
        assertThat(namesB).hasSize(40)
        assertThat(namesA).containsNoneIn(namesB)
        assertThat(namesA.all { it.startsWith("A") }).isTrue()
        assertThat(namesB.all { it.startsWith("B") }).isTrue()
    }

    @Test
    fun `a workspace transition keeps A's committed rows and cannot see them from B`() = runBlocking {
        AccountWorkspace.bindAccount(ctx, "google_sub:aaa")
        val dbA = ExecutingDatabase.getInstance(ctx)
        val idA = dbA.habitDao().insert(HabitEntity(name = "A: before the switch", startDateIso = today))
        withContext(Dispatchers.IO) {
            dbA.habitLogDao().upsert(
                HabitLogEntity(habitId = idA, dateIso = today, state = HabitDayState.COMPLETED)
            )
        }

        // Exactly what SessionWorkspaceBinder does on a real account switch.
        ExecutingDatabase.closeAllInstances()
        AccountWorkspace.bindAccount(ctx, "google_sub:bbb")
        val dbB = ExecutingDatabase.getInstance(ctx)
        assertThat(dbB.habitLogDao().getLogsForDate(today)).isEmpty()
        assertThat(dbB.habitDao().getAllHabits()).isEmpty()

        // Switch back: the first account's rows are still there, once.
        ExecutingDatabase.closeAllInstances()
        AccountWorkspace.bindAccount(ctx, "google_sub:aaa")
        val reopenedA = ExecutingDatabase.getInstance(ctx)
        assertThat(reopenedA.habitLogDao().getLogsForDate(today)).hasSize(1)
    }

    private fun openWorkspace(accountKey: String): ExecutingDatabase =
        Room.databaseBuilder(ctx, ExecutingDatabase::class.java, AccountWorkspace.accountDatabaseName(accountKey))
            .allowMainThreadQueries()
            .build()
}
