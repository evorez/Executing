package `in`.evorez.executing.ui.theme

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
}

@Composable
fun ExecutingTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val systemAnimationsDisabled = rememberSystemAnimationsDisabled()
    val resolved = resolveAppearance(
        settings = settings,
        systemIsDark = systemDark,
        systemAnimationsDisabled = systemAnimationsDisabled
    )
    val effectiveReduceMotion = resolved.reducedMotion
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
        AppEdition.VANGUARD -> buildVanguardExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.IRON_REALM -> buildIronRealmExecutingColors(resolved.isDark, editionAccentOverride)
        AppEdition.CLASSIC -> buildExecutingColors(
            baseAppearance = settings.baseAppearance,
            accentPalette = settings.accentPalette,
            systemIsDark = systemDark,
            accentIntensity = resolved.accentIntensity,
            accentOverride = editionAccentOverride
        )
    }
    val colors = applyResolvedAppearanceToColors(rawColors, resolved)
    val hapticsController = rememberExecutingHaptics(
        hapticsEnabled = settings.hapticsEnabled,
        intensity = if (settings.hapticsEnabled) HapticIntensity.STANDARD else HapticIntensity.OFF,
        soundEnabled = settings.focusSoundEnabled,
        comicSoundEnabled = resolved.edition == AppEdition.VANGUARD,
        medievalSoundEnabled = resolved.edition == AppEdition.IRON_REALM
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
        scaleMultiplier = settings.fontScaleMultiplier,
        comicDisplayHeadings = resolved.edition == AppEdition.VANGUARD,
        serifDisplayHeadings = resolved.edition == AppEdition.IRON_REALM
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
        LocalResolvedAppearance provides resolved,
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
