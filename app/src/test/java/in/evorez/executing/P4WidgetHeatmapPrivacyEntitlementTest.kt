package `in`.evorez.executing

import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy
import `in`.evorez.executing.widget.DisciplineHeatmapGrid
import `in`.evorez.executing.widget.LauncherHeatmapPalette
import `in`.evorez.executing.widget.LauncherHeatmapRange
import `in`.evorez.executing.widget.LauncherWidgetConfig
import `in`.evorez.executing.widget.LauncherWidgetPrivacyPolicy
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/**
 * P4 — widget overhaul coverage for the three areas the release gate must prove:
 *  1. privacy masking (App Lock / signed-out) never leaks habit or task text,
 *  2. the Discipline Heatmap (#30) calendar grid and its 12/26/52-week windows,
 *  3. Free vs Pro widget entitlement with a graceful downgrade path.
 */
class P4WidgetHeatmapPrivacyEntitlementTest {

    // The resolver derives canCustomizeWidgets from EntitlementFeatureConfig.PRODUCTION_ENFORCED
    // (enforceWidgetCustomizationLock = true), so a Free workspace gets exactly this state.
    private val freeState = EntitlementState(
        effectiveTier = AccessTier.FREE,
        canCustomizeWidgets = false
    )
    private val proState = EntitlementState(
        effectiveTier = AccessTier.FULL_PREMIUM,
        canCustomizeWidgets = true
    )

    // ---------------------------------------------------------------- privacy

    @Test
    fun `app lock always hides widget details`() {
        val config = LauncherWidgetConfig(
            kind = UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
            hideSensitiveOverride = false
        )
        val locked = AppSettings(appLockEnabled = true, hideSensitiveWidgets = false)

        // App Lock wins over the weaker global/per-widget overrides: nothing private may render.
        assertThat(LauncherWidgetPrivacyPolicy.resolveHideDetails(config, locked)).isTrue()
        assertThat(LauncherWidgetPrivacyPolicy.resolveJournalHideDetails(config, locked)).isTrue()
    }

    @Test
    fun `signed out style masking follows the user preference when app lock is off`() {
        val config = LauncherWidgetConfig(kind = UniversalWidgetKind.AURA_TOP_PRIORITIES)
        val openSettings = AppSettings(appLockEnabled = false, hideSensitiveWidgets = false)
        val maskedSettings = AppSettings(appLockEnabled = false, hideSensitiveWidgets = true)

        assertThat(LauncherWidgetPrivacyPolicy.resolveHideDetails(config, openSettings)).isFalse()
        assertThat(LauncherWidgetPrivacyPolicy.resolveHideDetails(config, maskedSettings)).isTrue()
        assertThat(
            LauncherWidgetPrivacyPolicy.resolveHideDetails(
                config.copy(hideSensitiveOverride = true),
                openSettings
            )
        ).isTrue()
        assertThat(
            LauncherWidgetPrivacyPolicy.resolveHideDetails(
                config.copy(hideSensitiveOverride = false),
                maskedSettings
            )
        ).isFalse()
    }

    // ---------------------------------------------------------------- heatmap

    @Test
    fun `heatmap grid is seven weekday rows ending with the current week`() {
        val today = LocalDate.of(2026, 12, 24) // Thursday
        val dates = DisciplineHeatmapGrid.datesFor(today, weeks = 12)

        assertThat(dates).hasSize(12 * 7)
        // Column-major: every column starts on a Monday and runs Mon -> Sun.
        dates.chunked(7).forEach { week ->
            assertThat(week.first().dayOfWeek.value).isEqualTo(1)
            assertThat(week.last().dayOfWeek.value).isEqualTo(7)
            assertThat(week).isInOrder()
        }
        // The last column is the current week and contains today at its weekday row.
        val lastColumn = dates.chunked(7).last()
        assertThat(lastColumn).contains(today)
        assertThat(dates.indexOf(today) % 7).isEqualTo(DisciplineHeatmapGrid.rowIndexFor(today))
        assertThat(DisciplineHeatmapGrid.rowIndexFor(today)).isEqualTo(3)
        // Days after today exist only inside the final column (GitHub "future" cells).
        assertThat(dates.count { it.isAfter(today) }).isEqualTo(7 - 1 - DisciplineHeatmapGrid.rowIndexFor(today))
    }

    @Test
    fun `heatmap supports twelve twenty-six and fifty-two week windows`() {
        val today = LocalDate.of(2026, 12, 24)

        listOf(12, 26, 52).forEach { weeks ->
            val dates = DisciplineHeatmapGrid.datesFor(today, weeks)
            assertThat(dates).hasSize(weeks * 7)
            assertThat(dates.last()).isEqualTo(today.plusDays((6 - DisciplineHeatmapGrid.rowIndexFor(today)).toLong()))
            assertThat(dates.first().dayOfWeek.value).isEqualTo(1)
            // Contiguous calendar days: no gaps, no duplicates.
            dates.zipWithNext().forEach { (a, b) -> assertThat(b).isEqualTo(a.plusDays(1)) }
        }
    }

    @Test
    fun `heatmap range resolves from config or adapts to widget width`() {
        assertThat(LauncherHeatmapRange.normalizeWeeks(0)).isEqualTo(0)
        assertThat(LauncherHeatmapRange.normalizeWeeks(1)).isEqualTo(12)
        assertThat(LauncherHeatmapRange.normalizeWeeks(20)).isEqualTo(26)
        assertThat(LauncherHeatmapRange.normalizeWeeks(40)).isEqualTo(52)

        // Auto (0) follows the available width so compact widgets stay readable.
        assertThat(LauncherHeatmapRange.resolveWeeks(0, 320)).isEqualTo(26)
        assertThat(LauncherHeatmapRange.resolveWeeks(0, 240)).isEqualTo(12)
        assertThat(LauncherHeatmapRange.resolveWeeks(0, 140)).isEqualTo(8)

        // Explicit configuration always wins.
        assertThat(LauncherHeatmapRange.resolveWeeks(26, 140)).isEqualTo(26)
        assertThat(LauncherHeatmapRange.resolveWeeks(52, 320)).isEqualTo(52)
    }

    @Test
    fun `heatmap config normalizes palette and range`() {
        val config = LauncherWidgetConfig(
            kind = UniversalWidgetKind.DISCIPLINE_HEATMAP,
            heatmapRangeWeeks = 40,
            heatmapPaletteKey = "not-a-palette"
        ).normalized()

        assertThat(config.heatmapRangeWeeks).isEqualTo(52)
        assertThat(config.heatmapPaletteKey).isEqualTo(LauncherHeatmapPalette.ACCENT.key)
        assertThat(LauncherHeatmapPalette.fromKey("green")).isEqualTo(LauncherHeatmapPalette.GREEN)
        assertThat(LauncherHeatmapPalette.fromKey("MONO")).isEqualTo(LauncherHeatmapPalette.MONO)
        assertThat(config.heatmapHabitId).isNull()
    }

    // -------------------------------------------------------------- entitlement

    @Test
    fun `free tier keeps widgets but loses customization`() {
        // Production enforcement is ON: the widget customization lock is part of the real config.
        assertThat(EntitlementManager.FEATURE_CONFIG.enforceWidgetCustomizationLock).isTrue()
        val settings = AppSettings(widgetCustomizationEnabled = true)

        // Free: read-only widgets still render, edit mode is unavailable, nothing throws.
        assertThat(WidgetCustomizationPolicy.isCustomizationEnabled(settings, freeState)).isFalse()
        assertThat(WidgetCustomizationPolicy.canEnterEditMode(settings, freeState)).isFalse()
        assertThat(WidgetCustomizationPolicy.shouldShowEmptySlotTarget(settings, true, freeState)).isFalse()

        // Pro: full customization.
        assertThat(WidgetCustomizationPolicy.isCustomizationEnabled(settings, proState)).isTrue()
        assertThat(WidgetCustomizationPolicy.canEnterEditMode(settings, proState)).isTrue()

        // A user who turns customization off keeps it off even on Pro.
        assertThat(
            WidgetCustomizationPolicy.canEnterEditMode(
                settings.copy(widgetCustomizationEnabled = false),
                proState
            )
        ).isFalse()
    }
}
