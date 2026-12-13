package com.evorez.executing.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.HapticIntensity
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.haptics.rememberExecutingHaptics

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
}

@Composable
fun ExecutingTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val systemAnimationsDisabled = rememberSystemAnimationsDisabled()
    val effectiveReduceMotion = systemAnimationsDisabled
    val colors = when (settings.appEdition) {
        AppEdition.HALO -> buildHaloExecutingColors(settings.haloDarkMode)
        AppEdition.NOVA -> buildNovaExecutingColors(settings.novaDarkMode)
        AppEdition.GLACIER -> buildGlacierExecutingColors(settings.glacierDarkMode)
        else -> buildExecutingColors(
            baseAppearance = settings.baseAppearance,
            accentPalette = settings.accentPalette,
            systemIsDark = systemDark,
            accentIntensity = settings.accentIntensity
        )
    }
    val hapticsController = rememberExecutingHaptics(
        hapticsEnabled = settings.hapticsEnabled,
        intensity = if (settings.hapticsEnabled) HapticIntensity.STANDARD else HapticIntensity.OFF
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

    val typography = buildExecutingTypography(
        bodyChoice = settings.fontChoice,
        headingChoice = settings.headingFontChoice,
        headingOnlyCustomFont = settings.headingOnlyCustomFont,
        scaleMultiplier = settings.fontScaleMultiplier
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(ExecutingRadii.md),
        small = RoundedCornerShape(ExecutingRadii.md),
        medium = RoundedCornerShape(ExecutingRadii.lg),
        large = RoundedCornerShape(ExecutingRadii.xl)
    )

    CompositionLocalProvider(
        LocalExecutingColors provides colors,
        LocalAppSettings provides settings,
        LocalReduceMotion provides effectiveReduceMotion,
        LocalExecutingHaptics provides hapticsController
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
