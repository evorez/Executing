package `in`.evorez.executing.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ExecutingProgressRing(
    progress: Float,
    centerLabel: String,
    centerSubLabel: String? = null,
    size: Dp = 100.dp,
    strokeWidth: Dp = 7.dp,
    trackColor: Color = ExecutingTheme.colors.surfaceMuted,
    progressColor: Color = ExecutingTheme.colors.accent
) {
    val policy = ExecutingTheme.motionPolicy
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ExecutingMotionTokens.contentSpec(policy),
        label = "ringProgress"
    )
    val colors = ExecutingTheme.colors

    Box(
        modifier = Modifier
            .size(size)
            .semantics {
                contentDescription = "$centerLabel ${centerSubLabel.orEmpty()}".trim()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = androidx.compose.ui.geometry.Size(
                this.size.width - inset * 2f,
                this.size.height - inset * 2f
            )
            val arcTopLeft = Offset(inset, inset)

            // Subtle precision ticks around outer edge
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f
            val innerR = outerR - 2.2.dp.toPx()
            for (i in 0 until 24) {
                val angle = Math.toRadians((i * 15.0) - 90.0)
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val tickAlpha = if (i % 6 == 0) 0.42f else 0.18f
                drawLine(
                    color = colors.textTertiary.copy(alpha = tickAlpha),
                    start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                    end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                    strokeWidth = if (i % 6 == 0) 1.2.dp.toPx() else 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animated > 0.005f) {
                // Soft glow under active arc
                drawArc(
                    color = progressColor.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to progressColor.copy(alpha = 0.82f),
                        0.75f to progressColor,
                        1.0f to progressColor
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = strokeWidth + 8.dp)
        ) {
            if (centerLabel.isNotBlank()) {
                ExecutingAnimatedCounter(
                    valueText = centerLabel,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
            }
            if (!centerSubLabel.isNullOrBlank()) {
                Text(
                    text = centerSubLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                    color = colors.textTertiary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ExecutingEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    // P3: clean white surface + single CTA (no tinted block crowding light mode).
    ExecutingCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(vertical = 22.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!resolved.liteMode) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = colors.accent.copy(alpha = 0.08f),
                            radius = size.minDimension * 0.48f
                        )
                        drawCircle(
                            color = colors.accent.copy(alpha = 0.20f),
                            radius = size.minDimension * 0.44f,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                                    0f
                                )
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(ExecutingBorders.hairline, colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.textPrimary,
                        contentColor = colors.background
                    ),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val vPad = (ExecutingTheme.density.sectionSpacing * 0.4f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = vPad, bottom = vPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ExecutingConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    // P16: UIAlertController, not AlertDialog. Centred title/message block over a hairline, then
    // two equal-width actions separated by a hairline — the layout people recognise as iOS.
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 270.dp, max = 340.dp),
            shape = ExecutingIOS.dialogShape(),
            color = colors.surfaceElevated,
            tonalElevation = 0.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (message.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ExecutingBorders.hairline)
                        .background(colors.border)
                )
                Row(modifier = Modifier.height(44.dp)) {
                    IosAlertAction(
                        label = "Cancel",
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                    Box(
                        modifier = Modifier
                            .width(ExecutingBorders.hairline)
                            .fillMaxHeight()
                            .background(colors.border)
                    )
                    IosAlertAction(
                        label = confirmLabel,
                        color = if (isDestructive) colors.danger else colors.accent,
                        modifier = Modifier.weight(1f),
                        onClick = onConfirm
                    )
                }
            }
        }
    }
}

@Composable
internal fun IosAlertAction(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ExecutingPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val policy = ExecutingTheme.motionPolicy
    val bg by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.surface,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.background else colors.textSecondary,
        animationSpec = ExecutingMotionTokens.microSpec(policy),
        label = "chipFg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, targetScale = 0.95f)
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = bg,
        border = BorderStroke(
            width = ExecutingBorders.hairline,
            color = if (selected) colors.textPrimary else colors.borderSubtle
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ExecutingSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    // P16: UIKit secondary action — 50dp capsule with a hairline edge, not Material's 40dp box.
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ExecutingIOS.controlHeight),
        border = BorderStroke(ExecutingBorders.hairline, colors.border),
        shape = RoundedCornerShape(ExecutingRadii.pill),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(text = label, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun executingTextFieldColors(): TextFieldColors {
    val colors = ExecutingTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.textPrimary,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.textPrimary,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accent,
        focusedPlaceholderColor = colors.textTertiary,
        unfocusedPlaceholderColor = colors.textTertiary
    )
}

val ExecutingBrandRed = Color(0xFFEF232C)

/**
 * Formats any text containing "EXECUTING" with the 'X' highlighted in [redColor].
 */
fun executingWordmark(
    text: String = "EXECUTING",
    redColor: Color = ExecutingBrandRed,
    baseColor: Color? = null
): AnnotatedString = buildAnnotatedString {
    if (baseColor != null) {
        pushStyle(SpanStyle(color = baseColor))
    }
    append(text)
    if (baseColor != null) {
        pop()
    }
    var searchFrom = 0
    while (true) {
        val idx = text.indexOf("EXECUTING", startIndex = searchFrom, ignoreCase = true)
        if (idx < 0) break
        addStyle(
            style = SpanStyle(color = redColor, fontWeight = FontWeight.Bold),
            start = idx + 1,
            end = idx + 2
        )
        searchFrom = idx + 9
    }
}

/**
 * Top header bar container that anchors the brand lockup on the left,
 * optional rank badge dead-center of the screen (immediately left of the
 * right-side dark/light mode toggle), and action controls on the right.
 */
@Composable
fun ExecutingHeaderBarRow(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 8.dp,
    leftContent: @Composable (maxLeftWidth: Dp) -> Unit,
    centerBadge: (@Composable () -> Unit)? = null,
    rightContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    SubcomposeLayout(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) { constraints ->
        val totalWidth = constraints.maxWidth
        val gapPx = with(density) { 6.dp.roundToPx() }
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val rightPlaceables = subcompose("right", rightContent).map { it.measure(looseConstraints) }
        val rightWidth = rightPlaceables.maxOfOrNull { it.width } ?: 0
        val rightHeight = rightPlaceables.maxOfOrNull { it.height } ?: 0

        val centerPlaceables = if (centerBadge != null) {
            subcompose("center", centerBadge).map { it.measure(looseConstraints) }
        } else {
            emptyList()
        }
        val centerWidth = centerPlaceables.maxOfOrNull { it.width } ?: 0
        val centerHeight = centerPlaceables.maxOfOrNull { it.height } ?: 0

        val leftMaxPx = (totalWidth - rightWidth - centerWidth - if (centerWidth > 0) gapPx * 2 else gapPx)
            .coerceAtLeast(with(density) { 100.dp.roundToPx() })
        val leftMaxDp = with(density) { leftMaxPx.toDp() }
        val leftConstraints = looseConstraints.copy(maxWidth = leftMaxPx)
        val leftPlaceables = subcompose("left") { leftContent(leftMaxDp) }.map { it.measure(leftConstraints) }
        val leftWidth = leftPlaceables.maxOfOrNull { it.width } ?: 0
        val leftHeight = leftPlaceables.maxOfOrNull { it.height } ?: 0

        val layoutHeight = maxOf(leftHeight, centerHeight, rightHeight, constraints.minHeight)

        layout(totalWidth, layoutHeight) {
            leftPlaceables.forEach { placeable ->
                placeable.placeRelative(0, (layoutHeight - placeable.height) / 2)
            }
            rightPlaceables.forEach { placeable ->
                placeable.placeRelative(totalWidth - placeable.width, (layoutHeight - placeable.height) / 2)
            }
            if (centerPlaceables.isNotEmpty()) {
                val minCenterX = leftWidth + gapPx
                val maxCenterX = (totalWidth - rightWidth - centerWidth - gapPx).coerceAtLeast(minCenterX)
                val centerX = ((totalWidth - centerWidth) / 2).coerceIn(minCenterX, maxCenterX)
                centerPlaceables.forEach { placeable ->
                    placeable.placeRelative(centerX, (layoutHeight - placeable.height) / 2)
                }
            }
        }
    }
}

/**
 * Shared top-left brand lockup across all themes:
 * Executing's original E-check logo + sleek "EXECUTING" wordmark with signature red 'X'.
 * Responds to tight available widths (320dp/360dp/large font scales) without clipping.
 */
@Composable
fun ExecutingTopLeftBrand(
    modifier: Modifier = Modifier,
    editionSuffix: String? = null,
    textColor: Color = ExecutingTheme.colors.textPrimary,
    redColor: Color = ExecutingBrandRed,
    pillContainerColor: Color = ExecutingTheme.colors.accentSoft,
    pillBorderColor: Color = ExecutingTheme.colors.accentBorder,
    pillTextColor: Color = ExecutingTheme.colors.accent,
    iconSize: Dp = 36.dp,
    fontSize: TextUnit = 17.5.sp,
    letterSpacing: TextUnit = 0.85.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    stackEditionPillBelow: Boolean = false,
    maxWidth: Dp = Dp.Unspecified
) {
    val density = LocalDensity.current
    val fontScale = density.fontScale.coerceAtLeast(1f)
    val tightWidth = maxWidth != Dp.Unspecified && maxWidth < 156.dp
    val veryTightWidth = maxWidth != Dp.Unspecified && maxWidth < 132.dp
    val resolvedIconSize = when {
        veryTightWidth -> (iconSize * 0.78f).coerceAtLeast(28.dp)
        tightWidth -> (iconSize * 0.88f).coerceAtLeast(31.dp)
        else -> iconSize
    }
    val rawWordmarkSp = when {
        veryTightWidth -> (fontSize.value * 0.78f).coerceAtLeast(12.5f)
        tightWidth -> (fontSize.value * 0.88f).coerceAtLeast(14f)
        else -> fontSize.value
    }
    // Keep header wordmark legible without overflowing on extreme accessibility font scales
    val cappedWordmarkSp = if (fontScale > 1.2f) {
        (rawWordmarkSp / (fontScale / 1.15f)).coerceAtLeast(13f)
    } else {
        rawWordmarkSp
    }
    val resolvedLetterSpacing = if (tightWidth) 0.4.sp else letterSpacing

    // Suppress unused-parameter warnings while preserving binary-compatible signature
    @Suppress("UNUSED_VARIABLE")
    val _ignoredPillColors = Triple(pillContainerColor, pillBorderColor, pillTextColor)
    @Suppress("UNUSED_VARIABLE")
    val _ignoredSuffix = editionSuffix to stackEditionPillBelow

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(resolvedIconSize)
                .clip(CircleShape)
                .background(Color(0xFF000000)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.executing_logo),
                contentDescription = stringResource(R.string.a11y_executing_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(resolvedIconSize * 0.78f)
                    .clip(CircleShape)
            )
        }
        Text(
            text = executingWordmark("EXECUTING", redColor = redColor),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = cappedWordmarkSp.sp,
                letterSpacing = resolvedLetterSpacing,
                fontWeight = fontWeight
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/**
 * Shared circular Profile Photo avatar button for top headers across themes.
 */
@Composable
fun ExecutingHeaderAvatarButton(
    profilePhotoPath: String,
    userName: String = "",
    size: Dp = 36.dp,
    containerColor: Color,
    borderColor: Color,
    borderWidth: Dp = 1.dp,
    tint: Color,
    contentDescription: String = "Profile",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var avatarBitmap by remember(profilePhotoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profilePhotoPath) {
        avatarBitmap = if (profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(profilePhotoPath)
            }
        } else {
            null
        }
    }
    val initial = remember(userName) {
        userName.trim().firstOrNull()?.uppercase() ?: ""
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        val bmp = avatarBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (initial.isNotEmpty()) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.38f).sp
                ),
                color = tint
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.AccountCircle,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

/**
 * Subtle animated habit-rhythm indicator linking the onboarding flow to each edition's default Home screen.
 */
@Composable
fun HabitRhythmPulsePill(
    completed: Int,
    total: Int,
    accent: Color,
    surfaceColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val animatePulse = `in`.evorez.executing.ui.theme.rememberLifecycleAnimationActive()
    val phase = if (animatePulse) {
        val pulseTransition = rememberInfiniteTransition(label = "habit_rhythm_pulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_phase"
        ).value
    } else 0f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = surfaceColor,
        border = BorderStroke(0.7.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(3) { idx ->
                val dist = if (!animatePulse) 1f else kotlin.math.abs(phase - idx.toFloat()).coerceAtMost(1f)
                val dotAlpha = if (!animatePulse) 0.7f else (0.35f + (1f - dist) * 0.65f)
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = dotAlpha))
                )
            }
            Spacer(Modifier.width(2.dp))
            Text(
                text = if (total == 0) "Ready" else "$completed/$total",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}
