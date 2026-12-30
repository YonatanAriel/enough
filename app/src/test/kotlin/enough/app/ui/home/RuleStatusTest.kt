package enough.app.ui.home

import enough.core.decide.BlockReason
import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.usage.DayUsage
import enough.core.usage.UsageKey
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleStatusTest {
    private val now = ZonedDateTime.of(2027, 3, 9, 20, 0, 0, 0, ZoneId.of("Asia/Jerusalem"))
    private val everyDay = DayOfWeek.entries.toSet()
    private val limited = Rule("a", "A", apps = setOf("x", "y"), limit = DailyLimit(30))

    private fun status(rule: Rule, vararg seconds: Pair<String, Long>, dayStart: Int = 0) =
        RuleSet(dayStartMinute = dayStart, rules = listOf(rule))
            .statuses(DayUsage(seconds.associate { UsageKey.app(it.first) to it.second }), now)
            .single()

    @Test
    fun `shared minutes are added up`() {
        val status = status(limited, "x" to 600, "y" to 300) as RuleStatus.Limited
        assertEquals(900, status.secondsLeft)
        assertEquals(0.5f, status.shareLeft)
        assertNull(status.tightest)
    }

    @Test
    fun `separate minutes show the target with the least left and name the ones used up`() {
        val separate = limited.copy(apps = setOf("x", "y", "z"), limit = DailyLimit(30, shared = false))
        val status = status(separate, "x" to 1800, "y" to 1200) as RuleStatus.Limited
        assertEquals(600, status.secondsLeft)
        assertEquals(setOf("y"), status.tightest?.apps)
        assertEquals(listOf(setOf("x")), status.closed.map { it.apps })
    }

    @Test
    fun `a used up limit opens when the next day starts`() {
        val status = status(limited, "x" to 1800, dayStart = 4 * 60) as RuleStatus.Closed
        assertEquals(BlockReason.DAILY_LIMIT, status.reason)
        assertEquals(now.plusHours(8), status.reopensAt)
    }

    @Test
    fun `blocked hours win over minutes that are left`() {
        val status = status(
            limited.copy(blockedHours = listOf(BlockedHours(everyDay, 19 * 60, 7 * 60))),
        ) as RuleStatus.Closed
        assertEquals(BlockReason.BLOCKED_HOURS, status.reason)
        assertEquals(now.plusHours(11), status.reopensAt)
    }

    @Test
    fun `a rule with hours only says when it closes`() {
        val status = status(
            limited.copy(limit = null, blockedHours = listOf(BlockedHours(everyDay, 22 * 60, 7 * 60))),
        ) as RuleStatus.Open
        assertEquals(now.plusHours(2), status.closesAt)
    }

    @Test
    fun `the rule with the least time comes first and rules that are off are left out`() {
        val rules = RuleSet(
            paused = true,
            rules = listOf(
                Rule("long", "", apps = setOf("x"), limit = DailyLimit(60)),
                Rule("off", "", enabled = false, apps = setOf("x"), limit = DailyLimit(5)),
                Rule("short", "", apps = setOf("y"), limit = DailyLimit(10)),
            ),
        )
        assertEquals(listOf("short", "long"), rules.statuses(DayUsage.NONE, now).map { it.rule.id })
    }

    @Test
    fun `a limit of nothing is closed, not empty`() {
        assertTrue(status(limited.copy(limit = DailyLimit(0))) is RuleStatus.Closed)
    }
}
