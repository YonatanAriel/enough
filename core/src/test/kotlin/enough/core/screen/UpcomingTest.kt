package enough.core.screen

import enough.core.INSTAGRAM
import enough.core.at
import enough.core.decide.Verdict.Allowed
import enough.core.limitRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpcomingTest {
    private val now = at("12:00")
    private val rule = limitRule(30, INSTAGRAM)

    private fun closing(seconds: Long) = Allowed(now.plusSeconds(seconds), now.plusSeconds(seconds), rule)

    @Test
    fun `looks again one minute before and at the end`() {
        assertEquals(540_005L, Upcoming(listOf(closing(600)), now).millisToNextLook())
        assertEquals(30_005L, Upcoming(listOf(closing(30)), now).millisToNextLook())
        assertNull(Upcoming(listOf(Allowed(null)), now).millisToNextLook())
        assertNull(Upcoming(emptyList(), now).millisToNextLook())
    }

    @Test
    fun `two open apps may share one limit`() =
        assertEquals(270_005L, Upcoming(listOf(closing(600), closing(600)), now).millisToNextLook())

    @Test
    fun `warns when a minute is left, not when less was left on opening`() {
        assertNull(Upcoming(listOf(closing(61)), now).ruleToWarnAbout())
        assertEquals(rule, Upcoming(listOf(closing(60)), now).ruleToWarnAbout())
        assertEquals(rule, Upcoming(listOf(closing(300), closing(59)), now).ruleToWarnAbout())
        assertNull(Upcoming(listOf(closing(40)), now).ruleToWarnAbout())
    }
}
