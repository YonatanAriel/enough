package enough.core.rules

import java.time.DayOfWeek
import java.util.BitSet

/**
 * Tells tightening from loosening. A change is looser when some app, site or section could be open at some moment at
 * which it was blocked before. When that can't be ruled out, the change counts as looser.
 */
object Strictness {

    fun isLooser(before: RuleSet, after: RuleSet): Boolean =
        !after.activeSections.containsAll(before.activeSections) ||
            before.activeRules.any { hoursAreLooser(it, before, after) || limitIsLooser(it, after) }

    /** A longer text is chosen freely. A shorter one makes loosening easier, so the present one has to be typed first. */
    fun isShorterText(before: Int, after: Int): Boolean = after < before

    private fun hoursAreLooser(rule: Rule, before: RuleSet, after: RuleSet): Boolean {
        if (rule.blockedHours.isEmpty()) return false
        val visits = rule.apps.map { Visit(it) } + rule.allSites.map { Visit(app = "", host = it) }
        return visits.any { visit ->
            before.blockedMinutes(visit).apply { andNot(after.blockedMinutes(visit)) }.isEmpty.not()
        }
    }

    private fun limitIsLooser(rule: Rule, after: RuleSet): Boolean = rule.budgets.any { budget ->
        DayOfWeek.entries.any { day ->
            val minutes = rule.limit!!.minutesOn(day)
            minutes < MINUTES_PER_DAY && !after.keepsLimit(budget, day, minutes)
        }
    }

    private fun RuleSet.keepsLimit(budget: Budget, day: DayOfWeek, minutes: Int): Boolean = activeRules.any { rule ->
        val limit = rule.limit
        limit != null && limit.minutesOn(day) <= minutes && rule.budgets.any { it.includes(budget) }
    }

    /** Every minute of the week during which blocked hours apply to [visit]. */
    private fun RuleSet.blockedMinutes(visit: Visit): BitSet {
        val week = BitSet(MINUTES_PER_WEEK)
        activeRules.filter { Budget(it.apps, it.allSites).covers(visit) }
            .flatMap(Rule::blockedHours)
            .forEach { hours -> hours.days.forEach { day -> week.mark(day, hours) } }
        return week
    }

    private fun BitSet.mark(day: DayOfWeek, hours: BlockedHours) {
        val start = day.ordinal * MINUTES_PER_DAY + hours.startMinute
        val end = start + hours.lengthMinutes
        set(start, minOf(end, MINUTES_PER_WEEK))
        if (end > MINUTES_PER_WEEK) set(0, end - MINUTES_PER_WEEK)
    }

    private const val MINUTES_PER_WEEK = 7 * MINUTES_PER_DAY
}
