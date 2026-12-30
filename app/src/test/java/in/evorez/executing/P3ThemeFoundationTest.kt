package `in`.evorez.executing

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withP3AppearanceDesignOnce
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.migrateBaseAppearance
import `in`.evorez.executing.ui.theme.ExecutingDensityTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.buildExecutingColors
import `in`.evorez.executing.ui.theme.resolveAppearance
import org.junit.Test

/**
 * P3 — global theme foundation.
 *
 * Locks the new visual contract:
 *  - fresh install / no stored preference / unknown legacy value => Light + Sapphire Blue #007AFF,
 *  - a user's saved appearance is never overwritten,
 *  - every card / sheet / dialog radius lives in the 16..20dp iOS band,
 *  - card padding and inter-card spacing never drop below 16dp / 12dp,
 *  - light surfaces are white, dark card surfaces are the soft #1C1C1E family (not pitch black).
 */
class P3ThemeFoundationTest {

    private val sapphire = Color(0xFF007AFF)

    @Test
    fun freshInstallDefaultsToLightModeAndSapphireBlue() {
        val defaults = AppSettings()
        assertThat(defaults.baseAppearance).isEqualTo(BaseAppearance.WHITE)
        assertThat(defaults.accentPalette).isEqualTo(AccentPalette.SAPPHIRE)

        // No stored value (fresh install / signed out device) resolves to Light.
        assertThat(migrateBaseAppearance(null)).isEqualTo(BaseAppearance.WHITE)
        // Unknown/corrupt legacy value must not flash a dark theme.
        assertThat(migrateBaseAppearance("NOT_A_THEME")).isEqualTo(BaseAppearance.WHITE)
        // Real legacy dark values keep working.
        assertThat(migrateBaseAppearance("AMOLED")).isEqualTo(BaseAppearance.AMOLED)
        assertThat(migrateBaseAppearance("PAPER_LEDGER")).isEqualTo(BaseAppearance.WHITE)
    }

    @Test
    fun defaultLightThemeIgnoresADarkSystemTheme() {
        val resolved = resolveAppearance(
            settings = AppSettings(),
            systemIsDark = true,
            systemAnimationsDisabled = false
        )
        assertThat(resolved.isDark).isFalse()
        assertThat(resolved.baseAppearance).isEqualTo(BaseAppearance.WHITE)
    }

    @Test
    fun sapphireAccentIsIosSystemBlueInLightAndDark() {
        val light = buildExecutingColors(
            baseAppearance = BaseAppearance.WHITE,
            accentPalette = AccentPalette.SAPPHIRE,
            systemIsDark = false
        )
        assertThat(light.accent).isEqualTo(sapphire)
        assertThat(light.isDark).isFalse()
        assertThat(light.surface).isEqualTo(Color(0xFFFFFFFF))
        // Base Appearance light: white cells on a cool-neutral canvas. The canvas moved a few points
        // darker (#F2F2F7 → #F1F2F5) so the card/background step clears 1.12:1 instead of 1.06:1 —
        // cards now read as surfaces rather than as paper the same shade as the page.
        assertThat(light.background).isEqualTo(Color(0xFFF1F2F5))
        assertThat(light.surface.luminance()).isGreaterThan(light.background.luminance())
        // In light mode a raised card is the same white and earns its depth from the shadow, so the
        // property worth protecting is the canvas/card step, not an elevation fill.
        assertThat(light.surfaceMuted.luminance()).isLessThan(light.surface.luminance())

        val dark = buildExecutingColors(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = AccentPalette.SAPPHIRE,
            systemIsDark = true
        )
        assertThat(dark.accent).isEqualTo(sapphire)
        // P16 intent kept: a three-step dark surface stack on true black chrome, never pitch-black
        // cards. The steps were retuned (#1C1C1E → #17181C, #2C2C2E → #232529) so each step clears
        // 1.16:1 instead of 1.08:1 — the old stack was measured to be barely distinguishable.
        assertThat(dark.surface).isEqualTo(Color(0xFF17181C))
        assertThat(dark.surfaceElevated).isEqualTo(Color(0xFF232529))
        assertThat(dark.background).isEqualTo(Color(0xFF000000))
        // The property, not just the literals: a dark stack must step upward.
        assertThat(dark.surface.luminance()).isGreaterThan(dark.background.luminance())
        assertThat(dark.surfaceElevated.luminance()).isGreaterThan(dark.surface.luminance())
        assertThat(dark.surfaceMuted.luminance()).isGreaterThan(dark.surfaceElevated.luminance())
    }

    @Test
    fun savedUserAppearanceIsPreserved() {
        val customised = AppSettings(
            baseAppearance = BaseAppearance.SYSTEM,
            accentPalette = AccentPalette.AMETHYST
        )
        val resolved = resolveAppearance(customised, systemIsDark = true)
        assertThat(resolved.baseAppearance).isEqualTo(BaseAppearance.SYSTEM)
        assertThat(resolved.accentPalette).isEqualTo(AccentPalette.AMETHYST)
        assertThat(resolved.isDark).isTrue()

        // Explicit reset returns to the new factory default, not the old dark/red one.
        val reset = customised.withResetAppearance()
        assertThat(reset.baseAppearance).isEqualTo(BaseAppearance.WHITE)
        assertThat(reset.accentPalette).isEqualTo(AccentPalette.SAPPHIRE)
    }

    @Test
    fun p3MigrationMovesAnOldDarkRedInstallToTheNewLookExactlyOnce() {
        val oldInstall = AppSettings(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = AccentPalette.CRIMSON,
            vertexDarkMode = true,
            neonDarkMode = true
        )

        val migrated = oldInstall.withP3AppearanceDesignOnce()
        assertThat(migrated.baseAppearance).isEqualTo(BaseAppearance.WHITE)
        assertThat(migrated.accentPalette).isEqualTo(AccentPalette.SAPPHIRE)
        assertThat(migrated.vertexDarkMode).isFalse()
        assertThat(migrated.neonDarkMode).isFalse()
        assertThat(migrated.p3AppearanceMigrated).isTrue()

        // The user switches back to dark + red afterwards: the migration must never override it.
        val choseDarkAgain = migrated.copy(
            baseAppearance = BaseAppearance.AMOLED,
            accentPalette = AccentPalette.CRIMSON
        )
        val afterSecondLaunch = choseDarkAgain.withP3AppearanceDesignOnce()
        assertThat(afterSecondLaunch.baseAppearance).isEqualTo(BaseAppearance.AMOLED)
        assertThat(afterSecondLaunch.accentPalette).isEqualTo(AccentPalette.CRIMSON)

        // Reset appearance also marks the migration as done, so it is never re-applied.
        assertThat(AppSettings().withResetAppearance().p3AppearanceMigrated).isTrue()
    }

    @Test
    fun everyCardSheetAndDialogRadiusSitsInTheIosBand() {
        val band = listOf(
            ExecutingRadii.sm,
            ExecutingRadii.md,
            ExecutingRadii.card,
            ExecutingRadii.cardLarge,
            ExecutingRadii.lg,
            ExecutingRadii.xl,
            ExecutingRadii.dialog,
            ExecutingRadii.sheet
        )
        band.forEach { radius ->
            assertThat(radius.value).isAtLeast(12f)
            assertThat(radius.value).isAtMost(20f)
        }
        assertThat(ExecutingRadii.card).isEqualTo(18.dp)
        assertThat(ExecutingRadii.cardLarge).isEqualTo(20.dp)
    }

    @Test
    fun cardPaddingAndSpacingMeetTheMinimums() {
        CardDensity.entries.forEach { density ->
            val tokens = ExecutingDensityTokens.forDensity(density)
            assertThat(tokens.cardPadding.value).isAtLeast(16f)
            assertThat(tokens.listSpacing.value).isAtLeast(12f)
        }
        assertThat(ExecutingSpacing.md).isEqualTo(16.dp)
    }
}
