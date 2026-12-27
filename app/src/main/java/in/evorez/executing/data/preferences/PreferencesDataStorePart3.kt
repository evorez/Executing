package `in`.evorez.executing.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.evorez.executing.domain.entitlement.InternalAccessPolicy
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.migrateAppEdition
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.GraphicsQuality
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.JournalFontStyle
import `in`.evorez.executing.domain.model.LuminaGlowStyle
import `in`.evorez.executing.domain.model.NavStyle
import `in`.evorez.executing.domain.model.migrateBaseAppearance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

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
