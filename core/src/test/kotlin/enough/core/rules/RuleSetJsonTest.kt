package enough.core.rules

import enough.core.INSTAGRAM
import enough.core.hoursRule
import enough.core.limitRule
import enough.core.time.DayStartChange
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleSetJsonTest {
    @Test
    fun `what is written can be read`() {
        val rules = RuleSet(
            dayStartMinute = 180,
            dayStartChange = DayStartChange(0, 1_798_675_200),
            sections = setOf(Section.INSTAGRAM_REELS),
            rules = listOf(
                limitRule(30, INSTAGRAM).copy(limit = DailyLimit(30, mapOf(DayOfWeek.FRIDAY to 45), shared = false)),
                hoursRule(1320, 420, INSTAGRAM).copy(name = "ערב"),
            ),
        )
        assertEquals(rules, RuleSetJson.decode(RuleSetJson.encode(rules)))
    }

    @Test
    fun `unknown fields are ignored`() = assertEquals(RuleSet(), RuleSetJson.decode("""{"version":1,"new":true}"""))

    @Test
    fun `damaged or newer files are refused`() {
        assertNull(RuleSetJson.decode(""))
        assertNull(RuleSetJson.decode("{\"version\":1,"))
        assertNull(RuleSetJson.decode("""{"version":2}"""))
        assertNull(RuleSetJson.decode("""{"version":1,"rules":[{"id":"a","name":"","limit":{"minutes":-1}}]}"""))
        assertNull(RuleSetJson.decode("""{"version":1,"dayStartMinute":1440}"""))
        val farAway = """{"version":1,"dayStartChange":{"previousMinute":0,"todayEndsAt":9999999999999}}"""
        assertNull(RuleSetJson.decode(farAway))
    }
}
