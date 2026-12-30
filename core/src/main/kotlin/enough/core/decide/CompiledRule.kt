package enough.core.decide

import enough.core.rules.Budget
import enough.core.rules.Rule
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import java.time.DayOfWeek
import java.time.ZonedDateTime

/** A rule with its budgets worked out once, so that checking it costs next to nothing. */
internal class CompiledRule(val rule: Rule) {
    private val everything = Budget(rule.apps, rule.allSites)
    private val budgets = rule.budgets

    fun covers(visit: Visit): Boolean = everything.covers(visit)

    fun isBlockedHour(now: ZonedDateTime): Boolean = blockedHourEnd(now) != null

    fun blockedHourEnd(now: ZonedDateTime): ZonedDateTime? =
        rule.blockedHours.mapNotNull { it.activeUntil(now) }.maxOrNull()

    fun nextBlockedHour(now: ZonedDateTime): ZonedDateTime? =
        rule.blockedHours.mapNotNull { it.nextStart(now) }.minOrNull()

    /** The smallest remainder of the budgets this visit counts against, or null without a daily limit. */
    fun secondsLeft(visit: Visit, weekday: DayOfWeek, usage: DayUsage): Long? {
        val allowed = (rule.limit ?: return null).minutesOn(weekday) * 60L
        return budgets.filter { it.covers(visit) }.minOfOrNull { allowed - it.usedSeconds(usage) }
    }
}
