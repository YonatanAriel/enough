package enough.app.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.Heading
import enough.app.ui.components.pageMargin
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.chipName
import enough.app.ui.language.fullName
import enough.app.ui.theme.palette
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated
import enough.core.insights.DayReport

private const val SHOWN = 14
private const val LABEL_LETTERS = 2

/** The last two weeks. The day that was tapped is written out above. */
@Composable
fun DaysChart(days: List<DayReport>) {
    val shown = days.takeLast(SHOWN)
    val language = LocalLanguage.current
    var picked by remember(shown.size) { mutableIntStateOf(shown.lastIndex) }
    val words = shown.mapIndexed { index, day ->
        val name = if (index == shown.lastIndex) stringResource(R.string.today_so_far) else day.dateWords()
        stringResource(R.string.day_and_time, name, durationWords((day.totalSeconds / 60).toInt()))
    }
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.days_title))
        Text(words[picked], style = MaterialTheme.typography.bodyLarge)
        BarChart(
            bars = shown.map { day ->
                ChartBar(
                    value = day.totalSeconds.toFloat(),
                    label = day.window.weekday.chipName(language).removeSuffix("׳").take(LABEL_LETTERS),
                    color = palette.used,
                )
            },
            picked = picked,
            onPick = { picked = it },
            description = words.joinToString(". "),
        )
    }
}

/** "Tuesday 29.12" */
@Composable
private fun DayReport.dateWords(): String {
    val date = window.start.toLocalDate()
    return window.weekday.fullName(LocalLanguage.current) + " " + isolated("${date.dayOfMonth}.${date.monthValue}")
}
