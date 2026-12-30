package enough.app.ui.contract

import enough.core.insights.DayReport
import enough.core.insights.Observation
import kotlinx.coroutines.flow.StateFlow

/** Where the time went. */
interface InsightsSource {
    /** Today and the fourteen days before it, oldest first. Shorter in the first two weeks, null until it is read. */
    val days: StateFlow<List<DayReport>?>

    /** Null until there are two weeks to compare. */
    val weeks: StateFlow<WeekTotals?>

    val observations: StateFlow<List<Observation>>
}

/** Seconds since the week began, and in the same part of last week. */
data class WeekTotals(val thisWeek: Long, val lastWeekUntilNow: Long)
