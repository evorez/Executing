package `in`.evorez.executing.data.preferences

import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.domain.model.NavStyle

fun AppSettings.withP3AppearanceDesignOnce(): AppSettings =
    if (p3AppearanceMigrated) {
        this
    } else {
        withUnifiedDarkMode(false).copy(
            accentPalette = AccentPalette.SAPPHIRE,
            p3AppearanceMigrated = true
        )
    }

fun AppSettings.withUnifiedDarkMode(dark: Boolean): AppSettings {
    val base = if (dark) BaseAppearance.AMOLED else BaseAppearance.WHITE
    return copy(
        baseAppearance = base,
        vertexDarkMode = dark,
        neonDarkMode = dark,
        luminaDarkMode = dark,
        mochiDarkMode = dark
    )
}

fun AppSettings.withBaseAppearanceMode(base: BaseAppearance): AppSettings = when (base) {
    BaseAppearance.AMOLED -> withUnifiedDarkMode(true)
    BaseAppearance.WHITE -> withUnifiedDarkMode(false)
    BaseAppearance.SYSTEM -> copy(baseAppearance = BaseAppearance.SYSTEM)
}

fun AppSettings.withResetAppearance(): AppSettings = copy(
    appEdition = AppEdition.CLASSIC,
    p3AppearanceMigrated = true,
    vertexDarkMode = true,
    vertexWidgetStyle = "MODERN",
    neonDarkMode = true,
    luminaDarkMode = false,
    mochiDarkMode = false,
    baseAppearance = BaseAppearance.WHITE,
    accentPalette = AccentPalette.SAPPHIRE,
    editionAccentIds = emptyMap(),
    editionVibrancies = emptyMap(),
    cardDensity = CardDensity.COMFORTABLE,
    liteMode = false,
    glassEffectsEnabled = true,
    glassIntensity = 0.85f,
    blurIntensity = 1.0f,
    surfaceTransparency = 0.85f,
    backgroundIllustrationEnabled = true,
    accentIntensity = 1.0f,
    luminaGlowStyle = LuminaGlowStyle.WHITE,
    luminaGlowIntensity = 0.55f,
    navStyle = NavStyle.MINIMAL_FLOATING,
    showNavLabels = true,
    autoHideNavOnScroll = false,
    fontChoice = FontChoice.DEFAULT,
    fontScaleMultiplier = 1.0f,
    headingFontChoice = FontChoice.DEFAULT,
    headingOnlyCustomFont = false,
    animationIntensity = 1.0f
)
