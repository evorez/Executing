package com.executing.app.ui.screens

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.CancellableContinuation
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
        controller.press(metrics, centre(0), 0, reducedMotion = false)
        controller.rest(metrics, 0, reducedMotion = false)
        try {
            Engine(controller, clock).block()
        } finally {
            scope.cancel()
        }
    }

    private class Engine(
        val controller: NavLensController,
        val clock: TestFrameClock,
    ) {
        /** The engine's own account, so a failure says why rather than only what. */
        fun state(): String =
            "phase=" + controller.phase +
                " loops=" + controller.loopsStarted +
                " writes=" + controller.frameWrites +
                " dragFrames=" + controller.dragFrames +
                " moveWrites=" + controller.moveWrites +
                " lensX=" + controller.frame.centerX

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
            assertEquals("move $step: the lens must be exactly on the finger", x, controller.frame.centerX)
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
            "every pointer move must reuse the one running frame loop",
            loopsAtDragStart,
            controller.loopsStarted,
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
        assertEquals("a drag must never switch screens", 0, controller.committedIndex)

        val committed = controller.release(metrics, centre(2), reducedMotion = false)
        assertEquals(2, committed)
        assertEquals("the release must commit the tab under the finger", 2, controller.committedIndex)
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
        assertEquals("a held finger must hold the lens still", held, controller.frame.centerX)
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
        assertTrue("the lens must come back with the finger", controller.frame.centerX < forward)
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
        assertEquals(
            "the lens must land exactly on the tab (" + state() + " frames=" + frames + ")",
            centre(1),
            controller.frame.centerX,
        )
        assertEquals("the loop must stop once the lens has landed", LensPhase.Idle, controller.phase)
        assertTrue("a settle should take a handful of frames, not $frames", frames in 4..90)

        val writes = controller.frameWrites
        repeat(10) { clock.tick() }
        assertEquals("an idle bar must not write frames", writes, controller.frameWrites)
    }

    @Test
    fun `a new gesture cancels an animation that is still running`() = engine {
        var time = 100L
        controller.tap(metrics, 0, 3, reducedMotion = false)
        // Let the glide get part of the way, then take the lens back with a drag.
        repeat(4) { clock.tick() }
        val mid = controller.frame.centerX
        assertTrue("the glide should be under way (" + state() + " mid=" + mid + ")", mid > centre(0) + 1f)

        controller.dragStart(metrics, centre(1), time, reducedMotion = false)
        assertEquals("a new gesture owns the lens at once", centre(1), controller.frame.centerX)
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
        assertEquals("a flick must carry the commit to the next tab", 2, committed)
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
        assertEquals("a slow release must not skip a tab", 1, committed)
    }

    @Test
    fun `reduced motion still follows the finger and lands without a spring`() = engine {
        var time = 100L
        controller.dragStart(metrics, centre(0), time, reducedMotion = true)
        controller.dragTo(metrics, centre(2), time + 8L)
        assertEquals(centre(2), controller.frame.centerX)
        assertEquals(2, controller.release(metrics, centre(2), reducedMotion = true))
        // No loop may be left running for a motion the user asked to remove.
        assertTrue("reduced motion must not start a frame loop", controller.loopsStarted == 0)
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
            "an external selection change must not move a lens under a finger",
            centre(1) + 20f,
            controller.frame.centerX,
        )
        assertEquals(LensPhase.Dragging, controller.phase)
    }
}

/** A vsync clock the test pumps by hand, so a settle can be counted frame by frame. */
private class TestFrameClock : androidx.compose.runtime.MonotonicFrameClock {
    private var nanos = 0L

    // The element must be registered under the interface's key: Compose looks the clock up with
    // MonotonicFrameClock.Key, so a key of its own would make the clock invisible to withFrameNanos.
    override val key: CoroutineContext.Key<*> get() = MonotonicFrameClock.Key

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
