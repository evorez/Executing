package com.executing.app.ui.screens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.CancellableContinuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume

/**
 * The gesture engine, driven the way a real pointer stream drives it.
 *
 * The frame clock is under the test's control, so every assertion is about what the engine *did*
 * per pointer event and per frame, rather than about a screenshot. These are the properties the
 * rebuild is meant to guarantee:
 *
 *  - the lens is at the finger on every move, with no spring lag and no per-move animation restart;
 *  - a drag never commits a tab; exactly one commit happens, on release;
 *  - a release settles on a real spring, and an interrupted settle resumes from where it was;
 *  - nothing keeps running while the bar is idle.
 */
class NavLensEngineTest {

    // 360dp wide bar, density 1, four tabs - the same geometry the capture harness uses.
    private val metrics = LensMetrics(
        pillWidth = 328f,
        pillHeight = 72f,
        tabWidth = 80f,
        tabHeight = 56f,
        barPadding = 4f,
        barRadius = 26f,
        lensWidth = 96f,
        lensHeight = 74f,
        tabCount = 4,
    )

    private fun centre(index: Int): Float = metrics.barPadding + metrics.tabWidth * (index + 0.5f)

    private fun engine(block: suspend Engine.() -> Unit) = runBlocking {
        val clock = TestFrameClock()
        val scope = CoroutineScope(Dispatchers.Unconfined + clock)
        val controller = NavLensController(scope, density = 1f)
        // The first frame has to exist before anything can move.
        controller.press(metrics, 0, reducedMotion = false)
        controller.rest(metrics, 0, reducedMotion = false)
        try {
            Engine(controller, clock).block()
        } finally {
            scope.cancelAndJoin()
        }
    }

    private class Engine(
        val controller: NavLensController,
        val clock: TestFrameClock,
    ) {
        /** Pumps vsync frames until the engine reports it is idle, and returns how many it took. */
        fun settle(maxFrames: Int = 600): Int {
            var frames = 0
            while (clock.tick()) {
                frames++
                check(frames < maxFrames) { "the lens never settled: ${controller.phase}" }
                if (controller.phase == LensPhase.Idle && !clock.hasWaiters()) break
            }
            return frames
        }
    }

    @Test
    fun `the lens is on the finger for every move of a slow drag`() = engine {
        val start = centre(0)
        var time = 100L
        controller.dragStart(metrics, start, time, reducedMotion = false)

        // A slow drag across all four tabs: 40 moves, one every 8ms (a 120Hz pointer stream).
        val moves = 40
        for (step in 1..moves) {
            time += 8L
            val x = start + (centre(3) - start) * step / moves
            controller.dragTo(metrics, x, time)
            assertEquals(x, controller.frame.centerX, "move $step: the lens must be exactly on the finger")
        }
        assertEquals(LensPhase.Dragging, controller.phase)
    }

    @Test
    fun `no pointer move restarts an animation`() = engine {
        val start = centre(0)
        var time = 100L
        controller.dragStart(metrics, start, time, reducedMotion = false)
        val loopsAtDragStart = controller.loopsStarted

        repeat(60) { step ->
            time += 8L
            controller.dragTo(metrics, start + step * 0.5f, time)
        }

        assertEquals(
            loopsAtDragStart,
            controller.loopsStarted,
            "every pointer move must reuse the one running frame loop",
        )
        // And the drag itself must not have written frames it did not need.
        assertEquals(60, controller.moveWrites)
    }

    @Test
    fun `a drag never commits and the release commits exactly once`() = engine {
        assertEquals(0, controller.committedIndex)
        val start = centre(0)
        var time = 100L
        controller.dragStart(metrics, start, time, reducedMotion = false)

        repeat(24) { step ->
            time += 8L
            controller.dragTo(metrics, start + (centre(3) - start) * (step + 1) / 24f, time)
        }

        // Still dragging: the tab under the finger has not been committed.
        assertEquals(0, controller.committedIndex, "a drag must never switch screens")

        val committed = controller.release(metrics, centre(2), reducedMotion = false)
        assertEquals(2, committed)
        assertEquals(2, controller.committedIndex, "the release must commit the tab under the finger")
        assertEquals(LensPhase.Settling, controller.phase)
    }

    @Test
    fun `a held drag keeps the lens where the finger is`() = engine {
        val start = centre(0)
        var time = 100L
        controller.dragStart(metrics, start, time, reducedMotion = false)
        controller.dragTo(metrics, centre(1) + 12f, time + 8L)

        // Holding between two tabs: nothing may drift, and nothing may keep animating.
        val held = controller.frame.centerX
        repeat(30) { clock.tick() }
        assertEquals(held, controller.frame.centerX, "a held finger must hold the lens still")
        assertEquals(LensPhase.Dragging, controller.phase)
    }

    @Test
    fun `reversing mid gesture follows the finger back`() = engine {
        val start = centre(0)
        var time = 100L
        controller.dragStart(metrics, start, time, reducedMotion = false)
        repeat(10) { step ->
            time += 8L
            controller.dragTo(metrics, start + 6f * (step + 1), time)
        }
        val forward = controller.frame.centerX
        repeat(10) { step ->
            time += 8L
            controller.dragTo(metrics, forward - 6f * (step + 1), time)
        }
        assertTrue(controller.frame.centerX < forward, "the lens must come back with the finger")
        // The commit is where the finger ended up, not where it turned around.
        assertEquals(0, controller.release(metrics, controller.frame.centerX, reducedMotion = false))
    }

    @Test
    fun `release settles on a spring and then stops`() = engine {
        val start = centre(0)
        var time = 100L
        controller.dragStart(metrics, start, time, reducedMotion = false)
        repeat(20) { step ->
            time += 8L
            controller.dragTo(metrics, start + 3f * (step + 1), time)
        }
        controller.release(metrics, centre(1), reducedMotion = false)

        val frames = settle()
        assertEquals(centre(1), controller.frame.centerX, "the lens must land exactly on the tab")
        assertEquals(LensPhase.Idle, controller.phase, "the loop must stop once the lens has landed")
        assertTrue(frames in 4..90, "a settle should take a handful of frames, not $frames")

        val writes = controller.frameWrites
        repeat(10) { clock.tick() }
        assertEquals(writes, controller.frameWrites, "an idle bar must not write frames")
    }

    @Test
    fun `a new gesture cancels an animation that is still running`() = engine {
        var time = 100L
        controller.tap(metrics, 0, 3, reducedMotion = false)
        // Let the glide get part of the way, then take the lens back with a drag.
        repeat(4) { clock.tick() }
        val mid = controller.frame.centerX
        assertTrue(mid > centre(0) + 1f, "the glide should be under way")

        controller.dragStart(metrics, centre(1), time, reducedMotion = false)
        assertEquals(centre(1), controller.frame.centerX, "a new gesture owns the lens at once")
        assertEquals(LensPhase.Dragging, controller.phase)

        controller.dragTo(metrics, centre(2), time + 8L)
        assertEquals(centre(2), controller.frame.centerX)
        // Releasing lands on the tab under the finger, with no leftover momentum from the glide.
        assertEquals(2, controller.release(metrics, centre(2), reducedMotion = false))
        settle()
        assertEquals(centre(2), controller.frame.centerX)
    }

    @Test
    fun `a fast flick commits the tab it was travelling towards`() = engine {
        var time = 100L
        controller.dragStart(metrics, centre(1), time, reducedMotion = false)
        // A flick: the finger only just crosses into the neighbouring tab, but fast.
        repeat(4) { step ->
            time += 8L
            controller.dragTo(metrics, centre(1) + 4f * (step + 1), time)
        }
        val committed = controller.release(metrics, centre(1) + 16f, reducedMotion = false)
        assertEquals(2, committed, "a flick must carry the commit to the next tab")
    }

    @Test
    fun `a slow release commits where the finger is`() = engine {
        var time = 100L
        controller.dragStart(metrics, centre(1), time, reducedMotion = false)
        repeat(20) { step ->
            time += 40L
            controller.dragTo(metrics, centre(1) + 0.5f * (step + 1), time)
        }
        val committed = controller.release(metrics, controller.frame.centerX, reducedMotion = false)
        assertEquals(1, committed, "a slow release must not skip a tab")
    }

    @Test
    fun `reduced motion still follows the finger and lands without a spring`() = engine {
        var time = 100L
        controller.dragStart(metrics, centre(0), time, reducedMotion = true)
        controller.dragTo(metrics, centre(2), time + 8L)
        assertEquals(centre(2), controller.frame.centerX)
        assertEquals(2, controller.release(metrics, centre(2), reducedMotion = true))
        // No loop may be left running for a motion the user asked to remove.
        assertTrue(controller.loopsStarted == 0, "reduced motion must not start a frame loop")
        assertEquals(LensPhase.Idle, controller.phase)
    }

    @Test
    fun `selection changes never yank a lens that a gesture owns`() = engine {
        var time = 100L
        controller.dragStart(metrics, centre(1), time, reducedMotion = false)
        controller.dragTo(metrics, centre(1) + 20f, time + 8L)

        // The screen under the bar changed selection while the finger is down.
        controller.rest(metrics, 3, reducedMotion = false)

        assertEquals(
            centre(1) + 20f,
            controller.frame.centerX,
            "an external selection change must not move a lens under a finger",
        )
        assertEquals(LensPhase.Dragging, controller.phase)
    }
}

/** A vsync clock the test pumps by hand, so a settle can be counted frame by frame. */
private class TestFrameClock : MonotonicFrameClock {
    private var nanos = 0L

    override val key: CoroutineContext.Key<*> get() = Key

    companion object Key : CoroutineContext.Key<TestFrameClock>

    private val waiters = ArrayDeque<CancellableContinuation<Long>>()

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
        val frame = suspendCancellableCoroutine { continuation -> waiters.addLast(continuation) }
        return onFrame(frame)
    }

    fun hasWaiters(): Boolean = waiters.isNotEmpty()

    /** Resumes one waiting frame. Returns false when nothing is waiting, i.e. the bar is idle. */
    fun tick(): Boolean {
        val waiter = waiters.removeFirstOrNull() ?: return false
        nanos += 8_333_333L // one 120Hz frame
        waiter.resume(nanos)
        return true
    }
}
