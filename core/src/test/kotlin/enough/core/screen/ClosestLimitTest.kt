package enough.core.screen

import enough.core.CHROME
import enough.core.INSTAGRAM
import enough.core.NOTES
import enough.core.at
import enough.core.limitRule
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.usage.DayUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClosestLimitTest {
    private val rules = RuleSet(rules = listOf(limitRule(30, INSTAGRAM, NOTES, shared = false), limitRule(60, CHROME)))

    private fun find(vararg seconds: Pair<String, Long>, rules: RuleSet = this.rules, front: String = "home") =
        ClosestLimit.find(
            rules,
            listOf(Visit(front)),
            at("12:00"),
            DayUsage(seconds.associate { (app, used) -> "app:$app" to used }),
        )

    @Test
    fun `finds the limit with the least time left`() {
        assertEquals(30, find()?.minutesLeft)
        assertEquals(5, find(CHROME to 55 * 60L)?.minutesLeft)
        assertEquals(1, find(CHROME to 60 * 60L - 1)?.minutesLeft)
    }

    @Test
    fun `the app in use comes before a closer limit elsewhere`() {
        assertEquals(30, find(CHROME to 55 * 60L, front = INSTAGRAM)?.minutesLeft)
        assertEquals(true, find(front = INSTAGRAM)?.isRunning)
        assertEquals(false, find()?.isRunning)
    }

    @Test
    fun `limits that ran out are over`() {
        assertEquals("notes have their own time", 30, find(INSTAGRAM to 9_999L)?.minutesLeft)
        assertNull(find(INSTAGRAM to 9_999L, NOTES to 9_999L, CHROME to 9_999L))
    }

    @Test
    fun `nothing is closest without limits or while paused`() {
        assertNull(find(rules = RuleSet()))
        assertNull(find(rules = rules.copy(paused = true)))
    }
}
