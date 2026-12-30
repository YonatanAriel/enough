package enough.core.insights

import enough.core.time.DayWindow

/** One day in numbers. */
data class DayReport(
    val window: DayWindow,
    /** Time in apps. A website is part of its browser's time, so sites are not added on top. */
    val totalSeconds: Long,
    val apps: List<TargetTime>,
    val sites: List<TargetTime>,
    val sections: List<TargetTime>,
    /** Seconds per quarter of an hour, from the start of the owner's day. Used to draw the day line. */
    val quarters: List<Long>,
    val unlocks: Int,
    val blocks: Int,
)

/** [name] is a package, a host or a section, without the prefix it is stored under. */
data class TargetTime(val name: String, val seconds: Long)

/** Time per app over several days, longest first. */
internal fun List<DayReport>.appTotals(): List<TargetTime> =
    flatMap(DayReport::apps)
        .groupBy(TargetTime::name, TargetTime::seconds)
        .map { (app, seconds) -> TargetTime(app, seconds.sum()) }
        .sortedByDescending(TargetTime::seconds)
