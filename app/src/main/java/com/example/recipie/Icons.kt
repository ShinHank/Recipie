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
import androidx.compose.ui.graphics.drawscope.scale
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

/**
 * Lucide icons (https://lucide.dev, ISC licence). Each entry is the icon's 24x24 SVG path data with
 * Lucide's standard 2px round stroke, so they look identical to the web set.
 */
internal enum class LucideKind(val paths: List<String>) {
    BookOpen(
        listOf(
            "M12 7v14",
            "M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z"
        )
    ),
    Check(listOf("M20 6 9 17l-5-5")),
    ArrowUpDown(listOf("m21 16-4 4-4-4", "M17 20V4", "m3 8 4-4 4 4", "M7 4v16")),
    Pencil(
        listOf(
            "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
            "m15 5 4 4"
        )
    ),
    Search(listOf("M21 21l-4.34-4.34", "M19 11A8 8 0 1 1 3 11A8 8 0 1 1 19 11")),
    X(listOf("M18 6 6 18", "m6 6 12 12")),
    Info(listOf("M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12", "M12 16v-4", "M12 8h.01")),
    Plus(listOf("M5 12h14", "M12 5v14")),
    Ban(listOf("M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12", "m4.9 4.9 14.2 14.2")),
    Download(listOf("M12 15V3", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "m7 10 5 5 5-5")),
    User(listOf("M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2", "M16 7A4 4 0 1 1 8 7A4 4 0 1 1 16 7")),
    Globe(listOf("M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12", "M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20", "M2 12h20")),
    House(
        listOf(
            "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
            "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
        )
    ),
    Users(
        listOf(
            "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
            "M13 7A4 4 0 1 1 5 7A4 4 0 1 1 13 7",
            "M22 21v-2a4 4 0 0 0-3-3.87",
            "M16 3.13a4 4 0 0 1 0 7.75"
        )
    ),
    Bookmark(listOf("m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z")),
    ShoppingCart(
        listOf(
            "M9 21A1 1 0 1 1 7 21A1 1 0 1 1 9 21",
            "M20 21A1 1 0 1 1 18 21A1 1 0 1 1 20 21",
            "M2.05 2.05h2l2.66 12.42a2 2 0 0 0 2 1.58h9.78a2 2 0 0 0 1.95-1.57l1.65-7.43H5.12"
        )
    ),
    SlidersHorizontal(
        listOf(
            "M10 5H3", "M12 19H3", "M14 3v4", "M16 17v4", "M21 12h-9", "M21 19h-5", "M21 5h-7", "M8 10v4", "M8 12H3"
        )
    ),
    RefreshCw(
        listOf(
            "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",
            "M21 3v5h-5",
            "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",
            "M8 16H3v5"
        )
    ),
    Trash2(
        listOf(
            "M3 6h18",
            "M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6",
            "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2",
            "M10 11v6",
            "M14 11v6"
        )
    ),
    ChevronDown(listOf("m6 9 6 6 6-6")),
    ArrowLeft(listOf("m12 19-7-7 7-7", "M19 12H5")),
    Minus(listOf("M5 12h14")),
    ShoppingBasket(
        listOf(
            "m15 11-1 9",
            "m19 11-4-7",
            "M2 11h20",
            "m3.5 11 1.6 7.4a2 2 0 0 0 2 1.6h9.8a2 2 0 0 0 2-1.6l1.7-7.4",
            "M4.5 15.5h15",
            "m5 11 4-7",
            "m9 11 1 9"
        )
    )
}

@Composable
internal fun LucideIcon(kind: LucideKind, color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val paths = androidx.compose.runtime.remember(kind) {
        kind.paths.map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() }
    }
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.width / 24f
        scale(s, pivot = Offset.Zero) {
            val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, color = color, style = stroke) }
        }
    }
}
