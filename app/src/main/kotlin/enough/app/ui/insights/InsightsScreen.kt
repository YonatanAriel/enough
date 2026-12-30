package enough.app.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.AppIcon
import enough.app.ui.components.Heading
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.SiteIcon
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.WeekTotals
import enough.app.ui.dayline.DayLine
import enough.app.ui.dayline.dayPicture
import enough.app.ui.time.LocalNow
import enough.app.ui.words.appName
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated
import enough.core.insights.DayReport
import enough.core.insights.Observation
import enough.core.rules.RuleSet

private const val MOST_SENTENCES = 3

/** What there is to know in at most three sentences, and the pictures behind them for whoever wants more. */
@Composable
fun InsightsScreen(
    days: List<DayReport>?,
    weeks: WeekTotals?,
    observations: List<Observation>,
    rules: RuleSet,
    onLimitApp: (String) -> Unit,
) {
    Page(stringResource(R.string.place_insights)) {
        if (days.isNullOrEmpty() || days.all { it.totalSeconds == 0L }) {
            if (days != null) Text(stringResource(R.string.insights_empty), Modifier.pageMargin())
            return@Page
        }
        observations.take(MOST_SENTENCES).forEach { ObservationRow(it, onLimitApp) }
        Today(days.last(), rules)
        weeks?.let { WeekBars(it) }
        if (days.size > 1) DaysChart(days)
        val recent = remember(days) { days.recentDays() }
        HoursChart(recent)
        TargetList(
            stringResource(R.string.apps_title),
            recent.averages(DayReport::apps),
            { AppIcon(it) },
            { appName(it) },
        )
        TargetList(
            stringResource(R.string.sites_title),
            recent.averages(DayReport::sites),
            { SiteIcon() },
            { isolated(it) },
        )
    }
}

@Composable
private fun Today(today: DayReport, rules: RuleSet) {
    val now = LocalNow.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.today_title), Modifier.pageMargin().padding(bottom = 4.dp))
        DayLine(remember(today, rules, now) { dayPicture(today, rules, now) })
        Column(Modifier.pageMargin()) {
            Text(stringResource(R.string.used_today, durationWords((today.totalSeconds / 60).toInt())))
            QuietText(pluralStringResource(R.plurals.unlocks, today.unlocks, today.unlocks))
            if (today.blocks > 0) QuietText(pluralStringResource(R.plurals.blocks, today.blocks, today.blocks))
        }
    }
}
