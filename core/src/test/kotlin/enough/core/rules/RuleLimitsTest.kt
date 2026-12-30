package enough.core.rules

import enough.core.INSTAGRAM
import enough.core.at
import enough.core.hoursRule
import enough.core.limitRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleLimitsTest {
    private val now = at("22:00")

    private fun rule(id: Int, sites: Int = 1, apps: Set<String> = emptySet(), hours: Int = 0) = Rule(
        id = "r$id",
        name = "Rule",
        apps = apps,
        sites = (0 until sites).map { "s$it.r$id.example" }.toSet(),
        limit = DailyLimit(5),
        blockedHours = (0 until hours).map { hoursRule(it, it + 60).blockedHours.single() },
    )

    private fun excess(vararg rules: Rule) = RuleLimits.excessOf(RuleSet(rules = rules.toList()))
    private fun many(count: Int, sites: Int = 1) = Array(count) { rule(it, sites) }

    @Test
    fun `everything up to the limit fits, and one more doesn't`() {
        assertNull(excess(*many(50)))
        assertEquals(RuleExcess.RULES, excess(*many(51)))
        assertNull(excess(rule(1, hours = 14)))
        assertEquals(RuleExcess.HOURS_IN_RULE, excess(rule(1, hours = 15)))
        assertNull(excess(*many(5, sites = 200)))
        assertEquals(RuleExcess.SITES, excess(*many(5, sites = 200), rule(9)))
        assertEquals(RuleExcess.APPS_IN_RULE, excess(rule(1, apps = (0..200).map { "app.a$it" }.toSet())))
    }

    @Test
    fun `sites that come along with an app are counted`() {
        assertNull(excess(rule(1, sites = 199, apps = setOf(INSTAGRAM))))
        assertEquals(RuleExcess.SITES_IN_RULE, excess(rule(1, sites = 200, apps = setOf(INSTAGRAM))))
    }

    @Test
    fun `long names count by their size`() {
        val long = (0 until 200).map { "$it." + "a".repeat(60).plus(".").repeat(3) + "example" }.toSet()
        val rules = Array(3) { rule(it).copy(sites = long) }
        assertEquals(RuleExcess.SIZE, excess(*rules))
    }

    @Test
    fun `the editor refuses what is too much, and says why`() {
        val full = RuleSet(rules = many(50).toList())
        val edited = RuleEditor().edit(full, full.withRule(limitRule(5, INSTAGRAM)), now)
        assertEquals(EditedRules.TooMuch(RuleExcess.RULES), edited)
    }

    @Test
    fun `blocking can be turned off whatever the rules hold`() {
        val tooMany = RuleSet(rules = many(60).toList())
        assertTrue(RuleEditor().edit(tooMany, tooMany.copy(paused = true), now) is EditedRules.NeedsText)
    }
}
