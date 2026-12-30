package enough.app.ui.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import enough.app.R

/** Minutes in words: "45 minutes", "1 hour", "2 hours and 5 minutes". */
@Composable
fun durationWords(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> pluralStringResource(R.plurals.minutes, rest, rest)
        rest == 0 -> pluralStringResource(R.plurals.hours, hours, hours)
        else -> pluralStringResource(R.plurals.hours, hours, hours) + pluralStringResource(R.plurals.and_minutes, rest, rest)
    }
}

/** What belongs beside a big [shortDuration] of time that is left. */
@Composable
fun leftUnit(minutes: Int): String =
    if (minutes < 60) pluralStringResource(R.plurals.left_minutes, minutes) else stringResource(R.string.left_hours)

/** What belongs beside a big [shortDuration] of a daily limit. */
@Composable
fun perDayUnit(minutes: Int): String =
    if (minutes < 60) pluralStringResource(R.plurals.per_day_minutes, minutes) else stringResource(R.string.per_day_hours)
