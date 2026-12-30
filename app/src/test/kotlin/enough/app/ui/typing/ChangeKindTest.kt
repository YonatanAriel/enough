package enough.app.ui.typing

import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import java.time.DayOfWeek.FRIDAY
import org.junit.Assert.assertEquals
import org.junit.Test

class ChangeKindTest {
    private val rule = Rule("a", "A", apps = setOf("x"), limit = DailyLimit(30))
    private val before = RuleSet(rules = listOf(rule, rule.copy(id = "b")), sections = setOf(Section.INSTAGRAM_REELS))

    private fun kindOf(after: RuleSet) = ChangeKind.between(before, after)

    @Test
    fun `names each kind of change`() {
        val raised = rule.copy(limit = DailyLimit(45))
        assertEquals(ChangeKind.TurnOff, kindOf(before.copy(paused = true)))
        assertEquals(
            ChangeKind.OpenSections(setOf(Section.INSTAGRAM_REELS)),
            kindOf(before.copy(sections = emptySet())),
        )
        assertEquals(ChangeKind.DeleteRule(rule), kindOf(before.withoutRule("a")))
        assertEquals(ChangeKind.SwitchOffRule(rule), kindOf(before.withRule(rule.copy(enabled = false))))
        assertEquals(ChangeKind.RaiseLimit(raised, from = 30, to = 45), kindOf(before.withRule(raised)))
    }

    @Test
    fun `anything beyond the minutes is an edit`() {
        val renamed = rule.copy(name = "B", limit = DailyLimit(45))
        val otherDays = rule.copy(limit = DailyLimit(45, byDay = mapOf(FRIDAY to 60)))
        assertEquals(ChangeKind.EditRule(rule, renamed), kindOf(before.withRule(renamed)))
        assertEquals(ChangeKind.EditRule(rule, otherDays), kindOf(before.withRule(otherDays)))
    }

    @Test
    fun `other rules in place of several are a replacement`() {
        assertEquals(ChangeKind.ReplaceAll, kindOf(RuleSet(rules = listOf(rule.copy(id = "c")))))
        assertEquals(ChangeKind.ReplaceAll, kindOf(before.withoutRule("a").withRule(rule.copy(id = "c"))))
    }
}
