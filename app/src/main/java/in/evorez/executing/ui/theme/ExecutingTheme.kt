package `in`.evorez.executing.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.haptics.rememberExecutingHaptics

val LocalExecutingColors = staticCompositionLocalOf<ExecutingColors> {
    error("ExecutingColors not provided")
}

val LocalAppSettings = staticCompositionLocalOf<AppSettings> {
    AppSettings()
}

val LocalReduceMotion = staticCompositionLocalOf { false }

object ExecutingTheme {
    val colors: ExecutingColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExecutingColors.current

    val settings: AppSettings
        @Composable
        @ReadOnlyComposable
        get() = LocalAppSettings.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current

    val resolved: ResolvedAppearance
        @Composable
        @ReadOnlyComposable
        get() = LocalResolvedAppearance.current

    val motionPolicy: ResolvedMotionPolicy
        @Composable
        @ReadOnlyComposable
        get() = LocalMotionPolicy.current

    val motionTokens: EditionMotionTokens
        @Composable
        @ReadOnlyComposable
        get() = ExecutingMotionTokens.tokensFor(LocalMotionPolicy.current)

    val density: ExecutingDensityTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalExecutingDensity.current

    /** Corner language for the resolved edition. Lumina and Mochi resolve to the legacy band. */
    val geometry: EditionGeometry
        @Composable
        @ReadOnlyComposable
        get() = LocalEditionGeometry.current
}

/**
 * Returns `true` only when infinite decorative animations should tick:
 * [enabled] is true, ambient loops are allowed by [ExecutingTheme.motionPolicy]
 * (not OFF, SUBTLE, Reduced Motion, Lite Mode, Power Saver, or Thermal Throttled),
 * and the host lifecycle is at least [Lifecycle.State.STARTED].
 */
@Composable
fun rememberLifecycleAnimationActive(
    enabled: Boolean = true,
    reduceMotion: Boolean = ExecutingTheme.reduceMotion,
    liteMode: Boolean = ExecutingTheme.resolved.liteMode,
    allowAmbientLoops: Boolean = ExecutingTheme.motionPolicy.allowAmbientLoops
): Boolean {
    if (!enabled || reduceMotion || liteMode || !allowAmbientLoops) return false
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return started
}

@Composable
fun ExecutingTheme(
    settings: AppSettings,
    isPowerSaveMode: Boolean = false,
    thermalStatus: Int = 0,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val systemAnimationsDisabled = rememberSystemAnimationsDisabled()
    val resolved = resolveAppearance(
        settings = settings,
        systemIsDark = systemDark,
        systemAnimationsDisabled = systemAnimationsDisabled
    )
    val motionPolicy = remember(
        settings,
        systemAnimationsDisabled,
        isPowerSaveMode,
        thermalStatus
    ) {
        ExecutingMotionPolicy.resolve(
            settings = settings,
            systemAnimationsDisabled = systemAnimationsDisabled,
            isPowerSaveMode = isPowerSaveMode,
            thermalStatus = thermalStatus
        )
    }
    val effectiveReduceMotion = resolved.reducedMotion || motionPolicy.isOff
    val editionAccentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
        edition = resolved.edition,
        isDark = resolved.isDark,
        selectedId = resolved.editionAccentId,
        accentIntensity = resolved.accentIntensity
    )
    val rawColors = when (resolved.edition) {
        AppEdition.VERTEX -> buildVertexExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.NEON -> buildNeonExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.LUMINA -> buildLuminaExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.MOCHI -> buildMochiExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.AURA -> buildAuraExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.CLASSIC -> buildExecutingColors(
            baseAppearance = settings.baseAppearance,
            accentPalette = settings.accentPalette,
            systemIsDark = systemDark,
            accentIntensity = resolved.accentIntensity,
            accentOverride = editionAccentOverride
        )
    }
    val baseColors = applyResolvedAppearanceToColors(rawColors, resolved)
    val themeColorSpec = ExecutingMotionTokens.componentSpec<androidx.compose.ui.graphics.Color>(motionPolicy)
    val animBg by animateColorAsState(baseColors.background, themeColorSpec, label = "themeBg")
    val animSurface by animateColorAsState(baseColors.surface, themeColorSpec, label = "themeSurface")
    val animElevated by animateColorAsState(baseColors.surfaceElevated, themeColorSpec, label = "themeElevated")
    val animRecessed by animateColorAsState(baseColors.surfaceRecessed, themeColorSpec, label = "themeRecessed")
    val animAccent by animateColorAsState(baseColors.accent, themeColorSpec, label = "themeAccent")
    val animAccentSoft by animateColorAsState(baseColors.accentSoft, themeColorSpec, label = "themeAccentSoft")
    val colors = baseColors.copy(
        background = animBg,
        surface = animSurface,
        surfaceElevated = animElevated,
        surfaceRecessed = animRecessed,
        accent = animAccent,
        accentSoft = animAccentSoft
    )
    val hapticsController = rememberExecutingHaptics(
        hapticsEnabled = settings.hapticsEnabled,
        intensity = if (settings.hapticsEnabled) settings.hapticIntensity else HapticIntensity.OFF,
        soundEnabled = settings.focusSoundEnabled
    )

    val materialScheme = if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.textSecondary,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            outlineVariant = colors.borderSubtle,
            error = colors.danger,
            onError = colors.onAccent
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.textSecondary,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            outlineVariant = colors.borderSubtle,
            error = colors.danger,
            onError = colors.onAccent
        )
    }

    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.runtime.remember(baseDensity, settings.fontScaleMultiplier) {
        androidx.compose.ui.unit.Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * settings.fontScaleMultiplier.coerceIn(0.85f, 1.25f))
                .coerceIn(0.8f, 2.2f)
        )
    }

    val typography = buildExecutingTypography(
        bodyChoice = settings.fontChoice,
        headingChoice = settings.headingFontChoice,
        headingOnlyCustomFont = settings.headingOnlyCustomFont,
        scaleMultiplier = 1.0f
    )

    // P16 iOS base appearance: Material's 28dp sheet/dialog steps are the loudest "Android" tell
    // left in the chrome, so the theme hands out the UIKit band instead.
    // Now edition-aware: the radius band is part of an edition's identity instead of a constant
    // every edition shared. Lumina and Mochi resolve to EditionGeometries.Legacy — the values this
    // block used to hardcode — so their sheets and dialogs are bit-for-bit what they rendered before.
    val geometry = EditionGeometries.forEdition(resolved.edition)
    val shapes = geometry.toShapes()

    val densityTokens = androidx.compose.runtime.remember(settings.cardDensity) {
        ExecutingDensityTokens.forDensity(settings.cardDensity)
    }

    // P16: one ripple-free interaction language for the whole app. Components that pass
    // LocalIndication.current explicitly inherit it too; only hand-rolled ripple() calls opt out.
    val iosIndication = androidx.compose.runtime.remember { ExecutingIOS.indication() }
    // Phase 01 design language: geometry, type and state tints for the rebuilt homes. Resolved
    // from the edition alone so a screen never picks its own spacing or corner.
    val editionDesign = androidx.compose.runtime.remember(resolved.edition) {
        EditionDesignTokensProvider.forEdition(resolved.edition)
    }
    val editionStateTints = androidx.compose.runtime.remember(resolved.edition, resolved.isDark) {
        EditionStateTintProvider.forEdition(resolved.edition, resolved.isDark)
    }

    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides scaledDensity,
        LocalIndication provides iosIndication,
        LocalExecutingColors provides colors,
        LocalAppSettings provides settings,
        LocalResolvedAppearance provides resolved,
        LocalMotionPolicy provides motionPolicy,
        LocalReduceMotion provides effectiveReduceMotion,
        LocalExecutingHaptics provides hapticsController,
        LocalExecutingDensity provides densityTokens,
        LocalEditionGeometry provides geometry,
        LocalEditionDesignTokens provides editionDesign,
        LocalEditionStateTints provides editionStateTints
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
