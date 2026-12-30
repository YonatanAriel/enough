package enough.core.insights

import enough.core.usage.Bucket
import java.time.ZonedDateTime
import kotlin.math.roundToInt

/**
 * This week next to last week. Only the part of last week up to the same weekday and hour is compared, so a week that
 * has just begun doesn't look like a good one.
 */
data class WeekComparison(
    val thisWeek: List<DayReport>,
    val lastWeek: List<DayReport>,
    val thisWeekSeconds: Long,
    val lastWeekSecondsSoFar: Long,
    /** False until this phone has been counting since the start of last week. */
    val hasBothWeeks: Boolean,
) {
    /** How much more (or, when negative, less) than last week. Null when there is nothing fair to compare. */
    val changePercent: Int?
        get() = if (hasBothWeeks) percentChange(lastWeekSecondsSoFar, thisWeekSeconds) else null

    companion object {
        /** [countingSince] is the first quarter of an hour with anything in it. */
        fun of(reports: DayReports, weeks: TwoWeeks, now: ZonedDateTime, countingSince: Long?): WeekComparison {
            val lastWeekStart = Bucket.range(weeks.lastWeek.first()).first
            val sameMoment = Bucket.at(now.minusWeeks(1).toInstant().toEpochMilli())
            val thisWeek = weeks.thisWeek.map(reports::of)
            return WeekComparison(
                thisWeek = thisWeek,
                lastWeek = weeks.lastWeek.map(reports::of),
                thisWeekSeconds = thisWeek.sumOf(DayReport::totalSeconds),
                lastWeekSecondsSoFar = reports.appSeconds(lastWeekStart until sameMoment),
                hasBothWeeks = countingSince != null && countingSince <= lastWeekStart,
            )
        }
    }
}

/** Null when there is nothing to compare with. */
internal fun percentChange(before: Long, after: Long): Int? =
    if (before == 0L) null else ((after - before) * 100.0 / before).roundToInt()
