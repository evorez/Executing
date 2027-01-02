package `in`.evorez.executing.ui.screens.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ios.Ios18BodyText
import `in`.evorez.executing.ui.components.ios.Ios18Eyebrow
import `in`.evorez.executing.ui.components.ios.Ios18Glass
import `in`.evorez.executing.ui.components.ios.Ios18IconPill
import `in`.evorez.executing.ui.components.ios.Ios18MetaText
import `in`.evorez.executing.ui.components.ios.Ios18PillChip
import `in`.evorez.executing.ui.components.ios.Ios18Segmented
import `in`.evorez.executing.ui.theme.Ios18Palette
import `in`.evorez.executing.ui.theme.Ios18Type

/**
 * The iOS 18 base-appearance Tasks body (CLASSIC only).
 *
 * Keep the screen's own state and callbacks as parameters; this file only draws. Order follows the
 * reference: title + month range → search / settings / plus → filter pills → All Tasks | Timeline →
 * habit cards with hollow check circles and fire badges.
 */
@Composable
internal fun Ios18TasksBody(
    palette: Ios18Palette,
    monthRangeLabel: String,
    habits: List<HabitEntity>,
    checkedIds: Set<Long>,
    streakById: Map<Long, Int>,
    categories: List<String>,
    selectedCategory: String,
    showTimeline: Boolean,
    searchQuery: String,
    searchExpanded: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddHabit: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectAllTasks: () -> Unit,
    onSelectTimeline: () -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onOpenHabit: (Long) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenArchive: () -> Unit,
    bottomClearance: Dp,
    header: (@Composable () -> Unit)? = null
) {
    val haptics = LocalExecutingHaptics.current

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (header != null) {
            item(key = "ios18_tasks_header") { header() }
        }

        item(key = "ios18_tasks_title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ui_ios_all_tasks),
                        style = Ios18Type.largeTitle,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Ios18MetaText(text = monthRangeLabel, color = palette.slate)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ios18IconPill(
                        icon = Icons.Outlined.Search,
                        contentDescriptionText = stringResource(R.string.a11y_search_tasks),
                        palette = palette,
                        onClick = { haptics.buttonPress(); onToggleSearch() }
                    )
                    Ios18IconPill(
                        icon = Icons.Outlined.Settings,
                        contentDescriptionText = stringResource(R.string.a11y_profile_settings),
                        palette = palette,
                        onClick = { haptics.buttonPress(); onOpenSettings() }
                    )
                    Ios18IconPill(
                        icon = Icons.Outlined.Add,
                        contentDescriptionText = stringResource(R.string.a11y_add_habit),
                        palette = palette,
                        onClick = { haptics.buttonPress(); onAddHabit() },
                        filled = true
                    )
                }
            }
        }

        if (searchExpanded) {
            item(key = "ios18_tasks_search") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Ios18Glass.pillShape)
                        .background(palette.card)
                        .border(0.5.dp, palette.cardStroke, Ios18Glass.pillShape)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (searchQuery.isBlank()) {
                        Ios18MetaText(text = stringResource(R.string.ui_filter_tasks_by_name_or_note), color = palette.slateSoft)
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = Ios18Type.body.copy(color = palette.ink),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Filter pills: Routines / Journal / Templates / Categories
        item(key = "ios18_tasks_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Ios18PillChip(
                    label = stringResource(R.string.ui_ios_routines),
                    selected = false,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenRoutines() }
                )
                Ios18PillChip(
                    label = stringResource(R.string.ui_ios_journal),
                    selected = false,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenJournal() }
                )
                Ios18PillChip(
                    label = stringResource(R.string.ui_ios_templates),
                    selected = false,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenTemplates() }
                )
                Ios18PillChip(
                    label = stringResource(R.string.ui_ios_categories),
                    selected = false,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenCategories() }
                )
            }
        }

        // All Tasks | Timeline segment
        item(key = "ios18_tasks_segment") {
            Ios18Segmented(
                options = listOf(
                    stringResource(R.string.ui_ios_all_tasks),
                    stringResource(R.string.ui_ios_timeline)
                ),
                selectedIndex = if (showTimeline) 1 else 0,
                palette = palette,
                onSelect = { index ->
                    haptics.segmentSwitch()
                    if (index == 0) onSelectAllTasks() else onSelectTimeline()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (categories.size > 2) {
            item(key = "ios18_tasks_category_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        Ios18PillChip(
                            label = category,
                            selected = selectedCategory == category,
                            palette = palette,
                            onClick = { onSelectCategory(category) }
                        )
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            item(key = "ios18_tasks_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Ios18Glass.largeShape)
                        .background(palette.card)
                        .border(0.5.dp, palette.cardStroke, Ios18Glass.largeShape)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Ios18BodyText(
                        text = stringResource(R.string.ui_ios_tasks_completed, 0, 0),
                        color = palette.slate
                    )
                    Ios18PillChip(
                        label = stringResource(R.string.ui_ios_quick_capture_short),
                        selected = true,
                        palette = palette,
                        onClick = { haptics.buttonPress(); onAddHabit() },
                        leading = Icons.Outlined.Add
                    )
                }
            }
        }

        items(habits, key = { it.id }) { habit ->
            val checked = habit.id in checkedIds
            val streak = streakById[habit.id] ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Ios18Glass.largeShape)
                    .background(palette.card)
                    .border(0.5.dp, palette.cardStroke, Ios18Glass.largeShape)
                    .clickable { onOpenHabit(habit.id) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (checked) palette.emerald else Color.Transparent)
                        .border(1.6.dp, if (checked) palette.emerald else palette.slateSoft, CircleShape)
                        .clickable { haptics.habitCheck(!checked); onToggleHabit(habit) },
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (habit.emoji.isNotBlank()) "${habit.emoji} ${habit.name}" else habit.name,
                        style = Ios18Type.body,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Ios18MetaText(
                        text = habit.category.ifBlank { stringResource(R.string.ui_ios_routines) },
                        color = palette.slate
                    )
                }
                if (streak > 0) {
                    Row(
                        modifier = Modifier
                            .clip(Ios18Glass.pillShape)
                            .background(palette.amberSoft.copy(alpha = 0.5f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.amber,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = streak.toString(),
                            style = Ios18Type.caption,
                            color = palette.amber
                        )
                    }
                }
                Ios18PillChip(
                    label = stringResource(R.string.ui_ios_record),
                    selected = checked,
                    palette = palette,
                    onClick = { haptics.habitCheck(!checked); onToggleHabit(habit) }
                )
            }
        }

        item(key = "ios18_tasks_archive") {
            Ios18Eyebrow(
                text = stringResource(R.string.ui_ios_all_tasks).uppercase(),
                color = palette.slateSoft
            )
            Spacer(Modifier.height(2.dp))
            Ios18PillChip(
                label = stringResource(R.string.a11y_archive_task),
                selected = false,
                palette = palette,
                onClick = { haptics.buttonPress(); onOpenArchive() }
            )
        }
    }
}
