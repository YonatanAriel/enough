package enough.app.data

import android.content.Context
import enough.app.system.InstalledApps
import enough.core.insights.DayReport
import enough.core.insights.DayReports
import enough.core.insights.HourPattern
import enough.core.insights.Observation
import enough.core.insights.Observations
import enough.core.insights.TwoWeeks
import enough.core.insights.WeekComparison
import enough.core.insights.WeeklySummary
import enough.core.insights.lastDays
import enough.core.time.DayWindow
import enough.core.usage.Bucket
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the time went, ready for the screens. Reads the disk, so everything here suspends. */
class History(
    private val context: Context,
    private val stores: Stores = Stores(context),
    private val database: UsageDatabase = UsageDatabase.shared(context),
) {
    private val dayStart get() = stores.rules.dayStart

    /** Asks Android about time without a running guard. Call when the screens open and before a summary. */
    suspend fun fillGaps(now: ZonedDateTime = ZonedDateTime.now()) = onDisk {
        val androidRemembers = now.minusDays(DAYS_ANDROID_REMEMBERS).toInstant().toEpochMilli()
        val end = now.toInstant().toEpochMilli()
        val start = maxOf(androidRemembers, minOf(database.filledUntil() ?: 0, end) - LATE_EVENTS.toMillis())
        val seen = SystemUsage(context).read(start, end)
        // Nothing at all means that usage access is missing. Then the same time is asked for again later.
        if (seen.usage.isNotEmpty() && database.add(seen)) database.setFilledUntil(end)
    }

    suspend fun day(window: DayWindow): DayReport = onDisk { reports(listOf(window)).of(window) }

    suspend fun today(now: ZonedDateTime = ZonedDateTime.now()): DayReport = day(dayStart.windowAt(now))

    /** The last [count] days, oldest first. The last one is today. */
    suspend fun days(count: Int = TWO_WEEKS, now: ZonedDateTime = ZonedDateTime.now()): List<DayReport> = onDisk {
        val windows = dayStart.lastDays(count, now)
        windows.map(reports(windows)::of)
    }

    /** This week, from Sunday on, next to last week. */
    suspend fun week(now: ZonedDateTime = ZonedDateTime.now()): WeekComparison = onDisk {
        val weeks = TwoWeeks.at(now, dayStart)
        WeekComparison.of(reports(weeks.lastWeek + weeks.thisWeek), weeks, now, database.firstBucket())
    }

    /** An average day by the clock, over the last fourteen days before today. */
    suspend fun hours(now: ZonedDateTime = ZonedDateTime.now()): HourPattern = HourPattern.of(wholeDays(now))

    /** At most three things worth saying, most useful first. */
    suspend fun observations(now: ZonedDateTime = ZonedDateTime.now()): List<Observation> =
        Observations.of(wholeDays(now), week(now), stores.rules)

    /** About the week that ended last Saturday. Null when there is too little to sum up. */
    suspend fun weeklySummary(now: ZonedDateTime = ZonedDateTime.now()): WeeklySummary? = onDisk {
        val week = TwoWeeks.at(now, dayStart).lastWeek
        val before = TwoWeeks.at(week.first().start, dayStart).lastWeek
        val reports = reports(before + week)
        val isWhole = (database.firstBucket() ?: Long.MAX_VALUE) <= Bucket.range(before.first()).first
        WeeklySummary.of(week.map(reports::of), before.map(reports::of), isWhole)
    }

    /**
     * Deletes the history on this phone. While there is a daily limit, today stays: deleting it would hand out the
     * day's minutes a second time.
     */
    suspend fun delete(now: ZonedDateTime = ZonedDateTime.now()): Boolean = onDisk {
        val rules = stores.rules
        val today = Bucket.range(rules.dayStart.windowAt(now)).first
        val afterNow = Bucket.at(now.toInstant().toEpochMilli()) + 1
        database.forgetBefore(if (rules.rules.any { it.limit != null }) today else afterNow)
    }

    private suspend fun wholeDays(now: ZonedDateTime) = days(TWO_WEEKS + 1, now).dropLast(1)

    private fun reports(windows: List<DayWindow>): DayReports {
        val buckets = Bucket.range(windows.first()).first..Bucket.range(windows.last()).last
        return DayReports(database.record(buckets), InstalledApps(context).homeScreens() + context.packageName)
    }

    private suspend fun <T> onDisk(work: () -> T): T = withContext(Dispatchers.IO) { work() }

    private companion object {
        const val TWO_WEEKS = 14

        /** Android keeps single events for about a week. Asking for more is harmless. */
        const val DAYS_ANDROID_REMEMBERS = 10L

        /** Some events are written down late, so the last stretch is read once more. */
        val LATE_EVENTS: Duration = Duration.ofMinutes(15)
    }
}
