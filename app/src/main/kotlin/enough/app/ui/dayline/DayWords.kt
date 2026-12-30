package enough.app.ui.dayline

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.clock
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated

/** The day line for people who listen to the screen. */
@Composable
fun dayWords(picture: DayPicture): String {
    val usedMinutes = (picture.used.sum() * 15).toInt()
    val used = stringResource(R.string.day_words_used, durationWords(usedMinutes))
    val closed = picture.blocked.map {
        stringResource(R.string.day_words_closed, picture.clockAt(it.from), picture.clockAt(it.until))
    }
    val now = picture.now?.let { stringResource(R.string.day_words_now, picture.clockAt(it)) }
    return (listOf(used) + closed + listOfNotNull(now)).joinToString(" ")
}

private fun DayPicture.clockAt(minute: Int) = isolated(clock((startMinute + minute) % MINUTES_PER_DAY))
