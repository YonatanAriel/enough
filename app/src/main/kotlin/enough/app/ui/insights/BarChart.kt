package enough.app.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

/** One bar. An empty [label] leaves the space under it free. */
data class ChartBar(val value: Float, val label: String, val color: Color)

/**
 * Bars from left to right in both languages. A tap picks the nearest one. [description] tells people who listen to the
 * screen everything that the bars show.
 */
@Composable
fun BarChart(
    bars: List<ChartBar>,
    picked: Int?,
    onPick: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = palette
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val labels = bars.mapIndexed { index, bar ->
        measurer.measure(
            bar.label,
            style.copy(color = if (index == picked) colors.ink else colors.quietInk),
            maxLines = 1,
        )
    }
    val labelHeight = with(LocalDensity.current) { (labels.maxOfOrNull { it.size.height } ?: 0).toDp() }
    val pick by rememberUpdatedState(onPick)
    val highest = bars.maxOfOrNull(ChartBar::value)?.takeIf { it > 0 } ?: 1f

    Canvas(
        modifier.fillMaxWidth()
            .height(PLOT + LABEL_GAP + labelHeight)
            .clearAndSetSemantics { contentDescription = description }
            .pointerInput(bars.size) {
                detectTapGestures { pick((it.x / size.width * bars.size).toInt().coerceIn(bars.indices)) }
            },
    ) {
        val slot = size.width / bars.size
        val base = PLOT.toPx()
        drawLine(colors.outline, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        bars.forEachIndexed { index, bar ->
            val center = slot * (index + 0.5f)
            val width = minOf(slot - 2.dp.toPx(), WIDEST.toPx())
            if (index == picked) {
                drawRect(
                    colors.bandAhead,
                    Offset(slot * index, 0f),
                    size.copy(width = slot, height = base),
                )
            }
            drawBar(center - width / 2, width, base, (base - 8.dp.toPx()) * bar.value / highest, bar.color)
        }
        placedLabels(labels.map { it.size.width }, picked, size.width, 4.dp.toPx()).forEach { (index, left) ->
            drawText(labels[index], topLeft = Offset(left, base + LABEL_GAP.toPx()))
        }
    }
}

private val PLOT = 120.dp
private val LABEL_GAP = 6.dp
private val WIDEST = 24.dp

private fun DrawScope.drawBar(left: Float, width: Float, base: Float, height: Float, color: Color) {
    if (height <= 0f) return
    val tall = height.coerceAtLeast(2.dp.toPx())
    val round = CornerRadius(minOf(4.dp.toPx(), width / 3, tall))
    val shape = RoundRect(
        left,
        base - tall,
        left + width,
        base,
        topLeftCornerRadius = round,
        topRightCornerRadius = round,
    )
    drawPath(Path().apply { addRoundRect(shape) }, color)
}
