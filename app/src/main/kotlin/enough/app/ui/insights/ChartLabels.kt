package enough.app.ui.insights

/** A label of a chart and the place of its left edge. */
data class PlacedLabel(val index: Int, val left: Float)

/**
 * Centres every label under its bar and leaves out those that would touch another one, as happens with large text.
 * The picked bar and then the last ones, which are the most recent, come first.
 */
fun placedLabels(widths: List<Int>, picked: Int?, room: Float, gap: Float): List<PlacedLabel> {
    val slot = room / widths.size.coerceAtLeast(1)
    val order = listOfNotNull(picked) + widths.indices.reversed().filter { it != picked }
    return order.filter { widths[it] > 0 }.fold(emptyList()) { placed, index ->
        val left = (slot * (index + 0.5f) - widths[index] / 2f).coerceIn(0f, maxOf(0f, room - widths[index]))
        val right = left + widths[index]
        val isFree = placed.all { right + gap <= it.left || left >= it.left + widths[it.index] + gap }
        if (isFree) placed + PlacedLabel(index, left) else placed
    }
}
