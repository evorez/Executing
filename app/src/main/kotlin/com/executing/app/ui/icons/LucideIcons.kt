package com.executing.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Lucide line icons (ISC), converted locally to Compose vectors. */
object LucideIcons {
    val House: ImageVector  = lucide("house", listOf(
        "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
        "M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
    ))
    val CalendarDays: ImageVector  = lucide("calendar-days", listOf(
        "M8 2v3",
        "M16 2v3",
        "M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z",
        "M3 9h18",
        "M8 13h.01",
        "M12 13h.01",
        "M16 13h.01",
        "M8 17h.01",
        "M12 17h.01",
        "M16 17h.01",
    ))
    val ListChecks: ImageVector  = lucide("list-checks", listOf(
        "M13 5h8",
        "M13 12h8",
        "M13 19h8",
        "m3 17 2 2 4-4",
        "m3 7 2 2 4-4",
    ))
    val ChartSpline: ImageVector  = lucide("chart-spline", listOf(
        "M3 3v16a2 2 0 0 0 2 2h16",
        "M7 16c.5-2 1.5-7 4-7 2 0 2 3 4 3 2.5 0 4.5-5 5-7",
    ))
    val NotebookTabs: ImageVector  = lucide("notebook-tabs", listOf(
        "M2 6h4",
        "M2 10h4",
        "M2 14h4",
        "M2 18h4",
        "M6 2H18A2 2 0 0 1 20 4V20A2 2 0 0 1 18 22H6A2 2 0 0 1 4 20V4A2 2 0 0 1 6 2Z",
        "M15 2v20",
        "M15 7h5",
        "M15 12h5",
        "M15 17h5",
    ))
    val Settings2: ImageVector  = lucide("settings-2", listOf(
        "M14 17H5",
        "M19 7h-9",
        "M14 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z",
        "M4 7a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z",
    ))
    val Flame: ImageVector  = lucide("flame", listOf(
        "M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4",
    ))
    val Plus: ImageVector  = lucide("plus", listOf(
        "M5 12h14",
        "M12 5v14",
    ))
    val ChevronLeft: ImageVector  = lucide("chevron-left", listOf(
        "m15 18-6-6 6-6",
    ))
    val ChevronRight: ImageVector  = lucide("chevron-right", listOf(
        "m9 18 6-6-6-6",
    ))
    val X: ImageVector  = lucide("x", listOf(
        "M18 6 6 18",
        "m6 6 12 12",
    ))
    val Check: ImageVector  = lucide("check", listOf(
        "M20 6 9 17l-5-5",
    ))
    val Droplets: ImageVector  = lucide("droplets", listOf(
        "M7 16.3c2.2 0 4-1.83 4-4.05 0-1.16-.57-2.26-1.71-3.19S7.29 6.75 7 5.3c-.29 1.45-1.14 2.84-2.29 3.76S3 11.1 3 12.25c0 2.22 1.8 4.05 4 4.05",
        "M12.56 6.6A11 11 0 0 0 14 3.02c.5 2.5 2 4.9 4 6.5s3 3.5 3 5.5a6.98 6.98 0 0 1-11.91 4.97",
    ))
    val Moon: ImageVector  = lucide("moon", listOf(
        "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401",
    ))
    val Smile: ImageVector  = lucide("smile", listOf(
        "M15 10V9",
        "M16.472 15a6 6 0 0 1-8.943 0",
        "M9 10V9",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
    ))
    val Timer: ImageVector  = lucide("timer", listOf(
        "M10 2L14 2",
        "M12 14L15 11",
        "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z",
    ))
    val Target: ImageVector  = lucide("target", listOf(
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
        "M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z",
        "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z",
    ))
    val Sparkles: ImageVector  = lucide("sparkles", listOf(
        "M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z",
        "M20 2v4",
        "M22 4h-4",
        "M2 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z",
    ))
    val RotateCcw: ImageVector  = lucide("rotate-ccw", listOf(
        "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
        "M3 3v5h5",
    ))
    val Download: ImageVector  = lucide("download", listOf(
        "M12 15V3",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
        "m7 10 5 5 5-5",
    ))
    val Upload: ImageVector  = lucide("upload", listOf(
        "M12 3v12",
        "m17 8-5-5-5 5",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
    ))
    val Lock: ImageVector  = lucide("lock", listOf(
        "M5 11H19A2 2 0 0 1 21 13V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V13A2 2 0 0 1 5 11Z",
        "M7 11V7a5 5 0 0 1 10 0v4",
    ))
    val Shield: ImageVector  = lucide("shield", listOf(
        "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z",
    ))
    val Info: ImageVector  = lucide("info", listOf(
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
        "M12 16v-4",
        "M12 8h.01",
    ))
    val Folder: ImageVector  = lucide("folder", listOf(
        "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
    ))
    val FolderOpen: ImageVector  = lucide("folder-open", listOf(
        "m6 14 1.5-2.9A2 2 0 0 1 9.24 10H20a2 2 0 0 1 1.94 2.5l-1.54 6a2 2 0 0 1-1.95 1.5H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H18a2 2 0 0 1 2 2v2",
    ))
    val Text: ImageVector  = lucide("text", listOf(
        "M21 5H3",
        "M15 12H3",
        "M17 19H3",
    ))
    val Type: ImageVector  = lucide("type", listOf(
        "M12 4v16",
        "M4 7V5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v2",
        "M9 20h6",
    ))
    val Palette: ImageVector  = lucide("palette", listOf(
        "M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z",
        "M13 6.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z",
        "M17 10.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z",
        "M6 12.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z",
        "M8 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z",
    ))
    val GlassWater: ImageVector  = lucide("glass-water", listOf(
        "M5.116 4.104A1 1 0 0 1 6.11 3h11.78a1 1 0 0 1 .994 1.105L17.19 20.21A2 2 0 0 1 15.2 22H8.8a2 2 0 0 1-2-1.79z",
        "M6 12a5 5 0 0 1 6 0 5 5 0 0 0 6 0",
    ))
    val SlidersHorizontal: ImageVector  = lucide("sliders-horizontal", listOf(
        "M10 5H3",
        "M12 19H3",
        "M14 3v4",
        "M16 17v4",
        "M21 12h-9",
        "M21 19h-5",
        "M21 5h-7",
        "M8 10v4",
        "M8 12H3",
    ))
    val Sun: ImageVector  = lucide("sun", listOf(
        "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z",
        "M12 2v2",
        "M12 20v2",
        "m4.93 4.93 1.41 1.41",
        "m17.66 17.66 1.41 1.41",
        "M2 12h2",
        "M20 12h2",
        "m6.34 17.66-1.41 1.41",
        "m19.07 4.93-1.41 1.41",
    ))
    val Monitor: ImageVector  = lucide("monitor", listOf(
        "M4 3H20A2 2 0 0 1 22 5V15A2 2 0 0 1 20 17H4A2 2 0 0 1 2 15V5A2 2 0 0 1 4 3Z",
        "M8 21L16 21",
        "M12 17L12 21",
    ))
    val SunMoon: ImageVector  = lucide("sun-moon", listOf(
        "M12 2v2",
        "M14.837 16.385a6 6 0 1 1-7.223-7.222c.624-.147.97.66.715 1.248a4 4 0 0 0 5.26 5.259c.589-.255 1.396.09 1.248.715",
        "M16 12a4 4 0 0 0-4-4",
        "m19 5-1.256 1.256",
        "M20 12h2",
    ))
    val Circle: ImageVector  = lucide("circle", listOf(
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
    ))
    val CircleCheck: ImageVector  = lucide("circle-check", listOf(
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
        "m16 9-5.5 5.5L8 12",
    ))
    val CalendarCheck: ImageVector  = lucide("calendar-check", listOf(
        "M8 2v3",
        "M16 2v3",
        "M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z",
        "M3 9h18",
        "m9 15 2 2 4-4",
    ))
    val ChartNoAxesColumnIncreasing: ImageVector  = lucide("chart-no-axes-column-increasing", listOf(
        "M5 21v-6",
        "M12 21V9",
        "M19 21V3",
    ))

    /** Stable catalogue for the hidden icon diagnostics sheet. */
    val All: List<Pair<String, ImageVector>> = listOf(
        "House" to House,
        "CalendarDays" to CalendarDays,
        "ListChecks" to ListChecks,
        "ChartSpline" to ChartSpline,
        "NotebookTabs" to NotebookTabs,
        "Settings2" to Settings2,
        "Flame" to Flame,
        "Plus" to Plus,
        "ChevronLeft" to ChevronLeft,
        "ChevronRight" to ChevronRight,
        "X" to X,
        "Check" to Check,
        "Droplets" to Droplets,
        "Moon" to Moon,
        "Smile" to Smile,
        "Timer" to Timer,
        "Target" to Target,
        "Sparkles" to Sparkles,
        "RotateCcw" to RotateCcw,
        "Download" to Download,
        "Upload" to Upload,
        "Lock" to Lock,
        "Shield" to Shield,
        "Info" to Info,
        "Folder" to Folder,
        "FolderOpen" to FolderOpen,
        "Text" to Text,
        "Type" to Type,
        "Palette" to Palette,
        "GlassWater" to GlassWater,
        "SlidersHorizontal" to SlidersHorizontal,
        "Sun" to Sun,
        "Monitor" to Monitor,
        "SunMoon" to SunMoon,
        "Circle" to Circle,
        "CircleCheck" to CircleCheck,
        "CalendarCheck" to CalendarCheck,
        "ChartNoAxesColumnIncreasing" to ChartNoAxesColumnIncreasing,
    )
}

private fun lucide(name: String, paths: List<String>): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val parser = PathParser()
        paths.forEach { data ->
            // PathParser.toNodes() exposes its internal mutable list. Passing that
            // list directly makes every addPath share the final parsed path, which
            // is why multi-part icons rendered only their last stroke.
            parser.clear()
            val nodes: List<PathNode> = parser.parsePathString(data).toNodes().toList()
            addPath(
                pathData = nodes,
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
