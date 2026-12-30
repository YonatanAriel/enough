package enough.core.time

import java.time.DayOfWeek
import java.time.ZonedDateTime

/** One of the owner's days, from [start] up to but not including [end]. */
data class DayWindow(val start: ZonedDateTime, val end: ZonedDateTime) {

    /** The weekday that daily limits go by. */
    val weekday: DayOfWeek get() = start.dayOfWeek

    operator fun contains(moment: ZonedDateTime): Boolean = moment >= start && moment < end
}
