package `in`.evorez.executing.ui.screens.focus

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.ClassicSegmentedControl
import `in`.evorez.executing.ui.screens.aura.AuraLiquidGlassSegmented
import `in`.evorez.executing.ui.screens.neon.NeonSegmentedControl
import `in`.evorez.executing.ui.screens.vertex.VertexSegmentedControl
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * True when the active edition is one of the four Phase 03 redesign targets.
 *
 * The Focus screen is shared by every edition. The frozen editions keep rendering their original
 * pill chips exactly as before, so the redesigned controls are only ever mounted for an eligible
 * edition. Naming the four eligible editions (rather than excluding the frozen ones) keeps the
 * frozen path untouched by construction.
 */
@Composable
fun focusUsesEditionSegmented(): Boolean {
    return when (ExecutingTheme.settings.appEdition) {
        AppEdition.CLASSIC, AppEdition.VERTEX, AppEdition.NEON, AppEdition.AURA -> true
        else -> false
    }
}

/**
 * Picks the segmented control an eligible edition should use for the Focus screen's selectors —
 * the sliding Classic indicator, Vertex's accent rail, Neon's expanding capsules or Aura's Liquid
 * Glass bubble. Only called when [focusUsesEditionSegmented] is true.
 */
@Composable
fun FocusEditionSegmented(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    when (ExecutingTheme.settings.appEdition) {
        AppEdition.CLASSIC -> ClassicSegmentedControl(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = modifier
        )
        AppEdition.VERTEX -> VertexSegmentedControl(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = modifier
        )
        AppEdition.NEON -> NeonSegmentedControl(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = modifier
        )
        AppEdition.AURA -> AuraLiquidGlassSegmented(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = { idx -> if (enabled) onSelect(idx) },
            modifier = modifier,
            enabled = enabled
        )
        else -> ClassicSegmentedControl(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = modifier
        )
    }
}
