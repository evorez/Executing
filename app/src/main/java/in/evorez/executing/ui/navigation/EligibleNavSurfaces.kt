package `in`.evorez.executing.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * The four eligible editions' surface treatments for [FloatingGlassNavBar].
 *
 * Every one of them mounts the same engine with the same geometry, the same spring, the same drag
 * and the same accessibility behaviour. What changes is only what an edition is allowed to
 * change — its accent, its ink, its tint and (where the edition's own voice calls for it) the
 * label's casing and tracking. That is the edition identity this feature has to preserve: the
 * reference's *motion and geometry* are shared, the *voice* stays the edition's.
 *
 * Nothing here mentions the two protected editions and nothing here is reachable from them —
 * their own files call the untouched shared engine directly, so they cannot be affected by any
 * line in this file.
 */
@Composable
fun EditionFloatingNavBar(
    items: List<EditionNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabDescriptions: List<String> = emptyList(),
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val edition = ExecutingTheme.settings.appEdition
    val surface = editionNavSurface(edition)
    FloatingGlassNavBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelectIndex = onSelectIndex,
        surface = surface,
        modifier = modifier,
        tabDescriptions = tabDescriptions,
        onInteractionChanged = onInteractionChanged
    )
}

/**
 * Resolves an eligible edition's surface. Unknown editions fall back to the Base Appearance
 * surface — a neutral bar, never a redesign of anyone else's.
 */
@Composable
fun editionNavSurface(edition: AppEdition): FloatingNavSurface {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    return when (edition) {
        AppEdition.VERTEX -> FloatingNavSurface(
            glassTint = colors.surfaceElevated.copy(alpha = if (isDark) 0.54f else 0.62f),
            lensFill = colors.accent.copy(alpha = 0.20f),
            lensHighlight = colors.accent.copy(alpha = 0.30f),
            lensRim = colors.accent.copy(alpha = 0.50f),
            lensGlow = colors.accent.copy(alpha = 0.18f),
            activeInk = colors.accent,
            inactiveInk = colors.textSecondary,
            flatFill = colors.accent.copy(alpha = 0.12f),
            flatRing = colors.accent.copy(alpha = 0.68f),
            barHeight = 64.dp,
            selectedWeight = 1.0f,
            uppercaseSelectedLabel = true,
            labelTracking = 1.3f
        )

        AppEdition.NEON -> FloatingNavSurface(
            glassTint = colors.surfaceElevated.copy(alpha = if (isDark) 0.58f else 0.66f),
            lensFill = colors.accent.copy(alpha = 0.18f),
            lensHighlight = colors.accent.copy(alpha = 0.26f),
            lensRim = colors.accent.copy(alpha = 0.62f),
            lensGlow = colors.accent.copy(alpha = 0.22f),
            activeInk = colors.accent,
            inactiveInk = colors.textSecondary,
            flatFill = colors.accent.copy(alpha = 0.14f),
            flatRing = colors.accent.copy(alpha = 0.72f),
            barHeight = 62.dp,
            selectedWeight = 1.55f,
            uppercaseSelectedLabel = false,
            labelTracking = 0.1f
        )

        AppEdition.AURA -> FloatingNavSurface(
            glassTint = colors.surfaceElevated.copy(alpha = if (isDark) 0.46f else 0.54f),
            lensFill = colors.accent.copy(alpha = 0.22f),
            lensHighlight = colors.accent.copy(alpha = 0.34f),
            lensRim = colors.accent.copy(alpha = 0.46f),
            lensGlow = colors.accent.copy(alpha = 0.16f),
            activeInk = colors.accent,
            inactiveInk = colors.textSecondary,
            flatFill = colors.accent.copy(alpha = 0.13f),
            flatRing = colors.accent.copy(alpha = 0.64f),
            barHeight = 64.dp,
            selectedWeight = 1.0f,
            uppercaseSelectedLabel = true,
            labelTracking = 1.6f
        )

        // CLASSIC carries BitChord's own liquid glass navbar: a neutral tint (50% light /
        // 40% dark, no edition accent), a lens that lifts and lands, 65% resting ink and a
        // 62dp capsule. The tint is the same white/black pair BitChord's glass uses, mixed over
        // the edition's elevated surface so it stays legible on every background.
        AppEdition.CLASSIC -> FloatingNavSurface(
            // BitChord's glass: neutral tint, 50% light / 40% dark.
            glassTint = if (isDark) Color.Black.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.50f),
            // Flat fill at rest, exactly BitChord's glassIndicatorColor (white .50 light / .14
            // dark); no rim and no glow until the pill lifts.
            lensFill = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.50f),
            lensHighlight = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.50f),
            lensRim = Color.Transparent,
            lensGlow = Color.Transparent,
            activeInk = if (isDark) Color.White else Color.Black,
            inactiveInk = if (isDark) Color.White else Color.Black,
            flatFill = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.50f),
            flatRing = if (isDark) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.20f),
            barHeight = 62.dp,
            selectedWeight = 1.0f,
            uppercaseSelectedLabel = false,
            labelTracking = 0.5f,
            lensLifts = true,
            lensLiftDp = 9.dp,
            lensLiftShadow = Color.Black.copy(alpha = if (isDark) 0.45f else 0.30f),
            lensLiftRim = Color.White.copy(alpha = if (isDark) 0.40f else 0.55f),
            inactiveInkAlpha = 0.65f
        )

        // Base Appearance and any non-redesign edition: the neutral, flat-leaning surface.
        else -> FloatingNavSurface(
            glassTint = colors.surfaceElevated.copy(alpha = if (isDark) 0.62f else 0.70f),
            lensFill = colors.accent.copy(alpha = 0.16f),
            lensHighlight = colors.accent.copy(alpha = 0.22f),
            lensRim = colors.accent.copy(alpha = 0.44f),
            lensGlow = colors.accent.copy(alpha = 0.14f),
            activeInk = colors.accent,
            inactiveInk = colors.textSecondary,
            flatFill = colors.accent.copy(alpha = 0.11f),
            flatRing = colors.accent.copy(alpha = 0.60f),
            barHeight = 64.dp,
            selectedWeight = 1.0f,
            uppercaseSelectedLabel = false,
            labelTracking = 0.1f
        )
    }
}
