package enough.core.rules

import enough.core.CHROME
import enough.core.INSTAGRAM
import enough.core.at
import enough.core.hoursRule
import enough.core.limitRule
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

    private fun edit(present: RuleSet, change: RuleChange) = editor.edit(present, change, now)
    private fun free(present: RuleSet, change: RuleChange) = (edit(present, change) as EditedRules.Free).rules
    private fun needsText(present: RuleSet, change: RuleChange) = (edit(present, change) as EditedRules.NeedsText).rules

    @Test
    fun `a new rule gets an id, a tidy name and tidy sites`() {
        val rule = Rule(
            id = "", name = "  Late \n\u202Eevening ", sites = setOf("https://www.News.example/a?b", "not a site"),
            limit = DailyLimit(5),
        )
        val saved = free(RuleSet(), RuleChange.SaveRule(rule))
        assertEquals("new-1", saved.rules.single().id)
        assertEquals("Late evening", saved.rules.single().name)
        assertEquals(setOf("news.example"), saved.rules.single().sites)
        assertEquals("2026-12-30T20:00:00Z", saved.updatedAt)
    }

    @Test
    fun `tightening is free, loosening needs the text`() {
        free(limited, RuleChange.SaveRule(limitRule(30, INSTAGRAM, CHROME)))
        free(limited, RuleChange.SwitchSection(Section.YOUTUBE_SHORTS, isBlocked = true))
        needsText(limited, RuleChange.SaveRule(limitRule(30, INSTAGRAM).copy(limit = DailyLimit(31))))
        needsText(limited, RuleChange.RemoveRule("limit-30"))
        needsText(limited, RuleChange.Pause(isPaused = true))
        free(limited.copy(paused = true), RuleChange.Pause(isPaused = false))
    }

    @Test
    fun `a rule that lost its last target is removed, which needs the text`() {
        val emptied = limitRule(30, INSTAGRAM).copy(apps = emptySet())
        assertTrue(needsText(limited, RuleChange.SaveRule(emptied)).rules.isEmpty())
    }

    @Test
    fun `an empty new rule changes nothing`() {
        assertSame(limited, free(limited, RuleChange.SaveRule(Rule(id = "", name = "Empty", limit = DailyLimit(5)))))
        assertSame(limited, free(limited, RuleChange.SaveRule(Rule(id = "", name = "No time", apps = setOf(CHROME)))))
        val noDays = hoursRule(0, 60, CHROME, days = emptySet())
        assertSame(limited, free(limited, RuleChange.SaveRule(noDays)))
    }

    @Test
    fun `two rules never share an id`() {
        val twice = RuleSet(rules = listOf(limitRule(30, INSTAGRAM), limitRule(30, CHROME), limitRule(5, CHROME).copy(id = "a b")))
        val ids = free(RuleSet(), RuleChange.ReplaceAll(twice)).rules.map(Rule::id)
        assertEquals(listOf("limit-30", "new-1", "new-2"), ids)
    }

    @Test
    fun `without limits a new start of the day applies at once`() {
        val moved = free(RuleSet(rules = listOf(hoursRule(0, 60, INSTAGRAM))), RuleChange.MoveDayStart(180))
        assertEquals(180, moved.dayStartMinute)
        assertNull(moved.dayStartChange)
        assertEquals(at("03:00"), moved.dayStart.windowAt(now).start)
    }

    @Test
    fun `with a limit today still ends when it was going to`() {
        val moved = free(limited, RuleChange.MoveDayStart(21 * 60))
        assertEquals(at("00:00"), moved.dayStart.windowAt(now).start)
        assertEquals(at("00:00", "2026-12-31"), moved.dayStart.windowAt(now).end)
        assertSame(limited, free(limited, RuleChange.MoveDayStart(0)))
    }

    @Test
    fun `replacing everything can't win time through the start of the day`() {
        val other = limited.copy(dayStartMinute = 21 * 60)
        val replaced = free(limited, RuleChange.ReplaceAll(other))
        assertEquals(at("00:00"), replaced.dayStart.windowAt(now).start)
    }

    @Test
    fun `only a shorter text needs the present one`() {
        assertTrue(Strictness.isShorterText(before = 60, after = 30))
        assertTrue(!Strictness.isShorterText(before = 60, after = 100))
    }
}
