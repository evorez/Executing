package `in`.evorez.executing.ui.screens.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ios.Ios18ActionPill
import `in`.evorez.executing.ui.components.ios.Ios18Eyebrow
import `in`.evorez.executing.ui.components.ios.Ios18FocusRing
import `in`.evorez.executing.ui.components.ios.Ios18Glass
import `in`.evorez.executing.ui.components.ios.Ios18MetaText
import `in`.evorez.executing.ui.components.ios.Ios18PillChip
import `in`.evorez.executing.ui.components.ios.Ios18ProgressBar
import `in`.evorez.executing.ui.components.ios.Ios18Segmented
import `in`.evorez.executing.ui.theme.Ios18Dark
import `in`.evorez.executing.ui.theme.Ios18Palette
import `in`.evorez.executing.ui.theme.Ios18Radii
import `in`.evorez.executing.ui.theme.Ios18Type

/**
 * The iOS 18 Focus Studio (CLASSIC only) — OLED #000000, a glowing violet→cyan ring, a mono clock and
 * a link-target card. Keeps every callback the caller owns; this file only draws.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Ios18FocusBody(
    palette: Ios18Palette = Ios18Dark,
    sectionIndex: Int,
    sectionLabels: List<String>,
    onSelectSection: (Int) -> Unit,
    timerText: String,
    ringProgress: Float,
    modeLabel: String,
    sessionIndex: Int,
    sessionTotal: Int,
    isRunning: Boolean,
    isPaused: Boolean,
    hasActiveSession: Boolean,
    shieldReady: Boolean,
    shieldLabel: String,
    blockerCount: Int,
    linkOptions: List<String>,
    selectedLinkLabel: String?,
    onSelectLink: (Int) -> Unit,
    todayMinutes: Int,
    goalMinutes: Int,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onOpenProtection: () -> Unit,
    bottomClearance: Dp,
    extraContent: (@Composable () -> Unit)? = null
) {
    val haptics = LocalExecutingHaptics.current
    val ink = palette.focusInk
    val slate = palette.focusSlate
    val cardStroke = palette.focusCardStroke

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.focusCanvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "ios18_focus_top") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.ui_ios_focus_tab),
                        style = Ios18Type.largeTitle,
                        color = ink
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.focusCard)
                            .border(0.5.dp, cardStroke, CircleShape)
                            .clickable { haptics.buttonPress(); onOpenProtection() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = stringResource(R.string.a11y_distraction_protection),
                            tint = palette.violet,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.focusCard)
                            .border(0.5.dp, cardStroke, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = stringResource(R.string.a11y_profile),
                            tint = slate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Section pills: Focus / Insights / Profiles / Schedule
        item(key = "ios18_focus_sections") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sectionLabels.forEachIndexed { index, label ->
                    val active = index == sectionIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(Ios18Glass.pillShape)
                            .background(if (active) palette.violet else palette.focusCard)
                            .border(0.5.dp, if (active) Color.Transparent else cardStroke, Ios18Glass.pillShape)
                            .clickable { onSelectSection(index) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = Ios18Type.caption,
                            color = if (active) Color.White else slate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // App shield status
        item(key = "ios18_focus_shield") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Ios18Glass.pillShape)
                    .background(palette.focusCard)
                    .border(0.5.dp, cardStroke, Ios18Glass.pillShape)
                    .clickable { haptics.buttonPress(); onOpenProtection() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = if (shieldReady) palette.emerald else palette.amber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        R.string.ui_ios_protection_active,
                        shieldLabel,
                        if (shieldReady) {
                            stringResource(R.string.ui_ios_strict_mode, blockerCount)
                        } else {
                            stringResource(R.string.ui_ios_protection_off)
                        }
                    ),
                    style = Ios18Type.callout,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Timer ring
        item(key = "ios18_focus_ring") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Ios18FocusRing(
                    progress = ringProgress,
                    palette = palette,
                    diameter = 268.dp,
                    stroke = 14.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timerText,
                            style = Ios18Type.timer,
                            color = ink,
                            textAlign = TextAlign.Center
                        )
                        Ios18MetaText(text = modeLabel, color = slate)
                        Ios18MetaText(
                            text = stringResource(R.string.ui_ios_session_of, sessionIndex, sessionTotal),
                            color = slate
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isRunning) {
                        Ios18ActionPill(
                            label = stringResource(R.string.a11y_pause),
                            palette = palette,
                            onClick = { haptics.buttonPress(); onPause() },
                            filledColor = palette.focusCard,
                            contentColor = ink
                        )
                        Spacer(Modifier.size(10.dp))
                        Ios18ActionPill(
                            label = stringResource(R.string.ui_finish),
                            palette = palette,
                            onClick = { haptics.saveSuccess(); onFinish() },
                            leading = Icons.Outlined.Stop,
                            glow = true
                        )
                    } else {
                        Ios18ActionPill(
                            label = if (hasActiveSession) {
                                stringResource(R.string.ui_ios_resume_focus)
                            } else {
                                stringResource(R.string.ui_ios_focus_tab)
                            },
                            palette = palette,
                            onClick = { haptics.saveSuccess(); onStartOrResume() },
                            leading = Icons.Outlined.PlayArrow,
                            glow = true
                        )
                        if (hasActiveSession) {
                            Spacer(Modifier.size(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(palette.focusCard)
                                    .border(0.5.dp, cardStroke, CircleShape)
                                    .clickable { haptics.destructiveAction(); onCancel() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = stringResource(R.string.a11y_reset),
                                    tint = palette.amber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Link Execution Target
        item(key = "ios18_focus_link") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Ios18Eyebrow(
                    text = stringResource(R.string.ui_ios_link_execution_target),
                    color = slate
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Ios18Glass.largeShape)
                        .background(palette.focusCard)
                        .border(0.5.dp, cardStroke, Ios18Glass.largeShape)
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Ios18MetaText(text = stringResource(R.string.ui_recurring_tasks), color = slate)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            linkOptions.forEachIndexed { index, label ->
                                val selected = label == selectedLinkLabel
                                Box(
                                    modifier = Modifier
                                        .clip(Ios18Glass.pillShape)
                                        .background(if (selected) palette.violet else palette.focusCanvas)
                                        .border(0.5.dp, if (selected) Color.Transparent else cardStroke, Ios18Glass.pillShape)
                                        .clickable { haptics.segmentSwitch(); onSelectLink(index) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = Ios18Type.caption,
                                        color = if (selected) Color.White else slate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (selectedLinkLabel == null) {
                            Ios18MetaText(text = stringResource(R.string.ui_ios_no_target), color = slate)
                        }
                    }
                }
            }
        }

        // Today's Deep Work goal
        item(key = "ios18_focus_goal") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Ios18Radii.card))
                    .background(palette.focusCard)
                    .border(0.5.dp, cardStroke, RoundedCornerShape(Ios18Radii.card))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.ui_ios_today_deep_work),
                            style = Ios18Type.cardTitle,
                            color = ink
                        )
                        Text(
                            text = stringResource(R.string.ui_ios_goal_minutes, todayMinutes, goalMinutes),
                            style = Ios18Type.caption,
                            color = slate
                        )
                    }
                    Ios18ProgressBar(
                        fraction = if (goalMinutes <= 0) 0f else todayMinutes.toFloat() / goalMinutes,
                        palette = palette,
                        start = palette.violet,
                        end = palette.cyan
                    )
                }
            }
        }

        if (extraContent != null) {
            item(key = "ios18_focus_extra") { extraContent() }
        }
    }
}

