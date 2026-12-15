package com.evorez.executing.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.screens.neon.CyberChamferShape
import com.evorez.executing.ui.theme.ExecutingTheme

private data class LongPressMenuTheme(
    val containerBrush: Brush,
    val containerShape: Shape,
    val containerBorder: Brush,
    val optionBg: Color,
    val optionBorder: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val accent: Color,
    val danger: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val iconBg: Color
)

@Composable
private fun rememberLongPressMenuTheme(): LongPressMenuTheme {
    val colors = ExecutingTheme.colors
    val edition = ExecutingTheme.settings.appEdition
    val isDark = colors.isDark
    return remember(edition, isDark, colors.accent, colors.surfaceElevated, colors.danger) {
        when (edition) {
            AppEdition.OBSIDIAN -> if (isDark) {
                LongPressMenuTheme(
                    containerBrush = Brush.verticalGradient(
                        listOf(Color(0xFF191526), Color(0xFF0E0C17), Color(0xFF09070F))
                    ),
                    containerShape = RoundedCornerShape(26.dp),
                    containerBorder = Brush.verticalGradient(
                        listOf(Color(0xFFF5C451).copy(alpha = 0.50f), Color(0xFF8B5CF6).copy(alpha = 0.45f), Color(0xFF28203D))
                    ),
                    optionBg = Color(0xFF1E192E),
                    optionBorder = Color(0xFF342A52),
                    dangerBg = Color(0xFF2A1420),
                    dangerBorder = Color(0xFFFB7185).copy(alpha = 0.40f),
                    accent = Color(0xFFF5C451),
                    danger = Color(0xFFFB7185),
                    inkPrimary = Color(0xFFF9F7FF),
                    inkSecondary = Color(0xFFA79DC2),
                    iconBg = Color(0xFF282040)
                )
            } else {
                LongPressMenuTheme(
                    containerBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF4EFFC))),
                    containerShape = RoundedCornerShape(26.dp),
                    containerBorder = Brush.verticalGradient(listOf(Color(0xFFD97706).copy(alpha = 0.35f), Color(0xFFD5C9EB))),
                    optionBg = Color(0xFFF3EEFC),
                    optionBorder = Color(0xFFDDD2F2),
                    dangerBg = Color(0xFFFEF2F2),
                    dangerBorder = Color(0xFFFCA5A5),
                    accent = Color(0xFF7E22CE),
                    danger = Color(0xFFDC2626),
                    inkPrimary = Color(0xFF161026),
                    inkSecondary = Color(0xFF5D5178),
                    iconBg = Color(0xFFE9E0FA)
                )
            }

            AppEdition.MOCHI -> LongPressMenuTheme(
                containerBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF5EFFF))),
                containerShape = RoundedCornerShape(30.dp),
                containerBorder = Brush.verticalGradient(listOf(Color.White, Color(0xFFE1D5F8))),
                optionBg = Color(0xFFF3EEFC),
                optionBorder = Color(0xFFE5DAF9),
                dangerBg = Color(0xFFFFF1F3),
                dangerBorder = Color(0xFFFECDD3),
                accent = Color(0xFF8B5CF6),
                danger = Color(0xFFE11D48),
                inkPrimary = Color(0xFF241B3A),
                inkSecondary = Color(0xFF6B608A),
                iconBg = Color(0xFFECE2FC)
            )

            AppEdition.LUMINA, AppEdition.AURA -> LongPressMenuTheme(
                containerBrush = Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF191D33), Color(0xFF101324))
                    else listOf(Color(0xFFFFFFFF), Color(0xFFF1F2FE))
                ),
                containerShape = RoundedCornerShape(26.dp),
                containerBorder = Brush.verticalGradient(
                    listOf(Color(0xFF8B5CF6).copy(alpha = 0.50f), Color(0xFF6366F1).copy(alpha = 0.30f))
                ),
                optionBg = if (isDark) Color(0xFF222745) else Color(0xFFF0F1FD),
                optionBorder = if (isDark) Color(0xFF353D69) else Color(0xFFDCDEFA),
                dangerBg = if (isDark) Color(0xFF2E1726) else Color(0xFFFEF2F2),
                dangerBorder = if (isDark) Color(0xFFFB7185).copy(alpha = 0.40f) else Color(0xFFFECACA),
                accent = Color(0xFF7C6CF6),
                danger = if (isDark) Color(0xFFFB7185) else Color(0xFFDC2626),
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textSecondary,
                iconBg = if (isDark) Color(0xFF2A3054) else Color(0xFFE6E4FD)
            )

            AppEdition.NEON -> LongPressMenuTheme(
                containerBrush = Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF101936), Color(0xFF070B1A))
                    else listOf(colors.surfaceElevated, colors.surface)
                ),
                containerShape = CyberChamferShape(cutDp = 16.dp),
                containerBorder = Brush.horizontalGradient(listOf(Color(0xFF22D3EE), Color(0xFFE879F9))),
                optionBg = if (isDark) Color(0xFF152042) else colors.surfaceMuted,
                optionBorder = if (isDark) Color(0xFF283D75) else colors.border,
                dangerBg = if (isDark) Color(0xFF2E1226) else Color(0xFFFEF2F2),
                dangerBorder = if (isDark) Color(0xFFFF4D6D).copy(alpha = 0.55f) else Color(0xFFFCA5A5),
                accent = if (isDark) Color(0xFF22D3EE) else colors.accent,
                danger = if (isDark) Color(0xFFFF4D6D) else colors.danger,
                inkPrimary = colors.textPrimary,
                inkSecondary = colors.textSecondary,
                iconBg = if (isDark) Color(0xFF1B2B57) else colors.accentSoft
            )

            else -> {
                val baseBg = colors.surfaceElevated
                val accent = colors.accent
                LongPressMenuTheme(
                    containerBrush = Brush.verticalGradient(
                        listOf(
                            lerp(baseBg, accent, if (isDark) 0.08f else 0.04f),
                            baseBg
                        )
                    ),
                    containerShape = RoundedCornerShape(24.dp),
                    containerBorder = Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.45f), colors.border)
                    ),
                    optionBg = colors.surfaceMuted,
                    optionBorder = colors.borderSubtle,
                    dangerBg = colors.danger.copy(alpha = 0.12f),
                    dangerBorder = colors.danger.copy(alpha = 0.35f),
                    accent = accent,
                    danger = colors.danger,
                    inkPrimary = colors.textPrimary,
                    inkSecondary = colors.textSecondary,
                    iconBg = colors.accentSoft
                )
            }
        }
    }
}

@Composable
fun TaskLongPressOptionsDialog(
    habit: HabitEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val menuTheme = rememberLongPressMenuTheme()
    val edition = ExecutingTheme.settings.appEdition
    val haptics = LocalExecutingHaptics.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(menuTheme.containerShape)
                .background(menuTheme.containerBrush)
                .border(1.2.dp, menuTheme.containerBorder, menuTheme.containerShape)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(menuTheme.iconBg)
                            .border(1.dp, menuTheme.optionBorder, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (edition == AppEdition.VERTEX) {
                            TaskIconTile(
                                iconKey = habit.iconKey,
                                category = habit.category,
                                isCompleted = false,
                                size = 32.dp,
                                habitName = habit.name
                            )
                        } else {
                            Image(
                                painter = painterResource(
                                    id = fluentHabitIconRes(habit.iconKey, habit.category, habit.name)
                                ),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = menuTheme.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = habit.category.ifBlank { "Task Options" },
                            style = MaterialTheme.typography.labelSmall,
                            color = menuTheme.inkSecondary,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(menuTheme.optionBg)
                            .border(1.dp, menuTheme.optionBorder, CircleShape)
                            .clickable {
                                haptics.buttonPress()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = menuTheme.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Edit Option
                LongPressOptionRow(
                    icon = Icons.Outlined.Edit,
                    title = "Edit",
                    subtitle = "Update schedule, target & reminder",
                    bgColor = menuTheme.optionBg,
                    borderColor = menuTheme.optionBorder,
                    iconTint = menuTheme.accent,
                    titleColor = menuTheme.inkPrimary,
                    subtitleColor = menuTheme.inkSecondary,
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                        onEdit()
                    }
                )

                // Details Option
                LongPressOptionRow(
                    icon = Icons.Outlined.Info,
                    title = "Details",
                    subtitle = "View streaks, calendar & insights",
                    bgColor = menuTheme.optionBg,
                    borderColor = menuTheme.optionBorder,
                    iconTint = menuTheme.accent,
                    titleColor = menuTheme.inkPrimary,
                    subtitleColor = menuTheme.inkSecondary,
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                        onDetails()
                    }
                )

                // Delete Option
                LongPressOptionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Delete",
                    subtitle = "Remove this task permanently",
                    bgColor = menuTheme.dangerBg,
                    borderColor = menuTheme.dangerBorder,
                    iconTint = menuTheme.danger,
                    titleColor = menuTheme.danger,
                    subtitleColor = menuTheme.danger.copy(alpha = 0.78f),
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                        onDelete()
                    }
                )

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun LongPressOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bgColor: Color,
    borderColor: Color,
    iconTint: Color,
    titleColor: Color,
    subtitleColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
