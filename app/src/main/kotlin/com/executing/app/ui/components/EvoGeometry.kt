package com.executing.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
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

    fun require(id: String): EvoNodeBounds = requireNotNull(bounds(id)) {
        "Missing geometry node '$id'. Known: ${nodes.keys.sorted()}"
    }

    fun flag(id: String, name: String, value: Boolean) {
        flags["$id/$name"] = value
    }

    fun flag(id: String, name: String): Boolean = flags["$id/$name"] ?: false
}

/** Records layout geometry without altering drawing, hit testing or semantics. */
fun Modifier.evoGeometry(id: String, clipBounds: Boolean = true): Modifier =
    onGloballyPositioned { coordinates ->
        EvoGeometry.record(id, coordinates.boundsInWindow(clipBounds))
    }