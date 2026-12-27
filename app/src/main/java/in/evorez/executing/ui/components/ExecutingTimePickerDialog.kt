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

private data class ClockThemePalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val cardBg: Color,
    val cardSoft: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val onAccent: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val iconTileBg: Color,
    val wheelBgTop: Color,
    val wheelBgBottom: Color
)

@Composable
private fun rememberClockThemePalette(): ClockThemePalette {
    val colors = ExecutingTheme.colors
    val edition = ExecutingTheme.settings.appEdition
    val isDark = colors.isDark
    return remember(edition, isDark, colors.accent, colors.onAccent, colors.background, colors.surface) {
        val dynamicAccent = colors.accent
        val dynamicOnAccent = colors.onAccent
        val dynamicAccentBright = lerp(dynamicAccent, Color.White, if (isDark) 0.25f else 0.14f)
        when (edition) {
            AppEdition.NEON -> ClockThemePalette(
                isDark = isDark,
                bgTop = if (isDark) Color(0xFF050816) else colors.background,
                bgBottom = if (isDark) Color(0xFF03040C) else colors.surface,
                glowPrimary = dynamicAccent,
                glowSecondary = Color(0xFFE879F9),
                cardBg = if (isDark) Color(0xFF0E1428) else colors.surfaceElevated,
                cardSoft = if (isDark) Color(0xFF17203C) else colors.surfaceMuted,
                cardBorder = if (isDark) Color(0xFF273763) else colors.border,
                accent = dynamicAccent,
                accentBright = dynamicAccentBright,
                onAccent = dynamicOnAccent,
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textSecondary,
                inkMuted = colors.textTertiary,
                iconTileBg = if (isDark) Color(0xFF162447) else colors.accentSoft,
                wheelBgTop = if (isDark) Color(0xFF101933) else colors.surfaceElevated,
                wheelBgBottom = if (isDark) Color(0xFF090E1E) else colors.surface
            )

            AppEdition.MOCHI -> ClockThemePalette(
                isDark = false,
                bgTop = Color(0xFFF6F2FF),
                bgBottom = Color(0xFFECE4FB),
                glowPrimary = dynamicAccent,
                glowSecondary = Color(0xFFEC4899),
                cardBg = Color(0xFFFFFFFF),
                cardSoft = Color(0xFFF3EEFD),
                cardBorder = Color(0xFFE2D8F7),
                accent = dynamicAccent,
                accentBright = dynamicAccentBright,
                onAccent = dynamicOnAccent,
                inkPrimary = Color(0xFF241B3A),
                inkSecondary = Color(0xFF645982),
                inkMuted = Color(0xFF978DB3),
                iconTileBg = dynamicAccent.copy(alpha = 0.14f),
                wheelBgTop = Color(0xFFFFFFFF),
                wheelBgBottom = Color(0xFFF4EFFD)
            )

            AppEdition.LUMINA, AppEdition.AURA -> ClockThemePalette(
                isDark = isDark,
                bgTop = if (isDark) Color(0xFF0C0E1A) else Color(0xFFF8F7FD),
                bgBottom = if (isDark) Color(0xFF070811) else Color(0xFFF0EDF9),
                glowPrimary = dynamicAccent,
                glowSecondary = Color(0xFFA78BFA),
                cardBg = if (isDark) Color(0xFF15182B) else Color(0xFFFFFFFF),
                cardSoft = if (isDark) Color(0xFF1D223A) else Color(0xFFF2EFFA),
                cardBorder = if (isDark) Color(0xFF2E3559) else Color(0xFFE6E1F6),
                accent = dynamicAccent,
                accentBright = dynamicAccentBright,
                onAccent = dynamicOnAccent,
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textSecondary,
                inkMuted = colors.textTertiary,
                iconTileBg = if (isDark) dynamicAccent.copy(alpha = 0.20f) else dynamicAccent.copy(alpha = 0.12f),
                wheelBgTop = if (isDark) Color(0xFF191D33) else Color(0xFFFFFFFF),
                wheelBgBottom = if (isDark) Color(0xFF101324) else Color(0xFFF4F1FC)
            )

            else -> {
                val baseAccent = colors.accent
                val bright = lerp(baseAccent, Color.White, if (isDark) 0.25f else 0.12f)
                ClockThemePalette(
                    isDark = isDark,
                    bgTop = if (isDark) lerp(Color(0xFF0A0812), baseAccent, 0.08f) else colors.background,
                    bgBottom = if (isDark) Color(0xFF05040A) else colors.surface,
                    glowPrimary = baseAccent,
                    glowSecondary = bright,
                    cardBg = if (isDark) Color(0xFF14111E) else colors.surfaceElevated,
                    cardSoft = if (isDark) Color(0xFF1D182B) else colors.surfaceMuted,
                    cardBorder = if (isDark) lerp(Color(0xFF2A233E), baseAccent, 0.28f) else colors.border,
                    accent = bright,
                    accentBright = lerp(bright, Color.White, 0.22f),
                    onAccent = if (isDark) Color(0xFF110A22) else colors.onAccent,
                    inkPrimary = colors.textPrimary,
                    inkSecondary = colors.textSecondary,
                    inkMuted = colors.textTertiary,
                    iconTileBg = if (isDark) lerp(Color(0xFF1F1933), baseAccent, 0.22f) else colors.accentSoft,
                    wheelBgTop = if (isDark) Color(0xFF181427) else colors.surfaceElevated,
                    wheelBgBottom = if (isDark) Color(0xFF0D0A16) else colors.surface
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExecutingTimePickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    title: String = "Set Reminder Time",
    is24Hour: Boolean = false,
    taskTitle: String = "",
    taskSubtitle: String = "",
    taskIconKey: String = "",
    taskCategory: String = "",
    repeatLabel: String = "Every day",
    showReminderToggle: Boolean = false,
    initialReminderEnabled: Boolean = true,
    initialReminderMode: ReminderMode = ReminderMode.NOTIFICATION,
    onClearTime: (() -> Unit)? = null,
    onConfirmWithOptions: ((hour: Int, minute: Int, reminderEnabled: Boolean, reminderMode: ReminderMode) -> Unit)? = null
) {
    val palette = rememberClockThemePalette()
    val edition = ExecutingTheme.settings.appEdition
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val systemIs24 = remember(context, is24Hour) { is24Hour || DateFormat.is24HourFormat(context) }
    var use24Hour by rememberSaveable { mutableStateOf(systemIs24) }
    var useDigitalInput by rememberSaveable { mutableStateOf(false) }

    val safeMinutes = initialMinutes.coerceIn(0, 23 * 60 + 59)
    val initHour24 = (safeMinutes / 60).coerceIn(0, 23)
    val initMin = (safeMinutes % 60).coerceIn(0, 59)
    val initIsPm = initHour24 >= 12
    val initHour12 = when (val h = initHour24 % 12) {
        0 -> 12
        else -> h
    }

    var selectedHour by rememberSaveable { mutableIntStateOf(if (use24Hour) initHour24 else initHour12) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(initMin) }
    var selectedIsPm by rememberSaveable { mutableStateOf(initIsPm) }
    var wheelSyncVersion by remember { mutableIntStateOf(0) }
    var hourInputText by remember { mutableStateOf(selectedHour.toString().padStart(2, '0')) }
    var minuteInputText by remember { mutableStateOf(selectedMinute.toString().padStart(2, '0')) }

    fun currentHour24(): Int = if (use24Hour) {
        selectedHour.coerceIn(0, 23)
    } else {
        val h12 = selectedHour.coerceIn(1, 12)
        when {
            !selectedIsPm && h12 == 12 -> 0
            selectedIsPm && h12 == 12 -> 12
            selectedIsPm -> h12 + 12
            else -> h12
        }
    }

    fun applyMinutes(totalMinutes: Int) {
        val m = totalMinutes.coerceIn(0, 23 * 60 + 59)
        val h24 = m / 60
        val min = m % 60
        selectedIsPm = h24 >= 12
        selectedHour = if (use24Hour) h24 else (h24 % 12).let { if (it == 0) 12 else it }
        selectedMinute = min
        hourInputText = selectedHour.toString().padStart(2, '0')
        minuteInputText = selectedMinute.toString().padStart(2, '0')
        wheelSyncVersion++
    }

    var reminderEnabled by remember { mutableStateOf(initialReminderEnabled) }
    var reminderMode by remember {
        mutableStateOf(
            if (initialReminderMode == ReminderMode.NONE) ReminderMode.NOTIFICATION
            else initialReminderMode
        )
    }

    val resolvedTitle = remember(title, reminderMode, showReminderToggle) {
        when {
            title != "Select Time" && title != "Set Reminder Time" -> title
            showReminderToggle && reminderMode == ReminderMode.ALARM -> "Set Alarm Time"
            else -> "Set Reminder Time"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureEdgeToEdgeDialogWindow(
            lightStatusBars = !palette.isDark,
            lightNavigationBars = !palette.isDark
        )
        val safeInsets = rememberSafeAreaInsets()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.glowPrimary.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                                palette.glowPrimary.copy(alpha = 0f)
                            ),
                            center = Offset(size.width * 0.78f, size.height * 0.14f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.78f, size.height * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.glowSecondary.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
                                palette.glowSecondary.copy(alpha = 0f)
                            ),
                            center = Offset(size.width * 0.22f, size.height * 0.50f),
                            radius = size.width * 0.70f
                        ),
                        radius = size.width * 0.70f,
                        center = Offset(size.width * 0.22f, size.height * 0.50f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = safeInsets.top,
                        bottom = safeInsets.bottom,
                        start = safeInsets.start,
                        end = safeInsets.end
                    )
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Top Header: Back button + Brand Emblem + Executing
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.cardSoft.copy(alpha = 0.86f))
                            .border(1.dp, palette.cardBorder, CircleShape)
                            .clickable {
                                haptics.buttonPress()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.a11y_back),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(palette.accentBright, palette.accent)))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 0.2.sp
                            ),
                            color = palette.inkPrimary
                        )
                    }
                }

                // 2. Hero Title
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp
                    ),
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center
                )

                // 3. Task Preview Card (with theme-style icon!)
                if (taskTitle.isNotBlank() || showReminderToggle) {
                    val displayTaskName = taskTitle.ifBlank { "Scheduled Task" }
                    val displaySub = taskSubtitle.ifBlank { repeatLabel }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.cardBg.copy(alpha = if (palette.isDark) 0.86f else 0.96f),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.70f),
                                    palette.cardBorder
                                )
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.iconTileBg)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (edition == AppEdition.VERTEX) {
                                    TaskIconTile(
                                        iconKey = taskIconKey,
                                        category = taskCategory,
                                        isCompleted = false,
                                        size = 34.dp,
                                        habitName = displayTaskName
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(
                                            id = fluentHabitIconRes(
                                                iconKey = taskIconKey,
                                                category = taskCategory,
                                                habitName = displayTaskName
                                            )
                                        ),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(palette.cardBorder.copy(alpha = 0.75f))
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = displayTaskName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = displaySub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 4. Quick Presets + Wheel/Keyboard & 12h/24h Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.cardBg.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.segmentSwitch()
                                    if (!useDigitalInput) {
                                        hourInputText = selectedHour.toString().padStart(2, '0')
                                        minuteInputText = selectedMinute.toString().padStart(2, '0')
                                    }
                                    useDigitalInput = !useDigitalInput
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (useDigitalInput) Icons.Outlined.Schedule else Icons.Outlined.Keyboard,
                                    contentDescription = null,
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (useDigitalInput) "Wheel" else "Keypad",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.cardBg.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.segmentSwitch()
                                    val h24 = currentHour24()
                                    use24Hour = !use24Hour
                                    selectedIsPm = h24 >= 12
                                    selectedHour = if (use24Hour) h24 else (h24 % 12).let { if (it == 0) 12 else it }
                                    hourInputText = selectedHour.toString().padStart(2, '0')
                                    wheelSyncVersion++
                                }
                        ) {
                            Text(
                                text = if (use24Hour) "24H" else "12H",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (onClearTime != null) {
                        TextButton(
                            onClick = {
                                haptics.buttonPress()
                                onClearTime()
                            }
                        ) {
                            Text(stringResource(R.string.a11y_clear), color = palette.accentBright, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        (8 * 60) to (if (use24Hour) "08:00" else "8:00 AM"),
                        (12 * 60) to (if (use24Hour) "12:00" else "12:00 PM"),
                        (18 * 60) to (if (use24Hour) "18:00" else "6:00 PM"),
                        (21 * 60) to (if (use24Hour) "21:00" else "9:00 PM")
                    ).forEach { (presetMin, label) ->
                        val active = currentHour24() * 60 + selectedMinute == presetMin
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) palette.accent.copy(alpha = 0.22f) else palette.cardBg.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, if (active) palette.accentBright else palette.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.segmentSwitch()
                                    applyMinutes(presetMin)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (active) palette.inkPrimary else palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (useDigitalInput) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = palette.cardBg.copy(alpha = if (palette.isDark) 0.90f else 0.96f),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = hourInputText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(2)
                                    hourInputText = digits
                                    digits.toIntOrNull()?.let { parsed ->
                                        selectedHour = if (use24Hour) parsed.coerceIn(0, 23) else parsed.coerceIn(1, 12)
                                    }
                                },
                                label = { Text(if (use24Hour) "Hour (0-23)" else "Hour (1-12)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                colors = executingTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ":",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            OutlinedTextField(
                                value = minuteInputText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(2)
                                    minuteInputText = digits
                                    digits.toIntOrNull()?.let { parsed ->
                                        selectedMinute = parsed.coerceIn(0, 59)
                                    }
                                },
                                label = { Text(stringResource(R.string.ui_min_0_59)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                colors = executingTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            if (!use24Hour) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(false to "AM", true to "PM").forEach { (pm, lbl) ->
                                        val picked = selectedIsPm == pm
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (picked) palette.accent.copy(alpha = 0.24f) else palette.cardSoft,
                                            border = BorderStroke(1.dp, if (picked) palette.accentBright else palette.cardBorder),
                                            modifier = Modifier.clickable {
                                                haptics.segmentSwitch()
                                                selectedIsPm = pm
                                            }
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (picked) palette.inkPrimary else palette.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Glossy 3-Column Wheel Container (Hours | Minutes | AM/PM)
                    androidx.compose.runtime.key(use24Hour, wheelSyncVersion) {
                        GlossyThreeColumnTimeWheel(
                            palette = palette,
                            is24Hour = use24Hour,
                            selectedHour = selectedHour,
                            selectedMinute = selectedMinute,
                            selectedIsPm = selectedIsPm,
                            onHourChange = {
                                if (selectedHour != it) {
                                    haptics.segmentSwitch()
                                    selectedHour = it
                                }
                            },
                            onMinuteChange = {
                                if (selectedMinute != it) {
                                    haptics.segmentSwitch()
                                    selectedMinute = it
                                }
                            },
                            onAmPmChange = {
                                if (selectedIsPm != it) {
                                    haptics.segmentSwitch()
                                    selectedIsPm = it
                                }
                            }
                        )
                    }
                }

                // 5. Repeat Row
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardBg.copy(alpha = if (palette.isDark) 0.86f else 0.96f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(palette.iconTileBg)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = palette.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(stringResource(R.string.ui_repeat),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = repeatLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 6. Reminder Row (Notification / Alarm toggle + Switch)
                if (showReminderToggle) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardBg.copy(alpha = if (palette.isDark) 0.86f else 0.96f),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(palette.iconTileBg)
                                        .border(1.dp, palette.cardBorder, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (reminderMode == ReminderMode.ALARM) {
                                            Icons.Outlined.Alarm
                                        } else {
                                            Icons.Outlined.NotificationsActive
                                        },
                                        contentDescription = null,
                                        tint = palette.accentBright,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = if (reminderMode == ReminderMode.ALARM) "Alarm" else "Reminder",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (reminderEnabled) "On" else "Off",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (reminderEnabled) palette.inkPrimary else palette.inkMuted
                                )
                                Switch(
                                    checked = reminderEnabled,
                                    onCheckedChange = { enabled ->
                                        haptics.buttonPress()
                                        reminderEnabled = enabled
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = palette.accent,
                                        uncheckedThumbColor = palette.inkSecondary,
                                        uncheckedTrackColor = palette.cardSoft
                                    )
                                )
                            }

                            if (reminderEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        ReminderMode.NOTIFICATION to "Notification",
                                        ReminderMode.ALARM to "Full Alarm"
                                    ).forEach { (mode, label) ->
                                        val selected = reminderMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (selected) palette.accent.copy(alpha = 0.22f)
                                                    else palette.cardSoft
                                                )
                                                .border(
                                                    width = if (selected) 1.2.dp else 1.dp,
                                                    color = if (selected) palette.accentBright else palette.cardBorder,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    haptics.segmentSwitch()
                                                    reminderMode = mode
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (mode == ReminderMode.ALARM) {
                                                        Icons.Outlined.Alarm
                                                    } else {
                                                        Icons.Outlined.NotificationsActive
                                                    },
                                                    contentDescription = null,
                                                    tint = if (selected) palette.accentBright else palette.inkSecondary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (selected) palette.inkPrimary else palette.inkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = false))

                // 7. Bottom Cancel / Save Pill Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.cardBg.copy(alpha = 0.92f))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.buttonPress()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.a11y_cancel),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.accentBright, palette.accent)
                                )
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.40f),
                                RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                haptics.saveSuccess()
                                val finalHour24 = currentHour24()
                                val finalMin = selectedMinute.coerceIn(0, 59)
                                val resolvedMode = if (!reminderEnabled) ReminderMode.NONE else reminderMode
                                if (onConfirmWithOptions != null) {
                                    onConfirmWithOptions(finalHour24, finalMin, reminderEnabled, resolvedMode)
                                } else {
                                    onConfirm(finalHour24, finalMin)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.ui_save),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossyThreeColumnTimeWheel(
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

private fun centeredIndexOf(state: LazyListState): Int {
    val layoutInfo = state.layoutInfo
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return state.firstVisibleItemIndex
    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    return visible.minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }?.index
        ?: state.firstVisibleItemIndex
}

@Composable
private fun WheelColumn(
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
