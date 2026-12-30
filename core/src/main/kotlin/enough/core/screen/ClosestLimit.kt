package enough.core.screen

import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import java.time.ZonedDateTime

/** The daily limit with the least time left that hasn't run out yet. While it [isRunning], that time gets shorter. */
data class ClosestLimit(val rule: Rule, val secondsLeft: Long, val isRunning: Boolean) {

    /** Rounded up, so that "1 minute" stays until the last second. */
    val minutesLeft: Int get() = ((secondsLeft + 59) / 60).toInt()

    companion object {
        /** Limits that count one of [visits] come first. Without any, the closest of all limits is found. */
        fun find(rules: RuleSet, visits: Collection<Visit>, now: ZonedDateTime, usage: DayUsage): ClosestLimit? {
            val weekday = rules.dayStart.windowAt(now).weekday
            val open = rules.activeRules.flatMap { rule ->
                val allowed = (rule.limit ?: return@flatMap emptyList()).minutesOn(weekday) * 60L
                rule.budgets.map { ClosestLimit(rule, allowed - it.usedSeconds(usage), visits.any(it::covers)) }
            }.filter { it.secondsLeft > 0 }
            return open.filter { it.isRunning }.ifEmpty { open }.minByOrNull(ClosestLimit::secondsLeft)
        }
    }
}
