package `in`.evorez.executing.ui.screens.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme

/**
 * P11 / Start-flow redesign — premium primitives shared by the landing, spotlight, questionnaire,
 * permission and paywall screens.
 *
 * Every colour here is derived from the live theme tokens (`accent`, `background`, `surface`,
 * `onAccent`, `textPrimary`…). That keeps Base Light airy (pearl + Sapphire #007AFF) while
 * Dark / AMOLED and the six editions keep their own palette without white flashes or crimson
 * leftovers. Nothing in this file is allowed to hardcode a light-only colour.
 */

/** Soft airy atmospheric wash: accent glow at the top, fading into the theme background. */
@Composable
fun AiryBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val glow = (if (resolved.liteMode) 0.05f else 0.13f) * intensity
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top ambient glow, derived from the accent token.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = glow),
                        colors.accent.copy(alpha = glow * 0.35f),
                        colors.accent.copy(alpha = 0f)
                    ),
                    startY = 0f,
                    endY = size.height * 0.62f
                )
            )
            // Wide, very soft secondary bloom for depth in light mode and editions alike.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = glow * 0.55f),
                        colors.accent.copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.06f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.06f)
            )
        }
    }
}

/** Laurel wreath branches (drawn, token-tinted) used to flank the honest value pills. */
@Composable
fun LaurelWreath(
    modifier: Modifier = Modifier,
    tint: Color = ExecutingTheme.colors.textTertiary,
    mirrored: Boolean = false
) {
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        val stroke = 1.6.dp.toPx()
        val stem = Path().apply {
            moveTo(if (mirrored) w * 0.85f else w * 0.15f, h * 0.05f)
            quadraticTo(
                if (mirrored) w * 0.95f else w * 0.05f,
                h * 0.5f,
                if (mirrored) w * 0.8f else w * 0.2f,
                h * 0.95f
            )
        }
        drawPath(stem, color = tint.copy(alpha = 0.75f), style = Stroke(width = stroke, cap = StrokeCap.Round))
        // Leaves along the stem.
        val leaves = 6
        repeat(leaves) { i ->
            val t = (i + 1f) / (leaves + 1f)
            val x = if (mirrored) w * (0.85f - 0.05f * t - 0.15f * t) else w * (0.15f + 0.05f * t + 0.15f * t)
            val y = h * (0.08f + 0.84f * t)
            val r = (w * 0.13f)
            drawCircle(color = tint.copy(alpha = 0.55f), radius = r, center = Offset(x, y))
        }
    }
}

/** Honest value pill: laurel flanked row on a theme surface. */
@Composable
fun LaurelValuePill(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        LaurelWreath(modifier = Modifier.size(width = 20.dp, height = 44.dp), tint = colors.accent)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.width(12.dp))
        LaurelWreath(
            modifier = Modifier.size(width = 20.dp, height = 44.dp),
            tint = colors.accent,
            mirrored = true
        )
    }
}

/** 56dp accent pill CTA with a soft drop shadow and pressed feedback. */
@Composable
fun PremiumPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    height: Dp = 56.dp
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .then(
                if (resolved.shadowsEnabled && !colors.isDark) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        ambientColor = colors.accent.copy(alpha = 0.35f),
                        spotColor = colors.accent.copy(alpha = 0.45f)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.accent.copy(alpha = 0.45f),
            disabledContentColor = colors.onAccent.copy(alpha = 0.8f)
        )
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

/** Official Google "G" mark, drawn in its brand colours (neutral across themes). */
@Composable
fun GoogleGMark(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = s * 0.22f
        val inset = stroke / 2f
        val arcSize = androidx.compose.ui.geometry.Size(s - stroke, s - stroke)
        // Blue, red, yellow, green quarters of the G.
        drawArc(Color(0xFF4285F4), -35f, 100f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawArc(Color(0xFF34A853), 65f, 80f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        drawArc(Color(0xFFEA4335), 215f, 105f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        // The G's crossbar.
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(s * 0.52f, s * 0.42f),
            size = androidx.compose.ui.geometry.Size(s * 0.46f, stroke * 0.85f)
        )
    }
}

/**
 * Realistic phone frame with a floating Focus Shield dialog and an illustrated snoozing badge —
 * rendered entirely in Compose (no bitmap assets), so it adapts to every palette.
 */
@Composable
fun PhoneMockupCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    secondaryLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val frameShape = RoundedCornerShape(38.dp)
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .height(430.dp)
                .shadow(
                    elevation = if (colors.isDark) 18.dp else 24.dp,
                    shape = frameShape,
                    ambientColor = colors.textPrimary.copy(alpha = 0.10f),
                    spotColor = colors.textPrimary.copy(alpha = 0.16f)
                )
                .clip(frameShape)
                .background(colors.surfaceRecessed)
                .border(ExecutingBorders.standard, colors.border.copy(alpha = 0.55f), frameShape)
        ) {
            // Screen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(colors.background)
            ) {
                // Dynamic island
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .width(96.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(colors.textPrimary.copy(alpha = 0.88f))
                )

                // Floating focus-shield dialog
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(ExecutingRadii.cardLarge),
                    color = colors.surfaceElevated,
                    border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                    shadowElevation = if (ExecutingTheme.resolved.shadowsEnabled) 8.dp else 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = colors.accentSoft
                            ) {
                                Text(
                                    text = primaryLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = colors.surfaceRecessed
                            ) {
                                Text(
                                    text = secondaryLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Status bar hint
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "9:41",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textSecondary
                    )
                }

                // Shield state chip under the island, so the frame is not a half-empty screen.
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 52.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = colors.accentSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Text(
                            text = "Focus shield active",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                }

                // Bottom habit rows: what the shield is protecting.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MockupHabitRow(label = "Deep Work · 90 min", meta = "12 day streak")
                    MockupHabitRow(label = "Morning Pages", meta = "done today")
                }
            }
        }

        // Floating illustrated badge (snoozing app tile) overlapping the frame top-right.
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-6).dp, y = (-14).dp)
                .size(72.dp),
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(ExecutingBorders.hairline, colors.accent.copy(alpha = 0.28f)),
            shadowElevation = if (ExecutingTheme.resolved.shadowsEnabled) 12.dp else 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bedtime,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "z z",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textSecondary
                )
            }
        }
    }
}

/** Small habit row used inside the phone mockup (illustrative, not live data). */
@Composable
private fun MockupHabitRow(label: String, meta: String) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExecutingRadii.card),
        color = colors.surfaceRecessed
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
        }
    }
}

/** Full-width 72dp selection card used by the questionnaire. */
@Composable
fun PremiumSelectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.borderSubtle,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "selectionBorder"
    )
    val container by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.surface,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "selectionFill"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(ExecutingRadii.cardLarge))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ExecutingRadii.cardLarge),
        color = container,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (!selected && ExecutingTheme.resolved.shadowsEnabled) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                    .background(if (selected) colors.accent.copy(alpha = 0.18f) else colors.surfaceRecessed),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            // Animated circular check/radio.
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) Color.Transparent else colors.border,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = colors.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/** Slim 4dp step track with animated fill. */
@Composable
fun StepProgressTrack(
    step: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val target = ((step.toFloat()) / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = ExecutingMotionTokens.componentSpec(policy),
        label = "stepProgress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .background(colors.surfaceRecessed)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceAtLeast(0.0001f))
                .height(4.dp)
                .clip(RoundedCornerShape(ExecutingRadii.pill))
                .background(colors.accent)
        )
    }
}

/** One numbered step of the connected permission timeline. */
data class PermissionStep(val title: String, val body: String)

/** Connected numbered step timeline (blue pins joined by a soft vertical line). */
@Composable
fun ConnectedStepTimeline(
    steps: List<PermissionStep>,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onAccent
                        )
                    }
                    if (index != steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(52.dp)
                                .background(colors.accent.copy(alpha = 0.35f))
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (index == steps.lastIndex) 0.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = step.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}
