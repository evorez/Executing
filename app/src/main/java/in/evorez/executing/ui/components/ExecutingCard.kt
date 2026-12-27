package `in`.evorez.executing.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.view.WindowCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import `in`.evorez.executing.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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

internal val friendlyDayMonthFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")
internal val friendlyDayMonthYearFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")
internal val friendlyWeekdayDayMonthFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM")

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

internal fun resolveTaskIcon(iconKey: String, category: String): ImageVector {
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

internal tailrec fun Context.findExecutingActivity(): Activity? = when (this) {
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
    // P3: every card stays inside the 16..20dp iOS band, including the Mochi edition.
    val cornerDp = if (isMochiEdition) ExecutingRadii.cardLarge else ExecutingRadii.card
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
