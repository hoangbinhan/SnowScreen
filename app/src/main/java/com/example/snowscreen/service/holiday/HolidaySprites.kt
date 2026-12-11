package com.hoangbinhan.snowscreen.service.holiday

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Draws the holiday sprites once into bitmaps, so the frame loop only blits them.
 * Every sprite is drawn in a small design grid measured in dp and scaled by the display density.
 */
object HolidaySprites {

    /** Design size of the sleigh sprite in dp (faces right, i.e. flies left to right). */
    const val SLEIGH_W_DP = 172f
    const val SLEIGH_H_DP = 58f

    /** Design size of every falling-gift sprite in dp. */
    const val GIFT_DP = 28f

    enum class Gift { RED_BOX, GREEN_BOX, CANDY_CANE, BELL, BLUE_BALL, RED_BALL }

    private val RED = Color.rgb(214, 40, 40)
    private val DARK_RED = Color.rgb(150, 20, 28)
    private val GOLD = Color.rgb(247, 190, 50)
    private val GREEN = Color.rgb(30, 140, 70)
    private val BROWN = Color.rgb(139, 90, 50)
    private val DARK_BROWN = Color.rgb(95, 60, 32)
    private val SKIN = Color.rgb(242, 201, 160)
    private val WHITE = Color.rgb(250, 250, 250)

    fun sleigh(density: Float): Bitmap {
        val bmp = Bitmap.createBitmap(
            (SLEIGH_W_DP * density).toInt().coerceAtLeast(1),
            (SLEIGH_H_DP * density).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.scale(density, density)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Reins from Santa's hands to both reindeer.
        stroke.color = Color.rgb(120, 80, 40)
        stroke.strokeWidth = 1f
        c.drawLine(48f, 24f, 82f, 28f, stroke)
        c.drawLine(82f, 28f, 130f, 28f, stroke)

        reindeer(c, 84f, fill, stroke, rudolph = false)
        reindeer(c, 132f, fill, stroke, rudolph = true)

        // Sack of presents behind Santa.
        fill.color = BROWN
        c.drawCircle(17f, 19f, 9f, fill)
        fill.color = DARK_BROWN
        c.drawRect(14f, 9f, 20f, 12f, fill)

        // Santa.
        fill.color = RED
        c.drawCircle(33f, 21f, 8f, fill)
        stroke.color = RED
        stroke.strokeWidth = 3f
        c.drawLine(37f, 19f, 47f, 24f, stroke) // arm holding the reins
        fill.color = SKIN
        c.drawCircle(35f, 9.5f, 4.5f, fill)
        fill.color = WHITE
        c.drawOval(RectF(31f, 10f, 39.5f, 17.5f), fill) // beard
        val hat = Path().apply {
            moveTo(30.5f, 7f)
            lineTo(39.5f, 7f)
            lineTo(27f, 1.5f)
            close()
        }
        fill.color = RED
        c.drawPath(hat, fill)
        fill.color = WHITE
        c.drawRect(30f, 6f, 40f, 8.4f, fill)
        c.drawCircle(26.8f, 2f, 1.7f, fill)

        // Sleigh body.
        val body = Path().apply {
            moveTo(6f, 46f)
            lineTo(54f, 46f)
            quadTo(64f, 44f, 62f, 30f)
            lineTo(51f, 32f)
            lineTo(47f, 25f)
            lineTo(9f, 25f)
            quadTo(3f, 35f, 6f, 46f)
            close()
        }
        fill.color = RED
        c.drawPath(body, fill)
        stroke.color = DARK_RED
        stroke.strokeWidth = 1.2f
        c.drawPath(body, stroke)
        stroke.color = GOLD
        stroke.strokeWidth = 1.6f
        c.drawLine(10f, 27f, 46f, 27f, stroke)
        c.drawLine(12f, 40f, 52f, 40f, stroke)

        // Runner with its curl at the front.
        stroke.strokeWidth = 2.2f
        c.drawLine(14f, 46f, 14f, 50f, stroke)
        c.drawLine(46f, 46f, 46f, 50f, stroke)
        val runner = Path().apply {
            moveTo(2f, 50f)
            lineTo(62f, 50f)
            quadTo(72f, 49f, 70f, 42f)
            quadTo(68f, 38f, 64f, 41f)
        }
        c.drawPath(runner, stroke)
        return bmp
    }

    private fun reindeer(c: Canvas, cx: Float, fill: Paint, stroke: Paint, rudolph: Boolean) {
        // Legs in a flying pose: front legs forward, back legs stretched behind.
        stroke.color = DARK_BROWN
        stroke.strokeWidth = 2f
        c.drawLine(cx + 8f, 33f, cx + 15f, 40f, stroke)
        c.drawLine(cx + 5f, 34f, cx + 10f, 42f, stroke)
        c.drawLine(cx - 8f, 33f, cx - 16f, 38f, stroke)
        c.drawLine(cx - 6f, 34f, cx - 13f, 41f, stroke)

        // Body, neck and head.
        fill.color = BROWN
        c.drawOval(RectF(cx - 13f, 24f, cx + 13f, 36f), fill)
        stroke.color = BROWN
        stroke.strokeWidth = 4.5f
        c.drawLine(cx + 8f, 28f, cx + 15f, 19f, stroke)
        c.drawOval(RectF(cx + 12f, 14.5f, cx + 23f, 21.5f), fill)
        fill.color = Color.rgb(235, 215, 190)
        c.drawCircle(cx - 13f, 27f, 2.2f, fill) // tail
        fill.color = Color.rgb(20, 20, 20)
        c.drawCircle(cx + 18.5f, 16.8f, 0.9f, fill) // eye
        fill.color = if (rudolph) Color.rgb(255, 30, 30) else Color.rgb(60, 35, 25)
        c.drawCircle(cx + 23f, 18.5f, if (rudolph) 2f else 1.4f, fill) // nose

        // Antlers.
        stroke.color = Color.rgb(200, 160, 110)
        stroke.strokeWidth = 1.3f
        c.drawLine(cx + 15f, 15f, cx + 12f, 6f, stroke)
        c.drawLine(cx + 13.2f, 10f, cx + 9f, 8f, stroke)
        c.drawLine(cx + 17f, 15f, cx + 19f, 7f, stroke)
        c.drawLine(cx + 18.2f, 10.5f, cx + 22f, 8.5f, stroke)

        // Harness.
        stroke.color = RED
        stroke.strokeWidth = 2f
        c.drawLine(cx + 3f, 24.5f, cx + 3f, 35.5f, stroke)
        fill.color = GOLD
        c.drawCircle(cx + 3f, 26f, 1.2f, fill)
    }

    fun gift(type: Gift, density: Float): Bitmap {
        val size = (GIFT_DP * density).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(density, density)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        when (type) {
            Gift.RED_BOX -> box(c, fill, stroke, RED, GOLD)
            Gift.GREEN_BOX -> box(c, fill, stroke, GREEN, RED)
            Gift.CANDY_CANE -> {
                val cane = Path().apply {
                    moveTo(13f, 26f)
                    lineTo(13f, 10f)
                    cubicTo(13f, 2f, 22f, 2f, 22f, 9.5f)
                }
                stroke.strokeWidth = 4.5f
                stroke.color = WHITE
                c.drawPath(cane, stroke)
                stroke.color = Color.rgb(220, 30, 45)
                stroke.strokeCap = Paint.Cap.BUTT
                stroke.pathEffect = DashPathEffect(floatArrayOf(2.6f, 2.6f), 0f)
                c.drawPath(cane, stroke)
            }
            Gift.BELL -> {
                val bell = Path().apply {
                    moveTo(5f, 21f)
                    quadTo(8f, 19f, 8f, 13f)
                    quadTo(8f, 6f, 14f, 6f)
                    quadTo(20f, 6f, 20f, 13f)
                    quadTo(20f, 19f, 23f, 21f)
                    close()
                }
                fill.color = GOLD
                c.drawPath(bell, fill)
                fill.color = Color.rgb(200, 140, 20)
                c.drawRect(5f, 20.5f, 23f, 22.5f, fill)
                c.drawCircle(14f, 24f, 2.2f, fill)
                fill.color = Color.argb(150, 255, 255, 255)
                c.drawOval(RectF(10f, 9f, 12.5f, 16f), fill)
                fill.color = RED
                c.drawOval(RectF(8f, 2f, 14f, 6.5f), fill)
                c.drawOval(RectF(14f, 2f, 20f, 6.5f), fill)
                c.drawCircle(14f, 4.5f, 1.6f, fill)
            }
            Gift.BLUE_BALL -> ball(c, fill, stroke, Color.rgb(40, 110, 230))
            Gift.RED_BALL -> ball(c, fill, stroke, RED)
        }
        return bmp
    }

    private fun box(c: Canvas, fill: Paint, stroke: Paint, boxColor: Int, ribbon: Int) {
        fill.color = boxColor
        c.drawRect(5f, 10f, 23f, 26f, fill)
        fill.color = Color.argb(60, 0, 0, 0)
        c.drawRect(5f, 10f, 23f, 12.5f, fill)
        fill.color = ribbon
        c.drawRect(12.5f, 10f, 15.5f, 26f, fill)
        c.drawRect(5f, 16.5f, 23f, 19.5f, fill)
        stroke.color = ribbon
        stroke.strokeWidth = 2f
        c.drawOval(RectF(8f, 4.5f, 14f, 10f), stroke)
        c.drawOval(RectF(14f, 4.5f, 20f, 10f), stroke)
    }

    private fun ball(c: Canvas, fill: Paint, stroke: Paint, color: Int) {
        stroke.color = Color.rgb(180, 180, 180)
        stroke.strokeWidth = 1f
        c.drawCircle(14f, 3f, 1.6f, stroke)
        fill.color = GOLD
        c.drawRect(11.5f, 4.5f, 16.5f, 8f, fill)
        fill.color = color
        c.drawCircle(14f, 17f, 9.5f, fill)
        fill.color = Color.argb(110, 255, 255, 255)
        c.drawOval(RectF(9f, 11f, 13.5f, 16f), fill)
        stroke.color = Color.argb(170, 255, 220, 120)
        stroke.strokeWidth = 1.3f
        c.drawLine(5.5f, 18f, 22.5f, 18f, stroke)
    }
}
