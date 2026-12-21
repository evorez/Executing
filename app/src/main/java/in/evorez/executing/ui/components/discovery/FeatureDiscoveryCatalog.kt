package `in`.evorez.executing.ui.components.discovery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.EmeraldSuccess
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalExecutingHaptics

enum class FeatureDiscoveryId(
    val storageKey: String,
    val title: String,
    val summary: String,
    val badge: String,
    val icon: ImageVector
) {
    FOCUS_MODE(
        storageKey = "focus_mode",
        title = "Focus Mode",
        summary = "Pomodoro & stopwatch sessions linked to habits without interrupting your day.",
        badge = "Deep Work",
        icon = Icons.Outlined.Timer
    ),
    APP_PROTECTION(
        storageKey = "app_protection",
        title = "App Protection",
        summary = "Optional mindful pause & app limits when distracting apps open during focus.",
        badge = "Voluntary",
        icon = Icons.Outlined.Shield
    ),
    GUIDED_ROUTINES(
        storageKey = "guided_routines",
        title = "Guided Routines",
        summary = "Chain small steps like Water → Stretch → Read into one smooth sequence.",
        badge = "Sequencer",
        icon = Icons.Outlined.Route
    ),
    DAILY_GRID(
        storageKey = "daily_grid",
        title = "Daily Grid",
        summary = "Scan consistency across habits at a glance and spot patterns fast.",
        badge = "Matrix",
        icon = Icons.Outlined.GridOn
    ),
    BRAIN_DUMP(
        storageKey = "brain_dump",
        title = "Brain Dump",
        summary = "Capture stray thoughts offline and promote real keepers into tasks or habits.",
        badge = "Capture",
        icon = Icons.Outlined.Lightbulb
    ),
    JOURNAL(
        storageKey = "journal",
        title = "Private Journal",
        summary = "Mood tags, text reflections, and encrypted voice notes stored strictly on-device.",
        badge = "Encrypted",
        icon = Icons.Outlined.AutoStories
    ),
    WEEKLY_BOSS(
        storageKey = "weekly_boss",
        title = "Weekly Boss Fight",
        summary = "Optional challenge where each completed habit deals real progress damage.",
        badge = "Optional",
        icon = Icons.Outlined.Whatshot
    ),
    STREAK_FREEZE(
        storageKey = "streak_freeze",
        title = "Streak Freeze",
        summary = "Protect consistency on planned rest or travel days without resetting momentum.",
        badge = "Shield",
        icon = Icons.Outlined.AcUnit
    ),
    FLEX_CARDS(
        storageKey = "flex_cards",
        title = "Execution Flex Cards",
        summary = "Generate clean local milestone cards summarizing streaks and weekly score.",
        badge = "Shareable",
        icon = Icons.Outlined.Verified
    ),
    GUIDED_PROGRAMS(
        storageKey = "guided_programs",
        title = "Guided Programs",
        summary = "Structured multi-week tracks that introduce habits gradually.",
        badge = "Structured",
        icon = Icons.Outlined.School
    )
}

/**
 * Subtle, dismissible discovery banner. Never blocks workflow and never auto-opens modals.
 */
@Composable
fun FeatureDiscoveryTipCard(
    feature: FeatureDiscoveryId,
    dismissedIds: Set<String>,
    onTryPreview: (FeatureDiscoveryId) -> Unit,
    onDismiss: (FeatureDiscoveryId) -> Unit,
    modifier: Modifier = Modifier
) {
    if (feature.storageKey in dismissedIds) return
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.lg),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = feature.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = feature.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = {
                    haptics.buttonPress()
                    onTryPreview(feature)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Preview", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
            IconButton(
                onClick = {
                    haptics.buttonPress()
                    onDismiss(feature)
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss ${feature.title} tip",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Interactive, purely local visual feature discovery sheet.
 * Guaranteed zero writes to Room, DataStore stats, Focus services, or notifications.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureDiscoveryTourSheet(
    initialFeature: FeatureDiscoveryId = FeatureDiscoveryId.FOCUS_MODE,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    var selected by rememberSaveable { mutableStateOf(initialFeature) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Interactive Feature Tour",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Safe visual sandbox — tap around without changing your real habits or stats.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close tour", tint = colors.textSecondary)
                }
            }

            // Feature selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeatureDiscoveryId.entries.forEach { item ->
                    val active = item == selected
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (active) colors.accentSoft else colors.surfaceRecessed,
                        border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                            .clickable {
                                haptics.segmentSwitch()
                                selected = item
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (active) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) colors.accent else colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Sandbox stage
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(ExecutingRadii.xl),
                color = colors.surfaceRecessed,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selected.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.accentSoft
                        ) {
                            Text(
                                text = "${selected.badge} · Sandbox",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = selected.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    FeatureSandboxCanvas(selected = selected)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun FeatureSandboxCanvas(selected: FeatureDiscoveryId) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current

    when (selected) {
        FeatureDiscoveryId.FOCUS_MODE -> {
            var running by remember { mutableStateOf(false) }
            val progress by animateFloatAsState(
                targetValue = if (running) 0.68f else 0.25f,
                animationSpec = ExecutingMotionTokens.progressSpec(ExecutingTheme.motionPolicy),
                label = "sandboxFocusArc"
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(94.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(94.dp)) {
                        drawArc(
                            color = colors.border,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = colors.accent,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = if (running) "17:04" else "25:00",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.buttonPress()
                        running = !running
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (running) "Pause Preview" else "Simulate Focus Session")
                }
            }
        }

        FeatureDiscoveryId.APP_PROTECTION -> {
            var shieldPreviewVisible by remember { mutableStateOf(true) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (shieldPreviewVisible) "Pause & Breathe · Social App" else "Allowed for 10 min",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (shieldPreviewVisible) colors.accent else EmeraldSuccess
                        )
                        Text(
                            text = if (shieldPreviewVisible) {
                                "Your Focus session is active. Return to your plan or unlock intentionally."
                            } else {
                                "Simulated preview reset — tap below to trigger shield preview again."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptics.buttonPress()
                        shieldPreviewVisible = !shieldPreviewVisible
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text(if (shieldPreviewVisible) "Simulate Return to Focus" else "Show Shield Preview")
                }
            }
        }

        FeatureDiscoveryId.GUIDED_ROUTINES -> {
            val steps = remember { listOf("Water", "Stretch", "Read") }
            var completedCount by remember { mutableIntStateOf(1) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    steps.forEachIndexed { idx, label ->
                        val done = idx < completedCount
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(ExecutingRadii.md))
                                .clickable {
                                    haptics.habitComplete()
                                    completedCount = (idx + 1).coerceIn(0, steps.size)
                                },
                            shape = RoundedCornerShape(ExecutingRadii.md),
                            color = if (done) EmeraldSuccess.copy(alpha = 0.14f) else colors.surfaceElevated,
                            border = BorderStroke(1.dp, if (done) EmeraldSuccess else colors.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = if (done) EmeraldSuccess else colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Step ${completedCount.coerceAtMost(steps.size)} of ${steps.size}: Tap any step to simulate routine progression.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }

        FeatureDiscoveryId.DAILY_GRID -> {
            val cells = remember { mutableStateListOf(true, true, false, true, true, false, false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, day ->
                        val active = cells[idx]
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.accent else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                .clickable {
                                    haptics.habitComplete()
                                    cells[idx] = !cells[idx]
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) colors.onAccent else colors.textSecondary
                            )
                        }
                    }
                }
                Text("Tap any day tile to preview grid marking.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }

        FeatureDiscoveryId.BRAIN_DUMP -> {
            var promoted by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.md),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "\"Review weekly budget notes\"",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (promoted) "Promoted to today's tasks" else "Unprocessed thought",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (promoted) EmeraldSuccess else colors.textSecondary
                        )
                    }
                    TextButton(
                        onClick = {
                            haptics.buttonPress()
                            promoted = !promoted
                        }
                    ) {
                        Text(if (promoted) "Undo" else "Promote", color = colors.accent)
                    }
                }
            }
        }

        FeatureDiscoveryId.JOURNAL -> {
            var moodIndex by remember { mutableIntStateOf(0) }
            val moods = remember { listOf("Steady", "Focused", "Grateful", "Tired") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    moods.forEachIndexed { idx, label ->
                        val active = idx == moodIndex
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accentSoft else colors.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable {
                                    haptics.segmentSwitch()
                                    moodIndex = idx
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) colors.accent else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Mood: ${moods[moodIndex]} · Encrypted voice & text notes stay local.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        FeatureDiscoveryId.WEEKLY_BOSS -> {
            var bossHp by remember { mutableIntStateOf(72) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Drift Dragon · Weekly Boss", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                    Text("$bossHp / 100 HP", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                }
                LinearProgressIndicator(
                    progress = { bossHp / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = colors.accent,
                    trackColor = colors.border
                )
                OutlinedButton(
                    onClick = {
                        haptics.habitComplete()
                        bossHp = if (bossHp <= 18) 100 else bossHp - 18
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text(if (bossHp <= 18) "Reset Preview Boss" else "Simulate Habit Hit (-18 HP)")
                }
            }
        }

        FeatureDiscoveryId.STREAK_FREEZE -> {
            var shieldActive by remember { mutableStateOf(true) }
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.md),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, if (shieldActive) colors.accent else colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (shieldActive) "Streak Shield Ready" else "Shield Paused",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Keeps a streak intact on an unexpected off day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    TextButton(onClick = {
                        haptics.segmentSwitch()
                        shieldActive = !shieldActive
                    }) {
                        Text(if (shieldActive) "Preview Off" else "Preview On", color = colors.accent)
                    }
                }
            }
        }

        FeatureDiscoveryId.FLEX_CARDS -> {
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.lg),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text("EXECUTING · MILESTONE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                    }
                    Text("14-Day Streak · 92% Execution", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                    Text("Rendered locally when you choose to share.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }

        FeatureDiscoveryId.GUIDED_PROGRAMS -> {
            var week by remember { mutableIntStateOf(1) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Week $week of 3 · ${when (week) { 1 -> "Anchor 1 morning habit"; 2 -> "Add evening wind-down"; else -> "Lock in weekly review" }}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                LinearProgressIndicator(
                    progress = { week / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = EmeraldSuccess,
                    trackColor = colors.border
                )
                OutlinedButton(
                    onClick = {
                        haptics.segmentSwitch()
                        week = (week % 3) + 1
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text("Preview Next Week")
                }
            }
        }
    }
}
