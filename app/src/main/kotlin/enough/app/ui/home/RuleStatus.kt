package enough.app.ui.home

import enough.core.decide.BlockReason
import enough.core.decide.Decider
import enough.core.decide.Verdict
import enough.core.insights.DayReport
import enough.core.rules.Budget
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import enough.core.usage.UsageKey
import java.time.ZonedDateTime

/** How a rule stands at this moment. */
sealed interface RuleStatus {
    val rule: Rule

    /** [reopensAt] is null when only changing the rule opens it again. */
    data class Closed(override val rule: Rule, val reason: BlockReason, val reopensAt: ZonedDateTime?) : RuleStatus

    /**
     * Something of the rule may be used. [tightest] is the app or site with the least time left, and is null when all
     * of them share their minutes. [closed] are those whose own minutes are used up.
     */
    data class Limited(
        override val rule: Rule,
        val secondsLeft: Long,
        val allowedSeconds: Long,
        val tightest: Budget?,
        val closed: List<Budget>,
        val closesAt: ZonedDateTime?,
    ) : RuleStatus {
        val shareLeft: Float get() = if (allowedSeconds == 0L) 0f else secondsLeft / allowedSeconds.toFloat()
    }

    /** Only blocked hours, and none of them now. */
    data class Open(override val rule: Rule, val closesAt: ZonedDateTime?) : RuleStatus
}

/** The time already counted today, in the form the rules read. */
fun DayReport.toUsage(): DayUsage {
    val byApp = apps.associate { UsageKey.app(it.name) to it.seconds }
    val bySite = sites.associate { UsageKey.site(it.name) to it.seconds }
    return DayUsage(byApp + bySite)
}

/** The rules that are on, those with the least time left first. While blocking is off they say what it would do. */
fun RuleSet.statuses(usage: DayUsage, now: ZonedDateTime): List<RuleStatus> =
    copy(paused = false).run { activeRules.map { statusOf(it, usage, now) } }.sortedBy(RuleStatus::urgency)

private val RuleStatus.urgency: Long
    get() = when (this) {
        is RuleStatus.Limited -> secondsLeft
        is RuleStatus.Closed -> Long.MAX_VALUE - 1
        is RuleStatus.Open -> Long.MAX_VALUE
    }

private fun RuleSet.statusOf(rule: Rule, usage: DayUsage, now: ZonedDateTime): RuleStatus {
    val alone = Decider(copy(rules = listOf(rule), sections = emptySet()))
    val visits = rule.apps.map { Visit(it) } + rule.sites.map { Visit(app = "", host = it) }
    val verdicts = visits.map { alone.decide(it, now, usage) }
    val blocked = verdicts.filterIsInstance<Verdict.Blocked>()
    val closesAt = rule.blockedHours.mapNotNull { it.nextStart(now) }.minOrNull()
    return when {
        blocked.isNotEmpty() && blocked.size == verdicts.size ->
            RuleStatus.Closed(rule, blocked.first().reason, blocked.mapNotNull { it.reopensAt }.minOrNull())
        rule.limit == null -> RuleStatus.Open(rule, closesAt)
        else -> limited(rule, usage, now, closesAt)
    }
}

private fun RuleSet.limited(rule: Rule, usage: DayUsage, now: ZonedDateTime, closesAt: ZonedDateTime?): RuleStatus {
    val limit = rule.limit ?: return RuleStatus.Open(rule, closesAt)
    val allowed = limit.minutesOn(dayStart.windowAt(now).weekday) * 60L
    val left = rule.budgets.associateWith { (allowed - it.usedSeconds(usage)).coerceAtLeast(0) }
    val (closed, open) = left.entries.partition { it.value == 0L }
    val tightest = open.minByOrNull { it.value } ?: return RuleStatus.Open(rule, closesAt)
    return RuleStatus.Limited(
        rule = rule,
        secondsLeft = tightest.value,
        allowedSeconds = allowed,
        tightest = tightest.key.takeUnless { limit.shared || rule.budgets.size == 1 },
        closed = closed.map { it.key },
        closesAt = closesAt,
    )
}
