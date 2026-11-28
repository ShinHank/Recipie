package com.example.recipie

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

internal enum class RpIconKind { Search, Tune, Bookmark, Check, ArrowRight, Close, Cart }

@Composable
internal fun RpIcon(kind: RpIconKind, color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val strokeWidthPx = with(LocalDensity.current) { 2.dp.toPx() }
    Canvas(modifier = modifier.size(size)) {
        val scale = size.toPx() / 24f
        drawContext.transform.scale(scale, scale, pivot = Offset.Zero)
        val stroke = Stroke(width = strokeWidthPx / scale, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (kind) {
            RpIconKind.Search -> {
                drawCircle(color = color, radius = 6.5f, center = Offset(10.5f, 10.5f), style = stroke)
                drawLine(color = color, start = Offset(15.5f, 15.5f), end = Offset(20f, 20f), strokeWidth = stroke.width, cap = stroke.cap)
            }
            RpIconKind.Tune -> {
                listOf(6f to 15f, 12f to 9f, 18f to 16f).forEach { (y, knobX) ->
                    drawLine(color = color, start = Offset(4f, y), end = Offset(20f, y), strokeWidth = stroke.width, cap = stroke.cap)
                    drawCircle(color = RpCream, radius = 2.6f, center = Offset(knobX, y))
                    drawCircle(color = color, radius = 2.6f, center = Offset(knobX, y), style = stroke)
                }
            }
            RpIconKind.Cart -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(3f, 4f)
                    lineTo(6f, 4f)
                    lineTo(8.5f, 14f)
                    lineTo(18.5f, 14f)
                    lineTo(21f, 7f)
                    lineTo(7f, 7f)
                }
                drawPath(path = path, color = color, style = stroke)
                drawCircle(color = color, radius = 1.8f, center = Offset(9.5f, 18f))
                drawCircle(color = color, radius = 1.8f, center = Offset(17.5f, 18f))
            }
            RpIconKind.Bookmark -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(7f, 4f)
                    lineTo(17f, 4f)
                    lineTo(17f, 20f)
                    lineTo(12f, 16f)
                    lineTo(7f, 20f)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
            }
            RpIconKind.Check -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(5f, 12.5f)
                    lineTo(10f, 17.5f)
                    lineTo(19f, 7f)
                }
                drawPath(path = path, color = color, style = stroke)
            }
            RpIconKind.ArrowRight -> {
                drawLine(color = color, start = Offset(4f, 12f), end = Offset(20f, 12f), strokeWidth = stroke.width, cap = stroke.cap)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(14f, 6f)
                    lineTo(20f, 12f)
                    lineTo(14f, 18f)
                }
                drawPath(path = path, color = color, style = stroke)
            }
            RpIconKind.Close -> {
                drawLine(color = color, start = Offset(6f, 6f), end = Offset(18f, 18f), strokeWidth = stroke.width, cap = stroke.cap)
                drawLine(color = color, start = Offset(18f, 6f), end = Offset(6f, 18f), strokeWidth = stroke.width, cap = stroke.cap)
            }
        }
    }
}
