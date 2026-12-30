package enough.app.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.pageMargin
import enough.app.ui.words.appName
import enough.app.ui.words.clock
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated
import enough.core.insights.Observation

/** One plain sentence, with a button when there is something to do about it. */
@Composable
fun ObservationRow(observation: Observation, onLimitApp: (String) -> Unit) {
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        Text(observation.words(), style = MaterialTheme.typography.titleLarge)
        if (observation is Observation.NoLimitYet) {
            OutlineButton(
                stringResource(R.string.limit_this_app, appName(observation.packageName)),
                { onLimitApp(observation.packageName) },
                icon = R.drawable.ic_add,
            )
        }
    }
}

@Composable
private fun Observation.words(): String = when (this) {
    is Observation.BlocksHeld -> pluralStringResource(R.plurals.saw_blocks, count, count)
    is Observation.LessThanLastWeek -> stringResource(R.string.saw_less, percent)
    is Observation.MoreThanLastWeek -> stringResource(R.string.saw_more, percent)
    is Observation.BusiestHour ->
        stringResource(R.string.saw_busiest_hour, isolated(clock(hour * 60)), isolated(clock((hour + 1) % 24 * 60)))
    is Observation.MostlyOneApp -> stringResource(R.string.saw_mostly_one_app, percent, appName(packageName))
    is Observation.NoLimitYet ->
        stringResource(R.string.saw_no_limit, appName(packageName), durationWords((secondsPerDay / 60).toInt()))
}
