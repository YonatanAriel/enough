package enough.app.ui.dayline

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.TimeType
import enough.app.ui.theme.palette
import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.clock

/**
 * The owner's day from its own start hour: what was used, what is closed, and a needle for now. Time runs from left to
 * right in both languages, which is how Hebrew readers expect a time line too.
 */
@Composable
fun DayLine(picture: DayPicture, modifier: Modifier = Modifier, bandHeight: Dp = 76.dp) {
    val colors = palette
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.quietInk)
    val flagStyle = TimeType.small.copy(color = colors.onLeft)
    val flag = picture.now?.let { measurer.time((picture.startMinute + it) % MINUTES_PER_DAY, flagStyle) }
    val labels = remember(picture.startMinute, picture.lengthMinutes, labelStyle, LocalDensity.current) {
        hourLabels(picture.startMinute, picture.lengthMinutes)
            .map { it.at to measurer.time(it.minuteOfDay, labelStyle) }
    }
    val words = dayWords(picture)

    with(LocalDensity.current) {
        val flagHeight = flag?.let { it.size.height.toDp() + FLAG_PADDING * 2 } ?: 0.dp
        val labelHeight = labels.first().second.size.height.toDp() + LABEL_GAP
        Canvas(
            modifier.fillMaxWidth()
                .height(flagHeight + bandHeight + labelHeight)
                .clearAndSetSemantics { contentDescription = words },
        ) {
            val band = Rect(Offset(0f, flagHeight.toPx()), Size(size.width, bandHeight.toPx()))
            drawDay(picture, colors, band)
            var free = 0f
            labels.forEach { (at, text) ->
                val left = text.leftFor(band.width * at / picture.lengthMinutes, size.width)
                if (left < free) return@forEach
                drawText(text, topLeft = Offset(left, band.bottom + LABEL_GAP.toPx()))
                free = left + text.size.width + LABEL_GAP.toPx()
            }
            if (picture.now != null && flag != null) {
                val x = band.width * picture.now / picture.lengthMinutes
                val width = flag.size.width + FLAG_PADDING.toPx() * 4
                val left = (x - width / 2).coerceIn(0f, size.width - width)
                drawNeedle(
                    x.coerceIn(3.dp.toPx(), size.width - 3.dp.toPx()),
                    band.top - 1.dp.toPx(),
                    band.bottom + 5.dp.toPx(),
                    colors.left,
                    colors.ink,
                )
                drawRoundRect(colors.left, Offset(left, 0f), Size(width, band.top), CornerRadius(4.dp.toPx()))
                drawText(flag, topLeft = Offset(left + FLAG_PADDING.toPx() * 2, FLAG_PADDING.toPx()))
            }
        }
    }
}

private val FLAG_PADDING = 4.dp
private val LABEL_GAP = 8.dp
private val EDGE = 16.dp

private fun TextMeasurer.time(minuteOfDay: Int, style: TextStyle): TextLayoutResult =
    measure(clock(minuteOfDay), style, layoutDirection = LayoutDirection.Ltr)

/** Centred on [x], but never closer to the edge than the text on the rest of the page. */
private fun TextLayoutResult.leftFor(x: Float, room: Float): Float {
    val edge = with(layoutInput.density) { EDGE.toPx() }
    return (x - size.width / 2f).coerceIn(edge, maxOf(edge, room - size.width - edge))
}
