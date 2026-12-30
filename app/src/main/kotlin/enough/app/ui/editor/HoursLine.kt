package enough.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import enough.app.ui.dayline.DayPicture
import enough.app.ui.dayline.drawDay
import enough.app.ui.dayline.hourLabels
import enough.app.ui.theme.Palette
import enough.app.ui.theme.palette
import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.clock
import enough.app.ui.words.hoursWords
import enough.core.rules.BlockedHours

private val INSET = 8.dp
private val TOP = 8.dp
private val BAND = 56.dp

/**
 * The day line with one block of closed hours whose ends can be pulled. The day starts where the owner's day does.
 * TalkBack reads the hours; the buttons below the line change them without dragging.
 */
@Composable
fun HoursLine(hours: BlockedHours, dayStart: Int, onChange: (BlockedHours) -> Unit, modifier: Modifier = Modifier) {
    val colors = palette
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.quietInk)
    val labels = hourLabels(dayStart, MINUTES_PER_DAY).map {
        it.at to measurer.measure(clock(it.minuteOfDay), labelStyle, layoutDirection = LayoutDirection.Ltr)
    }
    val labelHeight = with(LocalDensity.current) { labels.first().second.size.height.toDp() }
    val words = hoursWords(hours)
    val shown by rememberUpdatedState(hours)
    val change by rememberUpdatedState(onChange)

    Canvas(
        modifier.fillMaxWidth()
            .height(TOP * 2 + BAND + labelHeight + 8.dp)
            .clearAndSetSemantics { contentDescription = words }
            .pointerInput(dayStart) {
                var pulled: HoursEnd? = null
                val scale = DayScale(size.width.toFloat(), INSET.toPx(), dayStart)
                detectHorizontalDragGestures(
                    onDragStart = { pulled = nearestEnd(shown, scale, it.x) },
                    onHorizontalDrag = { touch, _ ->
                        pulled?.let { end -> change(shown.pulledTo(scale.minuteAt(touch.position.x, end), end)) }
                    },
                )
            },
    ) {
        val scale = DayScale(size.width, INSET.toPx(), dayStart)
        val band = Rect(INSET.toPx(), TOP.toPx(), size.width - INSET.toPx(), (TOP + BAND).toPx())
        drawDay(DayPicture(dayStart, blocked = hours.spansFrom(dayStart)), colors, band)
        labels.forEach { (at, text) ->
            val center = band.left + band.width * at / MINUTES_PER_DAY
            val x = (center - text.size.width / 2f).coerceIn(0f, size.width - text.size.width)
            drawText(text, topLeft = Offset(x, band.bottom + (TOP + 4.dp).toPx()))
        }
        drawGrip(scale.xOf(hours.startMinute), band, colors)
        drawGrip(scale.xOfEnd(hours.endMinute), band, colors)
    }
}

private fun DrawScope.drawGrip(x: Float, band: Rect, colors: Palette) {
    val grip = Rect(Offset(x, band.center.y), 6.dp.toPx()).inflateHeight(band.height / 2 + 1.dp.toPx())
    val rim = grip.inflate(1.5.dp.toPx())
    drawRoundRect(colors.sheet, rim.topLeft, rim.size, CornerRadius(5.dp.toPx()))
    drawRoundRect(colors.ink, grip.topLeft, grip.size, CornerRadius(4.dp.toPx()))
}

/** Taller on both sides, equally wide. */
private fun Rect.inflateHeight(by: Float) = Rect(left, top - by, right, bottom + by)
