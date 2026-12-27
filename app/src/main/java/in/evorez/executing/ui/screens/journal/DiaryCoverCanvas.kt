package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.DiaryCoverArtworkKind
import `in`.evorez.executing.domain.model.DiaryCoverCatalog
import `in`.evorez.executing.domain.model.DiaryCoverMaterialKind
import `in`.evorez.executing.domain.model.DiaryCoverSpec
import `in`.evorez.executing.domain.model.DiaryCustomCoverConfig
import `in`.evorez.executing.domain.model.DiaryFontCategory
import `in`.evorez.executing.domain.model.DiaryTitleAlignment
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.ui.theme.ExecutingFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun resolveDiaryFontFamily(category: DiaryFontCategory): FontFamily = when (category) {
    DiaryFontCategory.DEFAULT -> ExecutingFonts.ManropeFamily
    DiaryFontCategory.ELEGANT_SERIF -> ExecutingFonts.SourceSerif4Family
    DiaryFontCategory.HANDWRITING -> ExecutingFonts.PatrickHandFamily
    DiaryFontCategory.CLEAN_SANS -> ExecutingFonts.InterFamily
    DiaryFontCategory.MONOSPACE -> ExecutingFonts.IbmPlexMonoFamily
}

fun parseCustomCoverConfig(rawJson: String): DiaryCustomCoverConfig {
    if (rawJson.isBlank() || rawJson == "{}") return DiaryCustomCoverConfig()
    return runCatching {
        Json { ignoreUnknownKeys = true }.decodeFromString<DiaryCustomCoverConfig>(rawJson)
    }.getOrDefault(DiaryCustomCoverConfig())
}

@Composable
fun DiaryCoverCanvas(
    title: String,
    subtitle: String = "",
    coverId: String,
    customCoverPath: String = "",
    customCoverConfig: DiaryCustomCoverConfig = DiaryCustomCoverConfig(),
    ribbonColorHex: Long? = null,
    isLocked: Boolean = false,
    isUnlocked: Boolean = true,
    isPinned: Boolean = false,
    isFavorite: Boolean = false,
    compactMode: Boolean = false,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val spec = remember(coverId) { DiaryCoverCatalog.findById(coverId) }
    val hideDetailsForPrivacy = isLocked && !isUnlocked
    val effectiveRibbonColor = Color(ribbonColorHex ?: spec.defaultRibbonHex)

    var customBitmap by remember(customCoverPath, hideDetailsForPrivacy) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(customCoverPath, hideDetailsForPrivacy) {
        if (customCoverPath.isBlank() || hideDetailsForPrivacy) {
            customBitmap = null
        } else {
            val loaded = withContext(Dispatchers.IO) {
                DiaryMediaStorage.decodeBoundedBitmap(
                    context = context,
                    relativePath = customCoverPath,
                    maxDimensionPx = 900,
                    isEncryptedFile = false
                )
            }
            customBitmap = loaded
        }
    }

    val shape = RoundedCornerShape(
        topStart = 4.dp,
        bottomStart = 4.dp,
        topEnd = cornerRadius,
        bottomEnd = cornerRadius
    )

    Box(
        modifier = modifier
            .aspectRatio(0.71f)
            .shadow(elevation = if (compactMode) 4.dp else 9.dp, shape = shape, clip = false)
    ) {
        // Protruding bottom bookmark ribbon
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = if (compactMode) 10.dp else 18.dp)
                .width(if (compactMode) 8.dp else 12.dp)
                .height(if (compactMode) 12.dp else 18.dp)
                .background(
                    effectiveRibbonColor,
                    RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
                )
        )

        // Main notebook board
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (compactMode) 4.dp else 7.dp)
                .clip(shape)
        ) {
            val bitmap = customBitmap
            if (hideDetailsForPrivacy) {
                // Sealed privacy cover: obscures custom cover image, title, and subtitle
                PrivateSealedCoverLayer(spec = spec)
            } else if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val z = customCoverConfig.cropZoom.coerceIn(1f, 3f)
                            scaleX = z
                            scaleY = z
                            translationX = customCoverConfig.cropOffsetX * size.width * 0.35f
                            translationY = customCoverConfig.cropOffsetY * size.height * 0.35f
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color.Black.copy(alpha = customCoverConfig.imageDimming.coerceIn(0f, 0.7f))
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBookSpineAndEdges(spec, customCoverConfig.showDecorativeBorder)
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawProceduralCover(spec = spec, ribbonColor = effectiveRibbonColor)
                }
            }

            // Cover Typography / Title Plaque
            if (hideDetailsForPrivacy) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compactMode) 10.dp else 18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.a11y_locked_notebook),
                            tint = Color(0xFFE7D3A3),
                            modifier = Modifier
                                .padding(if (compactMode) 8.dp else 12.dp)
                                .size(if (compactMode) 18.dp else 26.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Private Notebook",
                        color = Color(0xFFF3EFE6),
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compactMode) 11.sp else 14.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!compactMode) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Tap to unlock",
                            color = Color(0xFFBEB7A8),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val showTitle = bitmap == null || customCoverConfig.titleVisible
                if (showTitle) {
                    val titleColor = if (bitmap != null) Color(customCoverConfig.textColorHex) else Color(spec.titleColorHex)
                    val fontFam = if (bitmap != null) {
                        resolveDiaryFontFamily(customCoverConfig.fontCategory)
                    } else {
                        ExecutingFonts.SourceSerif4Family
                    }
                    val align = if (bitmap != null) {
                        when (customCoverConfig.titleAlignment) {
                            DiaryTitleAlignment.LEFT -> TextAlign.Start
                            DiaryTitleAlignment.CENTER -> TextAlign.Center
                            DiaryTitleAlignment.RIGHT -> TextAlign.End
                        }
                    } else {
                        TextAlign.Center
                    }
                    val horizontalAlign = when (align) {
                        TextAlign.Start -> Alignment.Start
                        TextAlign.End -> Alignment.End
                        else -> Alignment.CenterHorizontally
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = if (compactMode) 14.dp else 24.dp,
                                end = if (compactMode) 10.dp else 16.dp,
                                top = if (compactMode) 14.dp else 26.dp,
                                bottom = if (compactMode) 12.dp else 20.dp
                            ),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = horizontalAlign
                    ) {
                        // Top status badges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = stringResource(R.string.a11y_pinned),
                                    tint = Color(spec.foilHex).copy(alpha = 0.9f),
                                    modifier = Modifier.size(if (compactMode) 12.dp else 15.dp)
                                )
                            }
                            if (isFavorite) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = stringResource(R.string.a11y_favorite),
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(if (compactMode) 12.dp else 15.dp)
                                )
                            }
                            if (isLocked) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.a11y_protected),
                                    tint = Color(spec.foilHex),
                                    modifier = Modifier.size(if (compactMode) 12.dp else 15.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = horizontalAlign
                        ) {
                            Text(
                                text = title.ifBlank { "My Diary" },
                                color = titleColor,
                                fontFamily = fontFam,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (compactMode) 12.sp else 16.sp,
                                lineHeight = if (compactMode) 15.sp else 20.sp,
                                textAlign = align,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank() && !compactMode) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = subtitle,
                                    color = titleColor.copy(alpha = 0.72f),
                                    fontFamily = ExecutingFonts.InterFamily,
                                    fontSize = 10.sp,
                                    textAlign = align,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Subtle bottom edition/folio mark
                        Text(
                            text = if (spec.number == 30) "EVOREZ" else "•",
                            color = Color(spec.foilHex).copy(alpha = 0.72f),
                            fontSize = if (compactMode) 7.sp else 9.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateSealedCoverLayer(spec: DiaryCoverSpec) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A1B1F), Color(0xFF101114))
            )
        )
        drawBookSpineAndEdges(spec.copy(hasElasticStrap = true, hasCornerProtectors = true), showBorder = true)
    }
}

private fun DrawScope.drawBookSpineAndEdges(spec: DiaryCoverSpec, showBorder: Boolean) {
    val w = size.width
    val h = size.height
    val spineW = w * 0.085f

    // Spine shadow & crease
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(spec.spineColorHex).copy(alpha = 0.75f),
                Color.Black.copy(alpha = 0.25f),
                Color.Black.copy(alpha = 0f)
            ),
            startX = 0f,
            endX = spineW * 1.45f
        ),
        size = Size(spineW * 1.45f, h)
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.35f),
        start = Offset(spineW, 0f),
        end = Offset(spineW, h),
        strokeWidth = 2f
    )
    drawLine(
        color = Color.White.copy(alpha = 0.14f),
        start = Offset(spineW + 2f, 0f),
        end = Offset(spineW + 2f, h),
        strokeWidth = 1f
    )

    // Spine stitching
    if (spec.hasSpineStitching) {
        drawLine(
            color = Color(spec.foilHex).copy(alpha = 0.32f),
            start = Offset(spineW * 0.5f, h * 0.06f),
            end = Offset(spineW * 0.5f, h * 0.94f),
            strokeWidth = 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
    }

    // Subtle paper edge on right
    drawRect(
        color = Color(0xFFF3ECE0).copy(alpha = 0.22f),
        topLeft = Offset(w - 3.5f, 4f),
        size = Size(3.5f, h - 8f)
    )

    if (showBorder) {
        val inset = w * 0.075f
        drawRoundRect(
            color = Color(spec.foilHex).copy(alpha = 0.45f),
            topLeft = Offset(spineW + inset * 0.55f, inset),
            size = Size(w - spineW - inset * 1.45f, h - inset * 2f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.5f)
        )
    }
}

private fun DrawScope.drawProceduralCover(spec: DiaryCoverSpec, ribbonColor: Color) {
    val w = size.width
    val h = size.height

    // Base cover gradient
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(spec.baseColorHex), Color(spec.secondaryColorHex)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Material texture layer
    drawMaterialTexture(spec.material, spec.isDarkCover)

    // Artwork layer (distinct per cover)
    drawCoverArtwork(spec, ribbonColor)

    // Spine, stitching, paper edge & optional frame
    drawBookSpineAndEdges(spec, showBorder = true)

    // Corner protectors
    if (spec.hasCornerProtectors) {
        val cornerLen = w * 0.11f
        val foil = Color(spec.foilHex)
        // Top-right corner triangle
        drawPath(
            Path().apply {
                moveTo(w - cornerLen, 0f)
                lineTo(w, 0f)
                lineTo(w, cornerLen)
                close()
            },
            color = foil.copy(alpha = 0.72f)
        )
        // Bottom-right corner triangle
        drawPath(
            Path().apply {
                moveTo(w - cornerLen, h)
                lineTo(w, h)
                lineTo(w, h - cornerLen)
                close()
            },
            color = foil.copy(alpha = 0.72f)
        )
    }

    // Elastic closure strap
    if (spec.hasElasticStrap) {
        val strapX = w * 0.85f
        val strapW = w * 0.042f
        drawRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(strapX + 2f, 0f),
            size = Size(strapW, h)
        )
        drawRect(
            color = if (spec.number == 30) Color(0xFFFF2E3B).copy(alpha = 0.85f) else Color(spec.secondaryColorHex).copy(alpha = 0.9f),
            topLeft = Offset(strapX, 0f),
            size = Size(strapW, h)
        )
    }
}

private fun DrawScope.drawMaterialTexture(material: DiaryCoverMaterialKind, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val tint = if (isDark) Color.White else Color.Black
    when (material) {
        DiaryCoverMaterialKind.LEATHER_GRAIN -> {
            val step = (w / 14f).coerceAtLeast(8f)
            var y = step * 0.5f
            var row = 0
            while (y < h) {
                var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
                while (x < w) {
                    drawCircle(
                        color = tint.copy(alpha = 0.03f),
                        radius = step * 0.22f,
                        center = Offset(x, y)
                    )
                    x += step
                }
                y += step * 0.85f
                row++
            }
        }
        DiaryCoverMaterialKind.LINEN_WEAVE, DiaryCoverMaterialKind.CLOTH_HARDCOVER -> {
            val step = 10f
            var x = 0f
            while (x < w) {
                drawLine(tint.copy(alpha = 0.035f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(tint.copy(alpha = 0.03f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }
        }
        DiaryCoverMaterialKind.KRAFT_FIBER -> {
            for (i in 0 until 45) {
                val fx = ((i * 73) % 100) / 100f * w
                val fy = ((i * 137) % 100) / 100f * h
                drawLine(
                    color = tint.copy(alpha = 0.055f),
                    start = Offset(fx, fy),
                    end = Offset(fx + 9f, fy + ((i % 5) - 2) * 2f),
                    strokeWidth = 1.1f
                )
            }
        }
        DiaryCoverMaterialKind.MARBLE_VEIN -> {
            for (i in 0 until 4) {
                val p = Path().apply {
                    moveTo(0f, h * (0.2f + i * 0.2f))
                    cubicTo(w * 0.35f, h * (0.1f + i * 0.18f), w * 0.65f, h * (0.35f + i * 0.15f), w, h * (0.25f + i * 0.18f))
                }
                drawPath(p, color = Color(0xFFB87061).copy(alpha = 0.14f), style = Stroke(width = 2.2f))
            }
        }
        DiaryCoverMaterialKind.DEEP_COSMOS -> {
            for (i in 0 until 32) {
                val sx = ((i * 97 + 13) % 100) / 100f * w
                val sy = ((i * 53 + 29) % 100) / 100f * h
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 4 == 0) 0.55f else 0.22f),
                    radius = if (i % 5 == 0) 2.2f else 1.2f,
                    center = Offset(sx, sy)
                )
            }
        }
        DiaryCoverMaterialKind.WOOD_ANTIQUE -> {
            var y = 8f
            while (y < h) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.08f),
                    start = Offset(0f, y),
                    end = Offset(w, y + 6f),
                    strokeWidth = 1.4f
                )
                y += 14f
            }
        }
        DiaryCoverMaterialKind.SILK_SATIN, DiaryCoverMaterialKind.METALLIC_FOIL -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.05f)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h * 0.6f)
                )
            )
        }
        DiaryCoverMaterialKind.MATTE_PAPER -> Unit
    }
}

private fun DrawScope.drawCoverArtwork(spec: DiaryCoverSpec, ribbonColor: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.54f
    val cy = h * 0.34f
    val accent = Color(spec.accentHex)
    val foil = Color(spec.foilHex)

    when (spec.artwork) {
        DiaryCoverArtworkKind.CLASSIC_BORDER -> {
            drawRoundRect(
                color = foil.copy(alpha = 0.42f),
                topLeft = Offset(w * 0.18f, h * 0.13f),
                size = Size(w * 0.7f, h * 0.28f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.6f)
            )
        }
        DiaryCoverArtworkKind.LINEN_MONOGRAM -> {
            drawCircle(
                color = foil.copy(alpha = 0.50f),
                radius = w * 0.12f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.8f)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.25f),
                topLeft = Offset(cx - w * 0.08f, cy - w * 0.08f),
                size = Size(w * 0.16f, w * 0.16f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.2f)
            )
        }
        DiaryCoverArtworkKind.CHAMPAGNE_FRAME -> {
            drawRoundRect(
                color = foil.copy(alpha = 0.56f),
                topLeft = Offset(w * 0.17f, h * 0.12f),
                size = Size(w * 0.72f, h * 0.76f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 1.8f)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.21f, h * 0.15f),
                size = Size(w * 0.64f, h * 0.70f),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 1.0f)
            )
        }
        DiaryCoverArtworkKind.KRAFT_STAMP -> {
            drawCircle(
                color = foil.copy(alpha = 0.35f),
                radius = w * 0.15f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.4f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.25f),
                radius = w * 0.11f,
                center = Offset(cx + 4f, cy - 3f),
                style = Stroke(width = 1.4f)
            )
        }
        DiaryCoverArtworkKind.COFFEE_STEAM_RING -> {
            drawCircle(
                color = accent.copy(alpha = 0.38f),
                radius = w * 0.14f,
                center = Offset(cx, cy + h * 0.04f),
                style = Stroke(width = 2.8f)
            )
            for (i in -1..1) {
                val sx = cx + i * w * 0.055f
                val steam = Path().apply {
                    moveTo(sx, cy - h * 0.05f)
                    quadraticTo(sx - w * 0.03f, cy - h * 0.11f, sx + w * 0.02f, cy - h * 0.17f)
                }
                drawPath(steam, color = foil.copy(alpha = 0.5f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
            }
        }
        DiaryCoverArtworkKind.CREST_BOOKPLATE -> {
            drawRoundRect(
                color = foil.copy(alpha = 0.55f),
                topLeft = Offset(cx - w * 0.24f, cy - h * 0.11f),
                size = Size(w * 0.48f, h * 0.22f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.32f),
                radius = w * 0.08f,
                center = Offset(cx, cy - h * 0.13f)
            )
        }
        DiaryCoverArtworkKind.ROYAL_EMERALD_CREST -> {
            val diamond = Path().apply {
                moveTo(cx, cy - h * 0.14f)
                lineTo(cx + w * 0.20f, cy)
                lineTo(cx, cy + h * 0.14f)
                lineTo(cx - w * 0.20f, cy)
                close()
            }
            drawPath(diamond, color = foil.copy(alpha = 0.62f), style = Stroke(width = 2.2f))
            drawCircle(color = accent.copy(alpha = 0.42f), radius = w * 0.055f, center = Offset(cx, cy))
        }
        DiaryCoverArtworkKind.MINIMAL_RULE -> {
            drawLine(foil.copy(alpha = 0.55f), Offset(w * 0.22f, h * 0.24f), Offset(w * 0.84f, h * 0.24f), strokeWidth = 1.6f)
            drawLine(foil.copy(alpha = 0.28f), Offset(w * 0.22f, h * 0.78f), Offset(w * 0.84f, h * 0.78f), strokeWidth = 1.1f)
        }
        DiaryCoverArtworkKind.BOTANICAL_VINE -> {
            val stem = Path().apply {
                moveTo(cx, h * 0.42f)
                quadraticTo(cx - w * 0.06f, h * 0.26f, cx + w * 0.05f, h * 0.14f)
            }
            drawPath(stem, color = foil.copy(alpha = 0.65f), style = Stroke(width = 2f, cap = StrokeCap.Round))
            for (i in 0 until 5) {
                val ly = h * (0.18f + i * 0.045f)
                val lx = cx + if (i % 2 == 0) -w * 0.055f else w * 0.055f
                drawOval(
                    color = accent.copy(alpha = 0.5f),
                    topLeft = Offset(lx - w * 0.03f, ly - h * 0.015f),
                    size = Size(w * 0.06f, h * 0.03f)
                )
            }
        }
        DiaryCoverArtworkKind.BOTANICAL_GARDEN -> {
            for (i in -1..1) {
                val sx = cx + i * w * 0.11f
                drawLine(foil.copy(alpha = 0.52f), Offset(sx, h * 0.40f), Offset(sx, h * 0.19f), strokeWidth = 1.6f)
                drawCircle(accent.copy(alpha = 0.55f), radius = w * 0.045f, center = Offset(sx, h * 0.17f))
                drawCircle(foil.copy(alpha = 0.8f), radius = w * 0.014f, center = Offset(sx, h * 0.17f))
            }
        }
        DiaryCoverArtworkKind.LAVENDER_SPRIG -> {
            val stem = Path().apply {
                moveTo(cx - w * 0.03f, h * 0.42f)
                lineTo(cx + w * 0.03f, h * 0.15f)
            }
            drawPath(stem, color = foil.copy(alpha = 0.55f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
            for (i in 0 until 7) {
                val py = h * (0.15f + i * 0.03f)
                val px = cx + (if (i % 2 == 0) -w * 0.035f else w * 0.035f)
                drawCircle(accent.copy(alpha = 0.72f), radius = w * 0.024f, center = Offset(px, py))
            }
        }
        DiaryCoverArtworkKind.OBSIDIAN_FOIL_SEAL -> {
            drawCircle(color = foil.copy(alpha = 0.75f), radius = w * 0.13f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
            drawCircle(color = accent.copy(alpha = 0.45f), radius = w * 0.09f, center = Offset(cx, cy), style = Stroke(width = 1.4f))
        }
        DiaryCoverArtworkKind.VICTORIAN_FILIGREE -> {
            drawRoundRect(
                color = foil.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.16f, h * 0.10f),
                size = Size(w * 0.74f, h * 0.80f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 2f)
            )
            drawCircle(foil.copy(alpha = 0.45f), radius = w * 0.10f, center = Offset(cx, cy), style = Stroke(width = 1.8f))
        }
        DiaryCoverArtworkKind.SAKURA_BRANCH -> {
            val branch = Path().apply {
                moveTo(w * 0.15f, h * 0.22f)
                quadraticTo(w * 0.45f, h * 0.18f, w * 0.82f, h * 0.30f)
            }
            drawPath(branch, color = foil.copy(alpha = 0.55f), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
            listOf(Offset(0.35f, 0.20f), Offset(0.55f, 0.21f), Offset(0.72f, 0.27f), Offset(0.64f, 0.15f)).forEach { p ->
                drawCircle(accent.copy(alpha = 0.65f), radius = w * 0.032f, center = Offset(w * p.x, h * p.y))
                drawCircle(foil.copy(alpha = 0.85f), radius = w * 0.01f, center = Offset(w * p.x, h * p.y))
            }
        }
        DiaryCoverArtworkKind.CHERRY_NIGHT_LANTERN -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(foil.copy(alpha = 0.45f), foil.copy(alpha = 0f)),
                    center = Offset(w * 0.72f, h * 0.23f),
                    radius = w * 0.22f
                ),
                radius = w * 0.22f,
                center = Offset(w * 0.72f, h * 0.23f)
            )
            drawLine(foil.copy(alpha = 0.6f), Offset(w * 0.72f, h * 0.08f), Offset(w * 0.72f, h * 0.17f), strokeWidth = 1.5f)
            drawOval(
                color = accent.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.66f, h * 0.17f),
                size = Size(w * 0.12f, h * 0.11f)
            )
        }
        DiaryCoverArtworkKind.GALAXY_NEBULA -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.48f), accent.copy(alpha = 0f)),
                    center = Offset(cx, cy),
                    radius = w * 0.38f
                ),
                radius = w * 0.38f,
                center = Offset(cx, cy)
            )
        }
        DiaryCoverArtworkKind.AURORA_RIBBONS -> {
            for (i in 0 until 3) {
                val yOff = h * (0.17f + i * 0.06f)
                val ribbon = Path().apply {
                    moveTo(w * 0.14f, yOff)
                    quadraticTo(w * 0.42f, yOff - h * 0.06f, w * 0.66f, yOff + h * 0.02f)
                    quadraticTo(w * 0.80f, yOff + h * 0.05f, w * 0.92f, yOff - h * 0.02f)
                }
                drawPath(
                    ribbon,
                    color = (if (i % 2 == 0) accent else foil).copy(alpha = 0.42f),
                    style = Stroke(width = 7f, cap = StrokeCap.Round)
                )
            }
        }
        DiaryCoverArtworkKind.ROSE_GOLD_MARBLE -> {
            drawRoundRect(
                color = foil.copy(alpha = 0.65f),
                topLeft = Offset(cx - w * 0.24f, cy - h * 0.08f),
                size = Size(w * 0.48f, h * 0.18f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 2f)
            )
        }
        DiaryCoverArtworkKind.MOONLIT_PEAKS -> {
            drawCircle(color = foil.copy(alpha = 0.85f), radius = w * 0.08f, center = Offset(w * 0.72f, h * 0.20f))
            val mountain1 = Path().apply {
                moveTo(w * 0.12f, h * 0.44f)
                lineTo(w * 0.40f, h * 0.26f)
                lineTo(w * 0.68f, h * 0.44f)
                close()
            }
            val mountain2 = Path().apply {
                moveTo(w * 0.42f, h * 0.44f)
                lineTo(w * 0.68f, h * 0.29f)
                lineTo(w * 0.94f, h * 0.44f)
                close()
            }
            drawPath(mountain1, color = accent.copy(alpha = 0.55f))
            drawPath(mountain2, color = foil.copy(alpha = 0.32f))
        }
        DiaryCoverArtworkKind.GOLDEN_CONSTELLATIONS -> {
            val stars = listOf(
                Offset(cx - w * 0.16f, cy - h * 0.08f),
                Offset(cx - w * 0.03f, cy - h * 0.13f),
                Offset(cx + w * 0.11f, cy - h * 0.05f),
                Offset(cx + w * 0.02f, cy + h * 0.08f),
                Offset(cx - w * 0.13f, cy + h * 0.06f)
            )
            for (i in 0 until stars.lastIndex) {
                drawLine(foil.copy(alpha = 0.45f), stars[i], stars[i + 1], strokeWidth = 1.3f)
            }
            stars.forEach { s ->
                drawCircle(foil.copy(alpha = 0.9f), radius = 3.2f, center = s)
            }
        }
        DiaryCoverArtworkKind.CELESTIAL_SUN_MOON -> {
            drawCircle(foil.copy(alpha = 0.7f), radius = w * 0.14f, center = Offset(cx, cy), style = Stroke(width = 1.6f))
            for (i in 0 until 8) {
                val angle = (i * 45.0) * PI / 180.0
                val sx = cx + cos(angle).toFloat() * w * 0.14f
                val sy = cy + sin(angle).toFloat() * w * 0.14f
                val ex = cx + cos(angle).toFloat() * w * 0.21f
                val ey = cy + sin(angle).toFloat() * w * 0.21f
                drawLine(foil.copy(alpha = 0.65f), Offset(sx, sy), Offset(ex, ey), strokeWidth = 1.6f)
            }
        }
        DiaryCoverArtworkKind.OCEAN_WAVES -> {
            for (i in 0 until 4) {
                val yBase = h * (0.24f + i * 0.05f)
                val wave = Path().apply {
                    moveTo(w * 0.14f, yBase)
                    quadraticTo(w * 0.38f, yBase - h * 0.03f, w * 0.56f, yBase)
                    quadraticTo(w * 0.74f, yBase + h * 0.03f, w * 0.90f, yBase)
                }
                drawPath(wave, color = foil.copy(alpha = 0.45f - i * 0.07f), style = Stroke(width = 2f))
            }
        }
        DiaryCoverArtworkKind.TRAVEL_COMPASS -> {
            drawCircle(foil.copy(alpha = 0.6f), radius = w * 0.15f, center = Offset(cx, cy), style = Stroke(width = 1.8f))
            drawLine(foil.copy(alpha = 0.8f), Offset(cx, cy - w * 0.19f), Offset(cx, cy + w * 0.19f), strokeWidth = 1.8f)
            drawLine(foil.copy(alpha = 0.8f), Offset(cx - w * 0.19f, cy), Offset(cx + w * 0.19f, cy), strokeWidth = 1.8f)
        }
        DiaryCoverArtworkKind.ACADEMIA_ARCH -> {
            drawRoundRect(
                color = foil.copy(alpha = 0.52f),
                topLeft = Offset(cx - w * 0.22f, h * 0.14f),
                size = Size(w * 0.44f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                style = Stroke(width = 2f)
            )
        }
        DiaryCoverArtworkKind.ANTIQUE_SPINE_BANDS -> {
            for (i in 0 until 4) {
                val ry = h * (0.18f + i * 0.20f)
                drawRect(
                    color = foil.copy(alpha = 0.5f),
                    topLeft = Offset(0f, ry),
                    size = Size(w * 0.11f, h * 0.025f)
                )
            }
        }
        DiaryCoverArtworkKind.EXECUTIVE_CHEVRON -> {
            drawLine(accent.copy(alpha = 0.6f), Offset(w * 0.14f, h * 0.32f), Offset(cx, h * 0.22f), strokeWidth = 2.2f)
            drawLine(accent.copy(alpha = 0.6f), Offset(cx, h * 0.22f), Offset(w * 0.90f, h * 0.32f), strokeWidth = 2.2f)
        }
        DiaryCoverArtworkKind.AUTUMN_LEAVES -> {
            listOf(Offset(0.45f, 0.20f), Offset(0.62f, 0.28f), Offset(0.50f, 0.35f)).forEach { p ->
                drawOval(
                    color = accent.copy(alpha = 0.72f),
                    topLeft = Offset(w * p.x - w * 0.04f, h * p.y - h * 0.02f),
                    size = Size(w * 0.08f, h * 0.04f)
                )
            }
        }
        DiaryCoverArtworkKind.EVOREZ_SIGNATURE -> {
            // Precision Obsidian Monolith with Signature Crimson X & Gold Frame
            drawRoundRect(
                color = foil.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.15f, h * 0.09f),
                size = Size(w * 0.75f, h * 0.82f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 1.6f)
            )
            val r = w * 0.11f
            drawLine(
                color = Color(0xFFFF2E3B),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = foil,
                start = Offset(cx + r, cy - r),
                end = Offset(cx - r, cy + r),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = foil.copy(alpha = 0.38f),
                radius = r * 1.45f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
        }
    }
    // Keep ribbonColor referenced cleanly
    if (ribbonColor.alpha > 0f) {
        drawRect(
            color = ribbonColor.copy(alpha = 0.18f),
            topLeft = Offset(w * 0.82f, h - 3f),
            size = Size(w * 0.06f, 3f)
        )
    }
}
