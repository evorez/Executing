package com.evorez.executing.ui.rewards

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import com.evorez.executing.domain.rewards.PetSpeciesId
import kotlin.math.sin

/**
 * Decoupled UE5-style atmospheric scenic background layer rendered independently behind the 3D pet canvas.
 * Features volumetric god-rays, atmospheric horizon haze, soft bokeh dust motes, and multi-layered depth.
 * Never drawn when `showScenicBackdrop == false` (Home mini pet, gallery cards, evolution path, cutouts).
 */
@Composable
fun PetScenicBackdropLayer(
    species: PetSpeciesId,
    isDark: Boolean,
    timeSec: Float,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val s = minOf(w / 280f, h / 320f)
        when (species) {
            PetSpeciesId.CAT -> drawCozyCatBackdrop(path, w, h, s, isDark, timeSec)
            PetSpeciesId.KITSUNE -> drawSakuraShrineBackdrop(path, w, h, s, isDark, timeSec)
            PetSpeciesId.PANDA -> drawBambooGroveBackdrop(path, w, h, s, isDark, timeSec)
            PetSpeciesId.WOLF -> drawSnowMoonBackdrop(path, w, h, s, isDark, timeSec)
            PetSpeciesId.PHOENIX -> drawVolcanicSunriseBackdrop(path, w, h, s, isDark, timeSec)
            PetSpeciesId.DRAGON -> drawSkyAuroraBackdrop(path, w, h, s, isDark, timeSec)
        }
    }
}

private fun DrawScope.drawVolumetricGodRay(
    path: Path,
    originX: Float,
    originY: Float,
    endX: Float,
    endY: Float,
    widthTop: Float,
    widthBot: Float,
    color: Color
) {
    path.reset()
    path.moveTo(originX - widthTop * 0.5f, originY)
    path.lineTo(originX + widthTop * 0.5f, originY)
    path.lineTo(endX + widthBot * 0.5f, endY)
    path.lineTo(endX - widthBot * 0.5f, endY)
    path.close()
    drawPath(
        path,
        brush = Brush.linearGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            start = Offset(originX, originY),
            end = Offset(endX, endY)
        )
    )
}

private fun DrawScope.drawCozyCatBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF151226) else Color(0xFFFDF3E7)
        val skyBot = if (isDark) Color(0xFF282044) else Color(0xFFF5DBC3)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        val beamColor = if (isDark) Color(0xFFA78BFA) else Color(0xFFFDBA74)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(beamColor.copy(alpha = if (isDark) 0.24f else 0.40f), Color.Transparent),
                center = Offset(w * 0.72f, h * 0.24f),
                radius = w * 0.62f
            ),
            topLeft = Offset(w * 0.10f, -h * 0.14f),
            size = Size(w, h * 0.80f)
        )

        val frameCol = if (isDark) Color(0xFF332952) else Color(0xFFE7CEB8)
        val paneTop = h * 0.10f
        val paneLeft = w * 0.16f
        val paneW = w * 0.68f
        val paneH = h * 0.56f
        val glassTop = if (isDark) Color(0xFF11152D) else Color(0xFFFFF8EC)
        val glassBot = if (isDark) Color(0xFF24224A) else Color(0xFFFDE6C4)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(glassTop, glassBot)),
            topLeft = Offset(paneLeft, paneTop),
            size = Size(paneW, paneH),
            cornerRadius = CornerRadius(paneW * 0.45f, paneW * 0.45f)
        )
        drawRoundRect(
            color = frameCol.copy(alpha = 0.75f),
            topLeft = Offset(paneLeft, paneTop),
            size = Size(paneW, paneH),
            cornerRadius = CornerRadius(paneW * 0.45f, paneW * 0.45f),
            style = Stroke(width = 4.5f * s)
        )
        drawLine(frameCol.copy(alpha = 0.65f), Offset(w * 0.50f, paneTop + 4f * s), Offset(w * 0.50f, paneTop + paneH - 4f * s), 3.0f * s)
        drawLine(frameCol.copy(alpha = 0.65f), Offset(paneLeft + 4f * s, paneTop + paneH * 0.54f), Offset(paneLeft + paneW - 4f * s, paneTop + paneH * 0.54f), 3.0f * s)

        if (isDark) {
            val mx = w * 0.68f
            val my = h * 0.22f
            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.22f), 26f * s, Offset(mx, my))
            drawCircle(Color(0xFFFEF08A), 13f * s, Offset(mx, my))
            drawCircle(Color(0xFF141731), 10.5f * s, Offset(mx + 4.5f * s, my - 2.5f * s))
            for (i in 0..7) {
                val sx = paneLeft + paneW * (0.14f + (i * 0.11f) % 0.72f)
                val sy = paneTop + paneH * (0.16f + ((i * 3) % 5) * 0.12f)
                val tw = 0.35f + 0.55f * (0.5f + 0.5f * sin(timeSec * 2.1f + i * 1.3f))
                drawCircle(Color(0xFFFFF8DC).copy(alpha = tw), (1.3f + (i % 2) * 0.7f) * s, Offset(sx, sy))
            }
        } else {
            val sunX = w * 0.68f
            val sunY = h * 0.22f
            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.48f), 28f * s, Offset(sunX, sunY))
            drawCircle(Color(0xFFFFFBEB), 14f * s, Offset(sunX, sunY))
            drawVolumetricGodRay(path, sunX, sunY, w * 0.34f, h * 0.85f, 22f * s, 95f * s, Color(0xFFFEF08A).copy(alpha = 0.16f))
        }

        val sillCol = if (isDark) Color(0xFF231C3A) else Color(0xFFE6CCB2)
        val floorCol = if (isDark) Color(0xFF1A142D) else Color(0xFFDDB892)
        drawRect(sillCol, Offset(0f, h * 0.66f), Size(w, h * 0.08f))
        drawRect(
            brush = Brush.verticalGradient(listOf(floorCol, floorCol.copy(alpha = 0.85f))),
            topLeft = Offset(0f, h * 0.74f),
            size = Size(w, h * 0.26f)
        )

        // Depth-of-field bokeh dust motes
        for (i in 0..7) {
            val u = ((timeSec * 0.12f + i * 0.15f) % 1f)
            val mx = w * (0.12f + i * 0.11f) + sin(timeSec * 1.4f + i) * 9f * s
            val my = h * (0.84f - u * 0.70f)
            val moteCol = if (isDark) Color(0xFFFDE047) else Color(0xFFFBBF24)
            drawCircle(
                brush = Brush.radialGradient(listOf(moteCol.copy(alpha = (1f - u * 0.4f) * 0.55f), Color.Transparent)),
                radius = (4.2f + (i % 3) * 1.4f) * s,
                center = Offset(mx, my)
            )
        }
    }
}

private fun DrawScope.drawSakuraShrineBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF141828) else Color(0xFFF9EEF2)
        val skyBot = if (isDark) Color(0xFF261F34) else Color(0xFFFCE2EB)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDBA74).copy(alpha = if (isDark) 0.18f else 0.38f), Color.Transparent),
                center = Offset(w * 0.65f, h * 0.35f),
                radius = w * 0.56f
            ),
            topLeft = Offset(w * 0.12f, 0f),
            size = Size(w, h * 0.74f)
        )

        val hillFar = if (isDark) Color(0xFF1A2334) else Color(0xFFB5C4B7)
        val hillNear = if (isDark) Color(0xFF131E25) else Color(0xFF6E8971)
        path.reset()
        path.moveTo(0f, h * 0.56f)
        path.quadraticTo(w * 0.30f, h * 0.44f, w * 0.62f, h * 0.53f)
        path.quadraticTo(w * 0.84f, h * 0.45f, w, h * 0.54f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(hillFar, hillFar.copy(alpha = 0.65f))))

        path.reset()
        path.moveTo(0f, h * 0.66f)
        path.quadraticTo(w * 0.26f, h * 0.56f, w * 0.56f, h * 0.64f)
        path.quadraticTo(w * 0.82f, h * 0.55f, w, h * 0.65f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(hillNear, hillNear.copy(alpha = 0.8f))))

        val tx = w * 0.74f
        val ty = h * 0.36f
        val toriiCol = if (isDark) Color(0xFF8C1D24) else Color(0xFFB8282E)
        val toriiHi = if (isDark) Color(0xFFB92B32) else Color(0xFFDC3C42)
        drawRect(toriiCol, Offset(tx - 28f * s, ty), Size(7.5f * s, 80f * s))
        drawRect(toriiCol, Offset(tx + 20.5f * s, ty), Size(7.5f * s, 80f * s))
        path.reset()
        path.moveTo(tx - 44f * s, ty - 4f * s)
        path.quadraticTo(tx, ty + 3f * s, tx + 44f * s, ty - 4f * s)
        path.lineTo(tx + 41f * s, ty + 4f * s)
        path.quadraticTo(tx, ty + 9f * s, tx - 41f * s, ty + 4f * s)
        path.close()
        drawPath(path, color = toriiHi)
        drawRect(toriiCol, Offset(tx - 34f * s, ty + 14f * s), Size(68f * s, 6f * s))

        val lx = w * 0.16f
        val ly = h * 0.48f
        val stoneCol = if (isDark) Color(0xFF333A48) else Color(0xFF8A8E96)
        val lanternGlow = 0.32f + 0.08f * sin(timeSec * 3.1f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = lanternGlow), Color.Transparent)),
            radius = 38f * s,
            center = Offset(lx, ly + 10f * s)
        )
        drawRect(stoneCol, Offset(lx - 5f * s, ly + 22f * s), Size(10f * s, 50f * s))
        drawRect(stoneCol, Offset(lx - 12f * s, ly + 17f * s), Size(24f * s, 6f * s))
        drawRect(Color(0xFFF59E0B), Offset(lx - 8f * s, ly + 3f * s), Size(16f * s, 14f * s))
        drawCircle(Color(0xFFFEF08A), radius = 5f * s, center = Offset(lx, ly + 10f * s))
        path.reset()
        path.moveTo(lx - 16f * s, ly + 4f * s)
        path.quadraticTo(lx, ly - 10f * s, lx + 16f * s, ly + 4f * s)
        path.close()
        drawPath(path, color = stoneCol)

        val streamCol = if (isDark) Color(0xFF1A3A52) else Color(0xFF79B3CF)
        val mossCol = if (isDark) Color(0xFF1B3529) else Color(0xFF4B7A4E)
        path.reset()
        path.moveTo(w * 0.56f, h * 0.72f)
        path.quadraticTo(w * 0.80f, h * 0.76f, w, h * 0.74f)
        path.lineTo(w, h)
        path.lineTo(w * 0.42f, h)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(streamCol, streamCol.copy(alpha = 0.75f))))
        val rippleShift = sin(timeSec * 1.8f) * 4f * s
        drawOval(Color(0xFFE0F2FE).copy(alpha = 0.36f), Offset(w * 0.76f + rippleShift, h * 0.85f), Size(26f * s, 4f * s))
        drawOval(Color(0xFFE0F2FE).copy(alpha = 0.28f), Offset(w * 0.68f - rippleShift, h * 0.92f), Size(32f * s, 4.5f * s))

        path.reset()
        path.moveTo(0f, h * 0.74f)
        path.quadraticTo(w * 0.28f, h * 0.70f, w * 0.60f, h * 0.80f)
        path.quadraticTo(w * 0.74f, h * 0.88f, w * 0.64f, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(mossCol, mossCol.copy(alpha = 0.85f))))

        val branchCol = if (isDark) Color(0xFF362328) else Color(0xFF5E3D37)
        path.reset()
        path.moveTo(-6f * s, h * 0.14f)
        path.quadraticTo(w * 0.24f, h * 0.12f, w * 0.46f, h * 0.04f)
        drawPath(path, color = branchCol, style = Stroke(width = 6.5f * s, cap = StrokeCap.Round))
        val blossoms = listOf(
            Triple(0.08f, 0.08f, 20f), Triple(0.18f, 0.06f, 23f), Triple(0.30f, 0.05f, 19f),
            Triple(0.15f, 0.14f, 18f), Triple(0.26f, 0.13f, 20f)
        )
        for ((bx, by, br) in blossoms) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFBCFE8), Color(0xFFF472B6).copy(alpha = 0.55f), Color.Transparent)),
                radius = br * 1.25f * s,
                center = Offset(w * bx, h * by)
            )
        }

        for (i in 0..7) {
            val u = ((timeSec * 0.14f + i * 0.16f) % 1f)
            val px = (w * (0.14f + i * 0.12f) + sin(timeSec * 1.4f + i) * 14f * s) % w
            val py = u * h * 0.88f
            withTransform({ rotate(degrees = timeSec * 40f + i * 50f, pivot = Offset(px, py)) }) {
                drawOval(
                    color = Color(0xFFFBCFE8).copy(alpha = (1f - u * 0.6f) * 0.85f),
                    topLeft = Offset(px - 4.5f * s, py - 2.5f * s),
                    size = Size(9f * s, 5f * s)
                )
            }
        }
    }
}

private fun DrawScope.drawBambooGroveBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF0A1B14) else Color(0xFFE7F5E3)
        val skyBot = if (isDark) Color(0xFF122C20) else Color(0xFFD0EAD2)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        val sunAlpha = if (isDark) 0.16f else 0.38f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = sunAlpha), Color.Transparent),
                center = Offset(w * 0.72f, h * 0.18f),
                radius = w * 0.64f
            ),
            topLeft = Offset(w * 0.10f, -h * 0.2f),
            size = Size(w, h * 0.82f)
        )
        drawVolumetricGodRay(path, w * 0.72f, -10f, w * 0.30f, h * 0.86f, 24f * s, 110f * s, Color(0xFFFEF08A).copy(alpha = if (isDark) 0.08f else 0.16f))

        val streamCol = if (isDark) Color(0xFF19404A) else Color(0xFF81C3D7)
        val mossCol = if (isDark) Color(0xFF173620) else Color(0xFF4D7C3E)
        path.reset()
        path.moveTo(w * 0.62f, h * 0.60f)
        path.quadraticTo(w * 0.82f, h * 0.66f, w, h * 0.64f)
        path.lineTo(w, h)
        path.lineTo(w * 0.45f, h)
        path.close()
        drawPath(path, color = streamCol)
        val foamShift = sin(timeSec * 2.2f) * 3f * s
        drawOval(Color.White.copy(alpha = 0.45f), Offset(w * 0.78f + foamShift, h * 0.72f), Size(24f * s, 5f * s))
        drawOval(Color.White.copy(alpha = 0.35f), Offset(w * 0.70f - foamShift, h * 0.84f), Size(28f * s, 5f * s))

        val stalks = listOf(0.08f, 0.15f, 0.22f, 0.90f)
        val bamCol = if (isDark) Color(0xFF2E5C27) else Color(0xFF5D9436)
        val bamNode = if (isDark) Color(0xFF1A3A15) else Color(0xFF3E6B20)
        for ((idx, bx) in stalks.withIndex()) {
            val sway = sin(timeSec * 1.1f + idx) * 4f * s
            val xPos = w * bx
            path.reset()
            path.moveTo(xPos, h)
            path.quadraticTo(xPos + sway * 0.5f, h * 0.5f, xPos + sway, -10f)
            drawPath(path, color = bamCol, style = Stroke(width = (8f - idx * 0.8f) * s))
            for (ny in listOf(0.22f, 0.44f, 0.66f, 0.86f)) {
                drawLine(bamNode, Offset(xPos - 5f * s + sway * (1f - ny), h * ny), Offset(xPos + 5f * s + sway * (1f - ny), h * ny), 2f * s)
            }
        }

        path.reset()
        path.moveTo(0f, h * 0.75f)
        path.quadraticTo(w * 0.32f, h * 0.71f, w * 0.64f, h * 0.81f)
        path.lineTo(w * 0.60f, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = mossCol)

        for (i in 0..5) {
            val u = ((timeSec * 0.12f + i * 0.19f) % 1f)
            val lx = w * (0.16f + i * 0.14f) + sin(timeSec * 1.3f + i) * 10f * s
            val ly = u * h * 0.82f
            drawOval(Color(0xFFBEF264).copy(alpha = (1f - u * 0.5f) * 0.65f), Offset(lx, ly), Size(8f * s, 3.6f * s))
        }
    }
}

private fun DrawScope.drawSnowMoonBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF0A162B) else Color(0xFFDBEAFE)
        val skyBot = if (isDark) Color(0xFF1A2D4A) else Color(0xFFBFDBFE)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        val mx = w * 0.80f
        val my = h * 0.16f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE).copy(alpha = if (isDark) 0.28f else 0.48f), Color.Transparent)),
            radius = 52f * s,
            center = Offset(mx, my)
        )
        drawCircle(Color(0xFFF8FAFC), 21f * s, Offset(mx, my))
        drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.35f), 5f * s, Offset(mx - 6f * s, my - 3f * s))

        for (i in 0..9) {
            val sx = w * (0.08f + (i * 0.092f) % 0.85f)
            val sy = h * (0.06f + ((i * 7) % 10) * 0.028f)
            val tw = 0.35f + 0.55f * (0.5f + 0.5f * sin(timeSec * 2.2f + i * 1.4f))
            drawCircle(Color.White.copy(alpha = tw), (1.4f + (i % 2) * 0.8f) * s, Offset(sx, sy))
        }

        val peakCol = if (isDark) Color(0xFF1E324F) else Color(0xFF93C5FD)
        val snowCap = if (isDark) Color(0xFFCBD5E1) else Color(0xFFF8FAFC)
        path.reset()
        path.moveTo(0f, h * 0.62f)
        path.lineTo(w * 0.22f, h * 0.36f)
        path.lineTo(w * 0.44f, h * 0.54f)
        path.lineTo(w * 0.68f, h * 0.34f)
        path.lineTo(w, h * 0.58f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(peakCol, peakCol.copy(alpha = 0.7f))))

        path.reset()
        path.moveTo(w * 0.14f, h * 0.45f)
        path.lineTo(w * 0.22f, h * 0.36f)
        path.lineTo(w * 0.30f, h * 0.44f)
        path.close()
        drawPath(path, color = snowCap.copy(alpha = 0.72f))

        path.reset()
        path.moveTo(w * 0.58f, h * 0.43f)
        path.lineTo(w * 0.68f, h * 0.34f)
        path.lineTo(w * 0.78f, h * 0.42f)
        path.close()
        drawPath(path, color = snowCap.copy(alpha = 0.72f))

        val groundCol = if (isDark) Color(0xFF1E3148) else Color(0xFFEFF6FF)
        path.reset()
        path.moveTo(0f, h * 0.74f)
        path.quadraticTo(w * 0.50f, h * 0.68f, w, h * 0.74f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = groundCol)

        val pineCol = if (isDark) Color(0xFF0F2233) else Color(0xFF475569)
        for (px in listOf(0.08f, 0.92f)) {
            val tx = w * px
            path.reset()
            path.moveTo(tx, h * 0.46f)
            path.lineTo(tx - 18f * s, h * 0.74f)
            path.lineTo(tx + 18f * s, h * 0.74f)
            path.close()
            drawPath(path, color = pineCol)
        }

        for (i in 0..9) {
            val u = ((timeSec * 0.16f + i * 0.12f) % 1f)
            val fx = (w * (0.06f + i * 0.10f) + sin(timeSec * 1.2f + i) * 10f * s) % w
            val fy = u * h * 0.90f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = (1f - u * 0.4f) * 0.8f), Color.Transparent)),
                radius = (2.6f + (i % 2) * 1.2f) * s,
                center = Offset(fx, fy)
            )
        }
    }
}

private fun DrawScope.drawVolcanicSunriseBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF28121E) else Color(0xFFFB923C)
        val skyBot = if (isDark) Color(0xFF542024) else Color(0xFFFDE68A)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        val sunX = w * 0.80f
        val sunY = h * 0.34f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFEF08A).copy(alpha = 0.34f), Color.Transparent)),
            radius = 68f * s,
            center = Offset(sunX, sunY)
        )
        drawCircle(Color(0xFFFEF9C3), 18f * s, Offset(sunX, sunY))
        drawVolumetricGodRay(path, sunX, sunY, w * 0.44f, h * 0.85f, 20f * s, 96f * s, Color(0xFFFEF08A).copy(alpha = 0.14f))

        val vx = w * 0.24f
        val vy = h * 0.26f
        val volCol = if (isDark) Color(0xFF23131A) else Color(0xFF573634)
        path.reset()
        path.moveTo(-20f, h * 0.72f)
        path.lineTo(vx - 16f * s, vy)
        path.lineTo(vx + 16f * s, vy)
        path.lineTo(w * 0.56f, h * 0.72f)
        path.close()
        drawPath(path, color = volCol)

        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFF7A2F).copy(alpha = 0.35f), Color.Transparent)),
            radius = 28f * s,
            center = Offset(vx, vy)
        )
        drawOval(Color(0xFFFF7A2F), Offset(vx - 14f * s, vy - 4f * s), Size(28f * s, 8f * s))
        path.reset()
        path.moveTo(vx, vy + 2f * s)
        path.quadraticTo(vx + 12f * s, vy + 36f * s, vx + 6f * s, vy + 68f * s)
        drawPath(path, color = Color(0xFFFF7A2F).copy(alpha = 0.85f), style = Stroke(2.4f * s, cap = StrokeCap.Round))

        val cliffCol = if (isDark) Color(0xFF170E14) else Color(0xFF422C2A)
        path.reset()
        path.moveTo(0f, h * 0.72f)
        path.quadraticTo(w * 0.45f, h * 0.66f, w, h * 0.75f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = cliffCol)

        for (i in 0..9) {
            val u = ((timeSec * 0.22f + i * 0.12f) % 1f)
            val ex = w * (0.10f + i * 0.09f) + sin(timeSec * 2.1f + i) * 10f * s
            val ey = h * (0.90f - u * 0.82f)
            val emberCol = if (i % 2 == 0) Color(0xFFFEF08A) else Color(0xFFFF6B1A)
            drawCircle(
                brush = Brush.radialGradient(listOf(emberCol.copy(alpha = (1f - u) * 0.9f), Color.Transparent)),
                radius = (3.4f + (i % 2) * 1.4f) * s,
                center = Offset(ex, ey)
            )
        }
    }
}

private fun DrawScope.drawSkyAuroraBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF0A242E) else Color(0xFFA7F3D0)
        val skyBot = if (isDark) Color(0xFF134048) else Color(0xFFDBEAFE)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        val shift = sin(timeSec * 0.9f) * 14f * s
        path.reset()
        path.moveTo(0f, h * 0.24f + shift)
        path.cubicTo(w * 0.30f, h * 0.12f - shift, w * 0.68f, h * 0.34f + shift, w, h * 0.16f - shift * 0.5f)
        drawPath(
            path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF34D399).copy(alpha = if (isDark) 0.28f else 0.38f),
                    Color(0xFF22D3EE).copy(alpha = if (isDark) 0.28f else 0.38f),
                    Color(0xFFA78BFA).copy(alpha = if (isDark) 0.22f else 0.30f)
                )
            ),
            style = Stroke(width = 28f * s, cap = StrokeCap.Round)
        )

        val islandCol = if (isDark) Color(0xFF1D4D54) else Color(0xFF6EE7B7)
        for ((ix, iy, ir) in listOf(Triple(0.18f, 0.36f, 22f), Triple(0.84f, 0.30f, 18f))) {
            val fx = w * ix
            val fy = h * iy + sin(timeSec * 1.4f + ix * 5f) * 3f * s
            path.reset()
            path.moveTo(fx - ir * s, fy)
            path.lineTo(fx + ir * s, fy)
            path.lineTo(fx, fy + ir * 0.85f * s)
            path.close()
            drawPath(path, color = islandCol.copy(alpha = 0.72f))
            drawOval(Color(0xFF34D399).copy(alpha = 0.65f), Offset(fx - ir * s, fy - 4f * s), Size(ir * 2f * s, 8f * s))
        }

        val cloudCol = if (isDark) Color(0xFF1A464D) else Color(0xFFECFDF5)
        drawOval(cloudCol, Offset(-20f * s, h * 0.72f), Size(w * 0.6f, h * 0.35f))
        drawOval(cloudCol, Offset(w * 0.45f, h * 0.70f), Size(w * 0.65f, h * 0.38f))

        for (i in 0..7) {
            val u = ((timeSec * 0.14f + i * 0.15f) % 1f)
            val mx = w * (0.10f + i * 0.12f) + sin(timeSec * 1.6f + i) * 8f * s
            val my = h * (0.85f - u * 0.75f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF5EEAD4).copy(alpha = (1f - u) * 0.72f), Color.Transparent)),
                radius = (3.4f + (i % 2) * 1.4f) * s,
                center = Offset(mx, my)
            )
        }
    }
}
