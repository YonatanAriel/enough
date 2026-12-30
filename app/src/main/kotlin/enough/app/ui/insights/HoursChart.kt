package enough.app.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.Heading
import enough.app.ui.components.pageMargin
import enough.app.ui.dayline.hourLabels
import enough.app.ui.theme.palette
import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.clock
import enough.app.ui.words.isolated
import enough.app.ui.words.minuteOfDay
import enough.core.insights.DayReport
import kotlin.math.roundToInt

/** At which hours the phone is used, on an average day of the last week. */
@Composable
fun HoursChart(days: List<DayReport>) {
    val pattern = remember(days) { days.hourPattern() }
    val busiest = pattern.indices.maxBy { pattern[it] }
    if (pattern[busiest] == 0f) return
    var picked by remember(busiest) { mutableStateOf(busiest) }
    val dayStart = days.last().window.start.minuteOfDay
    val labelled = hourLabels(dayStart, MINUTES_PER_DAY).map { it.at / 60 }
    fun clockAt(hour: Int) = clock((dayStart + hour * 60) % MINUTES_PER_DAY)

    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.hours_chart_title))
        Text(hourWords(clockAt(picked), clockAt(picked + 1), pattern[picked]))
        BarChart(
            bars = pattern.mapIndexed { hour, share ->
                ChartBar(share, if (hour in labelled) clockAt(hour) else "", palette.used)
            },
            picked = picked,
            onPick = { picked = it },
            description = stringResource(
                R.string.busiest_hour,
                hourWords(clockAt(busiest), clockAt(busiest + 1), pattern[busiest]),
            ),
        )
    }
}

@Composable
private fun hourWords(from: String, until: String, share: Float): String {
    val minutes = (share * 60).roundToInt()
    return pluralStringResource(R.plurals.hour_and_minutes, minutes, isolated(from), isolated(until), minutes)
}
