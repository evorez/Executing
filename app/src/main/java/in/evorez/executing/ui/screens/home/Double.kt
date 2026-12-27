package `in`.evorez.executing.ui.screens.home

import `in`.evorez.executing.ui.*
import androidx.compose.ui.unit.sp

internal val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
