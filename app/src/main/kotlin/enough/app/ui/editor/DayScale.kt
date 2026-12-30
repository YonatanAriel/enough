package enough.app.ui.editor

import enough.app.ui.dayline.Span
import enough.app.ui.words.MINUTES_PER_DAY
import enough.core.rules.BlockedHours
import kotlin.math.abs
import kotlin.math.roundToInt

const val HOURS_STEP = 15
private const val QUARTERS = MINUTES_PER_DAY / HOURS_STEP

enum class HoursEnd { START, END }

/** Turns places on the hours line into clock times and back. */
class DayScale(width: Float, private val inset: Float, private val dayStart: Int) {
    private val length = width - 2 * inset

    /** Rounded to a quarter of an hour. Neither end can be pulled over the edge that belongs to the other. */
    fun minuteAt(x: Float, end: HoursEnd): Int {
        val quarters = ((x - inset) / length * QUARTERS).roundToInt()
        val reachable = if (end == HoursEnd.START) 0 until QUARTERS else 1..QUARTERS
        return (dayStart + quarters.coerceIn(reachable) * HOURS_STEP) % MINUTES_PER_DAY
    }

    fun xOf(minuteOfDay: Int): Float = inset + length * sinceDayStart(minuteOfDay, dayStart) / MINUTES_PER_DAY

    /** A block that ends when the day does ends at the right edge, not at the left. */
    fun xOfEnd(minuteOfDay: Int): Float = if (minuteOfDay == dayStart) inset + length else xOf(minuteOfDay)
}

fun nearestEnd(hours: BlockedHours, scale: DayScale, x: Float): HoursEnd {
    val toStart = abs(x - scale.xOf(hours.startMinute))
    val toEnd = abs(x - scale.xOfEnd(hours.endMinute))
    return if (toStart <= toEnd) HoursEnd.START else HoursEnd.END
}

fun BlockedHours.pulledTo(minute: Int, end: HoursEnd): BlockedHours =
    if (end == HoursEnd.START) copy(startMinute = minute) else copy(endMinute = minute)

/** One piece, or two when the block runs past the end of the owner's day. */
fun BlockedHours.spansFrom(dayStart: Int): List<Span> {
    val from = sinceDayStart(startMinute, dayStart)
    val until = from + lengthMinutes
    return if (until <= MINUTES_PER_DAY) {
        listOf(Span(from, until))
    } else {
        listOf(Span(0, until - MINUTES_PER_DAY), Span(from, MINUTES_PER_DAY))
    }
}

private fun sinceDayStart(minuteOfDay: Int, dayStart: Int) = Math.floorMod(minuteOfDay - dayStart, MINUTES_PER_DAY)
