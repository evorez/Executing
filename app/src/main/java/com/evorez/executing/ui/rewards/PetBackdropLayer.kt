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
 * Completely decoupled scenic background layer rendered independently behind the 3D pet canvas.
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

private fun DrawScope.drawCozyCatBackdrop(
    path: Path,
    w: Float,
    h: Float,
    s: Float,
    isDark: Boolean,
    timeSec: Float
) {
    clipRect(0f, 0f, w, h) {
        val skyTop = if (isDark) Color(0xFF1A162D) else Color(0xFFFDF3E7)
        val skyBot = if (isDark) Color(0xFF2B2246) else Color(0xFFF6DFCA)
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)), size = Size(w, h))

        // Soft warm sunbeam or crescent twilight glow behind window
        val beamColor = if (isDark) Color(0xFFA78BFA) else Color(0xFFFDBA74)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(beamColor.copy(alpha = if (isDark) 0.22f else 0.36f), Color.Transparent),
                center = Offset(w * 0.72f, h * 0.24f),
                radius = w * 0.58f
            ),
            topLeft = Offset(w * 0.14f, -h * 0.12f),
            size = Size(w, h * 0.78f)
        )

        // Distant arched garden window frame
        val frameCol = if (isDark) Color(0xFF332952) else Color(0xFFE7CEB8)
        val paneTop = h * 0.10f
        val paneLeft = w * 0.16f
        val paneW = w * 0.68f
        val paneH = h * 0.56f
        val glassTop = if (isDark) Color(0xFF141832) else Color(0xFFFFF8EC)
        val glassBot = if (isDark) Color(0xFF28264E) else Color(0xFFFDE6C4)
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
        // Cross mullions
        drawLine(
            color = frameCol.copy(alpha = 0.65f),
            start = Offset(w * 0.50f, paneTop + 4f * s),
            end = Offset(w * 0.50f, paneTop + paneH - 4f * s),
            strokeWidth = 3.0f * s
        )
        drawLine(
            color = frameCol.copy(alpha = 0.65f),
            start = Offset(paneLeft + 4f * s, paneTop + paneH * 0.54f),
            end = Offset(paneLeft + paneW - 4f * s, paneTop + paneH * 0.54f),
            strokeWidth = 3.0f * s
        )

        if (isDark) {
            // Crescent moon & stars inside window pane
            val mx = w * 0.68f
            val my = h * 0.22f
            drawCircle(Color(0xFFFEF08A), 13f * s, Offset(mx, my))
            drawCircle(Color(0xFF171A36), 10.5f * s, Offset(mx + 4.5f * s, my - 2.5f * s))
            for (i in 0..7) {
                val sx = paneLeft + paneW * (0.14f + (i * 0.11f) % 0.72f)
                val sy = paneTop + paneH * (0.16f + ((i * 3) % 5) * 0.12f)
                val tw = 0.35f + 0.55f * (0.5f + 0.5f * sin(timeSec * 2.1f + i * 1.3f))
                drawCircle(Color(0xFFFFF8DC).copy(alpha = tw), (1.3f + (i % 2) * 0.7f) * s, Offset(sx, sy))
            }
        } else {
            // Soft warm sunlight rays
            val sunX = w * 0.68f
            val sunY = h * 0.22f
            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.45f), 26f * s, Offset(sunX, sunY))
            drawCircle(Color(0xFFFFFBEB), 14f * s, Offset(sunX, sunY))
        }

        // Cozy window sill & warm floor terrace
        val sillCol = if (isDark) Color(0xFF231C3A) else Color(0xFFE6CCB2)
        val floorCol = if (isDark) Color(0xFF1C1630) else Color(0xFFDDB892)
        drawRect(sillCol, Offset(0f, h * 0.66f), Size(w, h * 0.08f))
        path.reset()
        path.moveTo(0f, h * 0.74f)
        path.lineTo(w, h * 0.74f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = floorCol)

        // Drifting golden dust motes / fireflies
        for (i in 0..6) {
            val u = ((timeSec * 0.13f + i * 0.16f) % 1f)
            val mx = w * (0.14f + i * 0.12f) + sin(timeSec * 1.4f + i) * 9f * s
            val my = h * (0.82f - u * 0.68f)
            val moteCol = if (isDark) Color(0xFFFDE047) else Color(0xFFFBBF24)
            drawCircle(
                color = moteCol.copy(alpha = (1f - u * 0.5f) * 0.55f),
                radius = (1.7f + (i % 2) * 0.9f) * s,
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
        val skyTop = if (isDark) Color(0xFF161A2B) else Color(0xFFF9EEF2)
        val skyBot = if (isDark) Color(0xFF282236) else Color(0xFFFBE3EC)
        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyBot)),
            size = Size(w, h)
        )

        // Warm misty horizon glow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDBA74).copy(alpha = if (isDark) 0.16f else 0.34f), Color.Transparent),
                center = Offset(w * 0.65f, h * 0.35f),
                radius = w * 0.5f
            ),
            topLeft = Offset(w * 0.15f, 0f),
            size = Size(w, h * 0.7f)
        )

        // Distant hills
        val hillFar = if (isDark) Color(0xFF1A2334) else Color(0xFFB5C4B7)
        val hillNear = if (isDark) Color(0xFF131E25) else Color(0xFF6E8971)
        path.reset()
        path.moveTo(0f, h * 0.56f)
        path.quadraticTo(w * 0.30f, h * 0.44f, w * 0.62f, h * 0.53f)
        path.quadraticTo(w * 0.84f, h * 0.45f, w, h * 0.54f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = hillFar)

        path.reset()
        path.moveTo(0f, h * 0.66f)
        path.quadraticTo(w * 0.26f, h * 0.56f, w * 0.56f, h * 0.64f)
        path.quadraticTo(w * 0.82f, h * 0.55f, w, h * 0.65f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = hillNear)

        // Torii Gate (right background)
        val tx = w * 0.74f
        val ty = h * 0.36f
        val toriiCol = if (isDark) Color(0xFF8C1D24) else Color(0xFFB8282E)
        val toriiHi = if (isDark) Color(0xFFB92B32) else Color(0xFFDC3C42)
        drawRect(toriiCol, topLeft = Offset(tx - 28f * s, ty), size = Size(7.5f * s, 80f * s))
        drawRect(toriiCol, topLeft = Offset(tx + 20.5f * s, ty), size = Size(7.5f * s, 80f * s))
        path.reset()
        path.moveTo(tx - 44f * s, ty - 4f * s)
        path.quadraticTo(tx, ty + 3f * s, tx + 44f * s, ty - 4f * s)
        path.lineTo(tx + 41f * s, ty + 4f * s)
        path.quadraticTo(tx, ty + 9f * s, tx - 41f * s, ty + 4f * s)
        path.close()
        drawPath(path, color = toriiHi)
        drawRect(toriiCol, topLeft = Offset(tx - 34f * s, ty + 14f * s), size = Size(68f * s, 6f * s))

        // Glowing Stone Lantern (tōrō) on left
        val lx = w * 0.16f
        val ly = h * 0.48f
        val stoneCol = if (isDark) Color(0xFF333A48) else Color(0xFF8A8E96)
        val lanternGlow = 0.28f + 0.08f * sin(timeSec * 3.1f)
        drawCircle(color = Color(0xFFFBBF24).copy(alpha = lanternGlow), radius = 28f * s, center = Offset(lx, ly + 10f * s))
        drawRect(stoneCol, topLeft = Offset(lx - 5f * s, ly + 22f * s), size = Size(10f * s, 50f * s))
        drawRect(stoneCol, topLeft = Offset(lx - 12f * s, ly + 17f * s), size = Size(24f * s, 6f * s))
        drawRect(Color(0xFFF59E0B), topLeft = Offset(lx - 8f * s, ly + 3f * s), size = Size(16f * s, 14f * s))
        drawCircle(Color(0xFFFEF08A), radius = 5f * s, center = Offset(lx, ly + 10f * s))
        path.reset()
        path.moveTo(lx - 16f * s, ly + 4f * s)
        path.quadraticTo(lx, ly - 10f * s, lx + 16f * s, ly + 4f * s)
        path.close()
        drawPath(path, color = stoneCol)

        // Stream & mossy ledge
        val streamCol = if (isDark) Color(0xFF1A3A52) else Color(0xFF79B3CF)
        val mossCol = if (isDark) Color(0xFF1B3529) else Color(0xFF4B7A4E)
        path.reset()
        path.moveTo(w * 0.56f, h * 0.72f)
        path.quadraticTo(w * 0.80f, h * 0.76f, w, h * 0.74f)
        path.lineTo(w, h)
        path.lineTo(w * 0.42f, h)
        path.close()
        drawPath(path, color = streamCol)
        val rippleShift = sin(timeSec * 1.8f) * 4f * s
        drawOval(Color(0xFFE0F2FE).copy(alpha = 0.36f), topLeft = Offset(w * 0.76f + rippleShift, h * 0.85f), size = Size(26f * s, 4f * s))
        drawOval(Color(0xFFE0F2FE).copy(alpha = 0.28f), topLeft = Offset(w * 0.68f - rippleShift, h * 0.92f), size = Size(32f * s, 4.5f * s))

        path.reset()
        path.moveTo(0f, h * 0.74f)
        path.quadraticTo(w * 0.28f, h * 0.70f, w * 0.60f, h * 0.80f)
        path.quadraticTo(w * 0.74f, h * 0.88f, w * 0.64f, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = mossCol)

        // Sakura branch & blossoms (top left)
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
            drawCircle(Color(0xFFF472B6).copy(alpha = 0.70f), radius = br * s, center = Offset(w * bx, h * by))
            drawCircle(Color(0xFFFBCFE8).copy(alpha = 0.82f), radius = br * 0.62f * s, center = Offset(w * bx + 3f * s, h * by - 2f * s))
        }

        // Animated drifting cherry blossom petals
        for (i in 0..6) {
            val u = ((timeSec * 0.14f + i * 0.17f) % 1f)
            val px = (w * (0.14f + i * 0.13f) + sin(timeSec * 1.4f + i) * 14f * s) % w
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

        // Golden sunlight glow streaming through canopy
        val sunAlpha = if (isDark) 0.14f else 0.34f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = sunAlpha), Color.Transparent),
                center = Offset(w * 0.72f, h * 0.18f),
                radius = w * 0.6f
            ),
            topLeft = Offset(w * 0.12f, -h * 0.2f),
            size = Size(w, h * 0.8f)
        )

        // Cascading forest waterfall & mossy rocks on right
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

        // Swaying Bamboo Stalks on left & far right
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

        // Mossy grass bank
        path.reset()
        path.moveTo(0f, h * 0.75f)
        path.quadraticTo(w * 0.32f, h * 0.71f, w * 0.64f, h * 0.81f)
        path.lineTo(w * 0.60f, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = mossCol)

        // Drifting golden sunlit bamboo leaves/motes
        for (i in 0..4) {
            val u = ((timeSec * 0.12f + i * 0.21f) % 1f)
            val lx = w * (0.18f + i * 0.16f) + sin(timeSec * 1.3f + i) * 10f * s
            val ly = u * h * 0.82f
            drawOval(
                color = Color(0xFFBEF264).copy(alpha = (1f - u * 0.5f) * 0.65f),
                topLeft = Offset(lx, ly),
                size = Size(8f * s, 3.6f * s)
            )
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

        // Full Moon top-right + moonlight halo
        val mx = w * 0.80f
        val my = h * 0.16f
        drawCircle(Color(0xFFE0F2FE).copy(alpha = if (isDark) 0.18f else 0.35f), 42f * s, Offset(mx, my))
        drawCircle(Color(0xFFF8FAFC), 21f * s, Offset(mx, my))
        drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.35f), 5f * s, Offset(mx - 6f * s, my - 3f * s))

        // Twinkling stars
        for (i in 0..9) {
            val sx = w * (0.08f + (i * 0.092f) % 0.85f)
            val sy = h * (0.06f + ((i * 7) % 10) * 0.028f)
            val tw = 0.35f + 0.55f * (0.5f + 0.5f * sin(timeSec * 2.2f + i * 1.4f))
            drawCircle(Color.White.copy(alpha = tw), (1.4f + (i % 2) * 0.8f) * s, Offset(sx, sy))
        }

        // Snowy alpine peaks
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
        drawPath(path, color = peakCol)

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

        // Snow-dusted ground slope + pine silhouettes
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

        // Animated falling snowflakes
        for (i in 0..8) {
            val u = ((timeSec * 0.16f + i * 0.13f) % 1f)
            val fx = (w * (0.06f + i * 0.11f) + sin(timeSec * 1.2f + i) * 10f * s) % w
            val fy = u * h * 0.90f
            drawCircle(Color.White.copy(alpha = (1f - u * 0.4f) * 0.75f), (1.8f + (i % 2) * 0.9f) * s, Offset(fx, fy))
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

        // Rising golden sun + rays on right
        val sunX = w * 0.80f
        val sunY = h * 0.34f
        drawCircle(Color(0xFFFEF08A).copy(alpha = 0.24f), 58f * s, Offset(sunX, sunY))
        drawCircle(Color(0xFFFEF9C3), 18f * s, Offset(sunX, sunY))

        // Volcano cone on left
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

        // Glowing lava crater + lava vein
        drawOval(Color(0xFFFF7A2F), Offset(vx - 14f * s, vy - 4f * s), Size(28f * s, 8f * s))
        path.reset()
        path.moveTo(vx, vy + 2f * s)
        path.quadraticTo(vx + 12f * s, vy + 36f * s, vx + 6f * s, vy + 68f * s)
        drawPath(path, color = Color(0xFFFF7A2F).copy(alpha = 0.85f), style = Stroke(2.4f * s, cap = StrokeCap.Round))

        // Distant mountain ridge + rocky cliff ledge
        val cliffCol = if (isDark) Color(0xFF170E14) else Color(0xFF422C2A)
        path.reset()
        path.moveTo(0f, h * 0.72f)
        path.quadraticTo(w * 0.45f, h * 0.66f, w, h * 0.75f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        drawPath(path, color = cliffCol)

        // Animated rising glowing embers
        for (i in 0..8) {
            val u = ((timeSec * 0.22f + i * 0.14f) % 1f)
            val ex = w * (0.12f + i * 0.10f) + sin(timeSec * 2.1f + i) * 10f * s
            val ey = h * (0.90f - u * 0.82f)
            drawCircle(
                color = (if (i % 2 == 0) Color(0xFFFEF08A) else Color(0xFFFF6B1A)).copy(alpha = (1f - u) * 0.85f),
                radius = (2.0f + (i % 2) * 1.2f) * s,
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

        // Shimmering Aurora Ribbon wave
        val shift = sin(timeSec * 0.9f) * 14f * s
        path.reset()
        path.moveTo(0f, h * 0.24f + shift)
        path.cubicTo(w * 0.30f, h * 0.12f - shift, w * 0.68f, h * 0.34f + shift, w, h * 0.16f - shift * 0.5f)
        drawPath(
            path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF34D399).copy(alpha = if (isDark) 0.26f else 0.35f),
                    Color(0xFF22D3EE).copy(alpha = if (isDark) 0.26f else 0.35f),
                    Color(0xFFA78BFA).copy(alpha = if (isDark) 0.20f else 0.28f)
                )
            ),
            style = Stroke(width = 24f * s, cap = StrokeCap.Round)
        )

        // Distant floating sky islands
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

        // Foreground cloud & jade stone terrace
        val cloudCol = if (isDark) Color(0xFF1A464D) else Color(0xFFECFDF5)
        drawOval(cloudCol, Offset(-20f * s, h * 0.72f), Size(w * 0.6f, h * 0.35f))
        drawOval(cloudCol, Offset(w * 0.45f, h * 0.70f), Size(w * 0.65f, h * 0.38f))

        // Drifting luminous sky motes
        for (i in 0..7) {
            val u = ((timeSec * 0.14f + i * 0.15f) % 1f)
            val mx = w * (0.10f + i * 0.12f) + sin(timeSec * 1.6f + i) * 8f * s
            val my = h * (0.85f - u * 0.75f)
            drawCircle(
                color = Color(0xFF5EEAD4).copy(alpha = (1f - u) * 0.65f),
                radius = (1.8f + (i % 2) * 1.0f) * s,
                center = Offset(mx, my)
            )
        }
    }
}
