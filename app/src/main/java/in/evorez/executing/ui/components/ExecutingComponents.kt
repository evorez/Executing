package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Build
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.view.WindowCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class SafeAreaInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = 0.dp,
    val start: Dp = 0.dp,
    val end: Dp = 0.dp,
    val imeBottom: Dp = 0.dp
) {
    val effectiveBottomWithIme: Dp
        get() = maxOf(bottom, imeBottom)
}

val LocalExecutingSafeInsets = staticCompositionLocalOf { SafeAreaInsets() }
val LocalExecutingBottomClearance = staticCompositionLocalOf { 124.dp }
val LocalDismissSnackbar = staticCompositionLocalOf<() -> Unit> { {} }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }
val LocalAllowTaskSharedElements = staticCompositionLocalOf { false }

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedTaskBounds(key: String): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    val allowShared = LocalAllowTaskSharedElements.current
    val reduced = ExecutingTheme.reduceMotion
    if (sharedScope != null && animScope != null && allowShared && !reduced) {
        with(sharedScope) {
            this@composed.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = animScope,
                boundsTransform = { _, _ -> ExecutingMotion.iosSpring(false) }
            )
        }
    } else {
        this
    }
}

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    targetScale: Float = 0.97f
): Modifier = composed {
    val policy = ExecutingTheme.motionPolicy
    val pressed by interactionSource.collectIsPressedAsState()
    val effectiveTarget = if (targetScale == 0.97f) policy.pressScaleTarget else targetScale
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed && !policy.isOff) effectiveTarget else 1f,
        animationSpec = ExecutingMotionTokens.pressSpring(policy),
        label = "pressScale"
    )
    if (scale == 1f) this else this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.pressableClick(
    enabled: Boolean = true,
    targetScale: Float = 0.975f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .pressScale(interactionSource, enabled = enabled, targetScale = targetScale)
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

private val friendlyDayMonthFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")
private val friendlyDayMonthYearFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")
private val friendlyWeekdayDayMonthFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM")

fun formatFriendlyDate(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    today.plusDays(1) -> "Tomorrow"
    else -> if (date.year == today.year) date.format(friendlyDayMonthFmt) else date.format(friendlyDayMonthYearFmt)
}

fun formatFriendlyDateWithDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today · ${date.format(friendlyDayMonthFmt)}"
    today.minusDays(1) -> "Yesterday · ${date.format(friendlyDayMonthFmt)}"
    today.plusDays(1) -> "Tomorrow · ${date.format(friendlyDayMonthFmt)}"
    else -> if (date.year == today.year) date.format(friendlyWeekdayDayMonthFmt) else date.format(friendlyDayMonthYearFmt)
}

fun formatFriendlyDateIso(iso: String, today: LocalDate = LocalDate.now()): String =
    runCatching { LocalDate.parse(iso) }.map { formatFriendlyDate(it, today) }.getOrDefault(iso)

@Composable
fun TaskIconTile(
    iconKey: String,
    category: String,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    size: Dp = Dp.Unspecified,
    habitName: String = "",
    emoji: String = "",
    colorKey: String = "ACCENT",
    customColorHex: Long? = null
) {
    val colors = ExecutingTheme.colors
    val resolvedSize = if (size == Dp.Unspecified) ExecutingTheme.density.iconTileSize else size
    val iconRes = remember(iconKey, category, habitName) { fluentHabitIconRes(iconKey, category, habitName) }
    val semanticTint = remember(colorKey, customColorHex, iconKey, category, habitName, colors.isDark, colors.accent) {
        HabitCustomizationCatalog.resolveHabitColor(
            colorKey = colorKey,
            customColorHex = customColorHex,
            iconKey = iconKey,
            category = category,
            isDark = colors.isDark,
            themeAccent = colors.accent,
            habitName = habitName
        )
    }
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .size(resolvedSize)
            .clip(shape)
            .background(
                if (isCompleted) semanticTint.copy(alpha = if (colors.isDark) 0.22f else 0.16f)
                else semanticTint.copy(alpha = if (colors.isDark) 0.13f else 0.10f)
            )
            .padding(1.dp),
        contentAlignment = Alignment.Center
    ) {
        if (emoji.isNotBlank()) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.52f).sp
            )
        } else {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((size.value * 0.66f).dp)
            )
        }
    }
}

fun inferHabitIconKey(name: String, category: String = "", currentKey: String = ""): String {
    val normalizedCurrent = currentKey.trim().lowercase()
    if (normalizedCurrent.isNotEmpty() && normalizedCurrent != "check" && normalizedCurrent != "sun") {
        return normalizedCurrent
    }
    val k = "${name.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> "water"
        "read" in k || "book" in k || "study" in k || "recall" in k || "learn" in k -> "book"
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k || "exercise" in k || "movement" in k || "walk" in k -> "workout"
        "medit" in k || "mind" in k || "breath" in k || "calm" in k || "yoga" in k -> "medit"
        "code" in k || "dev" in k || "build" in k || "program" in k || "laptop" in k -> "code"
        "sleep" in k || "night" in k || "rest" in k || "bed" in k || "moon" in k -> "sleep"
        "journal" in k || "write" in k || "note" in k || "reflect" in k || "review" in k || "edit" in k -> "journal"
        "focus" in k || "deep" in k || "bolt" in k || "energy" in k || "sprint" in k -> "focus"
        "nutrit" in k || "diet" in k || "eat" in k || "meal" in k || "food" in k || "salad" in k -> "nutrition"
        "avoid" in k || "quit" in k || "block" in k || "scroll" in k || "sugar" in k || "no " in k -> "block"
        "work" in k || "career" in k -> "work"
        "goal" in k || "target" in k || "skill" in k -> "target"
        "plan" in k || "calendar" in k || "schedule" in k -> "calendar"
        "health" in k || "sun" in k -> "health"
        else -> normalizedCurrent.ifEmpty { "check" }
    }
}

fun fluentHabitIconRes(iconKey: String, category: String = "", habitName: String = ""): Int {
    val k = "${iconKey.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> R.drawable.mochi_fluent_droplet_3d
        "fire" in k || "streak" in k -> R.drawable.mochi_fluent_fire_3d
        "calendar" in k || "plan" in k || "schedule" in k -> R.drawable.mochi_fluent_calendar_3d
        "target" in k || "goal" in k || "bullseye" in k || "skill" in k -> R.drawable.mochi_fluent_bullseye_3d
        "read" in k || "book" in k || "study" in k || "recall" in k -> R.drawable.mochi_fluent_books_3d
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k || "movement" in k || "exercise" in k -> R.drawable.mochi_fluent_workout_3d
        "medit" in k || "mind" in k || "breath" in k || "yoga" in k || "calm" in k || "health" in k || "sun" in k -> R.drawable.mochi_fluent_lotus_3d
        "code" in k || "dev" in k || "build" in k || "laptop" in k -> R.drawable.mochi_fluent_laptop_3d
        "work" in k || "career" in k -> R.drawable.mochi_fluent_work_3d
        "sleep" in k || "night" in k || "rest" in k || "moon" in k -> R.drawable.mochi_fluent_moon_3d
        "journal" in k || "write" in k || "note" in k || "edit" in k || "reflect" in k -> R.drawable.mochi_fluent_memo_3d
        "focus" in k || "deep" in k || "bolt" in k || "energy" in k || "discipline" in k -> R.drawable.mochi_fluent_bolt_3d
        "nutrit" in k || "diet" in k || "food" in k || "meal" in k -> R.drawable.mochi_fluent_nutrition_3d
        "block" in k || "avoid" in k || "quit" in k || "scroll" in k || "sugar" in k -> R.drawable.mochi_fluent_prohibited_3d
        else -> R.drawable.mochi_fluent_check_3d
    }
}

fun resolveSemanticCategoryColor(
    iconKey: String,
    category: String,
    isDark: Boolean,
    fallbackAccent: Color,
    habitName: String = ""
): Color {
    val k = "${iconKey.lowercase()} ${habitName.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k || "movement" in k ->
            if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
        "read" in k || "book" in k || "study" in k ->
            if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        "medit" in k || "mind" in k || "breath" in k || "journal" in k || "write" in k || "note" in k || "edit" in k ->
            if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        "code" in k || "dev" in k || "build" in k || "work" in k || "deep" in k || "focus" in k || "bolt" in k ->
            if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        "sleep" in k || "night" in k || "rest" in k || "moon" in k ->
            if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        "plan" in k || "calendar" in k ->
            if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
        "block" in k || "avoid" in k || "quit" in k ->
            if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
        else -> fallbackAccent
    }
}

private fun resolveTaskIcon(iconKey: String, category: String): ImageVector {
    val k = "${iconKey.lowercase()} ${category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k -> Icons.Outlined.WaterDrop
        "train" in k || "gym" in k || "fitness" in k || "workout" in k || "run" in k -> Icons.Outlined.FitnessCenter
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "medit" in k || "mind" in k || "breath" in k -> Icons.Outlined.SelfImprovement
        "journal" in k || "write" in k || "note" in k || "edit" in k -> Icons.Outlined.EditNote
        "sleep" in k || "night" in k || "rest" in k || "moon" in k -> Icons.Outlined.Nightlight
        "code" in k || "dev" in k || "build" in k -> Icons.Outlined.Code
        "work" in k || "deep" in k || "focus" in k -> Icons.Outlined.WorkOutline
        "energy" in k || "habit" in k || "discipline" in k || "bolt" in k -> Icons.Outlined.Bolt
        else -> Icons.Outlined.CheckCircle
    }
}

/**
 * Authoritative safe-area inset reader combining [LocalExecutingSafeInsets]
 * (captured at the Activity root before nested AndroidView/ComposeView boundaries)
 * with local Compose [WindowInsets], taking the maximum on every edge so nested
 * screens never lose insets and never double-pad.
 */
@Composable
fun rememberSafeAreaInsets(): SafeAreaInsets {
    val provided = LocalExecutingSafeInsets.current
    val dir = LocalLayoutDirection.current
    val topCutout = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues()
    val bottomCutout = WindowInsets.navigationBars.union(WindowInsets.displayCutout).asPaddingValues()
    val localImeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    return SafeAreaInsets(
        top = maxOf(provided.top, topCutout.calculateTopPadding()),
        bottom = maxOf(provided.bottom, bottomCutout.calculateBottomPadding()),
        start = maxOf(provided.start, topCutout.calculateLeftPadding(dir), bottomCutout.calculateLeftPadding(dir)),
        end = maxOf(provided.end, topCutout.calculateRightPadding(dir), bottomCutout.calculateRightPadding(dir)),
        imeBottom = maxOf(provided.imeBottom, localImeBottom)
    )
}

private tailrec fun Context.findExecutingActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findExecutingActivity()
    else -> null
}

/**
 * Temporarily overrides status bar and/or navigation bar icon contrast while this screen
 * is visible (e.g., Obsidian-topped Premium screen in Light mode, FullScreenEditionPreview),
 * and restores the theme's baseline bar appearance on exit.
 */
@Composable
fun ExecutingSystemBarsEffect(
    lightStatusBars: Boolean?,
    lightNavigationBars: Boolean? = null,
    targetWindow: Window? = null
) {
    val view = LocalView.current
    val defaultLightBars = !ExecutingTheme.colors.isDark
    DisposableEffect(view, targetWindow, lightStatusBars, lightNavigationBars, defaultLightBars) {
        val resolvedWindow = targetWindow ?: view.context.findExecutingActivity()?.window
        val controller = resolvedWindow?.let { w ->
            runCatching { WindowCompat.getInsetsController(w, view) }.getOrNull()
        }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            if (lightStatusBars != null) controller.isAppearanceLightStatusBars = lightStatusBars
            if (lightNavigationBars != null) controller.isAppearanceLightNavigationBars = lightNavigationBars
        }
        onDispose {
            if (controller != null) {
                if (lightStatusBars != null) {
                    controller.isAppearanceLightStatusBars = prevStatus ?: defaultLightBars
                }
                if (lightNavigationBars != null) {
                    controller.isAppearanceLightNavigationBars = prevNav ?: defaultLightBars
                }
            }
        }
    }
}

/**
 * Configures a full-screen Compose [Dialog] window so edge-to-edge drawing, display-cutout
 * spans, transparent system bars, and system bar icon contrast work identically to [MainActivity],
 * instead of mutating the underlying Activity window or leaving opaque/mis-contrasted Dialog bars.
 */
@Composable
fun ConfigureEdgeToEdgeDialogWindow(
    lightStatusBars: Boolean,
    lightNavigationBars: Boolean = lightStatusBars
) {
    val view = LocalView.current
    val dialogWindow = (view.parent as? DialogWindowProvider)?.window
    DisposableEffect(dialogWindow, view) {
        if (dialogWindow != null) {
            WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
            dialogWindow.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            @Suppress("DEPRECATION")
            dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                dialogWindow.isStatusBarContrastEnforced = false
                dialogWindow.isNavigationBarContrastEnforced = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        onDispose { }
    }
    ExecutingSystemBarsEffect(
        lightStatusBars = lightStatusBars,
        lightNavigationBars = lightNavigationBars,
        targetWindow = dialogWindow
    )
}

/**
 * Centralized top & horizontal display-cutout safe-area padding.
 * Uses the maximum of [LocalExecutingSafeInsets] (captured at the Activity root)
 * and local [WindowInsets.statusBars] union [WindowInsets.displayCutout],
 * guaranteeing zero status-bar overlap and zero double padding across all screens.
 */
@Composable
fun Modifier.executingTopSafePadding(): Modifier {
    val safe = rememberSafeAreaInsets()
    return this.padding(top = safe.top, start = safe.start, end = safe.end)
}

@Composable
fun Modifier.executingBottomSafePadding(): Modifier {
    val safe = rememberSafeAreaInsets()
    return this.padding(bottom = safe.bottom, start = safe.start, end = safe.end)
}

/**
 * Renders a soft drop shadow strictly OUTSIDE the rounded perimeter of [cornerRadius].
 * Never paints shadow pixels behind translucent fills, eliminating muddy grey slabs
 * and rectangular interior shadow artifacts inside rounded glass cards & pills.
 */
@Composable
fun Modifier.outwardGlassShadow(
    cornerRadius: Dp,
    elevation: Dp,
    shadowColor: Color
): Modifier {
    if (elevation <= 0.dp || shadowColor.alpha <= 0.001f) return this
    val density = LocalDensity.current
    val rPxRaw = with(density) { cornerRadius.toPx() }
    // Keep blur radius compact so the Gaussian falloff completes inside card gutters
    // and never hits parent LazyColumn/Row clip boundaries (prevents sharp rectangular edges).
    val blurPx = with(density) { (elevation.toPx() * 0.40f).coerceIn(1.5.dp.toPx(), 4.5.dp.toPx()) }
    val yOffsetPx = with(density) { (elevation.toPx() * 0.18f).coerceAtMost(2.5.dp.toPx()) }
    val argb = shadowColor.copy(alpha = (shadowColor.alpha * 0.80f).coerceIn(0f, 1f)).toArgb()
    val frameworkPaint = remember(argb, blurPx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = argb
            maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
    }
    val outerPath = remember { android.graphics.Path() }
    val innerPath = remember { android.graphics.Path() }
    return this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val rPx = rPxRaw.coerceAtMost(minOf(size.width, size.height) * 0.5f)
        val insetX = with(density) { 1.dp.toPx() }.coerceAtMost(size.width * 0.1f)
        outerPath.rewind()
        outerPath.addRoundRect(
            insetX,
            yOffsetPx,
            size.width - insetX,
            size.height + yOffsetPx,
            rPx,
            rPx,
            android.graphics.Path.Direction.CW
        )
        innerPath.rewind()
        innerPath.addRoundRect(
            0f,
            0f,
            size.width,
            size.height,
            rPx,
            rPx,
            android.graphics.Path.Direction.CW
        )
        drawIntoCanvas { canvas ->
            canvas.save()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                canvas.nativeCanvas.clipOutPath(innerPath)
            } else {
                @Suppress("DEPRECATION")
                canvas.nativeCanvas.clipPath(innerPath, android.graphics.Region.Op.DIFFERENCE)
            }
            canvas.nativeCanvas.drawPath(outerPath, frameworkPaint)
            canvas.restore()
        }
    }
}

@Composable
fun ExecutingCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    accentBorder: Boolean = false,
    recessed: Boolean = false,
    customPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ExecutingTheme.colors
    val settings = ExecutingTheme.settings
    val resolved = ExecutingTheme.resolved
    val densityTokens = ExecutingTheme.density
    val defaultPad = densityTokens.cardPadding
    val pad = customPadding ?: PaddingValues(defaultPad)
    val isMochiEdition = settings.appEdition == AppEdition.MOCHI
    // Corner language is part of an edition's identity now: Base Appearance 14dp, Vertex 10dp,
    // Neon 20dp, Aura 6dp. Lumina and Mochi resolve to EditionGeometries.Legacy — 18dp, the exact
    // value the line this replaces hardcoded — and Mochi keeps its 20dp cards, so neither of them
    // moves by a single dp. Structurally that is the point: the protected path is not a branch
    // anybody has to remember to maintain, it is the value the geometry returns for them.
    val cornerDp = if (isMochiEdition) ExecutingRadii.cardLarge else ExecutingTheme.geometry.cardRadius
    val shape = RoundedCornerShape(cornerDp)

    val rawContainerColor = when {
        elevated -> colors.surfaceElevated
        recessed -> colors.surfaceRecessed
        else -> colors.surface
    }
    // P3: the basic appearance uses the flat iOS surface language — clean opaque cards with a
    // hairline edge instead of the glossy glass gradient. Special editions keep their own
    // identity (glass / neon / mochi) untouched.
    val isBasicAppearance = settings.appEdition == AppEdition.CLASSIC
    val glassActive = resolved.glassEnabled && !resolved.liteMode && !isMochiEdition && !recessed &&
        !isBasicAppearance
    val fillAlpha = when {
        isBasicAppearance || resolved.liteMode || !resolved.glassEnabled || isMochiEdition -> 1f
        else -> resolved.effectiveTransparency.coerceIn(0.46f, 0.96f)
    }
    val containerColor = rawContainerColor.copy(alpha = fillAlpha)
    val glassGradientBrush = if (glassActive && !colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (fillAlpha * 0.96f).coerceIn(0.55f, 0.98f)),
                rawContainerColor.copy(alpha = (fillAlpha * 0.86f).coerceIn(0.45f, 0.94f)),
                colors.surfaceRecessed.copy(alpha = (fillAlpha * 0.78f).coerceIn(0.42f, 0.92f))
            )
        )
    } else null

    val isNeonEdition = settings.appEdition == AppEdition.NEON
    val borderBrush = when {
        // iOS hairline: 8% ink in light, 8% white in dark. Never a dark/heavy border.
        isBasicAppearance && !colors.isDark -> Brush.verticalGradient(
            listOf(Color(0x140F172A), Color(0x0D0F172A))
        )
        isBasicAppearance -> Brush.verticalGradient(
            listOf(Color(0x17FFFFFF), Color(0x0AFFFFFF))
        )
        resolved.liteMode -> Brush.verticalGradient(
            listOf(
                if (accentBorder) colors.accentBorder else colors.border,
                if (accentBorder) colors.accentBorder else colors.border
            )
        )
        accentBorder -> Brush.verticalGradient(
            listOf(colors.accentBorder.copy(alpha = 0.82f), colors.accentBorder.copy(alpha = 0.34f))
        )
        isMochiEdition -> Brush.verticalGradient(
            listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.96f),
                if (colors.isDark) Color(0xFF0A0716).copy(alpha = 0.36f) else Color(0xFFD5C7F2).copy(alpha = 0.50f)
            )
        )
        isNeonEdition -> Brush.linearGradient(
            listOf(
                colors.accent.copy(alpha = if (colors.isDark) 0.44f else 0.45f),
                colors.border,
                Color(0xFFFF00B8).copy(alpha = if (colors.isDark) 0.34f else 0.28f)
            )
        )
        resolved.glassEnabled && colors.isDark -> Brush.verticalGradient(
            listOf(
                colors.border.copy(alpha = 0.90f),
                colors.borderSubtle.copy(alpha = 0.85f)
            )
        )
        resolved.glassEnabled -> Brush.verticalGradient(
            listOf(
                colors.glassHighlight.copy(alpha = 0.88f * resolved.effectiveGlassIntensity),
                colors.borderSubtle.copy(alpha = 0.75f),
                colors.glassRimBottom.copy(alpha = 0.35f * resolved.effectiveGlassIntensity)
            )
        )
        else -> Brush.verticalGradient(
            listOf(colors.borderSubtle, colors.borderSubtle)
        )
    }

    val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
    val shadowElev = if (resolved.shadowsEnabled && (elevated || isMochiEdition || glassActive)) {
        when {
            isMochiEdition -> if (colors.isDark) 8.dp else 10.dp
            colors.isAmoled -> if (elevated) 5.dp else 3.dp
            colors.isDark -> if (elevated) 7.dp else 5.dp
            else -> if (elevated) 8.dp else 5.dp
        }
    } else {
        0.dp
    }
    val shadowTint = if (isMochiEdition) {
        if (colors.isDark) Color(0xFF06040D).copy(alpha = 0.52f)
        else Color(0xFF7A63B5).copy(alpha = 0.16f)
    } else if (colors.isDark) {
        Color.Black.copy(alpha = 0.42f)
    } else {
        // Wide, low-opacity ink shadow: soft iOS drop shadow instead of a hard Material edge.
        Color(0xFF0F172A).copy(alpha = 0.06f)
    }
    val sheenStrength = if (resolved.glassEnabled && !resolved.liteMode && !colors.isDark && !isBasicAppearance) {
        val blurNorm = (resolved.effectiveBlurDp / 22f).coerceIn(0f, 1f)
        (0.55f + 0.45f * blurNorm) * resolved.effectiveGlassIntensity
    } else {
        0f
    }

    val pressMod = if (onClick != null && interactionSource != null) {
        Modifier.pressScale(interactionSource, targetScale = 0.98f)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(pressMod)
            .outwardGlassShadow(
                cornerRadius = cornerDp,
                elevation = shadowElev,
                shadowColor = shadowTint
            )
            .clip(shape)
            .then(
                if (glassGradientBrush != null) Modifier.background(glassGradientBrush)
                else Modifier.background(containerColor)
            )
            .then(
                if (sheenStrength > 0.01f && !recessed) {
                    Modifier.drawBehind {
                        val sheenAlpha = (if (colors.isDark) 0.10f else 0.34f) * sheenStrength
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = sheenAlpha),
                                    Color.White.copy(alpha = sheenAlpha * 0.25f),
                                    Color.White.copy(alpha = 0f)
                                ),
                                startY = 0f,
                                endY = size.height * 0.48f
                            ),
                            cornerRadius = CornerRadius(cornerDp.toPx(), cornerDp.toPx())
                        )
                    }
                } else Modifier
            )
            .border(
                width = when {
                    accentBorder -> ExecutingBorders.standard
                    else -> ExecutingBorders.hairline
                },
                brush = borderBrush,
                shape = shape
            )
            .then(
                if (onClick != null && interactionSource != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(pad),
        content = content
    )
}

@Composable
fun ExecutingHairlineDivider(
    modifier: Modifier = Modifier,
    indentStart: Dp = 0.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = indentStart),
        thickness = ExecutingBorders.hairline,
        color = ExecutingTheme.colors.borderSubtle
    )
}

@Composable
fun ExecutingTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    titleModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = {
                    haptics.buttonPress()
                    onBack()
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated.copy(alpha = 0.72f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.a11y_navigate_back),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = titleModifier
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = actions
        )
    }
}

@Composable
fun ExecutingAnimatedCounter(
    valueText: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: androidx.compose.ui.text.style.TextAlign? = null,
    maxLines: Int = 1
) {
    val policy = ExecutingTheme.motionPolicy
    AnimatedContent(
        targetState = valueText,
        transitionSpec = {
            if (policy.isOff) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                val spec = ExecutingMotionTokens.microSpec<androidx.compose.ui.unit.IntOffset>(policy)
                val fadeSpec = ExecutingMotionTokens.microSpec<Float>(policy)
                (fadeIn(fadeSpec) + slideInVertically(spec) { it / 4 }) togetherWith
                    (fadeOut(fadeSpec) + slideOutVertically(spec) { -it / 4 })
            }
        },
        modifier = modifier,
        label = "animatedCounter"
    ) { target ->
        Text(
            text = target,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            textAlign = textAlign,
            maxLines = maxLines
        )
    }
}

@Composable
fun ExecutingProgressRing(
    progress: Float,
    centerLabel: String,
    centerSubLabel: String? = null,
    size: Dp = 100.dp,
    strokeWidth: Dp = 7.dp,
    trackColor: Color = ExecutingTheme.colors.surfaceMuted,
    progressColor: Color = ExecutingTheme.colors.accent
) {
    val policy = ExecutingTheme.motionPolicy
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ExecutingMotionTokens.contentSpec(policy),
        label = "ringProgress"
    )
    val colors = ExecutingTheme.colors

    Box(
        modifier = Modifier
            .size(size)
            .semantics {
                contentDescription = "$centerLabel ${centerSubLabel.orEmpty()}".trim()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = androidx.compose.ui.geometry.Size(
                this.size.width - inset * 2f,
                this.size.height - inset * 2f
            )
            val arcTopLeft = Offset(inset, inset)

            // Subtle precision ticks around outer edge
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f
            val innerR = outerR - 2.2.dp.toPx()
            for (i in 0 until 24) {
                val angle = Math.toRadians((i * 15.0) - 90.0)
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val tickAlpha = if (i % 6 == 0) 0.42f else 0.18f
                drawLine(
                    color = colors.textTertiary.copy(alpha = tickAlpha),
                    start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                    end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                    strokeWidth = if (i % 6 == 0) 1.2.dp.toPx() else 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animated > 0.005f) {
                // Soft glow under active arc
                drawArc(
                    color = progressColor.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to progressColor.copy(alpha = 0.82f),
                        0.75f to progressColor,
                        1.0f to progressColor
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = strokeWidth + 8.dp)
        ) {
            if (centerLabel.isNotBlank()) {
                ExecutingAnimatedCounter(
                    valueText = centerLabel,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
            }
            if (!centerSubLabel.isNullOrBlank()) {
                Text(
                    text = centerSubLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                    color = colors.textTertiary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ExecutingEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    // P3: clean white surface + single CTA (no tinted block crowding light mode).
    ExecutingCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(vertical = 22.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!resolved.liteMode) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = colors.accent.copy(alpha = 0.08f),
                            radius = size.minDimension * 0.48f
                        )
                        drawCircle(
                            color = colors.accent.copy(alpha = 0.20f),
                            radius = size.minDimension * 0.44f,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                                    0f
                                )
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(ExecutingBorders.hairline, colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.textPrimary,
                        contentColor = colors.background
                    ),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val vPad = (ExecutingTheme.density.sectionSpacing * 0.4f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = vPad, bottom = vPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ExecutingConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    // P16: UIAlertController, not AlertDialog. Centred title/message block over a hairline, then
    // two equal-width actions separated by a hairline — the layout people recognise as iOS.
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 270.dp, max = 340.dp),
            shape = ExecutingIOS.dialogShape(),
            color = colors.surfaceElevated,
            tonalElevation = 0.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (message.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ExecutingBorders.hairline)
                        .background(colors.border)
                )
                Row(modifier = Modifier.height(44.dp)) {
                    IosAlertAction(
                        label = "Cancel",
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                    Box(
                        modifier = Modifier
                            .width(ExecutingBorders.hairline)
                            .fillMaxHeight()
                            .background(colors.border)
                    )
                    IosAlertAction(
                        label = confirmLabel,
                        color = if (isDestructive) colors.danger else colors.accent,
                        modifier = Modifier.weight(1f),
                        onClick = onConfirm
                    )
                }
            }
        }
    }
}

@Composable
private fun IosAlertAction(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ExecutingPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val bg by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.surface,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.background else colors.textSecondary,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "chipFg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, targetScale = 0.95f)
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = bg,
        border = BorderStroke(
            width = ExecutingBorders.hairline,
            color = if (selected) colors.textPrimary else colors.borderSubtle
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ExecutingSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    // P16: UIKit secondary action — 50dp capsule with a hairline edge, not Material's 40dp box.
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ExecutingIOS.controlHeight),
        border = BorderStroke(ExecutingBorders.hairline, colors.border),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(text = label, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun executingTextFieldColors(): TextFieldColors {
    val colors = ExecutingTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.textPrimary,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.textPrimary,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accent,
        focusedPlaceholderColor = colors.textTertiary,
        unfocusedPlaceholderColor = colors.textTertiary
    )
}

val ExecutingBrandRed = Color(0xFFEF232C)

/**
 * Formats any text containing "EXECUTING" with the 'X' highlighted in [redColor].
 */
fun executingWordmark(
    text: String = "EXECUTING",
    redColor: Color = ExecutingBrandRed,
    baseColor: Color? = null
): AnnotatedString = buildAnnotatedString {
    if (baseColor != null) {
        pushStyle(SpanStyle(color = baseColor))
    }
    append(text)
    if (baseColor != null) {
        pop()
    }
    var searchFrom = 0
    while (true) {
        val idx = text.indexOf("EXECUTING", startIndex = searchFrom, ignoreCase = true)
        if (idx < 0) break
        addStyle(
            style = SpanStyle(color = redColor, fontWeight = FontWeight.Bold),
            start = idx + 1,
            end = idx + 2
        )
        searchFrom = idx + 9
    }
}

/**
 * Top header bar container that anchors the brand lockup on the left,
 * optional rank badge dead-center of the screen (immediately left of the
 * right-side dark/light mode toggle), and action controls on the right.
 */
@Composable
fun ExecutingHeaderBarRow(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 8.dp,
    leftContent: @Composable (maxLeftWidth: Dp) -> Unit,
    centerBadge: (@Composable () -> Unit)? = null,
    rightContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    SubcomposeLayout(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) { constraints ->
        val totalWidth = constraints.maxWidth
        val gapPx = with(density) { 6.dp.roundToPx() }
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val rightPlaceables = subcompose("right", rightContent).map { it.measure(looseConstraints) }
        val rightWidth = rightPlaceables.maxOfOrNull { it.width } ?: 0
        val rightHeight = rightPlaceables.maxOfOrNull { it.height } ?: 0

        val centerPlaceables = if (centerBadge != null) {
            subcompose("center", centerBadge).map { it.measure(looseConstraints) }
        } else {
            emptyList()
        }
        val centerWidth = centerPlaceables.maxOfOrNull { it.width } ?: 0
        val centerHeight = centerPlaceables.maxOfOrNull { it.height } ?: 0

        val leftMaxPx = (totalWidth - rightWidth - centerWidth - if (centerWidth > 0) gapPx * 2 else gapPx)
            .coerceAtLeast(with(density) { 100.dp.roundToPx() })
        val leftMaxDp = with(density) { leftMaxPx.toDp() }
        val leftConstraints = looseConstraints.copy(maxWidth = leftMaxPx)
        val leftPlaceables = subcompose("left") { leftContent(leftMaxDp) }.map { it.measure(leftConstraints) }
        val leftWidth = leftPlaceables.maxOfOrNull { it.width } ?: 0
        val leftHeight = leftPlaceables.maxOfOrNull { it.height } ?: 0

        val layoutHeight = maxOf(leftHeight, centerHeight, rightHeight, constraints.minHeight)

        layout(totalWidth, layoutHeight) {
            leftPlaceables.forEach { placeable ->
                placeable.placeRelative(0, (layoutHeight - placeable.height) / 2)
            }
            rightPlaceables.forEach { placeable ->
                placeable.placeRelative(totalWidth - placeable.width, (layoutHeight - placeable.height) / 2)
            }
            if (centerPlaceables.isNotEmpty()) {
                val minCenterX = leftWidth + gapPx
                val maxCenterX = (totalWidth - rightWidth - centerWidth - gapPx).coerceAtLeast(minCenterX)
                val centerX = ((totalWidth - centerWidth) / 2).coerceIn(minCenterX, maxCenterX)
                centerPlaceables.forEach { placeable ->
                    placeable.placeRelative(centerX, (layoutHeight - placeable.height) / 2)
                }
            }
        }
    }
}

/**
 * Shared top-left brand lockup across all themes:
 * Executing's original E-check logo + sleek "EXECUTING" wordmark with signature red 'X'.
 * Responds to tight available widths (320dp/360dp/large font scales) without clipping.
 */
@Composable
fun ExecutingTopLeftBrand(
    modifier: Modifier = Modifier,
    editionSuffix: String? = null,
    textColor: Color = ExecutingTheme.colors.textPrimary,
    redColor: Color = ExecutingBrandRed,
    pillContainerColor: Color = ExecutingTheme.colors.accentSoft,
    pillBorderColor: Color = ExecutingTheme.colors.accentBorder,
    pillTextColor: Color = ExecutingTheme.colors.accent,
    iconSize: Dp = 36.dp,
    fontSize: TextUnit = 17.5.sp,
    letterSpacing: TextUnit = 0.85.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    stackEditionPillBelow: Boolean = false,
    maxWidth: Dp = Dp.Unspecified
) {
    val density = LocalDensity.current
    val fontScale = density.fontScale.coerceAtLeast(1f)
    val tightWidth = maxWidth != Dp.Unspecified && maxWidth < 156.dp
    val veryTightWidth = maxWidth != Dp.Unspecified && maxWidth < 132.dp
    val resolvedIconSize = when {
        veryTightWidth -> (iconSize * 0.78f).coerceAtLeast(28.dp)
        tightWidth -> (iconSize * 0.88f).coerceAtLeast(31.dp)
        else -> iconSize
    }
    val rawWordmarkSp = when {
        veryTightWidth -> (fontSize.value * 0.78f).coerceAtLeast(12.5f)
        tightWidth -> (fontSize.value * 0.88f).coerceAtLeast(14f)
        else -> fontSize.value
    }
    // Keep header wordmark legible without overflowing on extreme accessibility font scales
    val cappedWordmarkSp = if (fontScale > 1.2f) {
        (rawWordmarkSp / (fontScale / 1.15f)).coerceAtLeast(13f)
    } else {
        rawWordmarkSp
    }
    val resolvedLetterSpacing = if (tightWidth) 0.4.sp else letterSpacing

    // Suppress unused-parameter warnings while preserving binary-compatible signature
    @Suppress("UNUSED_VARIABLE")
    val _ignoredPillColors = Triple(pillContainerColor, pillBorderColor, pillTextColor)
    @Suppress("UNUSED_VARIABLE")
    val _ignoredSuffix = editionSuffix to stackEditionPillBelow

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(resolvedIconSize)
                .clip(CircleShape)
                .background(Color(0xFF000000)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.executing_logo),
                contentDescription = stringResource(R.string.a11y_executing_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(resolvedIconSize * 0.78f)
                    .clip(CircleShape)
            )
        }
        Text(
            text = executingWordmark("EXECUTING", redColor = redColor),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = cappedWordmarkSp.sp,
                letterSpacing = resolvedLetterSpacing,
                fontWeight = fontWeight
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/**
 * Shared circular Profile Photo avatar button for top headers across themes.
 */
@Composable
fun ExecutingHeaderAvatarButton(
    profilePhotoPath: String,
    userName: String = "",
    size: Dp = 36.dp,
    containerColor: Color,
    borderColor: Color,
    borderWidth: Dp = 1.dp,
    tint: Color,
    contentDescription: String = "Profile",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var avatarBitmap by remember(profilePhotoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profilePhotoPath) {
        avatarBitmap = if (profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(profilePhotoPath)
            }
        } else {
            null
        }
    }
    val initial = remember(userName) {
        userName.trim().firstOrNull()?.uppercase() ?: ""
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        val bmp = avatarBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (initial.isNotEmpty()) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.38f).sp
                ),
                color = tint
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.AccountCircle,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

/**
 * Subtle animated habit-rhythm indicator linking the onboarding flow to each edition's default Home screen.
 */
@Composable
fun HabitRhythmPulsePill(
    completed: Int,
    total: Int,
    accent: Color,
    surfaceColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val animatePulse = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive()
    val phase = if (animatePulse) {
        val pulseTransition = rememberInfiniteTransition(label = "habit_rhythm_pulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_phase"
        ).value
    } else 0f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = surfaceColor,
        border = BorderStroke(0.7.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(3) { idx ->
                val dist = if (!animatePulse) 1f else kotlin.math.abs(phase - idx.toFloat()).coerceAtMost(1f)
                val dotAlpha = if (!animatePulse) 0.7f else (0.35f + (1f - dist) * 0.65f)
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = dotAlpha))
                )
            }
            Spacer(Modifier.width(2.dp))
            Text(
                text = if (total == 0) "Ready" else "$completed/$total",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}
