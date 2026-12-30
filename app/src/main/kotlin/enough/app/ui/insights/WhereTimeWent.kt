package enough.app.ui.insights

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.components.AppIcon
import enough.app.ui.components.SiteIcon
import enough.app.ui.words.appName
import enough.app.ui.words.isolated
import enough.core.insights.DayReport

private const val SHOWN_TODAY = 4

/** The apps and websites that took the most of today. A few are enough, because the averages below tell the rest. */
@Composable
internal fun TodayInParts(today: DayReport) {
    val parts = listOf(today)
    Apps(R.string.apps_today_title, parts, SHOWN_TODAY)
    Sites(R.string.sites_today_title, parts, SHOWN_TODAY)
}

/** The same on an average day. */
@Composable
internal fun AverageInParts(days: List<DayReport>) {
    Apps(R.string.apps_title, days)
    Sites(R.string.sites_title, days)
}

@Composable
private fun Apps(title: Int, days: List<DayReport>, count: Int = MOST_SHOWN) =
    TargetList(stringResource(title), days.averages(DayReport::apps), { AppIcon(it) }, { appName(it) }, count)

@Composable
private fun Sites(title: Int, days: List<DayReport>, count: Int = MOST_SHOWN) =
    TargetList(stringResource(title), days.averages(DayReport::sites), { SiteIcon() }, { isolated(it) }, count)
