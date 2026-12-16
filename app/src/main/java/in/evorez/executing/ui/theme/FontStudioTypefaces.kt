package `in`.evorez.executing.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.JournalFontStyle

@OptIn(ExperimentalTextApi::class)
object ExecutingFonts {

    val InterFamily: FontFamily = FontFamily(
        Font(
            resId = R.font.inter_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.inter_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.inter_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.inter_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )

    val PatrickHandFamily: FontFamily = FontFamily(
        Font(R.font.patrick_hand_regular, FontWeight.Normal),
        Font(R.font.patrick_hand_regular, FontWeight.Medium),
        Font(R.font.patrick_hand_regular, FontWeight.SemiBold),
        Font(R.font.patrick_hand_regular, FontWeight.Bold)
    )

    val SourceSerif4Family: FontFamily = FontFamily(
        Font(
            resId = R.font.source_serif_4_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.source_serif_4_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.source_serif_4_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.source_serif_4_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )

    val IbmPlexMonoFamily: FontFamily = FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
        Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
        Font(R.font.ibm_plex_mono_bold, FontWeight.Bold)
    )

    val ManropeFamily: FontFamily = FontFamily(
        Font(
            resId = R.font.manrope_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.manrope_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.manrope_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.manrope_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )

    fun resolve(choice: FontChoice): FontFamily = when (choice) {
        FontChoice.DEFAULT -> InterFamily
        FontChoice.NOTEBOOK -> PatrickHandFamily
        FontChoice.EDITORIAL -> SourceSerif4Family
        FontChoice.TERMINAL -> IbmPlexMonoFamily
        FontChoice.NEO -> ManropeFamily
    }

    fun resolveJournal(style: JournalFontStyle, appFontChoice: FontChoice): FontFamily = when (style) {
        JournalFontStyle.DEFAULT -> resolve(appFontChoice)
        JournalFontStyle.SERIF -> SourceSerif4Family
        JournalFontStyle.MONO -> IbmPlexMonoFamily
        JournalFontStyle.HANDWRITING -> PatrickHandFamily
    }
}

fun buildExecutingTypography(
    bodyChoice: FontChoice,
    headingChoice: FontChoice,
    headingOnlyCustomFont: Boolean,
    scaleMultiplier: Float,
    comicDisplayHeadings: Boolean = false,
    serifDisplayHeadings: Boolean = false
): Typography {
    val s = scaleMultiplier.coerceIn(0.85f, 1.25f)
    val bodyFamily = if (headingOnlyCustomFont) ExecutingFonts.InterFamily else ExecutingFonts.resolve(bodyChoice)
    val headFamily = when {
        serifDisplayHeadings && !headingOnlyCustomFont -> ExecutingFonts.SourceSerif4Family
        headingOnlyCustomFont -> ExecutingFonts.resolve(headingChoice)
        else -> ExecutingFonts.resolve(bodyChoice)
    }
    val isMonoBody = bodyFamily == ExecutingFonts.IbmPlexMonoFamily
    val headWeight = when {
        comicDisplayHeadings -> FontWeight.ExtraBold
        serifDisplayHeadings -> FontWeight.Bold
        else -> FontWeight.SemiBold
    }
    val headStyle = if (comicDisplayHeadings) FontStyle.Italic else FontStyle.Normal

    fun spScaled(base: Float) = (base * s).sp

    return Typography(
        displayLarge = TextStyle(
            fontFamily = headFamily,
            fontWeight = headWeight,
            fontStyle = headStyle,
            fontSize = spScaled(46f),
            lineHeight = spScaled(50f),
            letterSpacing = (-1.1).sp,
            fontFeatureSettings = "tnum"
        ),
        displayMedium = TextStyle(
            fontFamily = headFamily,
            fontWeight = headWeight,
            fontStyle = headStyle,
            fontSize = spScaled(38f),
            lineHeight = spScaled(42f),
            letterSpacing = (-0.9).sp,
            fontFeatureSettings = "tnum"
        ),
        displaySmall = TextStyle(
            fontFamily = headFamily,
            fontWeight = headWeight,
            fontStyle = headStyle,
            fontSize = spScaled(32f),
            lineHeight = spScaled(38f),
            letterSpacing = (-0.7).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = headFamily,
            fontWeight = headWeight,
            fontStyle = headStyle,
            fontSize = spScaled(25f),
            lineHeight = spScaled(31f),
            letterSpacing = (-0.45).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headFamily,
            fontWeight = headWeight,
            fontStyle = headStyle,
            fontSize = spScaled(21f),
            lineHeight = spScaled(27f),
            letterSpacing = (-0.25).sp
        ),
        titleLarge = TextStyle(
            fontFamily = headFamily,
            fontWeight = headWeight,
            fontStyle = headStyle,
            fontSize = spScaled(18.5f),
            lineHeight = spScaled(24f),
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(16f),
            lineHeight = spScaled(22f),
            letterSpacing = (-0.1).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = spScaled(14.5f),
            lineHeight = spScaled(20f)
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(if (isMonoBody) 14.5f else 15.5f),
            lineHeight = spScaled(23f)
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(if (isMonoBody) 13.5f else 14.5f),
            lineHeight = spScaled(21f)
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(13.2f),
            lineHeight = spScaled(18.5f)
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(13.5f),
            lineHeight = spScaled(18.5f),
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = spScaled(12.5f),
            lineHeight = spScaled(16.5f),
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(11.5f),
            lineHeight = spScaled(15.5f),
            letterSpacing = 0.6.sp
        )
    )
}
