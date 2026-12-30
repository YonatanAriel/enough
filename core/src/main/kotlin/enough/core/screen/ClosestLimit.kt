package enough.core.screen

import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.usage.DayUsage
import java.time.ZonedDateTime

/** The daily limit with the least time left that hasn't run out yet. */
data class ClosestLimit(val rule: Rule, val secondsLeft: Long) {

    /** Rounded up, so that "1 minute" stays until the last second. */
    val minutesLeft: Int get() = ((secondsLeft + 59) / 60).toInt()

    companion object {
        fun find(rules: RuleSet, now: ZonedDateTime, usage: DayUsage): ClosestLimit? {
            val weekday = rules.dayStart.windowAt(now).weekday
            return rules.activeRules
                .mapNotNull { rule ->
                    val allowed = (rule.limit ?: return@mapNotNull null).minutesOn(weekday) * 60L
                    val left = rule.budgets.map { allowed - it.usedSeconds(usage) }.filter { it > 0 }.minOrNull()
                    left?.let { ClosestLimit(rule, it) }
                }
                .minByOrNull(ClosestLimit::secondsLeft)
        }
    }
}
