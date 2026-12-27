package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun GlossyThreeColumnTimeWheel(
    palette: ClockThemePalette,
    is24Hour: Boolean,
    selectedHour: Int,
    selectedMinute: Int,
    selectedIsPm: Boolean,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onAmPmChange: (Boolean) -> Unit
) {
    val itemHeight = 68.dp
    val wheelHeight = itemHeight * 3

    val hoursList = remember(is24Hour) {
        if (is24Hour) (0..23).toList() else (1..12).toList()
    }
    val minutesList = remember { (0..59).toList() }
    val amPmList = remember { listOf("AM", "PM") }

    val loopCount = 600
    val hourBaseOffset = remember(hoursList) { (loopCount / 2) * hoursList.size }
    val minuteBaseOffset = remember(minutesList) { (loopCount / 2) * minutesList.size }

    val initHourPos = remember(selectedHour, hoursList) {
        val idx = hoursList.indexOf(selectedHour).coerceAtLeast(0)
        hourBaseOffset + idx
    }
    val initMinutePos = remember(selectedMinute, minutesList) {
        val idx = minutesList.indexOf(selectedMinute).coerceAtLeast(0)
        minuteBaseOffset + idx
    }
    val initAmPmPos = remember(selectedIsPm) { if (selectedIsPm) 1 else 0 }

    val hourState = rememberLazyListState(initialFirstVisibleItemIndex = initHourPos)
    val minuteState = rememberLazyListState(initialFirstVisibleItemIndex = initMinutePos)
    val amPmState = rememberLazyListState(initialFirstVisibleItemIndex = initAmPmPos)

    LaunchedEffect(hourState, hoursList) {
        snapshotFlow { centeredIndexOf(hourState) }
            .drop(1)
            .distinctUntilChanged()
            .collect { centerIdx ->
                val valIdx = ((centerIdx % hoursList.size) + hoursList.size) % hoursList.size
                onHourChange(hoursList[valIdx])
            }
    }

    LaunchedEffect(minuteState, minutesList) {
        snapshotFlow { centeredIndexOf(minuteState) }
            .drop(1)
            .distinctUntilChanged()
            .collect { centerIdx ->
                val valIdx = ((centerIdx % minutesList.size) + minutesList.size) % minutesList.size
                onMinuteChange(minutesList[valIdx])
            }
    }

    LaunchedEffect(amPmState) {
        snapshotFlow { centeredIndexOf(amPmState) }
            .drop(1)
            .distinctUntilChanged()
            .collect { centerIdx ->
                onAmPmChange(centerIdx.coerceIn(0, 1) == 1)
            }
    }

    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(wheelHeight + 24.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(palette.wheelBgTop, palette.wheelBgBottom)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.75f),
                        palette.cardBorder,
                        palette.accent.copy(alpha = 0.20f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(vertical = 12.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Vertical column separators behind the glowing pill
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                palette.cardBorder.copy(alpha = 0.7f),
                                palette.cardBorder.copy(alpha = 0.7f),
                                palette.cardBorder.copy(alpha = 0f)
                            )
                        )
                    )
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!is24Hour) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    palette.cardBorder.copy(alpha = 0.7f),
                                    palette.cardBorder.copy(alpha = 0.7f),
                                    palette.cardBorder.copy(alpha = 0f)
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Center Glowing Selection Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight - 4.dp)
                .padding(horizontal = 4.dp)
                .drawBehind {
                    val cr = 18.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.20f),
                                palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
                            )
                        ),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.accentBright.copy(alpha = 0.85f),
                                palette.accent.copy(alpha = 0.45f),
                                palette.accentBright.copy(alpha = 0.75f)
                            )
                        ),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
        )

        // 3 Wheel Columns
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hours wheel
            WheelColumn(
                modifier = Modifier.weight(1f),
                listState = hourState,
                itemCount = hoursList.size * loopCount,
                itemHeight = itemHeight,
                palette = palette,
                labelFor = { idx ->
                    val v = hoursList[((idx % hoursList.size) + hoursList.size) % hoursList.size]
                    v.toString().padStart(2, '0')
                },
                onTapIndex = { idx ->
                    scope.launch { hourState.animateScrollToItem(idx) }
                }
            )

            // Minutes wheel
            WheelColumn(
                modifier = Modifier.weight(1f),
                listState = minuteState,
                itemCount = minutesList.size * loopCount,
                itemHeight = itemHeight,
                palette = palette,
                labelFor = { idx ->
                    val v = minutesList[((idx % minutesList.size) + minutesList.size) % minutesList.size]
                    v.toString().padStart(2, '0')
                },
                onTapIndex = { idx ->
                    scope.launch { minuteState.animateScrollToItem(idx) }
                }
            )

            // AM / PM wheel
            if (!is24Hour) {
                WheelColumn(
                    modifier = Modifier.weight(1f),
                    listState = amPmState,
                    itemCount = amPmList.size,
                    itemHeight = itemHeight,
                    palette = palette,
                    labelFor = { idx -> amPmList[idx] },
                    onTapIndex = { idx ->
                        scope.launch { amPmState.animateScrollToItem(idx) }
                    }
                )
            }
        }
    }
}

internal fun centeredIndexOf(state: LazyListState): Int {
    val layoutInfo = state.layoutInfo
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return state.firstVisibleItemIndex
    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    return visible.minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }?.index
        ?: state.firstVisibleItemIndex
}

@Composable
internal fun WheelColumn(
    modifier: Modifier,
    listState: LazyListState,
    itemCount: Int,
    itemHeight: Dp,
    palette: ClockThemePalette,
    labelFor: (Int) -> String,
    onTapIndex: (Int) -> Unit
) {
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val centeredIdx by remember(listState) {
        derivedStateOf { centeredIndexOf(listState) }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxHeight()
    ) {
        items(itemCount, key = { it }) { idx ->
            val distance = abs(idx - centeredIdx)
            val isSelected = distance == 0
            val alpha = when (distance) {
                0 -> 1f
                1 -> 0.42f
                else -> 0.16f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable { onTapIndex(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFor(idx),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = if (isSelected) 28.sp else 21.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isSelected) palette.inkPrimary else palette.inkSecondary,
                    modifier = Modifier.alpha(alpha)
                )
            }
        }
    }
}
