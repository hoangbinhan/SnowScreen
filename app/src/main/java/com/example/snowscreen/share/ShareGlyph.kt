package com.hoangbinhan.snowscreen.share

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/** The usual "share" mark: three dots joined by two lines. Drawn so no icon library is needed. */
@Composable
fun ShareGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.15f
        val right = size.width - r
        val left = r
        val top = Offset(right, r)
        val middle = Offset(left, size.height / 2f)
        val bottom = Offset(right, size.height - r)
        val stroke = size.minDimension * 0.09f
        drawLine(color, middle, top, strokeWidth = stroke)
        drawLine(color, middle, bottom, strokeWidth = stroke)
        drawCircle(color, r, top)
        drawCircle(color, r, middle)
        drawCircle(color, r, bottom)
    }
}
