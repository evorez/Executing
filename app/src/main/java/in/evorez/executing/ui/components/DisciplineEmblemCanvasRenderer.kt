package `in`.evorez.executing.ui.components

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import `in`.evorez.executing.domain.engine.DisciplineRank
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-DPI native [android.graphics.Canvas] vector emblem renderer matching
 * [DisciplineRankBadge] for local PNG Achievement Share Cards (5H).
 */
object DisciplineEmblemCanvasRenderer {

    fun drawEmblem(
        canvas: Canvas,
        rank: DisciplineRank,
        centerX: Float,
        centerY: Float,
        sizePx: Float,
        showMaxAura: Boolean = rank.hasExclusiveAura
    ) {
        if (sizePx <= 0f) return
        canvas.save()

        if (showMaxAura && rank.hasExclusiveAura) {
            val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    centerX,
                    centerY,
                    sizePx * 0.52f,
                    intArrayOf(0x6EFBBF24, 0x33090B10, 0x00000000),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(centerX, centerY, sizePx * 0.52f, auraPaint)

            val ringRect = RectF(
                centerX - sizePx * 0.46f,
                centerY - sizePx * 0.46f,
                centerX + sizePx * 0.46f,
                centerY + sizePx * 0.46f
            )
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.03f).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
            }
            arcPaint.color = 0xD9FBBF24.toInt()
            canvas.drawArc(ringRect, 14f, 72f, false, arcPaint)
            arcPaint.color = 0xE0F8FAFC.toInt()
            canvas.drawArc(ringRect, 134f, 72f, false, arcPaint)
            arcPaint.color = 0xCCF59E0B.toInt()
            canvas.drawArc(ringRect, 254f, 72f, false, arcPaint)
        } else if (rank.tier >= 5) {
            val glowColor = when (rank) {
                DisciplineRank.ASCENDANT -> 0x4CC084FC
                DisciplineRank.SOVEREIGN -> 0x4C60A5FA
                DisciplineRank.IMMORTAL -> 0x5234D399
                else -> 0x3394A3B8
            }
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    centerX,
                    centerY,
                    sizePx * 0.48f,
                    intArrayOf(glowColor, 0x00000000),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(centerX, centerY, sizePx * 0.48f, glowPaint)
        }

        val inset = if (rank.hasExclusiveAura) sizePx * 0.10f else sizePx * 0.05f
        val left = centerX - sizePx / 2f + inset
        val top = centerY - sizePx / 2f + inset
        val dim = sizePx - inset * 2f
        canvas.translate(left, top)

        when (rank) {
            DisciplineRank.UNRANKED -> drawUnranked(canvas, dim)
            DisciplineRank.INITIATE -> drawInitiate(canvas, dim)
            DisciplineRank.DISCIPLINED -> drawDisciplined(canvas, dim)
            DisciplineRank.VANGUARD -> drawVanguard(canvas, dim)
            DisciplineRank.ELITE -> drawElite(canvas, dim)
            DisciplineRank.ASCENDANT -> drawAscendant(canvas, dim)
            DisciplineRank.SOVEREIGN -> drawSovereign(canvas, dim)
            DisciplineRank.IMMORTAL -> drawImmortal(canvas, dim)
            DisciplineRank.THE_EXECUTOR -> drawExecutor(canvas, dim)
        }

        canvas.restore()
    }

    private fun fillPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private fun strokePaint(width: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width.coerceAtLeast(1.5f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color
    }

    private fun drawUnranked(canvas: Canvas, s: Float) {
        val path = Path().apply {
            moveTo(s * 0.50f, s * 0.10f)
            lineTo(s * 0.84f, s * 0.28f)
            lineTo(s * 0.84f, s * 0.62f)
            lineTo(s * 0.50f, s * 0.90f)
            lineTo(s * 0.16f, s * 0.62f)
            lineTo(s * 0.16f, s * 0.28f)
            close()
        }
        val p = fillPaint().apply {
            shader = LinearGradient(0f, 0f, s, s, 0xFF334155.toInt(), 0xFF1E293B.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawPath(path, p)
        canvas.drawPath(path, strokePaint(s * 0.055f, 0xFF64748B.toInt()))
        canvas.drawLine(s * 0.50f, s * 0.24f, s * 0.50f, s * 0.74f, strokePaint(s * 0.04f, 0xFF475569.toInt()))
    }

    private fun drawInitiate(canvas: Canvas, s: Float) {
        val outer = Path().apply {
            moveTo(s * 0.50f, s * 0.06f)
            lineTo(s * 0.84f, s * 0.18f)
            lineTo(s * 0.81f, s * 0.54f)
            quadTo(s * 0.73f, s * 0.78f, s * 0.50f, s * 0.91f)
            quadTo(s * 0.27f, s * 0.78f, s * 0.19f, s * 0.54f)
            lineTo(s * 0.16f, s * 0.18f)
            close()
        }
        canvas.drawPath(
            outer,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.14f, s * 0.10f, s * 0.86f, s * 0.90f,
                    intArrayOf(0xFFF1F5F9.toInt(), 0xFF94A3B8.toInt(), 0xFF334155.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        val leftFace = Path().apply {
            moveTo(s * 0.50f, s * 0.13f)
            lineTo(s * 0.50f, s * 0.83f)
            quadTo(s * 0.31f, s * 0.72f, s * 0.25f, s * 0.52f)
            lineTo(s * 0.22f, s * 0.23f)
            close()
        }
        val rightFace = Path().apply {
            moveTo(s * 0.50f, s * 0.13f)
            lineTo(s * 0.78f, s * 0.23f)
            lineTo(s * 0.75f, s * 0.52f)
            quadTo(s * 0.69f, s * 0.72f, s * 0.50f, s * 0.83f)
            close()
        }
        canvas.drawPath(leftFace, fillPaint().apply { color = 0xFF94A3B8.toInt() })
        canvas.drawPath(rightFace, fillPaint().apply { color = 0xFF334155.toInt() })
        val chev = Path().apply {
            moveTo(s * 0.36f, s * 0.42f)
            lineTo(s * 0.50f, s * 0.56f)
            lineTo(s * 0.64f, s * 0.42f)
        }
        canvas.drawPath(chev, strokePaint(s * 0.052f, 0xFFE2E8F0.toInt()))
        canvas.drawPath(outer, strokePaint(s * 0.036f, 0xB8E2E8F0.toInt()))
    }

    private fun drawDisciplined(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        val cy = s * 0.5f
        fun oct(r: Float): Path = Path().apply {
            for (i in 0 until 8) {
                val rad = Math.toRadians(i * 45.0 - 22.5)
                val x = cx + (r * cos(rad)).toFloat()
                val y = cy + (r * sin(rad)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val outer = oct(s * 0.44f)
        canvas.drawPath(
            outer,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.1f, s * 0.1f, s * 0.9f, s * 0.9f,
                    intArrayOf(0xFFF6C68E.toInt(), 0xFFCD7F32.toInt(), 0xFF6E350D.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawPath(oct(s * 0.34f), fillPaint().apply { color = 0xFF3B1A08.toInt() })
        fun tri(x1: Float, y1: Float, x2: Float, y2: Float, color: Int) {
            val p = Path().apply { moveTo(x1, y1); lineTo(x2, y2); lineTo(cx, cy); close() }
            canvas.drawPath(p, fillPaint().apply { this.color = color })
        }
        tri(cx, cy - s * 0.25f, cx - s * 0.25f, cy, 0xFFFDE68A.toInt())
        tri(cx, cy - s * 0.25f, cx + s * 0.25f, cy, 0xFFD97706.toInt())
        tri(cx, cy + s * 0.25f, cx - s * 0.25f, cy, 0xFFB45309.toInt())
        tri(cx, cy + s * 0.25f, cx + s * 0.25f, cy, 0xFF78350F.toInt())
        canvas.drawPath(outer, strokePaint(s * 0.03f, 0x99FCD34D.toInt()))
    }

    private fun drawVanguard(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        val cy = s * 0.5f
        fun blade(deg: Float, leftLight: Boolean) {
            canvas.save()
            canvas.rotate(deg, cx, cy)
            val bw = s * 0.11f
            val left = Path().apply {
                moveTo(cx, s * 0.05f)
                lineTo(cx - bw, s * 0.20f)
                lineTo(cx - bw * 0.72f, s * 0.72f)
                lineTo(cx, s * 0.72f)
                close()
            }
            val right = Path().apply {
                moveTo(cx, s * 0.05f)
                lineTo(cx + bw, s * 0.20f)
                lineTo(cx + bw * 0.72f, s * 0.72f)
                lineTo(cx, s * 0.72f)
                close()
            }
            canvas.drawPath(left, fillPaint().apply { color = if (leftLight) 0xFFF8FAFC.toInt() else 0xFF94A3B8.toInt() })
            canvas.drawPath(right, fillPaint().apply { color = if (leftLight) 0xFF94A3B8.toInt() else 0xFF64748B.toInt() })
            canvas.drawRoundRect(
                RectF(cx - s * 0.15f, s * 0.70f, cx + s * 0.15f, s * 0.765f),
                s * 0.02f, s * 0.02f,
                fillPaint().apply { color = 0xFFCBD5E1.toInt() }
            )
            canvas.drawRoundRect(
                RectF(cx - s * 0.035f, s * 0.76f, cx + s * 0.035f, s * 0.90f),
                s * 0.02f, s * 0.02f,
                fillPaint().apply { color = 0xFF334155.toInt() }
            )
            canvas.restore()
        }
        blade(-38f, true)
        blade(38f, false)

        val crest = Path().apply {
            moveTo(cx, s * 0.21f)
            lineTo(s * 0.77f, s * 0.36f)
            lineTo(s * 0.68f, s * 0.67f)
            lineTo(cx, s * 0.80f)
            lineTo(s * 0.32f, s * 0.67f)
            lineTo(s * 0.23f, s * 0.36f)
            close()
        }
        canvas.drawPath(
            crest,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.24f, s * 0.22f, s * 0.76f, s * 0.78f,
                    intArrayOf(0xFFF1F5F9.toInt(), 0xFF64748B.toInt(), 0xFF1E293B.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawPath(crest, strokePaint(s * 0.034f, 0xFFFFFFFF.toInt()))
        val innerChev = Path().apply {
            moveTo(s * 0.34f, s * 0.45f)
            lineTo(cx, s * 0.62f)
            lineTo(s * 0.66f, s * 0.45f)
        }
        canvas.drawPath(innerChev, strokePaint(s * 0.055f, 0xFFF8FAFC.toInt()))
    }

    private fun drawElite(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        val cy = s * 0.5f
        val star = Path().apply {
            for (i in 0 until 16) {
                val rad = Math.toRadians(i * 22.5 - 90.0)
                val r = when {
                    i % 4 == 0 -> s * 0.47f
                    i % 2 == 0 -> s * 0.40f
                    else -> s * 0.29f
                }
                val px = cx + (r * cos(rad)).toFloat()
                val py = cy + (r * sin(rad)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        canvas.drawPath(
            star,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.1f, s * 0.1f, s * 0.9f, s * 0.9f,
                    intArrayOf(0xFFFEF08A.toInt(), 0xFFF59E0B.toInt(), 0xFF92400E.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        val hex = Path().apply {
            for (i in 0 until 6) {
                val rad = Math.toRadians(i * 60.0 - 90.0)
                val px = cx + (s * 0.30f * cos(rad)).toFloat()
                val py = cy + (s * 0.30f * sin(rad)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        canvas.drawPath(hex, fillPaint().apply { color = 0xFF4C2205.toInt() })
        canvas.drawPath(hex, strokePaint(s * 0.032f, 0xFFFEF3C7.toInt()))
        fun tri(x1: Float, y1: Float, x2: Float, y2: Float, col: Int) {
            val p = Path().apply { moveTo(x1, y1); lineTo(x2, y2); lineTo(cx, cy); close() }
            canvas.drawPath(p, fillPaint().apply { color = col })
        }
        tri(cx, cy - s * 0.19f, cx - s * 0.16f, cy, 0xFFFFFBEB.toInt())
        tri(cx, cy - s * 0.19f, cx + s * 0.16f, cy, 0xFFFBBF24.toInt())
        tri(cx, cy + s * 0.19f, cx - s * 0.16f, cy, 0xFFD97706.toInt())
        tri(cx, cy + s * 0.19f, cx + s * 0.16f, cy, 0xFF92400E.toInt())
    }

    private fun drawAscendant(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        fun wing(sign: Float) {
            val wing = Path().apply {
                moveTo(cx + sign * s * 0.08f, s * 0.62f)
                lineTo(cx + sign * s * 0.47f, s * 0.17f)
                lineTo(cx + sign * s * 0.41f, s * 0.44f)
                lineTo(cx + sign * s * 0.44f, s * 0.54f)
                lineTo(cx + sign * s * 0.33f, s * 0.68f)
                lineTo(cx + sign * s * 0.10f, s * 0.74f)
                close()
            }
            canvas.drawPath(
                wing,
                fillPaint().apply {
                    shader = LinearGradient(
                        cx + sign * s * 0.46f, s * 0.16f, cx + sign * s * 0.10f, s * 0.75f,
                        intArrayOf(0xFFE9D5FF.toInt(), 0xFF9333EA.toInt(), 0xFF3B0764.toInt()),
                        null, Shader.TileMode.CLAMP
                    )
                }
            )
            canvas.drawPath(wing, strokePaint(s * 0.025f, 0xB8F3E8FF.toInt()))
        }
        wing(-1f)
        wing(1f)
        val crystal = Path().apply {
            moveTo(cx, s * 0.07f)
            lineTo(s * 0.66f, s * 0.29f)
            lineTo(s * 0.63f, s * 0.73f)
            lineTo(cx, s * 0.93f)
            lineTo(s * 0.37f, s * 0.73f)
            lineTo(s * 0.34f, s * 0.29f)
            close()
        }
        canvas.drawPath(
            crystal,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.34f, s * 0.10f, s * 0.66f, s * 0.90f,
                    intArrayOf(0xFFF3E8FF.toInt(), 0xFFA855F7.toInt(), 0xFF4C1D95.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawPath(crystal, strokePaint(s * 0.032f, 0xFFFAF5FF.toInt()))
    }

    private fun drawSovereign(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        val backing = Path().apply {
            moveTo(s * 0.17f, s * 0.68f)
            lineTo(s * 0.22f, s * 0.34f)
            lineTo(cx, s * 0.22f)
            lineTo(s * 0.78f, s * 0.34f)
            lineTo(s * 0.83f, s * 0.68f)
            close()
        }
        canvas.drawPath(backing, fillPaint().apply { color = 0xFF1E3A8A.toInt() })
        val crown = Path().apply {
            moveTo(s * 0.16f, s * 0.74f)
            lineTo(s * 0.10f, s * 0.30f)
            lineTo(s * 0.33f, s * 0.48f)
            lineTo(cx, s * 0.15f)
            lineTo(s * 0.67f, s * 0.48f)
            lineTo(s * 0.90f, s * 0.30f)
            lineTo(s * 0.84f, s * 0.74f)
            close()
        }
        canvas.drawPath(
            crown,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.12f, s * 0.16f, s * 0.88f, s * 0.80f,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), 0xFF64748B.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            RectF(s * 0.14f, s * 0.72f, s * 0.86f, s * 0.85f),
            s * 0.04f, s * 0.04f,
            fillPaint().apply { color = 0xFFE2E8F0.toInt() }
        )
        val gem = Path().apply {
            moveTo(cx, s * 0.36f)
            lineTo(s * 0.60f, s * 0.54f)
            lineTo(cx, s * 0.69f)
            lineTo(s * 0.40f, s * 0.54f)
            close()
        }
        canvas.drawPath(gem, fillPaint().apply { color = 0xFF2563EB.toInt() })
        canvas.drawPath(gem, strokePaint(s * 0.025f, 0xFFE2E8F0.toInt()))
        canvas.drawCircle(cx, s * 0.785f, s * 0.048f, fillPaint().apply { color = 0xFF93C5FD.toInt() })
    }

    private fun drawImmortal(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        val cy = s * 0.5f
        val armor = Path().apply {
            moveTo(cx, s * 0.14f)
            lineTo(s * 0.66f, s * 0.22f)
            lineTo(s * 0.85f, s * 0.10f)
            lineTo(s * 0.82f, s * 0.48f)
            lineTo(s * 0.70f, s * 0.76f)
            lineTo(cx, s * 0.93f)
            lineTo(s * 0.30f, s * 0.76f)
            lineTo(s * 0.18f, s * 0.48f)
            lineTo(s * 0.15f, s * 0.10f)
            lineTo(s * 0.34f, s * 0.22f)
            close()
        }
        canvas.drawPath(
            armor,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.15f, s * 0.10f, s * 0.85f, s * 0.90f,
                    intArrayOf(0xFF334155.toInt(), 0xFF0F172A.toInt(), 0xFF020617.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawPath(armor, strokePaint(s * 0.032f, 0xFF64748B.toInt()))
        val rib = strokePaint(s * 0.036f, 0xFF10B981.toInt())
        canvas.drawLine(s * 0.24f, s * 0.32f, cx, s * 0.48f, rib)
        canvas.drawLine(s * 0.76f, s * 0.32f, cx, s * 0.48f, rib)
        canvas.drawLine(cx, s * 0.22f, cx, s * 0.80f, rib)
        val core = Path().apply {
            moveTo(cx, s * 0.30f)
            lineTo(s * 0.63f, cy)
            lineTo(cx, s * 0.72f)
            lineTo(s * 0.37f, cy)
            close()
        }
        canvas.drawPath(
            core,
            fillPaint().apply {
                shader = RadialGradient(
                    cx, cy, s * 0.22f,
                    intArrayOf(0xFFA7F3D0.toInt(), 0xFF10B981.toInt(), 0xFF065F46.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawPath(core, strokePaint(s * 0.025f, 0xFFD1FAE5.toInt()))
    }

    private fun drawExecutor(canvas: Canvas, s: Float) {
        val cx = s * 0.5f
        fun wing(sign: Float) {
            val wPath = Path().apply {
                moveTo(cx + sign * s * 0.14f, s * 0.34f)
                lineTo(cx + sign * s * 0.47f, s * 0.17f)
                lineTo(cx + sign * s * 0.43f, s * 0.38f)
                lineTo(cx + sign * s * 0.46f, s * 0.49f)
                lineTo(cx + sign * s * 0.35f, s * 0.65f)
                lineTo(cx + sign * s * 0.16f, s * 0.66f)
                close()
            }
            canvas.drawPath(
                wPath,
                fillPaint().apply {
                    shader = LinearGradient(
                        cx + sign * s * 0.46f, s * 0.16f, cx + sign * s * 0.16f, s * 0.66f,
                        intArrayOf(0xFFFEF3C7.toInt(), 0xFFF59E0B.toInt(), 0xFF92400E.toInt()),
                        null, Shader.TileMode.CLAMP
                    )
                }
            )
        }
        wing(-1f)
        wing(1f)
        val apex = Path().apply {
            moveTo(cx, s * 0.04f)
            lineTo(s * 0.61f, s * 0.19f)
            lineTo(s * 0.39f, s * 0.19f)
            close()
        }
        canvas.drawPath(apex, fillPaint().apply { color = 0xFFFBBF24.toInt() })
        val outerCrest = Path().apply {
            moveTo(cx, s * 0.15f)
            lineTo(s * 0.77f, s * 0.27f)
            lineTo(s * 0.73f, s * 0.62f)
            lineTo(cx, s * 0.94f)
            lineTo(s * 0.27f, s * 0.62f)
            lineTo(s * 0.23f, s * 0.27f)
            close()
        }
        canvas.drawPath(
            outerCrest,
            fillPaint().apply {
                shader = LinearGradient(
                    s * 0.23f, s * 0.15f, s * 0.77f, s * 0.94f,
                    intArrayOf(0xFFF8FAFC.toInt(), 0xFFFBBF24.toInt(), 0xFF94A3B8.toInt(), 0xFFD97706.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
        )
        val obsidian = Path().apply {
            moveTo(cx, s * 0.22f)
            lineTo(s * 0.70f, s * 0.32f)
            lineTo(s * 0.66f, s * 0.59f)
            lineTo(cx, s * 0.85f)
            lineTo(s * 0.34f, s * 0.59f)
            lineTo(s * 0.30f, s * 0.32f)
            close()
        }
        canvas.drawPath(obsidian, fillPaint().apply { color = 0xFF0A0D14.toInt() })
        canvas.drawPath(obsidian, strokePaint(s * 0.022f, 0xB8F8FAFC.toInt()))
        val innerChev = Path().apply {
            moveTo(s * 0.37f, s * 0.48f)
            lineTo(cx, s * 0.64f)
            lineTo(s * 0.63f, s * 0.48f)
        }
        canvas.drawPath(innerChev, strokePaint(s * 0.052f, 0xFFFBBF24.toInt()))
        val coreGem = Path().apply {
            moveTo(cx, s * 0.30f)
            lineTo(s * 0.57f, s * 0.41f)
            lineTo(cx, s * 0.52f)
            lineTo(s * 0.43f, s * 0.41f)
            close()
        }
        canvas.drawPath(coreGem, fillPaint().apply { color = 0xFFFEF08A.toInt() })
    }
}
