package enough.core.usage

import enough.core.CHROME
import enough.core.at
import enough.core.decide.Decider
import enough.core.decide.Verdict
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleLimits
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.web.belongsTo
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DayUsageTest {
    private val usage = DayUsage(
        mapOf(
            "site:example.com" to 1L,
            "site:m.example.com" to 10L,
            "site:badexample.com" to 100L,
            "app:$CHROME" to 9L,
        ),
    )

    @Test
    fun `a site's time is that of its own hosts`() {
        assertEquals(11, usage.ofSites(setOf("example.com")))
        assertEquals(10, usage.ofSites(setOf("m.example.com")))
        assertEquals(0, usage.ofSites(setOf("com.example", "ample.com")))
        assertEquals(0, usage.ofSites(emptySet()))
    }

    @Test
    fun `a host counts once when several sites match it`() {
        assertEquals(11, usage.ofSites(setOf("example.com", "m.example.com")))
        assertEquals(111, usage.ofSites(setOf("com", "example.com", "m.example.com")))
    }

    @Test
    fun `any mix of hosts and sites adds up as if each host was compared with each site`() {
        val random = Random(1)
        fun name() = List(random.nextInt(1, 4)) { listOf("a", "b", "ab", "").random(random) }.joinToString(".")
        repeat(2_000) {
            val seconds = List(8) { name() }.distinct().associateWith { random.nextLong(1, 100) }
            val sites = List(3) { name() }.toSet()
            val expected = seconds.filterKeys { host -> sites.any(host::belongsTo) }.values.sum()
            val found = DayUsage(seconds.mapKeys { UsageKey.site(it.key) }).ofSites(sites)
            assertEquals("$sites in $seconds", expected, found)
        }
    }

    @Test
    fun `many limits don't read the day's hosts again and again`() {
        val hosts = CountingMap(List(1_000) { "site:h$it.example" to 1L }.toMap())
        val sites = List(RuleLimits.SITES_IN_RULE) { "s$it.example" }
        val limits = DailyLimit(5, shared = false)
        val rules = List(5) { rule -> Rule("$rule", "", sites = sites.toSet() + "shop.example", limit = limits) }
        val visit = Visit(CHROME, host = "shop.example")
        val verdict = Decider(RuleSet(rules = rules)).decide(visit, at("12:00"), DayUsage(hosts))
        assertTrue("$verdict", verdict is Verdict.Allowed)
        assertTrue("read ${hosts.reads} times", hosts.reads <= 1)
    }

    /** Counts how often somebody goes through all of it. */
    private class CountingMap(private val map: Map<String, Long>) : Map<String, Long> by map {
        var reads = 0
            private set
        override val entries: Set<Map.Entry<String, Long>> get() = map.entries.also { reads++ }
    }
}
