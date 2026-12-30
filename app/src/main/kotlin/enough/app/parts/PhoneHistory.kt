package enough.app.parts

import enough.app.data.History
import enough.app.ui.contract.InsightsSource
import enough.app.ui.contract.WeekTotals
import enough.core.insights.DayReport
import enough.core.insights.Observation
import enough.core.insights.WeekComparison
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where the time went, read again whenever the screens ask for it. */
class PhoneHistory(private val history: History) : InsightsSource {
    private val shownDays = MutableStateFlow<List<DayReport>?>(null)
    private val shownWeeks = MutableStateFlow<WeekTotals?>(null)
    private val shownObservations = MutableStateFlow(emptyList<Observation>())

    override val days = shownDays.asStateFlow()
    override val weeks = shownWeeks.asStateFlow()
    override val observations = shownObservations.asStateFlow()

    suspend fun refresh() {
        val now = ZonedDateTime.now()
        history.fillGaps(now)
        shownDays.value = history.days(DAYS, now)
        shownWeeks.value = history.week(now).totals()
        shownObservations.value = history.observations(now)
    }

    private fun WeekComparison.totals() =
        if (hasBothWeeks) WeekTotals(thisWeekSeconds, lastWeekSecondsSoFar) else null

    private companion object {
        /** Today and two whole weeks. */
        const val DAYS = 15
    }
}
