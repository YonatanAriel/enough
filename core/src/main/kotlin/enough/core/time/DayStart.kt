package enough.core.time

import enough.core.rules.atMinute
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.serialization.Serializable

/** Remembers the old start hour until the day on which it was changed is over. */
@Serializable
data class DayStartChange(val previousMinute: Int, val todayEndsAt: Long)

/**
 * When the owner's day starts, in minutes after local midnight.
 *
 * Changing it can't win back time: the day under way still ends when it was going to. What is left until the first
 * new start is either added to that day or becomes a day of its own, so one day lasts between 12 and 36 hours.
 */
data class DayStart(val minute: Int, val change: DayStartChange? = null) {

    fun windowAt(now: ZonedDateTime): DayWindow {
        if (change == null) return regularWindow(now, minute)

        val oldEnd = Instant.ofEpochSecond(change.todayEndsAt).atZone(now.zone)
        val firstNewStart = regularWindow(oldEnd.minusSeconds(1), minute).end
        val dayOfChange = regularWindow(oldEnd.minusSeconds(1), change.previousMinute)
        val gapIsShort = Duration.between(oldEnd, firstNewStart) < HALF_DAY

        return when {
            now >= firstNewStart -> regularWindow(now, minute)
            gapIsShort && now >= dayOfChange.start -> dayOfChange.copy(end = firstNewStart)
            now >= oldEnd -> DayWindow(oldEnd, firstNewStart)
            else -> regularWindow(now, change.previousMinute)
        }
    }

    /** Moves the start of the day to [newMinute] without shortening the day under way. */
    fun movedTo(newMinute: Int, now: ZonedDateTime): DayStart {
        val today = windowAt(now)
        val currentMinute = today.start.hour * 60 + today.start.minute
        return DayStart(newMinute, DayStartChange(currentMinute, today.end.toEpochSecond()))
    }

    private fun regularWindow(now: ZonedDateTime, minute: Int): DayWindow {
        val today = now.toLocalDate()
        val startToday = today.atMinute(minute, now.zone)
        val firstDay = if (startToday <= now) today else today.minusDays(1)
        return DayWindow(firstDay.atMinute(minute, now.zone), firstDay.plusDays(1).atMinute(minute, now.zone))
    }

    private companion object {
        val HALF_DAY: Duration = Duration.ofHours(12)
    }
}
