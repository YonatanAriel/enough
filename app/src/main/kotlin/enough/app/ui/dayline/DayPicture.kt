package enough.app.ui.dayline

import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.minuteOfDay
import enough.core.insights.DayReport
import enough.core.rules.BlockedHours
import enough.core.rules.RuleSet
import enough.core.time.DayWindow
import java.time.Duration
import java.time.ZonedDateTime

/** Minutes counted from the start of the owner's day. */
data class Span(val from: Int, val until: Int)

/** What the day line shows. [used] has one value between 0 and 1 for every quarter of an hour. */
data class DayPicture(
    val startMinute: Int,
    val lengthMinutes: Int = MINUTES_PER_DAY,
    val used: List<Float> = emptyList(),
    val blocked: List<Span> = emptyList(),
    val now: Int? = null,
)

private const val QUARTER_SECONDS = 15 * 60f

fun dayPicture(day: DayReport, rules: RuleSet, now: ZonedDateTime? = null): DayPicture = DayPicture(
    startMinute = day.window.start.minuteOfDay,
    lengthMinutes = day.window.minuteAt(day.window.end),
    used = day.quarters.map { (it / QUARTER_SECONDS).coerceIn(0f, 1f) },
    blocked = blockedSpans(rules.activeRules.flatMap { it.blockedHours }, day.window),
    now = now?.takeIf { it in day.window }?.let(day.window::minuteAt),
)

/** Where [hours] fall inside [window], with overlapping blocks joined. */
fun blockedSpans(hours: List<BlockedHours>, window: DayWindow): List<Span> {
    val firstDate = window.start.toLocalDate().minusDays(1)
    val dates = generateSequence(firstDate) { it.plusDays(1) }.takeWhile { it <= window.end.toLocalDate() }.toList()
    val spans = hours.flatMap { block ->
        dates.filter { it.dayOfWeek in block.days }.mapNotNull { date ->
            val start = date.atStartOfDay().plusMinutes(block.startMinute.toLong()).atZone(window.start.zone)
            val end = start.toLocalDateTime().plusMinutes(block.lengthMinutes.toLong()).atZone(window.start.zone)
            window.spanOf(start, end)
        }
    }
    return joined(spans)
}

private fun DayWindow.spanOf(from: ZonedDateTime, until: ZonedDateTime): Span? =
    if (until <= start || from >= end) {
        null
    } else {
        Span(minuteAt(if (from < start) start else from), minuteAt(if (until > end) end else until))
    }

private fun DayWindow.minuteAt(moment: ZonedDateTime): Int = Duration.between(start, moment).toMinutes().toInt()

private fun joined(spans: List<Span>): List<Span> = spans.sortedBy(Span::from).fold(emptyList()) { done, next ->
    val last = done.lastOrNull()
    if (last == null || next.from > last.until) {
        done + next
    } else {
        done.dropLast(1) + Span(last.from, maxOf(last.until, next.until))
    }
}
