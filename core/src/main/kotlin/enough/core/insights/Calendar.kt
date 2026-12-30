package enough.core.insights

import enough.core.time.DayStart
import enough.core.time.DayWindow
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** The owner's days, newest first, going back from [now]. */
fun DayStart.daysBack(now: ZonedDateTime): Sequence<DayWindow> =
    generateSequence(windowAt(now)) { windowAt(it.start.minusSeconds(1)) }

/** The last [count] days, oldest first. The last one is today. */
fun DayStart.lastDays(count: Int, now: ZonedDateTime): List<DayWindow> = daysBack(now).take(count).toList().asReversed()

/** Two weeks that start on Sunday, oldest day first. [thisWeek] ends with today. */
data class TwoWeeks(val lastWeek: List<DayWindow>, val thisWeek: List<DayWindow>) {
    companion object {
        fun at(now: ZonedDateTime, dayStart: DayStart): TwoWeeks {
            val today = dayStart.windowAt(now).start.toLocalDate()
            val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
            val days = dayStart.daysBack(now)
                .takeWhile { it.start.toLocalDate() >= sunday.minusWeeks(1) }
                .toList()
                .asReversed()
            val (lastWeek, thisWeek) = days.partition { it.start.toLocalDate() < sunday }
            return TwoWeeks(lastWeek, thisWeek)
        }
    }
}
