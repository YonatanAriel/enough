package enough.core.usage

import enough.core.CHROME
import enough.core.at
import enough.core.decide.Decider
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleLimits
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.time.DayWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageLimitsTest {
    private val day = Bucket.range(DayWindow(at("02:00"), at("02:00", "2026-12-31"))).first

    private fun entry(bucket: Long, name: Int, millis: Long = 1) = UsageEntry(bucket, "site:h$name.example", millis)

    @Test
    fun `a busy day stays whole and in order`() {
        val busy = (0 until 96L).flatMap { quarter -> (0 until 10).map { entry(day + quarter, it + quarter.toInt()) } }
        assertEquals(busy, UsageLimits.cut(busy))
    }

    @Test
    fun `too many names in a quarter hour leave the ones with the most time`() {
        val crowd = List(5_000) { entry(day, it, millis = it.toLong()) }
        assertEquals(crowd.takeLast(UsageLimits.NAMES_PER_QUARTER_HOUR), UsageLimits.cut(crowd))
    }

    @Test
    fun `too many names in a day leave the ones with the most time`() {
        val crowd = List(96 * 100) { entry(day + it / 100, it) } + entry(day + 96, 0)
        val often = List(96) { entry(day + it, name = -1) }
        val kept = UsageLimits.cut(crowd + often)
        assertTrue(kept.containsAll(often + entry(day + 96, 0)))
        assertEquals(UsageLimits.NAMES_PER_DAY, kept.filter { it.bucket < day + 96 }.distinctBy { it.key }.size)
    }

    @Test(timeout = 20_000)
    fun `the largest file and the most rules still leave a quick decision`() {
        val label = "a.".repeat(110)
        val hosts = List(96 * 5_000) { UsageEntry(day + it / 5_000, "site:$label$it.example", 1000) }
        val tally = UsageTally()
        UsageLimits.cut(hosts).forEach { tally.add(it.bucket, it.key, it.millis) }

        val sites = List(RuleLimits.SITES_IN_RULE) { "s$it.example" }.toSet()
        val limit = DailyLimit(5, shared = false)
        val decider = Decider(RuleSet(rules = List(5) { Rule("$it", "", sites = sites, limit = limit) }))
        val window = DayWindow(at("02:00"), at("02:00", "2026-12-31"))
        repeat(20) { decider.decide(Visit(CHROME, host = "s1.example"), at("12:00"), tally.during(window)) }
    }
}
