package enough.core.rules

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.serialization.Serializable

/**
 * A weekly block. [days] are the days on which it starts, minutes count from local midnight.
 * An end at or before the start belongs to the next morning, so equal values mean 24 hours.
 */
@Serializable
data class BlockedHours(
    val days: Set<DayOfWeek>,
    val startMinute: Int,
    val endMinute: Int,
) {
    init {
        require(startMinute in 0 until MINUTES_PER_DAY) { "startMinute out of range: $startMinute" }
        require(endMinute in 0 until MINUTES_PER_DAY) { "endMinute out of range: $endMinute" }
    }

    val lengthMinutes: Int
        get() = if (endMinute > startMinute) endMinute - startMinute else MINUTES_PER_DAY - startMinute + endMinute

    /** The moment the block now running ends, or null when none is running. */
    fun activeUntil(now: ZonedDateTime): ZonedDateTime? =
        listOf(now.toLocalDate().minusDays(1), now.toLocalDate())
            .filter { it.dayOfWeek in days }
            .map { startOn(it, now.zone) to endOn(it, now.zone) }
            .filter { (start, end) -> now >= start && now < end }
            .maxOfOrNull { (_, end) -> end }

    /** The next moment after [now] at which this block starts. */
    fun nextStart(now: ZonedDateTime): ZonedDateTime? =
        (0L..DAYS_PER_WEEK).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek in days }
            .map { startOn(it, now.zone) }
            .firstOrNull { it > now }

    private fun startOn(date: LocalDate, zone: ZoneId) = date.atMinute(startMinute, zone)

    private fun endOn(date: LocalDate, zone: ZoneId) =
        (if (endMinute > startMinute) date else date.plusDays(1)).atMinute(endMinute, zone)
}

internal const val MINUTES_PER_DAY = 24 * 60
private const val DAYS_PER_WEEK = 7L

internal fun LocalDate.atMinute(minute: Int, zone: ZoneId): ZonedDateTime =
    atTime(minute / 60, minute % 60).atZone(zone)
