package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.usage.UsageRecord
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportPlanTest {
    private val now = ZonedDateTime.parse("2026-12-30T22:00:00+02:00[Asia/Jerusalem]")
    private val present = RuleSet(rules = listOf(rule("a", 30), rule("b", 30)))

    private fun rule(id: String, minutes: Int) = Rule(id, id, apps = setOf("app.$id"), limit = DailyLimit(minutes))

    private fun plan(rules: RuleSet, settings: AppSettings = AppSettings(), current: RuleSet = present) =
        ImportPlan.of(Backup.of("", rules, settings, UsageRecord()), current, AppSettings(), now)

    @Test
    fun `tells what changes`() {
        val plan = plan(RuleSet(dayStartMinute = 180, rules = listOf(rule("a", 20), rule("c", 5))))
        assertEquals(listOf("c"), plan.addedRules.map(Rule::id))
        assertEquals(listOf("a"), plan.changedRules.map(Rule::id))
        assertEquals(listOf("b"), plan.removedRules.map(Rule::id))
        assertEquals(180, plan.newDayStart)
        assertTrue(plan.needsText)
    }

    @Test
    fun `the start of the day moves without giving back time`() {
        val plan = plan(present.copy(dayStartMinute = 21 * 60))
        assertFalse(plan.needsText)
        assertEquals(now.toLocalDate(), plan.rules.dayStart.windowAt(now).start.toLocalDate())
        assertEquals(0, plan.rules.dayStart.windowAt(now).start.hour)
    }

    @Test
    fun `a file can't switch blocking off or on`() {
        assertFalse(plan(present.copy(paused = true)).rules.paused)
        assertTrue(plan(present, current = present.copy(paused = true)).rules.paused)
    }

    @Test
    fun `a shorter text needs the present one, an impossible one is ignored`() {
        assertTrue(plan(present, AppSettings(challengeLength = 30)).needsText)
        val odd = plan(present, AppSettings(challengeLength = 0, nudgeMinutes = -5))
        assertFalse(odd.needsText)
        assertEquals(AppSettings().challengeLength, odd.settings.challengeLength)
        assertNull(odd.settings.nudgeMinutes)
    }
}
