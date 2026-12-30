package enough.core.insights

import enough.core.rules.RuleSet
import kotlin.math.abs

/**
 * Picks what is worth saying, most useful first. Says nothing until there are enough days to be sure, and nothing about
 * small differences that may be chance.
 */
object Observations {
    private const val MOST_SHOWN = 3
    private const val FEWEST_DAYS = 3
    private const val SMALLEST_CHANGE_PERCENT = 10
    private const val SMALLEST_CHANGE_SECONDS_PER_DAY = 10 * 60L
    private const val LONG_FOR_ONE_APP = 45 * 60L
    private const val LARGE_SHARE_PERCENT = 40
    private const val LONG_FOR_ALL_APPS = 30 * 60L
    private const val LONG_FOR_ONE_HOUR = 10 * 60L

    /** [recent] are whole days. Today isn't over, so it would pull every average down. */
    fun of(recent: List<DayReport>, week: WeekComparison, rules: RuleSet): List<Observation> {
        val days = recent.filter { it.totalSeconds > 0 }
        if (days.size < FEWEST_DAYS) return emptyList()

        val unlimited = noLimitYet(days, rules)
        return listOfNotNull(
            blocksHeld(week),
            changeSinceLastWeek(week),
            unlimited,
            mostlyOneApp(days).takeIf { it?.packageName != unlimited?.packageName },
            busiestHour(HourPattern.of(days)),
        ).take(MOST_SHOWN)
    }

    private fun blocksHeld(week: WeekComparison): Observation? =
        week.thisWeek.sumOf(DayReport::blocks).takeIf { it > 0 }?.let(Observation::BlocksHeld)

    private fun changeSinceLastWeek(week: WeekComparison): Observation? {
        val percent = week.changePercent ?: return null
        val days = week.thisWeek.size
        val difference = abs(week.thisWeekSeconds - week.lastWeekSecondsSoFar)
        return when {
            days < FEWEST_DAYS || difference < days * SMALLEST_CHANGE_SECONDS_PER_DAY -> null
            percent <= -SMALLEST_CHANGE_PERCENT -> Observation.LessThanLastWeek(-percent)
            percent >= SMALLEST_CHANGE_PERCENT -> Observation.MoreThanLastWeek(percent)
            else -> null
        }
    }

    private fun noLimitYet(days: List<DayReport>, rules: RuleSet): Observation.NoLimitYet? {
        val ruled = rules.activeRules.flatMap { it.apps }.toSet()
        val (app, perDay) = averages(days).firstOrNull { it.name !in ruled } ?: return null
        return if (perDay >= LONG_FOR_ONE_APP) Observation.NoLimitYet(app, perDay) else null
    }

    private fun mostlyOneApp(days: List<DayReport>): Observation.MostlyOneApp? {
        val total = days.sumOf(DayReport::totalSeconds) / days.size
        val (app, perDay) = averages(days).firstOrNull() ?: return null
        val percent = (perDay * 100 / total.coerceAtLeast(1)).toInt()
        val isWorthSaying = total >= LONG_FOR_ALL_APPS && percent >= LARGE_SHARE_PERCENT
        return if (isWorthSaying) Observation.MostlyOneApp(app, percent) else null
    }

    private fun busiestHour(pattern: HourPattern): Observation? {
        val (hour, seconds) = pattern.secondsByHour.withIndex().maxBy { it.value }
        return if (seconds >= LONG_FOR_ONE_HOUR) Observation.BusiestHour(hour) else null
    }

    /** Average time per day of each app, longest first. */
    private fun averages(days: List<DayReport>): List<TargetTime> =
        days.appTotals().map { it.copy(seconds = it.seconds / days.size) }
}
