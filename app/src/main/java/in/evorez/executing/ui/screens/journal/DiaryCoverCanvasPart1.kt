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
                    Text(stringResource(R.string.ui_private_notebook),
                        color = Color(0xFFF3EFE6),
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compactMode) 11.sp else 14.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!compactMode) {
                        Spacer(Modifier.height(3.dp))
                        Text(stringResource(R.string.ui_tap_to_unlock),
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
internal fun PrivateSealedCoverLayer(spec: DiaryCoverSpec) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A1B1F), Color(0xFF101114))
            )
        )
        drawBookSpineAndEdges(spec.copy(hasElasticStrap = true, hasCornerProtectors = true), showBorder = true)
    }
}

internal fun DrawScope.drawBookSpineAndEdges(spec: DiaryCoverSpec, showBorder: Boolean) {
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

internal fun DrawScope.drawProceduralCover(spec: DiaryCoverSpec, ribbonColor: Color) {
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

internal fun DrawScope.drawMaterialTexture(material: DiaryCoverMaterialKind, isDark: Boolean) {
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
