package enough.core.decide

import enough.core.CHROME
import enough.core.FACEBOOK
import enough.core.INSTAGRAM
import enough.core.NOTES
import enough.core.at
import enough.core.decide.Verdict.Allowed
import enough.core.decide.Verdict.Blocked
import enough.core.hoursRule
import enough.core.limitRule
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeciderTest {
    private fun decide(rules: RuleSet, visit: Visit, time: String = "12:00", vararg used: Pair<String, Long>) =
        Decider(rules).decide(visit, at(time), DayUsage(mapOf(*used)))

    private fun rules(vararg rules: Rule) = RuleSet(rules = rules.toList())

    @Test
    fun `without rules everything is open`() = assertEquals(Allowed(null), decide(RuleSet(), Visit(INSTAGRAM)))

    @Test
    fun `an app under its limit is told when it ends`() {
        val rule = limitRule(30, INSTAGRAM)
        val end = at("12:20")
        val verdict = decide(rules(rule), Visit(INSTAGRAM), used = arrayOf("app:$INSTAGRAM" to 600))
        assertEquals(Allowed(end, end, rule), verdict)
    }

    @Test
    fun `an app at its limit is blocked until the new day`() {
        val rule = limitRule(30, INSTAGRAM)
        assertEquals(
            Blocked(rule, BlockReason.DAILY_LIMIT, at("00:00", "2026-12-31")),
            decide(rules(rule), Visit(INSTAGRAM), used = arrayOf("app:$INSTAGRAM" to 1800)),
        )
    }

    @Test
    fun `a limit that ends after midnight only asks again at midnight`() {
        val verdict = decide(rules(limitRule(30, INSTAGRAM)), Visit(INSTAGRAM), "23:50")
        assertEquals(Allowed(at("00:00", "2026-12-31")), verdict)
    }

    @Test
    fun `reopening looks past the next blocked hours`() {
        val night = hoursRule(22 * 60, 7 * 60, INSTAGRAM)
        val both = rules(limitRule(30, INSTAGRAM), night)
        val verdict = decide(both, Visit(INSTAGRAM), used = arrayOf("app:$INSTAGRAM" to 1800))
        assertEquals(at("07:00", "2026-12-31"), (verdict as Blocked).reopensAt)
    }

    @Test
    fun `blocked hours reopen at midnight only if the limit allows it`() {
        val evening = hoursRule(20 * 60, 22 * 60, INSTAGRAM)
        val both = rules(evening, limitRule(30, INSTAGRAM))
        val verdict = decide(both, Visit(INSTAGRAM), "21:00", "app:$INSTAGRAM" to 1800)
        assertEquals(at("00:00", "2026-12-31"), (verdict as Blocked).reopensAt)
    }

    @Test
    fun `a limit of zero never reopens by itself`() {
        val verdict = decide(rules(limitRule(0, INSTAGRAM)), Visit(INSTAGRAM))
        assertEquals(null, (verdict as Blocked).reopensAt)
    }

    @Test
    fun `the app's site shares its time in any browser`() {
        val used = arrayOf("app:$INSTAGRAM" to 1000L, "site:instagram.com" to 800L, "app:$CHROME" to 5000L)
        val rules = rules(limitRule(30, INSTAGRAM))
        assertTrue(decide(rules, Visit(CHROME, "instagram.com"), used = used) is Blocked)
        assertTrue(decide(rules, Visit("org.mozilla.firefox", "l.instagram.com"), used = used) is Blocked)
        assertEquals(Allowed(null), decide(rules, Visit(CHROME, "example.com"), used = used))
        assertEquals(Allowed(null), decide(rules, Visit(CHROME), used = used))
    }

    @Test
    fun `a look-alike address is another site`() {
        val rules = rules(limitRule(0, INSTAGRAM))
        assertEquals(Allowed(null), decide(rules, Visit(CHROME, "notinstagram.com")))
    }

    @Test
    fun `shared minutes add up, separate ones don't`() {
        val used = arrayOf("app:$INSTAGRAM" to 1000L, "app:$FACEBOOK" to 900L)
        assertTrue(decide(rules(limitRule(30, INSTAGRAM, FACEBOOK)), Visit(FACEBOOK), used = used) is Blocked)
        val each = rules(limitRule(30, INSTAGRAM, FACEBOOK, shared = false))
        assertTrue(decide(each, Visit(FACEBOOK), used = used) is Allowed)
    }

    @Test
    fun `site time isn't counted twice when the browser is in the rule`() {
        val used = arrayOf("app:$CHROME" to 1000L, "site:instagram.com" to 900L)
        val verdict = decide(rules(limitRule(30, INSTAGRAM, CHROME)), Visit(CHROME, "instagram.com"), used = used)
        assertEquals(at("12:00").plusSeconds(800), (verdict as Allowed).blocksAt)
    }

    @Test
    fun `the weekday of a limit is the day that started, not the calendar`() {
        val rule = limitRule(30, INSTAGRAM).copy(limit = DailyLimit(30, mapOf(java.time.DayOfWeek.TUESDAY to 60)))
        val rules = RuleSet(dayStartMinute = 180, rules = listOf(rule))
        val used = "app:$INSTAGRAM" to 1800L
        assertTrue(decide(rules, Visit(INSTAGRAM), "02:00", used) is Allowed)
        assertTrue(decide(rules, Visit(INSTAGRAM), "03:00", used) is Blocked)
    }

    @Test
    fun `a section is blocked without the app`() {
        val rules = RuleSet(sections = setOf(Section.INSTAGRAM_REELS))
        val reels = Visit(INSTAGRAM, section = Section.INSTAGRAM_REELS)
        assertEquals(Verdict.SectionBlocked(Section.INSTAGRAM_REELS), decide(rules, reels))
        assertEquals(Allowed(null), decide(rules, Visit(INSTAGRAM)))
        assertEquals(Allowed(null), decide(rules, Visit(INSTAGRAM, section = Section.INSTAGRAM_STORIES)))
    }

    @Test
    fun `a blocked app beats a blocked section`() {
        val rules = RuleSet(sections = setOf(Section.INSTAGRAM_REELS), rules = listOf(limitRule(0, INSTAGRAM)))
        assertTrue(decide(rules, Visit(INSTAGRAM, section = Section.INSTAGRAM_REELS)) is Blocked)
    }

    @Test
    fun `nothing is blocked while paused`() {
        val sections = setOf(Section.INSTAGRAM_REELS)
        val rules = RuleSet(paused = true, sections = sections, rules = listOf(limitRule(0, INSTAGRAM)))
        assertEquals(Allowed(null), decide(rules, Visit(INSTAGRAM, section = Section.INSTAGRAM_REELS)))
    }

    @Test
    fun `apps without a rule are never touched`() {
        assertEquals(Allowed(null), decide(rules(limitRule(0, INSTAGRAM)), Visit(NOTES)))
    }
}
