package enough.core.rules

import enough.core.CHROME
import enough.core.INSTAGRAM
import enough.core.at
import enough.core.hoursRule
import enough.core.limitRule
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEditorTest {
    private var made = 0
    private val editor = RuleEditor(newId = { "new-${++made}" })
    private val now = at("22:00")
    private val limited = RuleSet(rules = listOf(limitRule(30, INSTAGRAM)))

    private fun free(present: RuleSet, wanted: RuleSet) = (editor.edit(present, wanted, now) as EditedRules.Free).rules
    private fun needsText(present: RuleSet, wanted: RuleSet) =
        (editor.edit(present, wanted, now) as EditedRules.NeedsText).rules

    @Test
    fun `a new rule gets an id, a tidy name and tidy sites`() {
        val rule = Rule(
            id = "", name = "  Late \n\u202Eevening ", sites = setOf("https://www.News.example/a?b", "not a site"),
            limit = DailyLimit(5),
        )
        val saved = free(RuleSet(), RuleSet().withRule(rule))
        assertEquals("new-1", saved.rules.single().id)
        assertEquals("Late evening", saved.rules.single().name)
        assertEquals(setOf("news.example"), saved.rules.single().sites)
        assertEquals("2026-12-30T20:00:00Z", saved.updatedAt)
    }

    @Test
    fun `tightening is free, loosening needs the text`() {
        free(limited, limited.withRule(limitRule(30, INSTAGRAM, CHROME)))
        free(limited, limited.copy(sections = setOf(Section.YOUTUBE_SHORTS)))
        needsText(limited, limited.withRule(limitRule(30, INSTAGRAM).copy(limit = DailyLimit(31))))
        needsText(limited, limited.withoutRule("limit-30"))
        needsText(limited, limited.copy(paused = true))
        free(limited.copy(paused = true), limited)
    }

    @Test
    fun `a rule that lost its last target is removed, which needs the text`() {
        val emptied = limitRule(30, INSTAGRAM).copy(apps = emptySet())
        assertTrue(needsText(limited, limited.withRule(emptied)).rules.isEmpty())
    }

    @Test
    fun `an empty new rule changes nothing`() {
        assertSame(limited, free(limited, limited.withRule(Rule(id = "", name = "Empty", limit = DailyLimit(5)))))
        assertSame(limited, free(limited, limited.withRule(Rule(id = "", name = "No time", apps = setOf(CHROME)))))
        val noDays = hoursRule(0, 60, CHROME, days = emptySet())
        assertSame(limited, free(limited, limited.withRule(noDays)))
    }

    @Test
    fun `two rules never share an id`() {
        val rules = listOf(limitRule(30, INSTAGRAM), limitRule(30, CHROME), limitRule(5, CHROME).copy(id = "a b"))
        val ids = free(RuleSet(), RuleSet(rules = rules)).rules.map(Rule::id)
        assertEquals(listOf("limit-30", "new-1", "new-2"), ids)
    }

    @Test
    fun `without limits a new start of the day applies at once`() {
        val hours = RuleSet(rules = listOf(hoursRule(0, 60, INSTAGRAM)))
        val moved = free(hours, hours.copy(dayStartMinute = 180))
        assertEquals(180, moved.dayStartMinute)
        assertNull(moved.dayStartChange)
        assertEquals(at("03:00"), moved.dayStart.windowAt(now).start)
    }

    @Test
    fun `with a limit today still ends when it was going to`() {
        val moved = free(limited, limited.copy(dayStartMinute = 21 * 60))
        assertEquals(at("00:00"), moved.dayStart.windowAt(now).start)
        assertEquals(at("00:00", "2026-12-31"), moved.dayStart.windowAt(now).end)
        assertSame(limited, free(limited, limited.copy(dayStartMinute = 0)))
    }

    @Test
    fun `replacing everything can't win time through the start of the day`() {
        val other = limited.copy(dayStartMinute = 21 * 60)
        val replaced = free(limited, other)
        assertEquals(at("00:00"), replaced.dayStart.windowAt(now).start)
    }

    @Test
    fun `only a shorter text needs the present one`() {
        assertTrue(Strictness.isShorterText(before = 60, after = 30))
        assertTrue(!Strictness.isShorterText(before = 60, after = 100))
    }

    @Test
    fun `rules changed under a clock that was set back still count as newer`() {
        val first = RuleEditor().edit(RuleSet(), RuleSet(rules = listOf(limitRule(30, INSTAGRAM))), at("12:00")) as EditedRules.Free
        val second = RuleEditor().edit(first.rules, RuleSet(rules = listOf(limitRule(20, INSTAGRAM))), at("09:00")) as EditedRules.Free
        assertTrue(Instant.parse(second.rules.updatedAt) > Instant.parse(first.rules.updatedAt))
    }
}
