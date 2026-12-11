package com.hoangbinhan.snowscreen.service.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.hoangbinhan.snowscreen.model.SeasonTheme
import kotlin.math.cos
import kotlin.math.sin

/** Pre-drawn bitmaps for each theme, made once when the theme is picked (never during onDraw). */
object ThemeSprites {

    fun create(theme: SeasonTheme, density: Float): List<Bitmap> = when (theme) {
        SeasonTheme.SNOW -> emptyList()
        SeasonTheme.TET_BLOSSOM -> listOf(
            // Mai: yellow, 5 petals, orange heart
            flower(density, 26f, Color.rgb(255, 213, 79), Color.rgb(255, 160, 0), Color.rgb(230, 81, 0)),
            // Đào: pink, 5 petals, deep pink heart
            flower(density, 26f, Color.rgb(248, 187, 208), Color.rgb(240, 98, 146), Color.rgb(173, 20, 87)),
            petal(density, 16f, Color.rgb(255, 224, 130), Color.rgb(255, 179, 0)),
            petal(density, 16f, Color.rgb(252, 205, 222), Color.rgb(236, 64, 122))
        )
        SeasonTheme.VALENTINE -> listOf(
            heart(density, 22f, Color.rgb(229, 57, 53)),
            heart(density, 18f, Color.rgb(240, 98, 146)),
            heart(density, 16f, Color.rgb(248, 187, 208)),
            heart(density, 20f, Color.rgb(216, 27, 96))
        )
        SeasonTheme.SAKURA -> listOf(
            sakuraPetal(density, 17f, Color.rgb(255, 205, 220), Color.rgb(244, 143, 177)),
            sakuraPetal(density, 15f, Color.rgb(255, 228, 236), Color.rgb(248, 187, 208)),
            sakuraPetal(density, 17f, Color.rgb(255, 205, 220), Color.rgb(244, 143, 177)),
            flower(density, 24f, Color.rgb(255, 214, 228), Color.rgb(244, 143, 177), Color.rgb(194, 24, 91), notched = true)
        )
    }

    private fun bitmap(sizeDp: Float, density: Float): Pair<Bitmap, Canvas> {
        val px = (sizeDp * density).toInt().coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        return bmp to Canvas(bmp)
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun stroke(color: Int, widthPx: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = widthPx
    }

    /** Five round petals around a heart with a few stamens. */
    private fun flower(
        density: Float,
        sizeDp: Float,
        petalColor: Int,
        edgeColor: Int,
        heartColor: Int,
        notched: Boolean = false
    ): Bitmap {
        val (bmp, c) = bitmap(sizeDp, density)
        val s = bmp.width.toFloat()
        val cx = s / 2f
        val cy = s / 2f
        val petalLen = s * 0.27f
        val petalWide = s * 0.19f
        val petal = Path()
        for (i in 0 until 5) {
            c.save()
            c.rotate(i * 72f, cx, cy)
            petal.reset()
            val tipY = cy - petalLen * 1.75f
            petal.moveTo(cx, cy)
            petal.cubicTo(cx - petalWide * 1.4f, cy - petalLen * 0.6f, cx - petalWide, tipY, cx - petalWide * 0.15f, tipY)
            if (notched) {
                petal.lineTo(cx, tipY + petalLen * 0.22f)
                petal.lineTo(cx + petalWide * 0.15f, tipY)
            } else {
                petal.lineTo(cx + petalWide * 0.15f, tipY)
            }
            petal.cubicTo(cx + petalWide, tipY, cx + petalWide * 1.4f, cy - petalLen * 0.6f, cx, cy)
            petal.close()
            c.drawPath(petal, fill(petalColor))
            c.drawPath(petal, stroke(edgeColor, s * 0.02f))
            c.restore()
        }
        val stamen = stroke(heartColor, s * 0.025f)
        val dot = fill(heartColor)
        for (i in 0 until 8) {
            val a = i * Math.PI / 4.0
            val ex = cx + cos(a).toFloat() * s * 0.13f
            val ey = cy + sin(a).toFloat() * s * 0.13f
            c.drawLine(cx, cy, ex, ey, stamen)
            c.drawCircle(ex, ey, s * 0.025f, dot)
        }
        c.drawCircle(cx, cy, s * 0.06f, fill(edgeColor))
        return bmp
    }

    /** A single oval petal with a darker base. */
    private fun petal(density: Float, sizeDp: Float, color: Int, baseColor: Int): Bitmap {
        val (bmp, c) = bitmap(sizeDp, density)
        val s = bmp.width.toFloat()
        val path = Path().apply {
            moveTo(s * 0.5f, s * 0.92f)
            cubicTo(s * 0.05f, s * 0.7f, s * 0.15f, s * 0.1f, s * 0.5f, s * 0.08f)
            cubicTo(s * 0.85f, s * 0.1f, s * 0.95f, s * 0.7f, s * 0.5f, s * 0.92f)
            close()
        }
        c.drawPath(path, fill(color))
        c.drawCircle(s * 0.5f, s * 0.8f, s * 0.08f, fill(baseColor))
        c.drawPath(path, stroke(baseColor, s * 0.03f))
        return bmp
    }

    /** Sakura petal: oval with the small notch at its tip. */
    private fun sakuraPetal(density: Float, sizeDp: Float, color: Int, edgeColor: Int): Bitmap {
        val (bmp, c) = bitmap(sizeDp, density)
        val s = bmp.width.toFloat()
        val path = Path().apply {
            moveTo(s * 0.5f, s * 0.94f)
            cubicTo(s * 0.08f, s * 0.72f, s * 0.12f, s * 0.12f, s * 0.38f, s * 0.08f)
            lineTo(s * 0.5f, s * 0.2f)
            lineTo(s * 0.62f, s * 0.08f)
            cubicTo(s * 0.88f, s * 0.12f, s * 0.92f, s * 0.72f, s * 0.5f, s * 0.94f)
            close()
        }
        c.drawPath(path, fill(color))
        c.drawPath(path, stroke(edgeColor, s * 0.03f))
        return bmp
    }

    /** Heart with a small white shine. */
    private fun heart(density: Float, sizeDp: Float, color: Int): Bitmap {
        val (bmp, c) = bitmap(sizeDp, density)
        val s = bmp.width.toFloat()
        val path = Path().apply {
            moveTo(s * 0.5f, s * 0.9f)
            cubicTo(s * 0.1f, s * 0.62f, s * 0.02f, s * 0.38f, s * 0.12f, s * 0.22f)
            cubicTo(s * 0.24f, s * 0.04f, s * 0.46f, s * 0.08f, s * 0.5f, s * 0.28f)
            cubicTo(s * 0.54f, s * 0.08f, s * 0.76f, s * 0.04f, s * 0.88f, s * 0.22f)
            cubicTo(s * 0.98f, s * 0.38f, s * 0.9f, s * 0.62f, s * 0.5f, s * 0.9f)
            close()
        }
        c.drawPath(path, fill(color))
        c.drawCircle(s * 0.3f, s * 0.3f, s * 0.07f, fill(Color.argb(150, 255, 255, 255)))
        return bmp
    }
}
