package enough.app.ui.words

import java.time.ZonedDateTime
import java.util.Locale

private const val MINUTES_PER_HOUR = 60
const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

/** Keeps a name or a time in one piece inside a sentence that runs the other way. */
fun isolated(text: String): String = "\u2068$text\u2069"

/** `450` becomes `07:30`. */
fun clock(minuteOfDay: Int): String = figures("%02d:%02d", minuteOfDay)

fun clock(moment: ZonedDateTime): String = clock(moment.minuteOfDay)

val ZonedDateTime.minuteOfDay: Int get() = hour * MINUTES_PER_HOUR + minute

/** Seconds as minutes, rounded up, so that "1" is shown until nothing is left. */
fun minutesLeft(seconds: Long): Int = ((seconds.coerceAtLeast(0) + 59) / 60).toInt()

/** `12` below an hour, `1:20` from there on. */
fun shortDuration(minutes: Int): String = if (minutes < MINUTES_PER_HOUR) "$minutes" else figures("%d:%02d", minutes)

private fun figures(pattern: String, minutes: Int) =
    pattern.format(Locale.ROOT, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
