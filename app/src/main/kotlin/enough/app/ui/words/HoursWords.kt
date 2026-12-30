package enough.app.ui.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.fullName
import enough.app.ui.language.weekInOrder
import enough.core.rules.BlockedHours
import java.time.DayOfWeek

/** "from 22:00 to 07:00, every day" */
@Composable
fun hoursWords(hours: BlockedHours): String =
    if (hours.startMinute == hours.endMinute && hours.startMinute == 0) {
        stringResource(R.string.hours_all_day, daysWords(hours.days))
    } else {
        stringResource(
            R.string.hours_from_until,
            isolated(clock(hours.startMinute)),
            isolated(clock(hours.endMinute)),
            daysWords(hours.days),
        )
    }

/** "every day", "Sunday to Thursday" or "Friday, Saturday" */
@Composable
fun daysWords(days: Set<DayOfWeek>): String {
    val language = LocalLanguage.current
    val week = weekInOrder()
    val chosen = week.filter(days::contains)
    return when {
        chosen.size == week.size -> stringResource(R.string.every_day)
        chosen.isRun(week) ->
            stringResource(
                R.string.days_from_until,
                chosen.first().fullName(language),
                chosen.last().fullName(language),
            )
        else -> chosen.joinToString { it.fullName(language) }
    }
}

/** Three or more days in a row are shorter to say as a range. */
private fun List<DayOfWeek>.isRun(week: List<DayOfWeek>): Boolean =
    size >= 3 && week.indexOf(last()) - week.indexOf(first()) == size - 1
