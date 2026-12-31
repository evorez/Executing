package `in`.evorez.executing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.AppEdition

/**
 * Phase 01 — the rebuilt design language, expressed as tokens.
 *
 * One role per decision, four genuinely different answers. Every edition's homepage is assembled
 * from the tokens below instead of scattering `12.dp` and `0xFF…` through a screen file, so a
 * redesign is a change of token, not a hunt through layouts.
 *
 * The four directions, stated once and then held to:
 *
 *  - CLASSIC — Apple Reminders / Things 3. Generous whitespace, a single calm surface, a circular
 *    completion ring as the one statement. Nothing decorative; the list is the interface.
 *  - VERTEX — Linear-grade instrumentation. Dense tabular figures, hairline rules, a weekly matrix
 *    of habit days you inspect by day. Built for reading numbers fast.
 *  - NEON — AMOLED, with an interactive Time Dial: one large circular gesture surface whose ring is
 *    today and whose spokes are the hours. Everything else recedes behind it.
 *  - AURA — Apple Journal with Weather-like atmosphere. Serif display against sans body, an
 *    editorial agenda, and time-of-day light that changes what the page feels like.
 *
 * The two frozen editions are not represented here: they keep their own appearance untouched.
 */
@Immutable
data class EditionDesignTokens(
    /** Page padding used by the screen scaffold. */
    val pagePadding: Dp,
    /** Gap between stacked blocks. */
    val blockGap: Dp,
    /** Gap between rows inside a block. */
    val rowGap: Dp,
    /** Corner radius for the small repeated unit (row hit area, chip). */
    val cornerSmall: Dp,
    /** Corner radius for the primary grouped surface. */
    val cornerCard: Dp,
    /** Height of a single habit row's touch target. */
    val rowHeight: Dp,
    /** Sheet/dialog corner. */
    val cornerSheet: Dp,
    /** Display type — the single largest statement on the page. */
    val display: TextStyle,
    /** Heading type for block titles. */
    val heading: TextStyle,
    /** Row title type. */
    val title: TextStyle,
    /** Supporting copy under a row title. */
    val body: TextStyle,
    /** Captions, section labels, overlines. */
    val caption: TextStyle,
    /** Numerals in a stat or matrix cell. */
    val numeral: TextStyle,
    /** Corner radius applied to every gradient used in this edition's chrome. */
    val artCorner: Dp,
    /** Whether rows are drawn as individual cards (true) or as hairline-separated list (false). */
    val rowsAsCards: Boolean,
    /** Whether the primary surface gets a visible border. */
    val cardHasBorder: Boolean,
    /** Whether this edition's chrome may use glass/blur when the device allows it. */
    val allowsGlass: Boolean,
    /** Whether this edition animates its backdrop with time of day. */
    val timeAwareBackdrop: Boolean,
    /** Whether this edition uses tabular figures as its default numeral feature. */
    val tabularNumerals: Boolean
)

/**
 * Every token for one edition, resolved once and then provided down the tree.
 *
 * `LocalEditionDesignTokens` is deliberately separate from the colour palettes: colours already
 * have per-edition providers (`LocalVertexColors`, `LocalNeonColors`, `LocalAuraColors`, and the
 * shared `LocalExecutingColors` for CLASSIC). This layer carries the *geometry and type* half of
 * the language so a homepage reads `tokens.rowHeight` rather than guessing.
 */
val LocalEditionDesignTokens = androidx.compose.runtime.staticCompositionLocalOf<EditionDesignTokens> {
    EditionDesignTokensProvider.forEdition(AppEdition.CLASSIC)
}

object EditionDesignTokensProvider {

    fun forEdition(edition: AppEdition): EditionDesignTokens = when (edition) {
        // The frozen editions never read this layer. CLASSIC is only a safe fallback if one is
        // ever asked for, so no frozen palette or geometry is touched from here.
        AppEdition.VERTEX -> VertexDesignTokens
        AppEdition.NEON -> NeonDesignTokens
        AppEdition.AURA -> AuraDesignTokens
        else -> ClassicDesignTokens
    }
}

// ---------------------------------------------------------------------------------------------
// CLASSIC — Apple Reminders + Things 3
// ---------------------------------------------------------------------------------------------

private val ClassicBody = FontFamily.SansSerif

private val ClassicDesignTokens = EditionDesignTokens(
    pagePadding = 20.dp,
    blockGap = 24.dp,
    rowGap = 8.dp,
    cornerSmall = 12.dp,
    cornerCard = 20.dp,
    rowHeight = 56.dp,
    cornerSheet = 20.dp,
    display = TextStyle(
        fontFamily = ClassicBody,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    heading = TextStyle(
        fontFamily = ClassicBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    title = TextStyle(
        fontFamily = ClassicBody,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    body = TextStyle(
        fontFamily = ClassicBody,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    caption = TextStyle(
        fontFamily = ClassicBody,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    numeral = TextStyle(
        fontFamily = ClassicBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    artCorner = 20.dp,
    rowsAsCards = true,
    cardHasBorder = false,
    allowsGlass = false,
    timeAwareBackdrop = false,
    tabularNumerals = false
)

// ---------------------------------------------------------------------------------------------
// VERTEX — Linear-grade instrumentation
// ---------------------------------------------------------------------------------------------

private val VertexBody = FontFamily.SansSerif
private val VertexMono = FontFamily.Monospace

private val VertexDesignTokens = EditionDesignTokens(
    pagePadding = 16.dp,
    blockGap = 14.dp,
    rowGap = 6.dp,
    cornerSmall = 8.dp,
    cornerCard = 14.dp,
    rowHeight = 48.dp,
    cornerSheet = 16.dp,
    display = TextStyle(
        fontFamily = VertexMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    heading = TextStyle(
        fontFamily = VertexBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    title = TextStyle(
        fontFamily = VertexBody,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    body = TextStyle(
        fontFamily = VertexBody,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    caption = TextStyle(
        fontFamily = VertexMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    ),
    numeral = TextStyle(
        fontFamily = VertexMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    artCorner = 14.dp,
    rowsAsCards = false,
    cardHasBorder = true,
    allowsGlass = true,
    timeAwareBackdrop = false,
    tabularNumerals = true
)

// ---------------------------------------------------------------------------------------------
// NEON — AMOLED with an interactive Time Dial
// ---------------------------------------------------------------------------------------------

private val NeonBody = FontFamily.SansSerif

private val NeonDesignTokens = EditionDesignTokens(
    pagePadding = 16.dp,
    blockGap = 18.dp,
    rowGap = 10.dp,
    cornerSmall = 10.dp,
    cornerCard = 22.dp,
    rowHeight = 52.dp,
    cornerSheet = 24.dp,
    display = TextStyle(
        fontFamily = NeonBody,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    heading = TextStyle(
        fontFamily = NeonBody,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 1.2.sp
    ),
    title = TextStyle(
        fontFamily = NeonBody,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),
    body = TextStyle(
        fontFamily = NeonBody,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    caption = TextStyle(
        fontFamily = NeonBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp
    ),
    numeral = TextStyle(
        fontFamily = NeonBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum"
    ),
    artCorner = 22.dp,
    rowsAsCards = true,
    cardHasBorder = true,
    allowsGlass = false,
    timeAwareBackdrop = false,
    tabularNumerals = true
)

// ---------------------------------------------------------------------------------------------
// AURA — Apple Journal with Weather-like atmosphere
// ---------------------------------------------------------------------------------------------

private val AuraDisplay = FontFamily.Serif
private val AuraBody = FontFamily.SansSerif

private val AuraDesignTokens = EditionDesignTokens(
    pagePadding = 22.dp,
    blockGap = 26.dp,
    rowGap = 10.dp,
    cornerSmall = 14.dp,
    cornerCard = 22.dp,
    rowHeight = 54.dp,
    cornerSheet = 24.dp,
    display = TextStyle(
        fontFamily = AuraDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp
    ),
    heading = TextStyle(
        fontFamily = AuraDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    title = TextStyle(
        fontFamily = AuraBody,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    body = TextStyle(
        fontFamily = AuraBody,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    caption = TextStyle(
        fontFamily = AuraBody,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.4.sp
    ),
    numeral = TextStyle(
        fontFamily = AuraDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp
    ),
    artCorner = 22.dp,
    rowsAsCards = false,
    cardHasBorder = false,
    allowsGlass = true,
    timeAwareBackdrop = true,
    tabularNumerals = false
)

/**
 * Phase 01 — the four accents the rebuilt homes may use for semantic state.
 *
 * These live beside the tokens instead of inside a screen so a state is never coloured by
 * accident, and so the contrast audit has one place to check. Values are chosen for their
 * edition's canvas: CLASSIC on white/AMOLED, VERTEX on emerald glass, NEON on pure black,
 * AURA on alabaster/violet night.
 */
@Immutable
data class EditionStateTints(
    val done: Color,
    val pending: Color,
    val skipped: Color,
    val missed: Color
)

object EditionStateTintProvider {
    fun forEdition(edition: AppEdition, isDark: Boolean): EditionStateTints = when (edition) {
        AppEdition.VERTEX -> if (isDark) EditionStateTints(
            done = Color(0xFF7CFF1B),
            pending = Color(0xFF8FA39A),
            skipped = Color(0xFFB7A26B),
            missed = Color(0xFFFF9F43)
        ) else EditionStateTints(
            done = Color(0xFF15803D),
            pending = Color(0xFF64748B),
            skipped = Color(0xFF9A7B1F),
            missed = Color(0xFFB45309)
        )
        AppEdition.NEON -> if (isDark) EditionStateTints(
            done = Color(0xFF00F0FF),
            pending = Color(0xFF6B7A99),
            skipped = Color(0xFFB48CFF),
            missed = Color(0xFFFF4D8D)
        ) else EditionStateTints(
            done = Color(0xFF007C91),
            pending = Color(0xFF5B6B85),
            skipped = Color(0xFF6E4BC9),
            missed = Color(0xFFB8245C)
        )
        AppEdition.AURA -> if (isDark) EditionStateTints(
            done = Color(0xFF69E0B4),
            pending = Color(0xFF8B8AA8),
            skipped = Color(0xFFC9A46B),
            missed = Color(0xFFE58AA6)
        ) else EditionStateTints(
            done = Color(0xFF1F8A63),
            pending = Color(0xFF6B6A8A),
            skipped = Color(0xFF8C6A1E),
            missed = Color(0xFFB4486A)
        )
        else -> if (isDark) EditionStateTints(
            done = Color(0xFF34D399),
            pending = Color(0xFF8E8E93),
            skipped = Color(0xFFB99B57),
            missed = Color(0xFFFF9F43)
        ) else EditionStateTints(
            done = Color(0xFF059669),
            pending = Color(0xFF6B6B70),
            skipped = Color(0xFF8A6D22),
            missed = Color(0xFFB45309)
        )
    }
}

/** Resolved state tints for the current edition and appearance. */
val LocalEditionStateTints = androidx.compose.runtime.staticCompositionLocalOf<EditionStateTints> {
    EditionStateTintProvider.forEdition(AppEdition.CLASSIC, isDark = false)
}
