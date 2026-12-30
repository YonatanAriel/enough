package enough.core.rules

import enough.core.CHROME
import enough.core.FACEBOOK
import enough.core.INSTAGRAM
import enough.core.hoursRule
import enough.core.limitRule
import java.time.DayOfWeek
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictnessTest {
    private fun rules(vararg rules: Rule) = RuleSet(rules = rules.toList())
    private fun free(before: RuleSet, after: RuleSet) = assertFalse(Strictness.isLooser(before, after))
    private fun needsText(before: RuleSet, after: RuleSet) = assertTrue(Strictness.isLooser(before, after))

    private val half = rules(limitRule(30, INSTAGRAM))

    @Test
    fun `adding the first rule is free`() = free(RuleSet(), half)

    @Test
    fun `fewer minutes are free, more need the text`() {
        free(half, rules(limitRule(20, INSTAGRAM)))
        needsText(half, rules(limitRule(31, INSTAGRAM)))
    }

    @Test
    fun `removing, switching off and pausing need the text`() {
        needsText(half, RuleSet())
        needsText(half, rules(limitRule(30, INSTAGRAM).copy(enabled = false)))
        needsText(half, half.copy(paused = true))
        free(half.copy(paused = true), half)
    }

    @Test
    fun `renaming is free`() = free(half, rules(limitRule(30, INSTAGRAM).copy(id = "x", name = "Other")))

    @Test
    fun `sharing the same minutes among more apps is free, splitting them isn't`() {
        val both = rules(limitRule(30, INSTAGRAM, FACEBOOK))
        free(half, both)
        needsText(both, half)
        needsText(both, rules(limitRule(30, INSTAGRAM, FACEBOOK, shared = false)))
        free(rules(limitRule(30, INSTAGRAM, FACEBOOK, shared = false)), both)
    }

    @Test
    fun `more minutes on one day need the text`() {
        val friday = limitRule(20, INSTAGRAM).copy(limit = DailyLimit(20, mapOf(DayOfWeek.FRIDAY to 45)))
        needsText(half, rules(friday))
    }

    @Test
    fun `longer hours are free, moved hours need the text`() {
        val night = rules(hoursRule(22 * 60, 7 * 60, INSTAGRAM))
        free(night, rules(hoursRule(21 * 60, 8 * 60, INSTAGRAM)))
        needsText(night, rules(hoursRule(21 * 60, 6 * 60 + 59, INSTAGRAM)))
    }

    @Test
    fun `two rules may together replace one`() {
        val night = rules(hoursRule(22 * 60, 7 * 60, INSTAGRAM))
        free(night, rules(hoursRule(22 * 60, 0, INSTAGRAM), hoursRule(0, 7 * 60, INSTAGRAM)))
    }

    @Test
    fun `a day missing at the week's edge is noticed`() {
        val night = hoursRule(22 * 60, 7 * 60, INSTAGRAM)
        val withoutSunday = hoursRule(22 * 60, 7 * 60, INSTAGRAM, days = DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY)
        needsText(rules(night), rules(withoutSunday))
        free(rules(withoutSunday), rules(night))
    }

    @Test
    fun `leaving out the app's own site needs the text`() {
        needsText(half, rules(limitRule(30, INSTAGRAM).copy(includeCompanionSites = false)))
    }

    @Test
    fun `naming a whole site instead of a part of it is free`() {
        val mail = Rule(id = "a", name = "", sites = setOf("mail.example.com"), limit = DailyLimit(10))
        free(rules(mail), rules(mail.copy(sites = setOf("example.com"))))
        needsText(rules(mail.copy(sites = setOf("example.com"))), rules(mail))
    }

    @Test
    fun `switching a section off needs the text`() {
        val reels = RuleSet(sections = setOf(Section.INSTAGRAM_REELS))
        free(RuleSet(), reels)
        needsText(reels, RuleSet())
    }

    @Test
    fun `adding a browser to a shared limit is free`() = free(half, rules(limitRule(30, INSTAGRAM, CHROME)))
}
