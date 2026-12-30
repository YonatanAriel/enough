package enough.core.rules

import enough.core.time.DayStart
import java.time.Instant
import java.time.ZonedDateTime
import java.util.UUID

/** The one place where rules change. Tidies up what was asked for and tells whether the text has to be typed first. */
class RuleEditor(newId: () -> String = { UUID.randomUUID().toString() }) {
    private val tidy = TidyRules(newId)

    /** Goes from [present] to [wanted]. The start of the day moves in its own way, so that no time can be won. */
    fun edit(present: RuleSet, wanted: RuleSet, now: ZonedDateTime): EditedRules {
        val dayStart = present.dayStartMovedTo(wanted.dayStartMinute, now)
        val tidied = wanted.copy(
            updatedAt = present.updatedAt,
            dayStartMinute = dayStart.minute,
            dayStartChange = dayStart.change,
            rules = tidy(wanted.rules),
        )
        val result = if (tidied == present) present else tidied.copy(updatedAt = timeAfter(present.updatedAt, now))
        val excess = RuleLimits.excessOf(result)
        return when {
            // Rules that are too many already can still be changed. Otherwise blocking could never be turned off.
            excess != null && excess != RuleLimits.excessOf(present) -> EditedRules.TooMuch(excess)
            Strictness.isLooser(present, result) -> EditedRules.NeedsText(result)
            else -> EditedRules.Free(result)
        }
    }

    /** Always later than the time before it, so that a clock set back can't make new rules look like old ones. */
    private fun timeAfter(previous: String?, now: ZonedDateTime): String {
        val last = previous?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return now.toInstant().toString()
        return maxOf(now.toInstant(), last.plusMillis(1)).toString()
    }

    /** Without daily limits there is no time to win, so the new start applies at once. */
    private fun RuleSet.dayStartMovedTo(minute: Int, now: ZonedDateTime): DayStart = when {
        minute == dayStartMinute -> dayStart
        rules.none { it.limit != null } -> DayStart(minute)
        else -> dayStart.movedTo(minute, now)
    }
}
