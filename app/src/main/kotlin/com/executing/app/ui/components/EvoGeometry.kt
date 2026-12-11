package com.executing.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/** Root-window geometry snapshot used by Robolectric layout regression tests. */
data class EvoNodeBounds(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

object EvoGeometry {
    private val nodes = mutableMapOf<String, EvoNodeBounds>()
    private val flags = mutableMapOf<String, Boolean>()
    private val metrics = mutableMapOf<String, Float>()

    fun record(id: String, bounds: Rect) {
        nodes[id] = EvoNodeBounds(bounds.left, bounds.top, bounds.right, bounds.bottom)
    }

    fun reset(preserveIds: Set<String> = emptySet()) {
        val preserved = nodes.filterKeys { it in preserveIds }
        nodes.clear()
        nodes.putAll(preserved)
        flags.clear()
    }

    fun bounds(id: String): EvoNodeBounds? = nodes[id]

    /** How many layout nodes the current screen recorded; a blank screen records almost none. */
    fun nodeCount(): Int = nodes.size

    fun require(id: String): EvoNodeBounds = requireNotNull(bounds(id)) {
        "Missing geometry node '$id'. Known: ${nodes.keys.sorted()}"
    }

    fun flag(id: String, name: String, value: Boolean) {
        flags["$id/$name"] = value
    }

    fun flag(id: String, name: String): Boolean = flags["$id/$name"] ?: false

    /** A named numeric reading (frame writes, layer records, timings) for the capture harness. */
    fun metric(name: String, value: Float) {
        metrics[name] = value
    }

    fun metric(name: String): Float? = metrics[name]

    fun metrics(): Map<String, Float> = metrics.toMap()
}

/** Records layout geometry without altering drawing, hit testing or semantics. */
fun Modifier.evoGeometry(id: String, clipBounds: Boolean = true): Modifier =
    onGloballyPositioned { coordinates ->
        EvoGeometry.record(
            id,
            if (clipBounds) coordinates.boundsInWindow() else coordinates.unclippedBoundsInWindow(),
        )
    }

private fun LayoutCoordinates.unclippedBoundsInWindow(): Rect {
    val topLeft = localToWindow(Offset.Zero)
    val topRight = localToWindow(Offset(size.width.toFloat(), 0f))
    val bottomRight = localToWindow(Offset(size.width.toFloat(), size.height.toFloat()))
    val bottomLeft = localToWindow(Offset(0f, size.height.toFloat()))
    return Rect(
        left = minOf(topLeft.x, topRight.x, bottomRight.x, bottomLeft.x),
        top = minOf(topLeft.y, topRight.y, bottomRight.y, bottomLeft.y),
        right = maxOf(topLeft.x, topRight.x, bottomRight.x, bottomLeft.x),
        bottom = maxOf(topLeft.y, topRight.y, bottomRight.y, bottomLeft.y),
    )
}