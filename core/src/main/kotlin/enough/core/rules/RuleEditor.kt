package enough.core.rules

import enough.core.time.DayStart
import java.time.ZonedDateTime
import java.util.UUID

/** The one place where rules change. Tidies up what was asked for and tells whether the text has to be typed first. */
class RuleEditor(newId: () -> String = { UUID.randomUUID().toString() }) {
    private val tidy = TidyRules(newId)

    fun edit(present: RuleSet, change: RuleChange, now: ZonedDateTime): EditedRules {
        val wanted = present.with(change, now)
        val tidied = wanted.copy(rules = tidy(wanted.rules), updatedAt = present.updatedAt)
        val result = if (tidied == present) present else tidied.copy(updatedAt = now.toInstant().toString())
        return if (Strictness.isLooser(present, result)) EditedRules.NeedsText(result) else EditedRules.Free(result)
    }

    private fun RuleSet.with(change: RuleChange, now: ZonedDateTime): RuleSet = when (change) {
        is RuleChange.SaveRule -> withRule(change.rule)
        is RuleChange.RemoveRule -> withoutRule(change.id)
        is RuleChange.SwitchSection ->
            copy(sections = if (change.isBlocked) sections + change.section else sections - change.section)
        is RuleChange.Pause -> copy(paused = change.isPaused)
        is RuleChange.MoveDayStart -> startingAt(dayStartMovedTo(change.minute, now))
        is RuleChange.ReplaceAll -> change.rules.startingAt(dayStartMovedTo(change.rules.dayStartMinute, now))
    }

    private fun RuleSet.startingAt(start: DayStart) = copy(dayStartMinute = start.minute, dayStartChange = start.change)

    /** Without daily limits there is no time to win, so the new start applies at once. */
    private fun RuleSet.dayStartMovedTo(minute: Int, now: ZonedDateTime): DayStart = when {
        minute == dayStartMinute -> dayStart
        rules.none { it.limit != null } -> DayStart(minute)
        else -> dayStart.movedTo(minute, now)
    }
}
