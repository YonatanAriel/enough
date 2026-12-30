package enough.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.pageMargin
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.fullName
import enough.app.ui.language.weekInOrder
import enough.app.ui.theme.palette
import enough.app.ui.words.shortDuration
import enough.core.rules.DailyLimit
import java.time.DayOfWeek

/** Other minutes on some days. Every day is listed, so that nothing has to be guessed. */
@Composable
fun DayExceptions(limit: DailyLimit, onChange: (DailyLimit) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(limit.byDay.isNotEmpty()) }
    Column {
        SwitchRow(
            stringResource(R.string.different_days),
            isOn = isOpen,
            onChange = {
                isOpen = it
                if (!it) onChange(limit.copy(byDay = emptyMap()))
            },
        )
        if (isOpen) weekInOrder().forEach { day -> DayRow(day, limit) { onChange(limit.with(day, it)) } }
    }
}

@Composable
private fun DayRow(day: DayOfWeek, limit: DailyLimit, onChange: (Int) -> Unit) {
    val name = day.fullName(LocalLanguage.current)
    val minutes = limit.minutesOn(day)
    val isUsual = minutes == limit.minutes
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).pageMargin(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = if (isUsual) palette.quietInk else palette.ink)
        LeftToRight {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Stepper(
                    R.drawable.ic_minus,
                    "${stringResource(R.string.less_time)}, $name",
                    minutes - MINUTES_STEP,
                    onChange,
                )
                Text(
                    shortDuration(minutes),
                    Modifier.widthIn(min = 56.dp),
                    color = if (isUsual) palette.quietInk else palette.ink,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                )
                Stepper(
                    R.drawable.ic_add,
                    "${stringResource(R.string.more_time)}, $name",
                    minutes + MINUTES_STEP,
                    onChange,
                )
            }
        }
    }
}

/** A day with the usual minutes is no exception, so it isn't kept as one. */
private fun DailyLimit.with(day: DayOfWeek, minutesThen: Int): DailyLimit =
    copy(byDay = if (minutesThen == minutes) byDay - day else byDay + (day to minutesThen))
