package `in`.evorez.executing.ui.screens.aura

import `in`.evorez.executing.ui.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector
import `in`.evorez.executing.data.db.HabitEntity

internal fun auraIconForHabit(habit: HabitEntity): ImageVector {
    val k = "${habit.iconKey.lowercase()} ${habit.name.lowercase()} ${habit.category.lowercase()}"
    return auraHabitIcon(k)
}

internal fun auraHabitIcon(key: String): ImageVector {
    val k = key.lowercase()
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "fit" in k || "gym" in k || "run" in k || "walk" in k || "workout" in k -> Icons.Outlined.FitnessCenter
        "medit" in k || "mind" in k || "breath" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "work" in k || "code" in k || "deep" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}
