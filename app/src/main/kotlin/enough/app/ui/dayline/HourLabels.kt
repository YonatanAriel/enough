package enough.app.ui.dayline

import enough.app.ui.words.MINUTES_PER_DAY

/** An hour written under the day line, [at] minutes from the start of the day. */
data class HourLabel(val at: Int, val minuteOfDay: Int)

private const val STEP = 6 * 60
private const val ROOM = 150

/** The start of the day, then every sixth hour of the clock that doesn't crowd the start or the end. */
fun hourLabels(startMinute: Int, lengthMinutes: Int): List<HourLabel> {
    val first = (STEP - startMinute % STEP) % STEP
    val round = (first until lengthMinutes step STEP).filter { it >= ROOM && it <= lengthMinutes - ROOM }
    return (listOf(0) + round).map { HourLabel(it, (startMinute + it) % MINUTES_PER_DAY) }
}
