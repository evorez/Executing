package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiarySketchTool
import `in`.evorez.executing.domain.model.DiaryStroke
import `in`.evorez.executing.domain.model.DiaryStrokePoint
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.hypot

private val SKETCH_INK_COLORS = listOf(
    0xFF1B1C20,
    0xFF1E4AD4,
    0xFFA61E34,
    0xFF15803D,
    0xFF7C3AED,
    0xFFD97706,
    0xFFF4F6FA
)

fun parseDiaryStrokes(strokesJson: String): List<DiaryStroke> {
    if (strokesJson.isBlank() || strokesJson == "[]") return emptyList()
    return runCatching {
        Json { ignoreUnknownKeys = true }.decodeFromString<List<DiaryStroke>>(strokesJson)
    }.getOrDefault(emptyList())
}

fun encodeDiaryStrokes(strokes: List<DiaryStroke>): String {
    return runCatching {
        Json { encodeDefaults = false }.encodeToString(strokes)
    }.getOrDefault("[]")
}

@Composable
fun DiarySketchPreviewThumbnail(
    strokesJson: String,
    paperColorHex: Long,
    modifier: Modifier = Modifier
) {
    val strokes = remember(strokesJson) { parseDiaryStrokes(strokesJson) }
    Canvas(
        modifier = modifier
            .background(Color(paperColorHex))
    ) {
        drawStrokesOnCanvas(strokes, paperColorHex)
    }
}

@Composable
fun DiarySketchCanvasDialog(
    initialStrokesJson: String,
    appearance: DiaryNotebookAppearance,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val strokes = remember(initialStrokesJson) {
        mutableStateListOf<DiaryStroke>().apply { addAll(parseDiaryStrokes(initialStrokesJson)) }
    }
    val redoStack = remember { mutableStateListOf<DiaryStroke>() }
    var activeStrokePoints by remember { mutableStateOf<List<DiaryStrokePoint>>(emptyList()) }
    var activeTool by remember { mutableStateOf(DiarySketchTool.PEN) }
    var activeColorHex by remember {
        mutableStateOf(
            if (appearance.effectiveIsDarkPaper()) 0xFFF4F6FA else 0xFF1B1C20
        )
    }
    var strokeThickness by remember { mutableFloatStateOf(0.007f) }
    var zoomLevel by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isPanMode by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val paperColorHex = appearance.effectivePaperHex()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close_sketch))
                        }
                        Text(stringResource(R.string.ui_handwriting_sketch), fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = {
                                if (strokes.isNotEmpty()) {
                                    redoStack.add(strokes.removeAt(strokes.lastIndex))
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Undo, contentDescription = stringResource(R.string.a11y_undo_stroke))
                        }
                        IconButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    strokes.add(redoStack.removeAt(redoStack.lastIndex))
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Redo, contentDescription = stringResource(R.string.a11y_redo_stroke))
                        }
                        IconButton(
                            onClick = { isPanMode = !isPanMode }
                        ) {
                            Icon(
                                Icons.Rounded.OpenWith,
                                contentDescription = if (isPanMode) "Switch to Draw" else "Pan & Zoom Canvas",
                                tint = if (isPanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                zoomLevel = (zoomLevel - 0.25f).coerceAtLeast(1.0f)
                                if (zoomLevel <= 1.01f) panOffset = Offset.Zero
                            }
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = stringResource(R.string.a11y_zoom_out))
                        }
                        IconButton(
                            onClick = { zoomLevel = (zoomLevel + 0.25f).coerceAtMost(3.0f) }
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = stringResource(R.string.a11y_zoom_in))
                        }
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { showClearConfirm = true }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.a11y_clear_sketch))
                        }
                    }
                }

                // Drawing Paper Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val mapToNormalized: (Offset) -> Offset = { pos ->
                        // Invert graphicsLayer(scaleX/scaleY around center + translationX/Y)
                        val unscaledX = ((pos.x - canvasW * 0.5f - panOffset.x) / zoomLevel) + canvasW * 0.5f
                        val unscaledY = ((pos.y - canvasH * 0.5f - panOffset.y) / zoomLevel) + canvasH * 0.5f
                        Offset((unscaledX / canvasW).coerceIn(0f, 1f), (unscaledY / canvasH).coerceIn(0f, 1f))
                    }

                    DiaryPaperSurface(
                        appearance = appearance,
                        textLayoutResult = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isPanMode) {
                                if (isPanMode) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextZoom = (zoomLevel * zoom).coerceIn(1.0f, 3.0f)
                                        zoomLevel = nextZoom
                                        panOffset = if (nextZoom <= 1.01f) {
                                            Offset.Zero
                                        } else {
                                            val maxPanX = canvasW * (nextZoom - 1f) * 0.5f
                                            val maxPanY = canvasH * (nextZoom - 1f) * 0.5f
                                            Offset(
                                                (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                                (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                            )
                                        }
                                    }
                                }
                            }
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomLevel
                                    scaleY = zoomLevel
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                }
                                .pointerInput(activeTool, activeColorHex, strokeThickness, paperColorHex, isPanMode, zoomLevel, panOffset) {
                                    if (isPanMode) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val norm = mapToNormalized(offset)
                                            if (activeTool == DiarySketchTool.ERASER) {
                                                eraseNearestStrokes(strokes, norm.x, norm.y)
                                            } else if (strokes.size < 400) {
                                                activeStrokePoints = listOf(DiaryStrokePoint(norm.x, norm.y, 1.0f))
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val norm = mapToNormalized(change.position)
                                            val pressure = change.pressure.takeIf { it > 0f }?.coerceIn(0.45f, 1.8f) ?: 1.0f
                                            if (activeTool == DiarySketchTool.ERASER) {
                                                eraseNearestStrokes(strokes, norm.x, norm.y)
                                            } else if (activeStrokePoints.size < 600) {
                                                activeStrokePoints = activeStrokePoints + DiaryStrokePoint(norm.x, norm.y, pressure)
                                            }
                                        },
                                        onDragEnd = {
                                            if (activeTool != DiarySketchTool.ERASER && activeStrokePoints.isNotEmpty()) {
                                                val opacity = when (activeTool) {
                                                    DiarySketchTool.HIGHLIGHTER -> 0.34f
                                                    DiarySketchTool.PENCIL -> 0.78f
                                                    else -> 1.0f
                                                }
                                                val width = when (activeTool) {
                                                    DiarySketchTool.HIGHLIGHTER -> (strokeThickness * 2.8f).coerceAtMost(0.032f)
                                                    DiarySketchTool.PENCIL -> (strokeThickness * 0.85f).coerceAtLeast(0.003f)
                                                    else -> strokeThickness
                                                }
                                                strokes.add(
                                                    DiaryStroke(
                                                        tool = activeTool,
                                                        colorHex = activeColorHex,
                                                        strokeWidthFraction = width,
                                                        opacity = opacity,
                                                        points = activeStrokePoints
                                                    )
                                                )
                                                redoStack.clear()
                                            }
                                            activeStrokePoints = emptyList()
                                        },
                                        onDragCancel = {
                                            activeStrokePoints = emptyList()
                                        }
                                    )
                                }
                        ) {
                            drawStrokesOnCanvas(strokes, paperColorHex)
                            if (activeStrokePoints.isNotEmpty()) {
                                val previewStroke = DiaryStroke(
                                    tool = activeTool,
                                    colorHex = activeColorHex,
                                    strokeWidthFraction = when (activeTool) {
                                        DiarySketchTool.HIGHLIGHTER -> (strokeThickness * 2.8f).coerceAtMost(0.032f)
                                        DiarySketchTool.PENCIL -> (strokeThickness * 0.85f).coerceAtLeast(0.003f)
                                        else -> strokeThickness
                                    },
                                    opacity = when (activeTool) {
                                        DiarySketchTool.HIGHLIGHTER -> 0.34f
                                        DiarySketchTool.PENCIL -> 0.78f
                                        else -> 1.0f
                                    },
                                    points = activeStrokePoints
                                )
                                drawStrokesOnCanvas(listOf(previewStroke), paperColorHex)
                            }
                        }
                    }
                }

                // Tool & Color Dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiarySketchTool.entries.forEach { tool ->
                            FilterChip(
                                selected = activeTool == tool,
                                onClick = { activeTool = tool },
                                label = { Text(tool.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SKETCH_INK_COLORS.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (activeColorHex == hex) 2.5.dp else 1.dp,
                                            color = if (activeColorHex == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                            shape = CircleShape
                                        )
                                        .clickable { activeColorHex = hex }
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Slider(
                            value = strokeThickness,
                            onValueChange = { strokeThickness = it },
                            valueRange = 0.003f..0.018f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.a11y_cancel))
                        }
                        Button(
                            onClick = { onSave(encodeDiaryStrokes(strokes)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.ui_save_sketch))
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.ui_clear_sketch)) },
            text = { Text(stringResource(R.string.ui_all_strokes_on_this_sketch_page_will_be_removed)) },
            confirmButton = {
                Button(
                    onClick = {
                        redoStack.clear()
                        strokes.clear()
                        showClearConfirm = false
                    }
                ) {
                    Text(stringResource(R.string.a11y_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.a11y_cancel)) }
            }
        )
    }
}

private fun eraseNearestStrokes(
    strokes: MutableList<DiaryStroke>,
    nx: Float,
    ny: Float,
    radius: Float = 0.035f
) {
    strokes.removeAll { stroke ->
        stroke.points.any { pt -> hypot((pt.x - nx).toDouble(), (pt.y - ny).toDouble()) <= radius }
    }
}

private fun DrawScope.drawStrokesOnCanvas(strokes: List<DiaryStroke>, paperColorHex: Long) {
    val w = size.width
    val h = size.height
    strokes.forEach { stroke ->
        val pts = stroke.points
        if (pts.isEmpty()) return@forEach
        val strokeColor = if (stroke.tool == DiarySketchTool.ERASER) {
            Color(paperColorHex)
        } else {
            Color(stroke.colorHex).copy(alpha = stroke.opacity.coerceIn(0.1f, 1f))
        }
        val avgPressure = (pts.sumOf { it.p.toDouble() } / pts.size.coerceAtLeast(1)).toFloat().coerceIn(0.55f, 1.55f)
        val widthPx = (stroke.strokeWidthFraction * w * avgPressure).coerceIn(1.5f, 40f)
        if (pts.size == 1) {
            drawCircle(
                color = strokeColor,
                radius = widthPx * 0.55f,
                center = Offset(pts[0].x * w, pts[0].y * h)
            )
        } else {
            val path = Path().apply {
                moveTo(pts[0].x * w, pts[0].y * h)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val midX = ((prev.x + curr.x) * 0.5f) * w
                    val midY = ((prev.y + curr.y) * 0.5f) * h
                    quadraticTo(prev.x * w, prev.y * h, midX, midY)
                }
                lineTo(pts.last().x * w, pts.last().y * h)
            }
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(
                    width = widthPx,
                    cap = if (stroke.tool == DiarySketchTool.HIGHLIGHTER) StrokeCap.Square else StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
