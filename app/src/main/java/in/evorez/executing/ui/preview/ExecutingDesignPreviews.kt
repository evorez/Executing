package `in`.evorez.executing.ui.preview

import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingSecondaryButton
import `in`.evorez.executing.ui.navigation.AuraLiquidGlassNavBar
import `in`.evorez.executing.ui.navigation.EditionNavItem
import `in`.evorez.executing.ui.screens.aura.AuraTab
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.theme.ExecutingTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Design-system previews: one kitchen-sink composition rendered through the real
 * [ExecutingTheme] for every edition, so a layout or token change can be checked in
 * Android Studio instead of a full build + install.
 *
 * Tooling only — nothing here is referenced by the shipped app. See CLAUDE.md
 * ("Quality bar": every new screen ships a @Preview).
 */
@Composable
private fun PreviewKit(label: String) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Text(stringResource(R.string.ui_body_copy_at_the_default_density_primary_secondary_and_te),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        ExecutingCard {
            Text(stringResource(R.string.ui_default_surface_card), color = colors.textPrimary)
        }
        ExecutingCard(elevated = true) {
            Text(stringResource(R.string.ui_elevated_card), color = colors.textPrimary)
        }
        ExecutingCard(accentBorder = true) {
            Text(stringResource(R.string.ui_accent_bordered_card), color = colors.textPrimary)
        }
        ExecutingSecondaryButton(label = "Secondary action", onClick = {})
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(colors.accent, colors.success, colors.warning, colors.danger).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(swatch)
                )
            }
        }
    }
}

@Composable
private fun PreviewInTheme(settings: AppSettings, label: String) {
    ExecutingTheme(settings = settings) {
        PreviewKit(label)
    }
}

// ---------------------------------------------------------------- editions, light

@Preview(name = "Classic · Light", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewClassicLight() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.WHITE),
    "Classic · Light"
)

@Preview(name = "Classic · AMOLED", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewClassicAmoled() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.AMOLED),
    "Classic · AMOLED"
)

@Preview(name = "Vertex · Light", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewVertexLight() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.VERTEX, vertexDarkMode = false),
    "Vertex · Light"
)

@Preview(name = "Neon · Light", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewNeonLight() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.NEON, neonDarkMode = false),
    "Neon · Light"
)

@Preview(name = "Lumina · Light", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewLuminaLight() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.LUMINA, luminaDarkMode = false),
    "Lumina · Light"
)

@Preview(name = "Mochi · Light", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewMochiLight() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.MOCHI, mochiDarkMode = false),
    "Mochi · Light"
)

@Preview(name = "Aura · Frost", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewAura() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.AURA),
    "Aura · Frost"
)

// ---------------------------------------------------------------- editions, dark

@Preview(name = "Vertex · Dark", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewVertexDark() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.VERTEX, vertexDarkMode = true),
    "Vertex · Dark"
)

@Preview(name = "Neon · Dark", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewNeonDark() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.NEON, neonDarkMode = true),
    "Neon · Dark"
)

@Preview(name = "Lumina · Dark", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewLuminaDark() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.LUMINA, luminaDarkMode = true),
    "Lumina · Dark"
)

@Preview(name = "Mochi · Dark", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewMochiDark() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.MOCHI, mochiDarkMode = true),
    "Mochi · Dark"
)

// ---------------------------------------------------------------- stress cases

/** Large accessibility font scale: catches clipped labels and fixed-height rows. */
@Preview(name = "Classic · fontScale 1.3", showBackground = true, widthDp = 360, heightDp = 900, fontScale = 1.3f)
@Composable
private fun PreviewLargeFont() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.CLASSIC, baseAppearance = BaseAppearance.WHITE),
    "Classic · 130% text"
)

/** Narrow device: the smallest width the app ships against. */
@Preview(name = "Neon · 320dp", showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun PreviewNarrow() = PreviewInTheme(
    AppSettings(appEdition = AppEdition.NEON, neonDarkMode = true),
    "Neon · narrow"
)

/** Right-to-left: mirroring bugs in the card paddings and the swatch row. */
@Preview(name = "Vertex · RTL", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviewRtl() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PreviewInTheme(
            AppSettings(appEdition = AppEdition.VERTEX, vertexDarkMode = true),
            "Vertex · RTL"
        )
    }
}

/**
 * Aura's own Liquid Glass navigation capsule, light and dark, with the glass path on.
 * Tooling only — the bar is an internal Aura surface, so these previews are the only place it is
 * rendered outside a device.
 */
@Preview(name = "Aura nav · Light", showBackground = true, widthDp = 360, heightDp = 140)
@Composable
private fun PreviewAuraNavLight() {
    ExecutingTheme(settings = AppSettings(appEdition = AppEdition.AURA, baseAppearance = BaseAppearance.WHITE)) {
        val palette = buildAuraPalette(isDark = false)
        CompositionLocalProvider(LocalAuraColors provides palette) {
            AuraNavPreviewFrame()
        }
    }
}

@Preview(name = "Aura nav · Dark", showBackground = true, widthDp = 360, heightDp = 140)
@Composable
private fun PreviewAuraNavDark() {
    ExecutingTheme(settings = AppSettings(appEdition = AppEdition.AURA, baseAppearance = BaseAppearance.AMOLED)) {
        val palette = buildAuraPalette(isDark = true)
        CompositionLocalProvider(LocalAuraColors provides palette) {
            AuraNavPreviewFrame()
        }
    }
}

@Composable
private fun AuraNavPreviewFrame() {
    val palette = LocalAuraColors.current
    val tabs = AuraTab.entries
    val items = remember {
        tabs.map { EditionNavItem(it.label, it.icon, it.icon) }
    }
    val descriptions = listOf(
        stringResource(R.string.a11y_aura_tab_today),
        stringResource(R.string.a11y_aura_tab_habits),
        stringResource(R.string.a11y_aura_tab_planner),
        stringResource(R.string.a11y_aura_tab_insights)
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgTop)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        AuraLiquidGlassNavBar(
            items = items,
            selectedIndex = 0,
            onSelectIndex = {},
            activeContentColor = palette.accent,
            inactiveContentColor = palette.inkSecondary,
            tabDescriptions = descriptions,
            modifier = Modifier
                .width(320.dp)
                .height(64.dp),
            hostedInExternalPill = false
        )
    }
}