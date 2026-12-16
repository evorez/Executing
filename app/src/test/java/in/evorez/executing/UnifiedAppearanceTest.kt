package `in`.evorez.executing

import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.GraphicsQuality
import `in`.evorez.executing.ui.components.StreakMilestonePolicy
import `in`.evorez.executing.ui.navigation.EditionNavbarLayout
import `in`.evorez.executing.ui.screens.neon.NeonTab
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.theme.applyResolvedAppearanceToColors
import `in`.evorez.executing.ui.theme.buildAuraExecutingColors
import `in`.evorez.executing.ui.theme.buildExecutingColors
import `in`.evorez.executing.ui.theme.buildIronRealmExecutingColors
import `in`.evorez.executing.ui.theme.buildLuminaExecutingColors
import `in`.evorez.executing.ui.theme.buildMochiExecutingColors
import `in`.evorez.executing.ui.theme.buildNeonExecutingColors
import `in`.evorez.executing.ui.theme.buildVanguardExecutingColors
import `in`.evorez.executing.ui.theme.buildVertexExecutingColors
import `in`.evorez.executing.ui.theme.resolveAppearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedAppearanceTest {

    @Test
    fun themeMode_resolvesIndependentlyAcrossAllAppearances() {
        assertEquals(8, AppEdition.entries.size)
        AppEdition.entries.forEach { edition ->
            val forcedDark = resolveAppearance(
                settings = AppSettings(appEdition = edition, baseAppearance = BaseAppearance.AMOLED),
                systemIsDark = false,
                sdkInt = 34
            )
            assertTrue("Expected dark mode for $edition when AMOLED selected", forcedDark.isDark)

            val forcedLight = resolveAppearance(
                settings = AppSettings(appEdition = edition, baseAppearance = BaseAppearance.WHITE),
                systemIsDark = true,
                sdkInt = 34
            )
            assertFalse("Expected light mode for $edition when WHITE selected", forcedLight.isDark)

            val systemDark = resolveAppearance(
                settings = AppSettings(appEdition = edition, baseAppearance = BaseAppearance.SYSTEM),
                systemIsDark = true,
                sdkInt = 34
            )
            val systemLight = resolveAppearance(
                settings = AppSettings(appEdition = edition, baseAppearance = BaseAppearance.SYSTEM),
                systemIsDark = false,
                sdkInt = 34
            )
            assertEquals(edition, systemDark.edition)
            assertTrue(systemDark.isDark)
            assertFalse(systemLight.isDark)
        }
    }

    @Test
    fun liteMode_bypassesGlassBlurShadowsAndIllustrationsWithoutDestroyingStoredSettings() {
        val base = AppSettings(
            appEdition = AppEdition.LUMINA,
            baseAppearance = BaseAppearance.WHITE,
            liteMode = true,
            glassEffectsEnabled = true,
            blurIntensity = 0.9f,
            glassIntensity = 0.85f,
            surfaceTransparency = 0.65f,
            backgroundIllustrationEnabled = true
        )

        val resolvedLite = resolveAppearance(settings = base, systemIsDark = false, sdkInt = 34)
        assertTrue(resolvedLite.liteMode)
        assertTrue(resolvedLite.storedGlassEnabled)
        assertFalse(resolvedLite.glassEnabled)
        assertFalse(resolvedLite.blurEnabled)
        assertEquals(0f, resolvedLite.effectiveBlurDp, 0.001f)
        assertEquals(0f, resolvedLite.effectiveGlassIntensity, 0.001f)
        assertEquals(1.0f, resolvedLite.effectiveTransparency, 0.001f)
        assertFalse(resolvedLite.illustrationsEnabled)
        assertFalse(resolvedLite.shadowsEnabled)
        assertFalse(resolvedLite.glowEnabled)

        val resolvedRestored = resolveAppearance(settings = base.copy(liteMode = false), systemIsDark = false, sdkInt = 34)
        assertFalse(resolvedRestored.liteMode)
        assertTrue(resolvedRestored.glassEnabled)
        assertTrue(resolvedRestored.blurEnabled)
        assertTrue(resolvedRestored.effectiveBlurDp > 0f)
        assertEquals(0.85f, resolvedRestored.effectiveGlassIntensity, 0.001f)
        assertEquals(0.65f, resolvedRestored.effectiveTransparency, 0.001f)
        assertTrue(resolvedRestored.illustrationsEnabled)
        assertTrue(resolvedRestored.shadowsEnabled)
    }

    @Test
    fun runtimeBlur_respectsAndroidSdkBoundsAndGraphicsQuality() {
        val settings = AppSettings(
            liteMode = false,
            glassEffectsEnabled = true,
            blurIntensity = 1.0f,
            graphicsQuality = GraphicsQuality.HIGH
        )
        val preAndroid12 = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 30)
        assertFalse(preAndroid12.supportsRuntimeBlur)
        assertFalse(preAndroid12.blurEnabled)
        assertEquals(0f, preAndroid12.effectiveBlurDp, 0.001f)

        val android14High = resolveAppearance(settings = settings, systemIsDark = true, sdkInt = 34)
        val android14Battery = resolveAppearance(
            settings = settings.copy(graphicsQuality = GraphicsQuality.REDUCED),
            systemIsDark = true,
            sdkInt = 34
        )
        assertTrue(android14High.supportsRuntimeBlur)
        assertTrue(android14High.blurEnabled)
        assertTrue(android14High.effectiveBlurDp > android14Battery.effectiveBlurDp)
    }

    @Test
    fun bubbleGlassIntensity_supportsFullZeroToHundredRange() {
        val stops = listOf(0f, 0.25f, 0.50f, 0.75f, 1.0f)
        for (stop in stops) {
            val resolved = resolveAppearance(
                settings = AppSettings(
                    liteMode = false,
                    glassEffectsEnabled = true,
                    glassIntensity = stop
                ),
                systemIsDark = true,
                sdkInt = 34
            )
            assertTrue(resolved.glassEnabled)
            assertEquals(stop, resolved.effectiveGlassIntensity, 0.001f)
        }
        val liteZeroed = resolveAppearance(
            settings = AppSettings(liteMode = true, glassEffectsEnabled = true, glassIntensity = 1.0f),
            systemIsDark = true,
            sdkInt = 34
        )
        assertEquals(0f, liteZeroed.effectiveGlassIntensity, 0.001f)
    }

    @Test
    fun unifiedDarkModeAndResetAppearance_preserveNonVisualUserData() {
        val user = AppSettings(
            userName = "Aarav",
            disciplineModeEnabled = true,
            defaultPomodoroWorkMin = 45,
            notificationsEnabled = false,
            appEdition = AppEdition.VERTEX,
            liteMode = true,
            blurIntensity = 0.25f,
            surfaceTransparency = 0.55f,
            accentPalette = AccentPalette.EMERALD
        )

        val toggledLight = user.withUnifiedDarkMode(false)
        assertEquals(BaseAppearance.WHITE, toggledLight.baseAppearance)
        assertFalse(toggledLight.vertexDarkMode)
        assertFalse(toggledLight.neonDarkMode)
        assertFalse(toggledLight.luminaDarkMode)
        assertEquals("Aarav", toggledLight.userName)
        assertTrue(toggledLight.disciplineModeEnabled)

        val systemMode = toggledLight.withBaseAppearanceMode(BaseAppearance.SYSTEM)
        assertEquals(BaseAppearance.SYSTEM, systemMode.baseAppearance)

        val reset = user.withResetAppearance()
        assertEquals(AppEdition.CLASSIC, reset.appEdition)
        assertEquals(BaseAppearance.AMOLED, reset.baseAppearance)
        assertEquals(AccentPalette.CRIMSON, reset.accentPalette)
        assertFalse(reset.liteMode)
        assertEquals(1.0f, reset.blurIntensity, 0.001f)
        assertEquals(0.85f, reset.surfaceTransparency, 0.001f)
        assertEquals("Aarav", reset.userName)
        assertTrue(reset.disciplineModeEnabled)
        assertEquals(45, reset.defaultPomodoroWorkMin)
        assertFalse(reset.notificationsEnabled)
    }

    @Test
    fun allEditions_lightAndDarkPalettesProduceValidContrastAndOpaqueLiteSurfaces() {
        for (edition in AppEdition.entries) {
            for (dark in listOf(false, true)) {
                val settings = AppSettings(
                    appEdition = edition,
                    baseAppearance = if (dark) BaseAppearance.AMOLED else BaseAppearance.WHITE,
                    liteMode = true
                )
                val resolved = resolveAppearance(settings = settings, systemIsDark = dark, sdkInt = 34)
                val raw = when (edition) {
                    AppEdition.CLASSIC -> buildExecutingColors(
                        baseAppearance = settings.baseAppearance,
                        accentPalette = settings.accentPalette,
                        systemIsDark = dark,
                        accentIntensity = settings.accentIntensity
                    )
                    AppEdition.VERTEX -> buildVertexExecutingColors(dark)
                    AppEdition.NEON -> buildNeonExecutingColors(dark)
                    AppEdition.LUMINA -> buildLuminaExecutingColors(dark)
                    AppEdition.MOCHI -> buildMochiExecutingColors(dark)
                    AppEdition.AURA -> buildAuraExecutingColors(dark)
                    AppEdition.VANGUARD -> buildVanguardExecutingColors(dark)
                    AppEdition.IRON_REALM -> buildIronRealmExecutingColors(dark)
                }
                val finalColors = applyResolvedAppearanceToColors(raw, resolved)
                assertEquals(dark, finalColors.isDark)
                assertEquals(1f, finalColors.surface.alpha, 0.001f)
                assertEquals(1f, finalColors.surfaceElevated.alpha, 0.001f)
                assertNotEquals(finalColors.background, finalColors.textPrimary)
            }
        }
    }

    @Test
    fun glassMode_keepsSemanticSurfacesOpaqueWhileScalingGlassAlphaAndBlurLevels() {
        val blurStops = listOf(0f, 0.25f, 0.50f, 0.75f, 1.0f)
        val effectiveBlurs = blurStops.map { blur ->
            val settings = AppSettings(
                appEdition = AppEdition.LUMINA,
                baseAppearance = BaseAppearance.WHITE,
                liteMode = false,
                glassEffectsEnabled = true,
                blurIntensity = blur,
                surfaceTransparency = 0.55f,
                graphicsQuality = GraphicsQuality.HIGH
            )
            val resolved = resolveAppearance(settings = settings, systemIsDark = false, sdkInt = 34)
            assertTrue(resolved.glassEnabled)
            val colors = applyResolvedAppearanceToColors(buildLuminaExecutingColors(false), resolved)
            // Semantic surfaces stay opaque so AlertDialog / ModalBottomSheet never bleed elevation shadow
            assertEquals(1f, colors.surface.alpha, 0.001f)
            assertEquals(1f, colors.surfaceElevated.alpha, 0.001f)
            assertEquals(0.55f, colors.glassFill.alpha, 0.001f)
            resolved.effectiveBlurDp
        }
        assertEquals(0f, effectiveBlurs[0], 0.001f)
        for (i in 1 until effectiveBlurs.size) {
            assertTrue("Blur stop $i should exceed stop ${i - 1}", effectiveBlurs[i] > effectiveBlurs[i - 1])
        }
    }

    @Test
    fun editionNavbarLayout_applies60pxEquivalentUpwardShiftWithoutStacking() {
        val density = 2.75f // 1080x2400 reference device (~60px = 22.dp, replacing 11.dp)
        val navInsetPx = 66
        val baseMarginPx = kotlin.math.round(EditionNavbarLayout.BaseBottomMarginDp.value * density).toInt()
        val raisedMarginPx = EditionNavbarLayout.pillBottomMarginPx(navInsetPx, density)
        val shiftPx = raisedMarginPx - (navInsetPx + baseMarginPx)
        assertEquals(22.dp, EditionNavbarLayout.UpwardShiftDp)
        assertEquals(32.dp, EditionNavbarLayout.PillBottomMarginDp)
        assertTrue("Expected ~60px upward shift, got $shiftPx", shiftPx in 58..63)

        val navInsetDp = (navInsetPx / density).dp
        val clearanceNoFab = EditionNavbarLayout.bottomClearanceDp(
            navBarBottomInsetDp = navInsetDp,
            showNavLabels = true,
            pillVisible = true,
            showNavBar = true,
            hasFab = false
        )
        val clearanceWithFab = EditionNavbarLayout.bottomClearanceDp(
            navBarBottomInsetDp = navInsetDp,
            showNavLabels = true,
            pillVisible = true,
            showNavBar = true,
            hasFab = true
        )
        assertTrue(clearanceNoFab > navInsetDp + EditionNavbarLayout.PillBottomMarginDp + 64.dp)
        assertTrue(clearanceWithFab > clearanceNoFab)

        val fabMarginPx = EditionNavbarLayout.fabBottomMarginPx(
            navBarBottomInsetPx = navInsetPx,
            showNavLabels = true,
            pillVisible = true,
            density = density
        )
        assertTrue(fabMarginPx > raisedMarginPx + kotlin.math.round(64f * density).toInt())

        val hideOffset = EditionNavbarLayout.hideOffsetPx(
            navBarBottomInsetPx = navInsetPx,
            showNavLabels = true,
            density = density
        )
        assertTrue(hideOffset > raisedMarginPx + 64f * density)
    }

    @Test
    fun neonOverdrive_tokensTabsAndLiteMode_stayConsistent() {
        assertEquals(8, AppEdition.entries.size)
        assertEquals(listOf("Home", "Habits", "Plan", "Status", "Profile"), NeonTab.entries.map { it.label })

        val darkNeon = neonColorsFor(isDark = true)
        val lightNeon = neonColorsFor(isDark = false)
        assertTrue(darkNeon.isDark)
        assertFalse(lightNeon.isDark)
        assertNotEquals(darkNeon.canvasBg, darkNeon.inkPrimary)
        assertNotEquals(lightNeon.canvasBg, lightNeon.inkPrimary)
        assertNotEquals(darkNeon.cyan, darkNeon.magenta)

        val liteNeonResolved = resolveAppearance(
            settings = AppSettings(
                appEdition = AppEdition.NEON,
                baseAppearance = BaseAppearance.AMOLED,
                liteMode = true
            ),
            systemIsDark = true,
            sdkInt = 34
        )
        assertFalse(liteNeonResolved.blurEnabled)
        assertFalse(liteNeonResolved.glowEnabled)
        assertFalse(liteNeonResolved.illustrationsEnabled)
        assertEquals(1.0f, liteNeonResolved.effectiveTransparency, 0.001f)
    }

    @Test
    fun autoHideNavOnScroll_defaultsToFalseAndResetsToFalse() {
        assertFalse(AppSettings().autoHideNavOnScroll)
        val enabled = AppSettings(autoHideNavOnScroll = true)
        assertFalse(enabled.withResetAppearance().autoHideNavOnScroll)
    }

    @Test
    fun accentPalette_appliesOnlyToBaseClassicAndPreservesSpecialEditionColors() {
        val crimsonBase = applyResolvedAppearanceToColors(
            buildExecutingColors(BaseAppearance.AMOLED, AccentPalette.CRIMSON, true, 1.0f),
            resolveAppearance(AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.AMOLED, accentPalette = AccentPalette.CRIMSON), true)
        )
        val goldenBase = applyResolvedAppearanceToColors(
            buildExecutingColors(BaseAppearance.AMOLED, AccentPalette.GOLDEN, true, 1.0f),
            resolveAppearance(AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.AMOLED, accentPalette = AccentPalette.GOLDEN), true)
        )
        assertNotEquals(crimsonBase.accent, goldenBase.accent)

        val specialEditions = listOf(
            AppEdition.VERTEX,
            AppEdition.NEON,
            AppEdition.LUMINA,
            AppEdition.MOCHI,
            AppEdition.AURA,
            AppEdition.VANGUARD,
            AppEdition.IRON_REALM
        )
        for (edition in specialEditions) {
            val baseBuilder = when (edition) {
                AppEdition.VERTEX -> buildVertexExecutingColors(true)
                AppEdition.NEON -> buildNeonExecutingColors(true)
                AppEdition.LUMINA -> buildLuminaExecutingColors(true)
                AppEdition.MOCHI -> buildMochiExecutingColors(true)
                AppEdition.AURA -> buildAuraExecutingColors(true)
                AppEdition.VANGUARD -> buildVanguardExecutingColors(true)
                AppEdition.IRON_REALM -> buildIronRealmExecutingColors(true)
                AppEdition.CLASSIC -> error("Unreachable")
            }
            val withCrimson = applyResolvedAppearanceToColors(
                baseBuilder,
                resolveAppearance(AppSettings(appEdition = edition, baseAppearance = BaseAppearance.AMOLED, accentPalette = AccentPalette.CRIMSON), true)
            )
            val withGolden = applyResolvedAppearanceToColors(
                baseBuilder,
                resolveAppearance(AppSettings(appEdition = edition, baseAppearance = BaseAppearance.AMOLED, accentPalette = AccentPalette.GOLDEN), true)
            )
            assertEquals("Accent must stay native for $edition", baseBuilder.accent, withCrimson.accent)
            assertEquals("Accent must not vary with AccentPalette for $edition", withCrimson.accent, withGolden.accent)
        }
    }

    @Test
    fun seventhDayFireMilestonePolicy_triggersOnEveryMultipleOfSeven() {
        for (day in listOf(7, 14, 21, 28, 35, 70)) {
            assertTrue("Day $day should be a 7th-day milestone", StreakMilestonePolicy.isSeventhDayMilestone(day))
        }
        for (day in listOf(0, 1, 2, 6, 8, 13, 15, 20, 22)) {
            assertFalse("Day $day should NOT be a 7th-day milestone", StreakMilestonePolicy.isSeventhDayMilestone(day))
        }

        assertEquals(
            14,
            StreakMilestonePolicy.highestNewlyReachedSeventhDayMilestone(
                onboardingCompleted = true,
                previousStreaks = mapOf(1L to 6, 2L to 13),
                currentStreaks = mapOf(1L to 7, 2L to 14)
            )
        )
        assertEquals(
            null,
            StreakMilestonePolicy.highestNewlyReachedSeventhDayMilestone(
                onboardingCompleted = true,
                previousStreaks = mapOf(1L to 7),
                currentStreaks = mapOf(1L to 7)
            )
        )
        assertEquals(
            null,
            StreakMilestonePolicy.highestNewlyReachedSeventhDayMilestone(
                onboardingCompleted = true,
                previousStreaks = mapOf(1L to 7),
                currentStreaks = mapOf(1L to 8)
            )
        )
    }
}
