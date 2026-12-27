package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.graphics.Color
import `in`.evorez.executing.domain.model.AppEdition

internal data class EditionOptionMeta(
    val edition: AppEdition,
    val title: String,
    val gradientColors: List<Color>,
    val borderColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val lightInk: Boolean
)
