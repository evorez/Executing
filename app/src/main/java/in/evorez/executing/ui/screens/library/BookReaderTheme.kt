package `in`.evorez.executing.ui.screens.library

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import `in`.evorez.executing.domain.engine.BookPaginationEngine
import `in`.evorez.executing.domain.model.CustomReaderTheme
import `in`.evorez.executing.domain.model.HighlightColorOption
import `in`.evorez.executing.domain.model.ReaderFontFamilyOption
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderTextAlignOption
import `in`.evorez.executing.domain.model.ReaderThemeId
import `in`.evorez.executing.ui.theme.ExecutingFonts

@Immutable
data class ResolvedReaderTheme(
    val id: ReaderThemeId,
    val label: String,
    val isDark: Boolean,
    val pageBackground: Color,
    val pageBackside: Color,
    val textPrimary: Color,
    val headingColor: Color,
    val textSecondary: Color,
    val accent: Color,
    val glowColor: Color,
    val glowIntensity: Float,
    val customHighlightColor: Color?,
    val divider: Color,
    val chromeBackground: Color,
    val chromeForeground: Color,
    val paperTextureAlpha: Float,
    val contrastRatio: Float
)

object BookReaderThemeResolver {

    fun resolve(prefs: ReaderPreferencesState): ResolvedReaderTheme {
        if (prefs.themeId == ReaderThemeId.CUSTOM) {
            return fromCustom(prefs.customTheme)
        }
        val t = prefs.themeId
        val bg = Color(t.paperHex)
        val fg = Color(t.textHex)
        val heading = Color(t.headingHex)
        val muted = Color(t.secondaryTextHex)
        val accent = Color(t.accentHex)
        val glow = Color(t.glowHex)
        val back = if (t.isDark) bg.blendWith(Color.White, 0.06f) else bg.blendWith(Color.Black, 0.055f)
        val texture = when (t) {
            ReaderThemeId.AMOLED, ReaderThemeId.GLOW -> 0.0f
            ReaderThemeId.SNOW -> 0.012f
            ReaderThemeId.MIDNIGHT, ReaderThemeId.OBSIDIAN -> 0.018f
            ReaderThemeId.PINE -> 0.022f
            ReaderThemeId.FOREST -> 0.028f
            ReaderThemeId.PAPER -> 0.038f
            ReaderThemeId.SEPIA -> 0.045f
            ReaderThemeId.VINTAGE -> 0.055f
            ReaderThemeId.CUSTOM -> 0.03f
        }
        val glowStrength = if (t.supportsGlow) 0.72f else 0f
        return buildTheme(
            id = t,
            label = t.label,
            isDark = t.isDark,
            bg = bg,
            back = back,
            fg = fg,
            heading = heading,
            muted = muted,
            accent = accent,
            glowColor = glow,
            glowIntensity = glowStrength,
            customHighlight = Color(t.highlightDefaultHex),
            texture = texture
        )
    }

    fun fromCustom(custom: CustomReaderTheme): ResolvedReaderTheme {
        val bg = Color(custom.paperBgHex)
        val fg = Color(custom.textHex)
        val heading = Color(custom.headingHex)
        val accent = Color(custom.accentHex)
        val glow = Color(custom.glowHex)
        val ratio = BookPaginationEngine.calculateContrastRatio(custom.textHex, custom.paperBgHex)
        val isDark = isColorDark(custom.paperBgHex)
        val back = if (isDark) bg.blendWith(Color.White, 0.06f) else bg.blendWith(Color.Black, 0.06f)
        val muted = fg.copy(alpha = 0.68f)
        return buildTheme(
            id = ReaderThemeId.CUSTOM,
            label = "Custom",
            isDark = isDark,
            bg = bg,
            back = back,
            fg = fg,
            heading = heading,
            muted = muted,
            accent = accent,
            glowColor = glow,
            glowIntensity = custom.glowIntensity.coerceIn(0f, 1f),
            customHighlight = Color(custom.highlightHex),
            texture = (custom.paperTextureIntensity * 0.12f).coerceIn(0f, 0.12f),
            overrideContrast = ratio
        )
    }

    private fun buildTheme(
        id: ReaderThemeId,
        label: String,
        isDark: Boolean,
        bg: Color,
        back: Color,
        fg: Color,
        heading: Color,
        muted: Color,
        accent: Color,
        glowColor: Color,
        glowIntensity: Float,
        customHighlight: Color?,
        texture: Float,
        overrideContrast: Float? = null
    ): ResolvedReaderTheme {
        val contrast = overrideContrast ?: BookPaginationEngine.calculateContrastRatio(
            fgArgb = toArgbLong(fg),
            bgArgb = toArgbLong(bg)
        )
        val chromeBg = if (isDark) bg.blendWith(Color.White, 0.08f) else bg.blendWith(Color.Black, 0.04f)
        return ResolvedReaderTheme(
            id = id,
            label = label,
            isDark = isDark,
            pageBackground = bg,
            pageBackside = back,
            textPrimary = fg,
            headingColor = heading,
            textSecondary = muted,
            accent = accent,
            glowColor = glowColor,
            glowIntensity = glowIntensity.coerceIn(0f, 1f),
            customHighlightColor = customHighlight,
            divider = fg.copy(alpha = 0.12f),
            chromeBackground = chromeBg.copy(alpha = 0.96f),
            chromeForeground = fg,
            paperTextureAlpha = texture,
            contrastRatio = contrast
        )
    }

    fun highlightFillColor(color: HighlightColorOption, isDark: Boolean): Color {
        val base = Color(if (isDark) color.darkFillHex else color.lightFillHex)
        return base.copy(alpha = if (isDark) 0.42f else 0.65f)
    }

    fun highlightFillColor(color: HighlightColorOption, theme: ResolvedReaderTheme): Color {
        if (theme.id == ReaderThemeId.CUSTOM && color == HighlightColorOption.YELLOW && theme.customHighlightColor != null) {
            return theme.customHighlightColor.copy(alpha = if (theme.isDark) 0.45f else 0.62f)
        }
        return highlightFillColor(color, theme.isDark)
    }

    fun fontFamilyFor(option: ReaderFontFamilyOption): FontFamily = when (option) {
        ReaderFontFamilyOption.DEFAULT -> FontFamily.Serif
        ReaderFontFamilyOption.SERIF -> ExecutingFonts.SourceSerif4Family
        ReaderFontFamilyOption.SANS -> ExecutingFonts.InterFamily
        ReaderFontFamilyOption.NOTEBOOK -> ExecutingFonts.PatrickHandFamily
        ReaderFontFamilyOption.MONO -> ExecutingFonts.IbmPlexMonoFamily
    }

    fun fontWeightFor(weight: Int): FontWeight = when (weight) {
        500 -> FontWeight.Medium
        600 -> FontWeight.SemiBold
        else -> FontWeight.Normal
    }

    fun textAlignFor(option: ReaderTextAlignOption): TextAlign = when (option) {
        ReaderTextAlignOption.START -> TextAlign.Start
        ReaderTextAlignOption.JUSTIFY -> TextAlign.Justify
    }

    private fun isColorDark(argb: Long): Boolean {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        val luma = 0.299 * r + 0.587 * g + 0.114 * b
        return luma < 0.5
    }

    private fun toArgbLong(c: Color): Long {
        val a = (c.alpha * 255f).toInt().coerceIn(0, 255).toLong()
        val r = (c.red * 255f).toInt().coerceIn(0, 255).toLong()
        val g = (c.green * 255f).toInt().coerceIn(0, 255).toLong()
        val b = (c.blue * 255f).toInt().coerceIn(0, 255).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun Color.blendWith(other: Color, fraction: Float): Color {
        val t = fraction.coerceIn(0f, 1f)
        return Color(
            red = red + (other.red - red) * t,
            green = green + (other.green - green) * t,
            blue = blue + (other.blue - blue) * t,
            alpha = alpha
        )
    }
}
