package enough.app.ui.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.fullName
import enough.app.ui.time.LocalNow
import java.time.ZonedDateTime

/** "today", "tomorrow" or the weekday. */
@Composable
fun dayName(moment: ZonedDateTime): String = when (moment.toLocalDate()) {
    LocalNow.current.toLocalDate() -> stringResource(R.string.today)
    LocalNow.current.toLocalDate().plusDays(1) -> stringResource(R.string.tomorrow)
    else -> stringResource(R.string.on_day, moment.dayOfWeek.fullName(LocalLanguage.current))
}

/** "today at 22:00" */
@Composable
fun momentWords(moment: ZonedDateTime): String =
    stringResource(R.string.moment, dayName(moment), isolated(clock(moment)))
