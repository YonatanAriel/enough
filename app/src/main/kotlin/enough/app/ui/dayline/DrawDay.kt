package enough.app.ui.dayline

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.Palette

/** The band itself, then the closed hours, then what was used. */
internal fun DrawScope.drawDay(picture: DayPicture, colors: Palette, band: Rect) {
    val scale = band.width / picture.lengthMinutes
    val passed = picture.now?.let { it * scale } ?: band.width
    drawRect(colors.bandAhead, band.topLeft, band.size)
    drawRect(colors.band, band.topLeft, Size(passed, band.height))

    val closed = picture.blocked.map { (from, until) ->
        Rect(band.left + from * scale, band.top, band.left + until * scale, band.bottom)
    }
    closed.forEach { drawClosed(it, colors) }

    val marks = markPath(picture.used, band)
    outside(closed) { drawPath(marks, colors.used) }
    closed.forEach { clipRect(it.left, it.top, it.right, it.bottom) { drawPath(marks, colors.onBlocked) } }
}

private fun DrawScope.drawClosed(area: Rect, colors: Palette) {
    val edge = Size(minOf(1.5.dp.toPx(), area.width), area.height)
    drawRect(colors.blocked, area.topLeft, area.size)
    drawRect(colors.blockedEdge, area.topLeft, edge)
    drawRect(colors.blockedEdge, Offset(area.right - edge.width, area.top), edge)
}

/** One bar for every quarter of an hour, standing on the lower edge. */
private fun DrawScope.markPath(used: List<Float>, band: Rect): Path = Path().apply {
    val slot = band.width / used.size.coerceAtLeast(1)
    val gap = minOf(1.dp.toPx(), slot / 3)
    val shortest = 5.dp.toPx()
    val tallest = band.height - 8.dp.toPx()
    val round = CornerRadius(1.dp.toPx())
    used.forEachIndexed { index, share ->
        if (share <= 0f) return@forEachIndexed
        val left = band.left + index * slot + gap / 2
        val top = band.bottom - (shortest + (tallest - shortest) * share)
        addRoundRect(
            RoundRect(
                left,
                top,
                left + slot - gap,
                band.bottom,
                topLeftCornerRadius = round,
                topRightCornerRadius = round,
            ),
        )
    }
}

private fun DrawScope.outside(areas: List<Rect>, draw: DrawScope.() -> Unit) {
    if (areas.isEmpty()) return draw()
    val area = areas.first()
    clipRect(area.left, area.top, area.right, area.bottom, ClipOp.Difference) { outside(areas.drop(1), draw) }
}

/** A line through the whole band with a flag above it that carries the time. */
internal fun DrawScope.drawNeedle(x: Float, top: Float, bottom: Float, line: Color, core: Color) {
    val outer = 5.dp.toPx()
    val inner = 2.dp.toPx()
    drawRect(core, Offset(x - outer / 2, top), Size(outer, bottom - top))
    drawRect(line, Offset(x - inner / 2, top), Size(inner, bottom - top))
}
