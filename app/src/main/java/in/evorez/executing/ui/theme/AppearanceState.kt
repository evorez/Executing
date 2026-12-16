package `in`.evorez.executing.ui.theme

import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.GraphicsQuality

@Immutable
data class ResolvedAppearance(
    val edition: AppEdition,
    val baseAppearance: BaseAppearance,
    val isDark: Boolean,
    val liteMode: Boolean,
    val storedGlassEnabled: Boolean,
    val glassEnabled: Boolean,
    val blurEnabled: Boolean,
    val effectiveGlassIntensity: Float,
    val effectiveBlurDp: Float,
    val effectiveTransparency: Float,
    val illustrationsEnabled: Boolean,
    val shadowsEnabled: Boolean,
    val glowEnabled: Boolean,
    val accentPalette: AccentPalette,
    val editionAccentId: String? = null,
    val accentIntensity: Float,
    val reducedMotion: Boolean,
    val supportsRuntimeBlur: Boolean
)

val LocalResolvedAppearance = staticCompositionLocalOf {
    resolveAppearance(
        settings = AppSettings(),
        systemIsDark = true,
        systemAnimationsDisabled = false
    )
}

/**
 * Authoritative resolution pipeline for EXECUTING appearance state:
 * 1. Resolve selected Design Edition.
 * 2. Resolve Dark / Light / System appearance independently of edition.
 * 3. Apply user visual customization preferences.
 * 4. Apply Lite Mode overrides cleanly without destroying stored preferences.
 * 5. Apply hardware capability & safety bounds.
 */
fun resolveAppearance(
    settings: AppSettings,
    systemIsDark: Boolean,
    systemAnimationsDisabled: Boolean = false,
    sdkInt: Int = Build.VERSION.SDK_INT
): ResolvedAppearance {
    val edition = settings.appEdition
    val resolvedDark = when (settings.baseAppearance) {
        BaseAppearance.AMOLED -> true
        BaseAppearance.WHITE -> false
        BaseAppearance.SYSTEM -> systemIsDark
    }

    val supportsRuntimeBlur = sdkInt >= Build.VERSION_CODES.S
    val lite = settings.liteMode
    val userGlassOn = settings.glassEffectsEnabled
    val glassActive = !lite && userGlassOn
    val clampedBlur = settings.blurIntensity.coerceIn(0f, 1.5f)
    val clampedGlass = settings.glassIntensity.coerceIn(0f, 1.0f)
    val clampedTransparency = settings.surfaceTransparency.coerceIn(0.35f, 1.0f)
    val qualityBlurScale = when (settings.graphicsQuality) {
        GraphicsQuality.REDUCED -> 0.65f
        GraphicsQuality.BALANCED -> 0.85f
        GraphicsQuality.AUTO -> 0.90f
        GraphicsQuality.HIGH -> 1.0f
    }

    val blurActive = glassActive && supportsRuntimeBlur && clampedBlur > 0.04f
    val effectiveBlurDp = if (blurActive) {
        (6f + clampedBlur * 16f) * qualityBlurScale
    } else {
        0f
    }

    return ResolvedAppearance(
        edition = edition,
        baseAppearance = settings.baseAppearance,
        isDark = resolvedDark,
        liteMode = lite,
        storedGlassEnabled = userGlassOn,
        glassEnabled = glassActive,
        blurEnabled = blurActive,
        effectiveGlassIntensity = if (glassActive) clampedGlass else 0f,
        effectiveBlurDp = effectiveBlurDp,
        effectiveTransparency = if (lite) 1.0f else if (!userGlassOn) 0.98f else clampedTransparency,
        illustrationsEnabled = !lite && settings.backgroundIllustrationEnabled,
        shadowsEnabled = !lite,
        glowEnabled = glassActive,
        accentPalette = settings.accentPalette,
        editionAccentId = settings.selectedAccentIdFor(edition),
        accentIntensity = settings.vibrancyFor(edition),
        reducedMotion = settings.reducedMotion || systemAnimationsDisabled,
        supportsRuntimeBlur = supportsRuntimeBlur
    )
}
