package enough.app.ui.insights

import enough.core.insights.DayReport
import enough.core.insights.TargetTime
import enough.core.usage.Bucket

private const val WEEK = 7
private const val QUARTERS_PER_HOUR = 4
private const val HOURS = 24

/** The days a list or a pattern is made from: the last seven that are over and saw any use, or only today. */
fun List<DayReport>.recentDays(): List<DayReport> =
    dropLast(1).takeLast(WEEK).filter { it.totalSeconds > 0 }.ifEmpty { takeLast(1) }

/** Average share of every hour, between 0 and 1, from the start of the owner's day. */
fun List<DayReport>.hourPattern(): List<Float> = List(HOURS) { hour ->
    val seconds = sumOf { day -> day.quarters.drop(hour * QUARTERS_PER_HOUR).take(QUARTERS_PER_HOUR).sum() }
    (seconds / size.coerceAtLeast(1).toFloat() / (QUARTERS_PER_HOUR * Bucket.SECONDS)).coerceIn(0f, 1f)
}

/** Average time a day per target, longest first, without the crumbs. */
fun List<DayReport>.averages(of: (DayReport) -> List<TargetTime>): List<TargetTime> =
    flatMap(of).groupBy(TargetTime::name, TargetTime::seconds)
        .map { (name, seconds) -> TargetTime(name, seconds.sum() / size) }
        .filter { it.seconds >= 60 }
        .sortedByDescending(TargetTime::seconds)
