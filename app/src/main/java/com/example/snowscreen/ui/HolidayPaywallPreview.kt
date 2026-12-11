package com.hoangbinhan.snowscreen.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val BulbColors = listOf(
    Color(0xFFFF3B30), Color(0xFF34C759), Color(0xFFFFCC00), Color(0xFF0A84FF), Color(0xFFFF3791)
)
private val FireworkColors = listOf(
    Color(0xFFFF5252), Color(0xFFFFD640), Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFFEA80FC)
)

/**
 * Small animated night scene at the top of the paywall that shows what Pro adds:
 * twinkling light border, falling snow and gifts, a firework and a snow pile.
 */
@Composable
fun HolidayPaywallPreview(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "HolidayPreview")
    // One shared clock in seconds, looping every 12 s.
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HolidayPreviewTime"
    )
    val flakes = remember {
        val r = Random(5)
        List(34) { Triple(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 0.8f) }
    }
    val sparks = remember {
        val r = Random(9)
        List(36) { i -> (i / 36f) * 2f * PI.toFloat() + r.nextFloat() * 0.1f to (0.6f + r.nextFloat() * 0.4f) }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(18.dp))
    ) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF2E4A6B))))
        drawFirework(time, sparks)
        drawSnow(time, flakes)
        drawGift(time)
        drawPile()
        drawLights(time)
    }
}

private fun DrawScope.drawLights(time: Float) {
    val inset = 7.dp.toPx()
    val spacing = 22.dp.toPx()
    val w = size.width - inset * 2
    val h = size.height - inset * 2
    val perimeter = 2 * (w + h)
    val count = (perimeter / spacing).toInt().coerceAtLeast(4)
    val step = perimeter / count
    val radius = 3.dp.toPx()
    for (i in 0 until count) {
        var d = i * step
        val pos = when {
            d < w -> Offset(inset + d, inset)
            d < w + h -> { d -= w; Offset(inset + w, inset + d) }
            d < 2 * w + h -> { d -= w + h; Offset(inset + w - d, inset + h) }
            else -> { d -= 2 * w + h; Offset(inset, inset + h - d) }
        }
        val brightness = (0.55f + 0.45f * sin(time * 6f - i * 0.6f)).coerceIn(0.15f, 1f)
        val color = BulbColors[i % BulbColors.size]
        drawCircle(color.copy(alpha = 0.35f * brightness), radius * 2.6f, pos)
        drawCircle(color.copy(alpha = 0.45f + 0.55f * brightness), radius, pos)
    }
}

private fun DrawScope.drawSnow(time: Float, flakes: List<Triple<Float, Float, Float>>) {
    val r = 1.6.dp.toPx()
    for ((fx, fy, speed) in flakes) {
        val y = ((fy + time * 0.09f * speed) % 1f) * size.height
        val x = fx * size.width + sin(time * 1.5f + fy * 10f) * 5.dp.toPx()
        drawCircle(Color.White.copy(alpha = 0.85f), r * speed, Offset(x, y))
    }
}

private fun DrawScope.drawFirework(time: Float, sparks: List<Pair<Float, Float>>) {
    // A burst every 3 s, at one of four spots.
    val cycle = 3f
    val index = (time / cycle).toInt()
    val t = (time % cycle) / cycle
    if (t > 0.75f) return
    val spots = listOf(0.25f to 0.35f, 0.72f to 0.3f, 0.5f to 0.25f, 0.33f to 0.4f)
    val (sx, sy) = spots[index % spots.size]
    val center = Offset(size.width * sx, size.height * sy)
    val color = FireworkColors[index % FireworkColors.size]
    val radius = size.height * 0.38f * (1f - (1f - t) * (1f - t))
    val alpha = (1f - t / 0.75f).coerceIn(0f, 1f)
    val stroke = 2.dp.toPx()
    for ((angle, len) in sparks) {
        val end = Offset(
            center.x + cos(angle) * radius * len,
            center.y + sin(angle) * radius * len + t * t * 10.dp.toPx()
        )
        val start = Offset(
            center.x + cos(angle) * radius * len * 0.8f,
            center.y + sin(angle) * radius * len * 0.8f + t * t * 10.dp.toPx()
        )
        drawLine(color.copy(alpha = alpha), start, end, strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawGift(time: Float) {
    val s = 14.dp.toPx()
    val y = ((time / 6f) % 1f) * (size.height + s * 2) - s
    val x = size.width * 0.82f + sin(time * 1.3f) * 6.dp.toPx()
    drawRect(Color(0xFFD62828), Offset(x - s / 2, y - s / 2), Size(s, s))
    drawRect(Color(0xFFF7BE32), Offset(x - s * 0.09f, y - s / 2), Size(s * 0.18f, s))
    drawRect(Color(0xFFF7BE32), Offset(x - s / 2, y - s * 0.09f), Size(s, s * 0.18f))
    drawCircle(Color(0xFFF7BE32), s * 0.18f, Offset(x - s * 0.2f, y - s * 0.62f), style = Stroke(1.5.dp.toPx()))
    drawCircle(Color(0xFFF7BE32), s * 0.18f, Offset(x + s * 0.2f, y - s * 0.62f), style = Stroke(1.5.dp.toPx()))
}

private fun DrawScope.drawPile() {
    val base = size.height
    val path = Path().apply {
        moveTo(0f, base)
        val steps = 24
        for (i in 0..steps) {
            val x = size.width * i / steps
            val h = 9.dp.toPx() + sin(i * 0.9f) * 3.dp.toPx() + sin(i * 0.37f) * 3.dp.toPx()
            lineTo(x, base - h)
        }
        lineTo(size.width, base)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(Color.White, Color(0xFFD6E6FA)), startY = base - 16.dp.toPx(), endY = base))
}
