package enough.core.screen

import enough.core.CHROME
import enough.core.INSTAGRAM
import enough.core.NOTES
import enough.core.limitRule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LookInsideTest {
    @Test
    fun `apps are read only for a section that is switched off`() {
        val look = LookInside(RuleSet(sections = setOf(Section.INSTAGRAM_REELS)), recordSites = false)
        assertTrue(look.isNeeded(INSTAGRAM))
        assertTrue("the section has a website too", look.isNeeded(CHROME))
        assertFalse(look.isNeeded("com.google.android.youtube"))
    }

    @Test
    fun `browsers are read for rules on sites or for the record`() {
        assertFalse(LookInside(RuleSet(rules = listOf(limitRule(5, NOTES))), recordSites = false).isNeeded(CHROME))
        assertTrue(LookInside(RuleSet(rules = listOf(limitRule(5, INSTAGRAM))), recordSites = false).isNeeded(CHROME))
        assertTrue(LookInside(RuleSet(), recordSites = true).isNeeded(CHROME))
    }

    @Test
    fun `nothing is read while blocking is off`() {
        val paused = RuleSet(paused = true, sections = Section.entries.toSet(), rules = listOf(limitRule(5, INSTAGRAM)))
        val look = LookInside(paused, recordSites = false)
        assertFalse(look.isNeeded(INSTAGRAM))
        assertFalse(look.isNeeded(CHROME))
    }
}
