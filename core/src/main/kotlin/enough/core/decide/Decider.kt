package enough.core.decide

import enough.core.decide.Verdict.Allowed
import enough.core.decide.Verdict.Blocked
import enough.core.decide.Verdict.Reason
import enough.core.decide.Verdict.SectionBlocked
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import java.time.ZonedDateTime

/** Applies the rules to what is on the screen. Works from memory only, so it answers at once. */
class Decider(private val ruleSet: RuleSet) {
    private val rules = ruleSet.activeRules.map(::CompiledRule)

    fun decide(visit: Visit, now: ZonedDateTime, usage: DayUsage): Verdict {
        val covering = rules.filter { it.covers(visit) }
        val block = covering.firstNotNullOfOrNull { it.blockAt(visit, now, usage) }
        return when {
            block != null -> block.copy(reopensAt = reopening(visit, covering, now, usage))
            visit.section in ruleSet.activeSections -> SectionBlocked(visit.section!!)
            else -> allowed(visit, covering, now, usage)
        }
    }

    private fun CompiledRule.blockAt(visit: Visit, now: ZonedDateTime, usage: DayUsage): Blocked? {
        val reason = when {
            isBlockedHour(now) -> Reason.BLOCKED_HOURS
            secondsLeft(visit, dayAt(now).weekday, usage)?.let { it <= 0 } == true -> Reason.DAILY_LIMIT
            else -> return null
        }
        return Blocked(rule, reason, reopensAt = null)
    }

    private fun allowed(visit: Visit, covering: List<CompiledRule>, now: ZonedDateTime, usage: DayUsage): Allowed {
        val today = dayAt(now)
        val upcoming = covering.flatMap { rule ->
            listOfNotNull(
                rule.nextBlockedHour(now),
                rule.secondsLeft(visit, today.weekday, usage)?.let(now::plusSeconds)?.takeIf { it < today.end },
            ).map { it to rule.rule }
        }
        val (blocksAt, rule) = upcoming.minByOrNull { it.first } ?: (null to null)
        val newDay = today.end.takeIf { covering.any { it.rule.limit != null } }
        return Allowed(listOfNotNull(blocksAt, newDay).minOrNull(), blocksAt, rule)
    }

    /** Steps from the end of one block to the next until a moment is found at which nothing blocks. */
    private fun reopening(
        visit: Visit,
        covering: List<CompiledRule>,
        now: ZonedDateTime,
        usage: DayUsage,
    ): ZonedDateTime? {
        val today = dayAt(now)
        var moment = now
        repeat(MAX_STEPS) {
            val usageThen = if (moment in today) usage else DayUsage.NONE
            val ends = covering.mapNotNull { rule ->
                rule.blockedHourEnd(moment)
                    ?: dayAt(moment).end.takeIf { rule.blockAt(visit, moment, usageThen) != null }
            }
            moment = ends.maxOrNull() ?: return moment
        }
        return null
    }

    private fun dayAt(moment: ZonedDateTime) = ruleSet.dayStart.windowAt(moment)

    private companion object {
        /** More than a week of alternating blocks counts as "always". */
        const val MAX_STEPS = 32
    }
}
